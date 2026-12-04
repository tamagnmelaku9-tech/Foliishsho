package com.example.data.service

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.QueueDao
import com.example.data.model.AppLanguage
import com.example.data.model.CoordinatorSession
import com.example.data.model.FuelType
import com.example.data.model.QueueEntry
import com.example.data.model.QueueStatus
import com.example.data.model.StationConfig
import com.example.data.model.VehicleType
import com.example.data.model.startOfTodayMillis
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.coordinatorDataStore by preferencesDataStore(name = "foliisho_prefs")

data class CoordinatorPreferences(
  val language: AppLanguage = AppLanguage.ENGLISH,
  val highContrastDark: Boolean = false,
  val voiceEnabled: Boolean = true,
  val session: CoordinatorSession = CoordinatorSession(),
)

sealed interface AuthResult {
  data class Success(val session: CoordinatorSession) : AuthResult
  data class Error(val reason: AuthErrorReason) : AuthResult
}

enum class AuthErrorReason {
  EMPTY_STATION_ID,
  INVALID_PIN_FORMAT,
  INVALID_CREDENTIALS,
}

/**
 * Primary Live Supabase Queue Service for Foliisho Coordinator.
 *
 * Supabase (`public.queues`) is the single source of truth. No silent offline fallback
 * is performed on writes—insert and status updates execute directly against Supabase
 * and propagate exact errors to the UI if they fail.
 */
class QueueService(
  private val context: Context,
  private val queueDao: QueueDao,
  private val supabaseClient: SupabaseQueueClient = SupabaseQueueClient(),
) {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var realtimeHandle: AutoCloseable? = null

  private val _syncState =
    MutableStateFlow(
      if (supabaseClient.isConfigured) SyncConnectionState.CONNECTING
      else SyncConnectionState.MISSING_KEY
    )
  val syncState: StateFlow<SyncConnectionState> = _syncState.asStateFlow()

  private val _lastSyncError = MutableStateFlow<String?>(
    if (supabaseClient.isConfigured) null else supabaseClient.missingKeyMessage()
  )
  val lastSyncError: StateFlow<String?> = _lastSyncError.asStateFlow()

  private val _isFetchingInitial = MutableStateFlow(false)
  val isFetchingInitial: StateFlow<Boolean> = _isFetchingInitial.asStateFlow()

  private object PrefKeys {
    val LANGUAGE = stringPreferencesKey("language")
    val HIGH_CONTRAST_DARK = booleanPreferencesKey("high_contrast_dark")
    val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
    val SESSION_STATION_ID = stringPreferencesKey("session_station_id")
    val SESSION_STATION_NAME = stringPreferencesKey("session_station_name")
    val SESSION_STATION_NAME_AM = stringPreferencesKey("session_station_name_am")
    val SESSION_AUTHENTICATED = booleanPreferencesKey("session_authenticated")
  }

  private data class StationPreset(
    val stationId: String,
    val nameEn: String,
    val nameAm: String,
    val pin: String,
  )

  private val knownStations =
    listOf(
      StationPreset("STN-BOLE-04", "Foliisho Bole Station #04", "ፎሊሾ ቦሌ ማደያ #04", "1234"),
      StationPreset("STN-PIASSA-01", "Foliisho Piassa Central #01", "ፎሊሾ ፒያሳ ማዕከል #01", "112233"),
      StationPreset("STN-MEGENAGNA-02", "Foliisho Megenagna Hub #02", "ፎሊሾ መገናኛ ማደያ #02", "2026"),
    )

  val preferencesFlow: Flow<CoordinatorPreferences> =
    context.coordinatorDataStore.data.map { prefs ->
      CoordinatorPreferences(
        language = AppLanguage.fromCode(prefs[PrefKeys.LANGUAGE]),
        highContrastDark = prefs[PrefKeys.HIGH_CONTRAST_DARK] ?: false,
        voiceEnabled = prefs[PrefKeys.VOICE_ENABLED] ?: true,
        session =
          CoordinatorSession(
            stationId = prefs[PrefKeys.SESSION_STATION_ID].orEmpty(),
            stationName = prefs[PrefKeys.SESSION_STATION_NAME].orEmpty(),
            stationNameAm = prefs[PrefKeys.SESSION_STATION_NAME_AM].orEmpty(),
            isDemoMode = false,
            isAuthenticated = prefs[PrefKeys.SESSION_AUTHENTICATED] ?: false,
          ),
      )
    }

  fun observeAllQueues(): Flow<List<QueueEntry>> = queueDao.observeAllQueueEntries()

  fun observeStationConfig(stationId: String): Flow<StationConfig?> =
    queueDao.observeStationConfig(stationId)

  suspend fun setLanguage(language: AppLanguage) {
    context.coordinatorDataStore.edit { it[PrefKeys.LANGUAGE] = language.code }
  }

  suspend fun setHighContrastDark(enabled: Boolean) {
    context.coordinatorDataStore.edit { it[PrefKeys.HIGH_CONTRAST_DARK] = enabled }
  }

  suspend fun setVoiceEnabled(enabled: Boolean) {
    context.coordinatorDataStore.edit { it[PrefKeys.VOICE_ENABLED] = enabled }
  }

  fun clearSyncError() {
    _lastSyncError.value = null
  }

  suspend fun loginWithStationPin(rawStationId: String, rawPin: String): AuthResult {
    val stationId = rawStationId.trim().uppercase()
    val pin = rawPin.trim()

    if (stationId.isBlank()) {
      return AuthResult.Error(AuthErrorReason.EMPTY_STATION_ID)
    }
    if ((pin.length != 4 && pin.length != 6) || !pin.all { it.isDigit() }) {
      return AuthResult.Error(AuthErrorReason.INVALID_PIN_FORMAT)
    }

    val matchedPreset = knownStations.firstOrNull { it.stationId.equals(stationId, ignoreCase = true) }
    if (matchedPreset != null && matchedPreset.pin != pin) {
      return AuthResult.Error(AuthErrorReason.INVALID_CREDENTIALS)
    }

    val nameEn = matchedPreset?.nameEn ?: "Foliisho Station $stationId"
    val nameAm = matchedPreset?.nameAm ?: "ፎሊሾ ማደያ $stationId"
    val session =
      CoordinatorSession(
        stationId = stationId,
        stationName = nameEn,
        stationNameAm = nameAm,
        isDemoMode = false,
        isAuthenticated = true,
      )

    ensureStationConfigExists(stationId, nameEn, nameAm)
    saveSession(session)
    startLiveSync()
    return AuthResult.Success(session)
  }

  suspend fun quickConnectDefaultStation(): CoordinatorSession {
    val defaultStation = knownStations.first()
    val session =
      CoordinatorSession(
        stationId = defaultStation.stationId,
        stationName = defaultStation.nameEn,
        stationNameAm = defaultStation.nameAm,
        isDemoMode = false,
        isAuthenticated = true,
      )
    ensureStationConfigExists(defaultStation.stationId, defaultStation.nameEn, defaultStation.nameAm)
    saveSession(session)
    startLiveSync()
    return session
  }

  suspend fun logout() {
    stopRealtimeSync()
    context.coordinatorDataStore.edit { prefs ->
      prefs[PrefKeys.SESSION_AUTHENTICATED] = false
    }
  }

  suspend fun refreshFromSupabase(): Result<List<QueueEntry>> {
    if (!supabaseClient.isConfigured) {
      val msg = supabaseClient.missingKeyMessage()
      _syncState.value = SyncConnectionState.MISSING_KEY
      _lastSyncError.value = msg
      return Result.failure(IllegalStateException(msg))
    }

    _isFetchingInitial.value = true
    return try {
      val result = supabaseClient.fetchAllQueues()
      result
        .onSuccess { remoteRows ->
          _lastSyncError.value = null
          queueDao.replaceAllEntries(remoteRows)
        }
        .onFailure { err ->
          _syncState.value = SyncConnectionState.ERROR
          _lastSyncError.value = err.message ?: "Failed to fetch public.queues from Supabase"
        }
      result
    } finally {
      _isFetchingInitial.value = false
    }
  }

  suspend fun addWalkInVehicle(
    stationId: String,
    plateNumber: String,
    vehicleType: VehicleType,
    fuelType: FuelType,
    phoneNumber: String?,
  ): Result<QueueEntry> {
    if (!supabaseClient.isConfigured) {
      val msg = supabaseClient.missingKeyMessage()
      Log.e("QueueService", "addWalkInVehicle aborted:\n$msg")
      _syncState.value = SyncConnectionState.MISSING_KEY
      _lastSyncError.value = msg
      return Result.failure(IllegalStateException(msg))
    }

    val now = System.currentTimeMillis()
    val dayStart = startOfTodayMillis(now)

    // Best-effort fetch of latest queue_number from Supabase `public.queues`; do not block insert if SELECT is restricted
    val remoteFetch = supabaseClient.fetchAllQueues()
    val maxQueueNumber =
      if (remoteFetch.isSuccess) {
        val remoteRows = remoteFetch.getOrDefault(emptyList())
        remoteRows
          .filter { it.station_id == stationId && it.created_at >= dayStart }
          .maxOfOrNull { it.queue_number }
          ?: remoteRows.filter { it.station_id == stationId }.maxOfOrNull { it.queue_number }
          ?: 0
      } else {
        Log.w(
          "QueueService",
          "fetchAllQueues before insert failed, falling back to local max queue_number for numbering",
          remoteFetch.exceptionOrNull(),
        )
        queueDao.getMaxQueueNumberForDay(stationId, dayStart) ?: 0
      }

    val entry =
      QueueEntry(
        id = UUID.randomUUID().toString(),
        station_id = stationId,
        queue_number = maxQueueNumber + 1,
        plate_number = plateNumber.trim().uppercase(),
        vehicle_type = vehicleType.wireValue,
        fuel_type = fuelType.wireValue,
        phone_number = phoneNumber?.trim()?.takeIf { it.isNotEmpty() },
        status = QueueStatus.WAITING.wireValue,
        created_at = now,
        updated_at = now,
      )

    val insertResult = supabaseClient.insertQueueEntry(entry)
    insertResult
      .onSuccess { synced ->
        _lastSyncError.value = null
        queueDao.insertEntry(synced)
      }
      .onFailure { err ->
        val detail =
          err.message
            ?: "supabaseUrl: ${supabaseClient.activeSupabaseUrl}\nerror.message: Insert failed\nerror.details: null\nerror.hint: null"
        Log.e("QueueService", "Supabase insert failed:\n$detail", err)
        _syncState.value = SyncConnectionState.ERROR
        _lastSyncError.value = detail
      }
    return insertResult
  }

  suspend fun updateQueueStatus(entryId: String, newStatus: QueueStatus): Result<QueueEntry> {
    if (!supabaseClient.isConfigured) {
      val msg = supabaseClient.missingKeyMessage()
      _syncState.value = SyncConnectionState.MISSING_KEY
      _lastSyncError.value = msg
      return Result.failure(IllegalStateException(msg))
    }

    val now = System.currentTimeMillis()
    val result = supabaseClient.updateEntryStatus(entryId, newStatus, now)
    result
      .onSuccess { synced ->
        _lastSyncError.value = null
        queueDao.insertEntry(synced)
      }
      .onFailure { err ->
        _lastSyncError.value = err.message ?: "Failed to update status in Supabase"
      }
    return result
  }

  suspend fun recallVehicle(entryId: String): Result<QueueEntry> {
    return updateQueueStatus(entryId, QueueStatus.CALLED)
  }

  suspend fun toggleMasterFuel(stationId: String, available: Boolean) {
    val existing = queueDao.getStationConfig(stationId) ?: return
    queueDao.upsertStationConfig(
      existing.copy(is_fuel_available = available, updated_at = System.currentTimeMillis())
    )
  }

  suspend fun toggleBenzene(stationId: String, available: Boolean) {
    val existing = queueDao.getStationConfig(stationId) ?: return
    queueDao.upsertStationConfig(
      existing.copy(benzene_available = available, updated_at = System.currentTimeMillis())
    )
  }

  suspend fun toggleDiesel(stationId: String, available: Boolean) {
    val existing = queueDao.getStationConfig(stationId) ?: return
    queueDao.upsertStationConfig(
      existing.copy(diesel_available = available, updated_at = System.currentTimeMillis())
    )
  }

  suspend fun restoreActiveStationIfNeeded() {
    val prefs = preferencesFlow.first()
    if (prefs.session.isAuthenticated && prefs.session.stationId.isNotBlank()) {
      ensureStationConfigExists(
        prefs.session.stationId,
        prefs.session.stationName,
        prefs.session.stationNameAm,
      )
    }
    // Always fetch public.queues and open real-time subscription on load
    startLiveSync()
  }

  fun startLiveSync() {
    if (!supabaseClient.isConfigured) {
      _syncState.value = SyncConnectionState.MISSING_KEY
      _lastSyncError.value = supabaseClient.missingKeyMessage()
      return
    }

    serviceScope.launch { refreshFromSupabase() }

    if (realtimeHandle != null) return
    _syncState.value = SyncConnectionState.CONNECTING
    realtimeHandle =
      supabaseClient.subscribeToAllQueues(
        onEvent = { event ->
          serviceScope.launch {
            when (event) {
              is RealtimeQueueEvent.Upsert -> queueDao.insertEntry(event.entry)
              is RealtimeQueueEvent.Delete -> queueDao.deleteEntryById(event.id)
              RealtimeQueueEvent.RefreshRequested -> refreshFromSupabase()
            }
          }
        },
        onStatus = { status, errorMsg ->
          _syncState.value = status
          if (errorMsg != null) {
            _lastSyncError.value = errorMsg
          } else if (status == SyncConnectionState.CONNECTED) {
            _lastSyncError.value = null
          }
        },
      )
  }

  fun stopRealtimeSync() {
    realtimeHandle?.close()
    realtimeHandle = null
  }

  private suspend fun saveSession(session: CoordinatorSession) {
    context.coordinatorDataStore.edit { prefs ->
      prefs[PrefKeys.SESSION_STATION_ID] = session.stationId
      prefs[PrefKeys.SESSION_STATION_NAME] = session.stationName
      prefs[PrefKeys.SESSION_STATION_NAME_AM] = session.stationNameAm
      prefs[PrefKeys.SESSION_AUTHENTICATED] = session.isAuthenticated
    }
  }

  private suspend fun ensureStationConfigExists(
    stationId: String,
    nameEn: String,
    nameAm: String,
  ) {
    if (queueDao.getStationConfig(stationId) == null) {
      queueDao.upsertStationConfig(
        StationConfig(
          station_id = stationId,
          station_name = nameEn,
          station_name_am = nameAm,
          is_fuel_available = true,
          benzene_available = true,
          diesel_available = true,
        )
      )
    }
  }
}
