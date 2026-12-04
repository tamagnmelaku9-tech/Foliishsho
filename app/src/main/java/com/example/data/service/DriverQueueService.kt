package com.example.data.service

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.QueueDao
import com.example.data.model.AppLanguage
import com.example.data.model.FuelStation
import com.example.data.model.FuelType
import com.example.data.model.QueueEntry
import com.example.data.model.QueueStatus
import com.example.data.model.VehicleType
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.driverDataStore by preferencesDataStore(name = "foliisho_driver_prefs")

data class DriverPreferences(
  val language: AppLanguage = AppLanguage.ENGLISH,
  val highContrastDark: Boolean = false,
  val soundAlertEnabled: Boolean = true,
  val activeTicketId: String? = null,
)

/**
 * Clean, modular Driver Queue Service layer (`DriverQueueService`).
 *
 * Uses the exact shared QueueEntry & FuelStation schema so it pairs seamlessly with
 * Foliisho Coordinator and Supabase `public.queues`. Works immediately out of the box
 * with realistic station queues and supports real-time Supabase sync when configured.
 */
class DriverQueueService(
  private val context: Context,
  private val queueDao: QueueDao,
  private val supabaseClient: SupabaseQueueClient = SupabaseQueueClient(),
) {

  companion object {
    private const val TAG = "DriverQueueService"
  }

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var realtimeHandle: AutoCloseable? = null

  private val _syncState =
    MutableStateFlow(
      if (supabaseClient.isConfigured) SyncConnectionState.CONNECTING
      else SyncConnectionState.MISSING_KEY
    )
  val syncState: StateFlow<SyncConnectionState> = _syncState.asStateFlow()

  private val _lastSyncNote = MutableStateFlow<String?>(null)
  val lastSyncNote: StateFlow<String?> = _lastSyncNote.asStateFlow()

  private object PrefKeys {
    val LANGUAGE = stringPreferencesKey("driver_language")
    val HIGH_CONTRAST_DARK = booleanPreferencesKey("driver_high_contrast_dark")
    val SOUND_ALERT_ENABLED = booleanPreferencesKey("driver_sound_alert_enabled")
    val ACTIVE_TICKET_ID = stringPreferencesKey("driver_active_ticket_id")
  }

  val preferencesFlow: Flow<DriverPreferences> =
    context.driverDataStore.data.map { prefs ->
      DriverPreferences(
        language = AppLanguage.fromCode(prefs[PrefKeys.LANGUAGE]),
        highContrastDark = prefs[PrefKeys.HIGH_CONTRAST_DARK] ?: false,
        soundAlertEnabled = prefs[PrefKeys.SOUND_ALERT_ENABLED] ?: true,
        activeTicketId = prefs[PrefKeys.ACTIVE_TICKET_ID]?.takeIf { it.isNotBlank() },
      )
    }

  val allQueuesFlow: Flow<List<QueueEntry>> = queueDao.observeAllQueueEntries()

  /**
   * Stations enriched dynamically with live `active_queue_count` from active queue entries.
   */
  val stationsWithLiveCountsFlow: Flow<List<FuelStation>> =
    combine(queueDao.observeAllStations(), queueDao.observeAllQueueEntries()) { stations, entries ->
      stations.map { station ->
        val activeCount =
          entries.count { it.station_id == station.id && it.statusEnum.isActive }
        station.copy(active_queue_count = activeCount)
      }
    }

  suspend fun initialize() {
    seedInitialStationsAndQueuesIfEmpty()
    startOptionalRealtimeSync()
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.driverDataStore.edit { it[PrefKeys.LANGUAGE] = language.code }
  }

  suspend fun setHighContrastDark(enabled: Boolean) {
    context.driverDataStore.edit { it[PrefKeys.HIGH_CONTRAST_DARK] = enabled }
  }

  suspend fun setSoundAlertEnabled(enabled: Boolean) {
    context.driverDataStore.edit { it[PrefKeys.SOUND_ALERT_ENABLED] = enabled }
  }

  suspend fun clearActiveTicket() {
    context.driverDataStore.edit { it.remove(PrefKeys.ACTIVE_TICKET_ID) }
  }

  suspend fun joinQueue(
    stationId: String,
    plateNumber: String,
    vehicleType: VehicleType,
    fuelType: FuelType,
    phoneNumber: String?,
  ): QueueEntry {
    val now = System.currentTimeMillis()
    val currentMax = queueDao.getMaxQueueNumberForStation(stationId) ?: 0
    val entry =
      QueueEntry(
        id = UUID.randomUUID().toString(),
        station_id = stationId,
        queue_number = currentMax + 1,
        plate_number = plateNumber.trim().uppercase(),
        vehicle_type = vehicleType.wireValue,
        fuel_type = fuelType.wireValue,
        phone_number = phoneNumber?.trim()?.takeIf { it.isNotEmpty() },
        status = QueueStatus.WAITING.wireValue,
        created_at = now,
        updated_at = now,
      )

    queueDao.insertEntry(entry)
    context.driverDataStore.edit { it[PrefKeys.ACTIVE_TICKET_ID] = entry.id }

    if (supabaseClient.isConfigured) {
      serviceScope.launch {
        supabaseClient
          .insertQueueEntry(entry)
          .onSuccess { synced ->
            _lastSyncNote.value = null
            queueDao.insertEntry(synced)
          }
          .onFailure { err ->
            Log.w(TAG, "Supabase remote insert skipped/failed, local active: ${err.message}")
            _lastSyncNote.value = err.message
          }
      }
    }

    return entry
  }

  suspend fun leaveQueue(ticketId: String) {
    val now = System.currentTimeMillis()
    queueDao.updateStatus(ticketId, QueueStatus.CANCELLED.wireValue, now)
    if (supabaseClient.isConfigured) {
      serviceScope.launch {
        supabaseClient
          .updateEntryStatus(ticketId, QueueStatus.CANCELLED, now)
          .onSuccess { synced -> queueDao.insertEntry(synced) }
          .onFailure { err -> Log.w(TAG, "Supabase cancel sync note: ${err.message}") }
      }
    }
  }

  /**
   * Computes how many vehicles of the SAME fuel_type are ahead of [driverTicket]
   * in "waiting", "called", or "fueling" status at the same station.
   */
  fun computeCarsAhead(driverTicket: QueueEntry, allEntries: List<QueueEntry>): Int {
    if (!driverTicket.statusEnum.isActive) return 0
    return allEntries.count { other ->
      other.id != driverTicket.id &&
        other.station_id == driverTicket.station_id &&
        other.fuel_type == driverTicket.fuel_type &&
        other.queue_number < driverTicket.queue_number &&
        other.statusEnum.isActive
    }
  }

  // =========================================================================================
  // DEMO / TEST COORDINATOR SIMULATOR ACTIONS
  // =========================================================================================

  suspend fun simulateCoordinatorStatus(ticketId: String, newStatus: QueueStatus) {
    val now = System.currentTimeMillis()
    queueDao.updateStatus(ticketId, newStatus.wireValue, now)
    if (supabaseClient.isConfigured) {
      serviceScope.launch {
        supabaseClient.updateEntryStatus(ticketId, newStatus, now).onSuccess { synced ->
          queueDao.insertEntry(synced)
        }
      }
    }
  }

  suspend fun simulateAdvanceQueueAhead(driverTicket: QueueEntry): Boolean {
    val allEntries = queueDao.observeAllQueueEntries().first()
    val aheadCandidate =
      allEntries
        .filter { other ->
          other.id != driverTicket.id &&
            other.station_id == driverTicket.station_id &&
            other.fuel_type == driverTicket.fuel_type &&
            other.queue_number < driverTicket.queue_number &&
            other.statusEnum.isActive
        }
        .minByOrNull { it.queue_number }
        ?: return false

    val nextStatus =
      when (aheadCandidate.statusEnum) {
        QueueStatus.WAITING -> QueueStatus.CALLED
        QueueStatus.CALLED -> QueueStatus.FUELING
        QueueStatus.FUELING -> QueueStatus.COMPLETED
        else -> QueueStatus.COMPLETED
      }

    queueDao.updateStatus(aheadCandidate.id, nextStatus.wireValue, System.currentTimeMillis())
    return true
  }

  suspend fun refreshFromSupabase() {
    if (!supabaseClient.isConfigured) {
      _syncState.value = SyncConnectionState.MISSING_KEY
      return
    }
    supabaseClient
      .fetchAllQueues()
      .onSuccess { rows ->
        _lastSyncNote.value = null
        if (rows.isNotEmpty()) {
          queueDao.insertAll(rows)
        }
      }
      .onFailure { err ->
        Log.w(TAG, "Supabase refresh unavailable, running local queue mode: ${err.message}")
        _lastSyncNote.value = err.message
      }
  }

  private fun startOptionalRealtimeSync() {
    if (!supabaseClient.isConfigured) {
      _syncState.value = SyncConnectionState.MISSING_KEY
      return
    }
    serviceScope.launch { refreshFromSupabase() }
    if (realtimeHandle != null) return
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
        onStatus = { status, errMsg ->
          _syncState.value = status
          if (errMsg != null) {
            _lastSyncNote.value = errMsg
          }
        },
      )
  }

  fun stopRealtimeSync() {
    realtimeHandle?.close()
    realtimeHandle = null
  }

  private suspend fun seedInitialStationsAndQueuesIfEmpty() {
    if (queueDao.countStations() == 0) {
      val initialStations =
        listOf(
          FuelStation(
            id = "STN-BOLE-04",
            name = "TotalEnergies Bole #04",
            name_am = "ቶታል ኢነርጂ ቦሌ #04",
            area_or_landmark = "Bole Medhanialem / Airport Rd",
            area_or_landmark_am = "ቦሌ መድኃኔዓለም / አየር መንገድ መስመር",
            benzene_available = true,
            diesel_available = true,
            active_queue_count = 4,
          ),
          FuelStation(
            id = "STN-MEGENAGNA-02",
            name = "NOC Megenagna Hub #02",
            name_am = "ኖክ መገናኛ ማዕከል #02",
            area_or_landmark = "Megenagna / Ring Road",
            area_or_landmark_am = "መገናኛ / ቀለበት መንገድ",
            benzene_available = true,
            diesel_available = false,
            active_queue_count = 3,
          ),
          FuelStation(
            id = "STN-PIASSA-01",
            name = "Oilibya Piassa Central #01",
            name_am = "ኦይል ሊቢያ ፒያሳ #01",
            area_or_landmark = "Piassa / Churchill Ave",
            area_or_landmark_am = "ፒያሳ / ቸርችል ጎዳና",
            benzene_available = false,
            diesel_available = true,
            active_queue_count = 2,
          ),
          FuelStation(
            id = "STN-GERJI-05",
            name = "Yetebaberut Gerji #05",
            name_am = "የተባበሩት ገርጂ #05",
            area_or_landmark = "Gerji / Imperial Hotel",
            area_or_landmark_am = "ገርጂ / ኢምፔሪያል ሆቴል",
            benzene_available = true,
            diesel_available = true,
            active_queue_count = 2,
          ),
          FuelStation(
            id = "STN-CMC-03",
            name = "NOC CMC Michael #03",
            name_am = "ኖክ ሲኤምሲ ሚካኤል #03",
            area_or_landmark = "CMC / St. Michael Church",
            area_or_landmark_am = "ሲኤምሲ / ቅዱስ ሚካኤል",
            benzene_available = false,
            diesel_available = false,
            active_queue_count = 0,
          ),
        )
      queueDao.upsertStations(initialStations)
    }

    if (queueDao.countAllEntries() == 0) {
      val now = System.currentTimeMillis()
      val min = 60_000L
      val seededEntries =
        listOf(
          // Bole Station #04 (Benzene & Diesel active)
          QueueEntry(
            id = "seed-bole-10",
            station_id = "STN-BOLE-04",
            queue_number = 10,
            plate_number = "AA-2-B41022",
            vehicle_type = VehicleType.AUTOMOBILE.wireValue,
            fuel_type = FuelType.BENZENE.wireValue,
            phone_number = null,
            status = QueueStatus.FUELING.wireValue,
            created_at = now - 22 * min,
            updated_at = now - 3 * min,
          ),
          QueueEntry(
            id = "seed-bole-11",
            station_id = "STN-BOLE-04",
            queue_number = 11,
            plate_number = "AA-3-A90411",
            vehicle_type = VehicleType.BAJAJ.wireValue,
            fuel_type = FuelType.BENZENE.wireValue,
            phone_number = null,
            status = QueueStatus.CALLED.wireValue,
            created_at = now - 16 * min,
            updated_at = now - 1 * min,
          ),
          QueueEntry(
            id = "seed-bole-12",
            station_id = "STN-BOLE-04",
            queue_number = 12,
            plate_number = "OR-3-55210",
            vehicle_type = VehicleType.TRUCK.wireValue,
            fuel_type = FuelType.DIESEL.wireValue,
            phone_number = null,
            status = QueueStatus.WAITING.wireValue,
            created_at = now - 12 * min,
            updated_at = now - 12 * min,
          ),
          QueueEntry(
            id = "seed-bole-13",
            station_id = "STN-BOLE-04",
            queue_number = 13,
            plate_number = "AA-2-C88419",
            vehicle_type = VehicleType.AUTOMOBILE.wireValue,
            fuel_type = FuelType.BENZENE.wireValue,
            phone_number = null,
            status = QueueStatus.WAITING.wireValue,
            created_at = now - 7 * min,
            updated_at = now - 7 * min,
          ),
          // Megenagna Station #02 (Benzene active)
          QueueEntry(
            id = "seed-meg-06",
            station_id = "STN-MEGENAGNA-02",
            queue_number = 6,
            plate_number = "AA-2-M11204",
            vehicle_type = VehicleType.MOTORBIKE.wireValue,
            fuel_type = FuelType.BENZENE.wireValue,
            phone_number = null,
            status = QueueStatus.CALLED.wireValue,
            created_at = now - 14 * min,
            updated_at = now - 2 * min,
          ),
          QueueEntry(
            id = "seed-meg-07",
            station_id = "STN-MEGENAGNA-02",
            queue_number = 7,
            plate_number = "AA-2-B70319",
            vehicle_type = VehicleType.AUTOMOBILE.wireValue,
            fuel_type = FuelType.BENZENE.wireValue,
            phone_number = null,
            status = QueueStatus.WAITING.wireValue,
            created_at = now - 9 * min,
            updated_at = now - 9 * min,
          ),
          QueueEntry(
            id = "seed-meg-08",
            station_id = "STN-MEGENAGNA-02",
            queue_number = 8,
            plate_number = "AA-3-B22091",
            vehicle_type = VehicleType.BAJAJ.wireValue,
            fuel_type = FuelType.BENZENE.wireValue,
            phone_number = null,
            status = QueueStatus.WAITING.wireValue,
            created_at = now - 4 * min,
            updated_at = now - 4 * min,
          ),
          // Piassa Station #01 (Diesel active)
          QueueEntry(
            id = "seed-piassa-04",
            station_id = "STN-PIASSA-01",
            queue_number = 4,
            plate_number = "ET-3-81904",
            vehicle_type = VehicleType.MINIBUS.wireValue,
            fuel_type = FuelType.DIESEL.wireValue,
            phone_number = null,
            status = QueueStatus.FUELING.wireValue,
            created_at = now - 15 * min,
            updated_at = now - 3 * min,
          ),
          QueueEntry(
            id = "seed-piassa-05",
            station_id = "STN-PIASSA-01",
            queue_number = 5,
            plate_number = "AA-3-T33409",
            vehicle_type = VehicleType.TRUCK.wireValue,
            fuel_type = FuelType.DIESEL.wireValue,
            phone_number = null,
            status = QueueStatus.WAITING.wireValue,
            created_at = now - 6 * min,
            updated_at = now - 6 * min,
          ),
          // Gerji Station #05
          QueueEntry(
            id = "seed-gerji-03",
            station_id = "STN-GERJI-05",
            queue_number = 3,
            plate_number = "AA-2-D19022",
            vehicle_type = VehicleType.AUTOMOBILE.wireValue,
            fuel_type = FuelType.BENZENE.wireValue,
            phone_number = null,
            status = QueueStatus.WAITING.wireValue,
            created_at = now - 10 * min,
            updated_at = now - 10 * min,
          ),
          QueueEntry(
            id = "seed-gerji-04",
            station_id = "STN-GERJI-05",
            queue_number = 4,
            plate_number = "OR-3-90211",
            vehicle_type = VehicleType.MINIBUS.wireValue,
            fuel_type = FuelType.DIESEL.wireValue,
            phone_number = null,
            status = QueueStatus.WAITING.wireValue,
            created_at = now - 5 * min,
            updated_at = now - 5 * min,
          ),
        )
      queueDao.insertAll(seededEntries)
    }
  }
}
