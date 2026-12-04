package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioAnnouncer
import com.example.data.model.AppLanguage
import com.example.data.model.CoordinatorSession
import com.example.data.model.FuelType
import com.example.data.model.QueueEntry
import com.example.data.model.QueueStatus
import com.example.data.model.StationConfig
import com.example.data.model.VehicleType
import com.example.data.service.AuthErrorReason
import com.example.data.service.AuthResult
import com.example.data.service.CoordinatorPreferences
import com.example.data.service.QueueService
import com.example.data.service.SyncConnectionState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QueueSummaryCounts(
  val waiting: Int = 0,
  val called: Int = 0,
  val fueling: Int = 0,
  val completed: Int = 0,
)

data class CoordinatorUiState(
  val isReady: Boolean = false,
  val language: AppLanguage = AppLanguage.ENGLISH,
  val highContrastDark: Boolean = false,
  val voiceEnabled: Boolean = true,
  val session: CoordinatorSession = CoordinatorSession(),
  val stationConfig: StationConfig? = null,
  val summary: QueueSummaryCounts = QueueSummaryCounts(),
  val visibleEntries: List<QueueEntry> = emptyList(),
  val nextQueueNumber: Int = 1,
  val searchQuery: String = "",
  val statusFilter: QueueStatus? = null,
  val fuelFilter: FuelType? = null,
  val onlyCurrentStation: Boolean = false,
  val highlightedEntryId: String? = null,
  val loginError: AuthErrorReason? = null,
  val syncState: SyncConnectionState = SyncConnectionState.CONNECTING,
  val lastSyncError: String? = null,
  val isFetchingInitial: Boolean = false,
  val showAddWalkInSheet: Boolean = false,
  val isSubmittingWalkIn: Boolean = false,
  val walkInError: String? = null,
  val nowMillis: Long = System.currentTimeMillis(),
)

sealed interface CoordinatorEvent {
  data class VehicleCalledToast(val queueNumber: Int, val plateNumber: String) : CoordinatorEvent
  data class VehicleAddedToast(val queueNumber: Int, val plateNumber: String) : CoordinatorEvent
  data class SupabaseErrorToast(val message: String) : CoordinatorEvent
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CoordinatorViewModel(
  private val queueService: QueueService,
  private val audioAnnouncer: AudioAnnouncer,
) : ViewModel() {

  private val searchQueryFlow = MutableStateFlow("")
  private val statusFilterFlow = MutableStateFlow<QueueStatus?>(null)
  private val fuelFilterFlow = MutableStateFlow<FuelType?>(null)
  private val onlyCurrentStationFlow = MutableStateFlow(false)
  private val highlightedEntryIdFlow = MutableStateFlow<String?>(null)
  private val loginErrorFlow = MutableStateFlow<AuthErrorReason?>(null)
  private val readyFlow = MutableStateFlow(false)

  private val showAddWalkInSheetFlow = MutableStateFlow(false)
  private val isSubmittingWalkInFlow = MutableStateFlow(false)
  private val walkInErrorFlow = MutableStateFlow<String?>(null)

  private val _events = MutableSharedFlow<CoordinatorEvent>(extraBufferCapacity = 8)
  val events: SharedFlow<CoordinatorEvent> = _events.asSharedFlow()

  private val tickerFlow = flow {
    while (true) {
      emit(System.currentTimeMillis())
      delay(30_000L)
    }
  }

  private val activeStationIdFlow =
    queueService.preferencesFlow
      .map { prefs -> if (prefs.session.isAuthenticated) prefs.session.stationId else "" }
      .distinctUntilChanged()

  private val stationConfigFlow =
    activeStationIdFlow.flatMapLatest { stationId ->
      if (stationId.isBlank()) flowOf(null)
      else queueService.observeStationConfig(stationId)
    }

  private val filterParamsFlow =
    combine(
      searchQueryFlow,
      statusFilterFlow,
      fuelFilterFlow,
      onlyCurrentStationFlow,
      highlightedEntryIdFlow,
    ) { search, status, fuel, onlyStation, highlighted ->
      FilterParams(search, status, fuel, onlyStation, highlighted)
    }

  private val syncInfoFlow =
    combine(
      queueService.syncState,
      queueService.lastSyncError,
      queueService.isFetchingInitial,
      loginErrorFlow,
    ) { state, err, fetching, loginErr ->
      SyncInfo(state, err, fetching, loginErr)
    }

  private val walkInSheetStateFlow =
    combine(showAddWalkInSheetFlow, isSubmittingWalkInFlow, walkInErrorFlow) { show, submitting, err ->
      Triple(show, submitting, err)
    }

  val uiState: StateFlow<CoordinatorUiState> =
    combine(
        readyFlow,
        queueService.preferencesFlow,
        stationConfigFlow,
        queueService.observeAllQueues(),
        combine(filterParamsFlow, tickerFlow, syncInfoFlow, walkInSheetStateFlow) {
          filters,
          now,
          syncInfo,
          walkInState ->
          AuxState(filters, now, syncInfo, walkInState)
        },
      ) { ready, prefs: CoordinatorPreferences, config, allEntries, aux ->
        val stationScopedEntries =
          if (aux.filters.onlyCurrentStation && prefs.session.stationId.isNotBlank()) {
            allEntries.filter { it.station_id == prefs.session.stationId }
          } else {
            allEntries
          }

        val summary =
          QueueSummaryCounts(
            waiting = stationScopedEntries.count { it.statusEnum == QueueStatus.WAITING },
            called = stationScopedEntries.count { it.statusEnum == QueueStatus.CALLED },
            fueling = stationScopedEntries.count { it.statusEnum == QueueStatus.FUELING },
            completed = stationScopedEntries.count { it.statusEnum == QueueStatus.COMPLETED },
          )

        val visible =
          filterAndSortEntries(
            entries = stationScopedEntries,
            query = aux.filters.searchQuery,
            statusFilter = aux.filters.statusFilter,
            fuelFilter = aux.filters.fuelFilter,
          )

        val nextNumber =
          (allEntries
            .filter {
              prefs.session.stationId.isBlank() || it.station_id == prefs.session.stationId
            }
            .maxOfOrNull { it.queue_number } ?: 0) + 1

        CoordinatorUiState(
          isReady = ready,
          language = prefs.language,
          highContrastDark = prefs.highContrastDark,
          voiceEnabled = prefs.voiceEnabled,
          session = prefs.session,
          stationConfig = config,
          summary = summary,
          visibleEntries = visible,
          nextQueueNumber = nextNumber,
          searchQuery = aux.filters.searchQuery,
          statusFilter = aux.filters.statusFilter,
          fuelFilter = aux.filters.fuelFilter,
          onlyCurrentStation = aux.filters.onlyCurrentStation,
          highlightedEntryId = aux.filters.highlightedEntryId,
          loginError = aux.syncInfo.loginError,
          syncState = aux.syncInfo.syncState,
          lastSyncError = aux.syncInfo.lastSyncError,
          isFetchingInitial = aux.syncInfo.isFetchingInitial,
          showAddWalkInSheet = aux.walkInState.first,
          isSubmittingWalkIn = aux.walkInState.second,
          walkInError = aux.walkInState.third,
          nowMillis = aux.now,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CoordinatorUiState(),
      )

  init {
    viewModelScope.launch {
      queueService.restoreActiveStationIfNeeded()
      readyFlow.value = true
    }
  }

  fun toggleLanguage() {
    val next =
      if (uiState.value.language == AppLanguage.ENGLISH) AppLanguage.AMHARIC
      else AppLanguage.ENGLISH
    viewModelScope.launch { queueService.setLanguage(next) }
  }

  fun toggleTheme() {
    val next = !uiState.value.highContrastDark
    viewModelScope.launch { queueService.setHighContrastDark(next) }
  }

  fun toggleVoice() {
    val next = !uiState.value.voiceEnabled
    viewModelScope.launch { queueService.setVoiceEnabled(next) }
  }

  fun clearLoginError() {
    loginErrorFlow.value = null
  }

  fun dismissSyncError() {
    queueService.clearSyncError()
  }

  fun login(stationId: String, pin: String) {
    viewModelScope.launch {
      when (val result = queueService.loginWithStationPin(stationId, pin)) {
        is AuthResult.Success -> loginErrorFlow.value = null
        is AuthResult.Error -> loginErrorFlow.value = result.reason
      }
    }
  }

  fun quickConnectLiveStation() {
    viewModelScope.launch {
      loginErrorFlow.value = null
      queueService.quickConnectDefaultStation()
    }
  }

  fun logout() {
    viewModelScope.launch {
      searchQueryFlow.value = ""
      statusFilterFlow.value = null
      fuelFilterFlow.value = null
      highlightedEntryIdFlow.value = null
      queueService.logout()
    }
  }

  fun setSearchQuery(query: String) {
    searchQueryFlow.value = query
  }

  fun setStatusFilter(status: QueueStatus?) {
    statusFilterFlow.value = if (statusFilterFlow.value == status) null else status
  }

  fun setFuelFilter(fuel: FuelType?) {
    fuelFilterFlow.value = if (fuelFilterFlow.value == fuel) null else fuel
  }

  fun toggleOnlyCurrentStation() {
    onlyCurrentStationFlow.value = !onlyCurrentStationFlow.value
  }

  fun openAddWalkInSheet() {
    walkInErrorFlow.value = null
    showAddWalkInSheetFlow.value = true
  }

  fun closeAddWalkInSheet() {
    if (!isSubmittingWalkInFlow.value) {
      walkInErrorFlow.value = null
      showAddWalkInSheetFlow.value = false
    }
  }

  fun addWalkInVehicle(
    plateNumber: String,
    vehicleType: VehicleType,
    fuelType: FuelType,
    phoneNumber: String?,
  ) {
    val stationId = uiState.value.session.stationId.ifBlank { "STN-BOLE-04" }
    viewModelScope.launch {
      isSubmittingWalkInFlow.value = true
      walkInErrorFlow.value = null
      val result =
        queueService.addWalkInVehicle(
          stationId = stationId,
          plateNumber = plateNumber,
          vehicleType = vehicleType,
          fuelType = fuelType,
          phoneNumber = phoneNumber,
        )
      isSubmittingWalkInFlow.value = false
      result
        .onSuccess { added ->
          showAddWalkInSheetFlow.value = false
          _events.tryEmit(CoordinatorEvent.VehicleAddedToast(added.queue_number, added.plate_number))
        }
        .onFailure { err ->
          val msg = err.message ?: "Supabase insert failed"
          Log.e("CoordinatorViewModel", "Insert to Supabase failed:\n$msg", err)
          walkInErrorFlow.value = msg
          _events.tryEmit(CoordinatorEvent.SupabaseErrorToast(msg))
        }
    }
  }

  fun callVehicle(entry: QueueEntry) {
    viewModelScope.launch {
      queueService
        .updateQueueStatus(entry.id, QueueStatus.CALLED)
        .onSuccess { triggerCallFeedback(it) }
        .onFailure { err ->
          _events.tryEmit(
            CoordinatorEvent.SupabaseErrorToast(err.message ?: "Failed to update status")
          )
        }
    }
  }

  fun recallVehicle(entry: QueueEntry) {
    viewModelScope.launch {
      queueService
        .recallVehicle(entry.id)
        .onSuccess { triggerCallFeedback(it) }
        .onFailure { err ->
          _events.tryEmit(
            CoordinatorEvent.SupabaseErrorToast(err.message ?: "Failed to recall vehicle")
          )
        }
    }
  }

  fun startFueling(entry: QueueEntry) {
    viewModelScope.launch {
      queueService
        .updateQueueStatus(entry.id, QueueStatus.FUELING)
        .onSuccess {
          if (highlightedEntryIdFlow.value == entry.id) {
            highlightedEntryIdFlow.value = null
          }
        }
        .onFailure { err ->
          _events.tryEmit(
            CoordinatorEvent.SupabaseErrorToast(err.message ?: "Failed to start fueling")
          )
        }
    }
  }

  fun completeFueling(entry: QueueEntry) {
    viewModelScope.launch {
      queueService.updateQueueStatus(entry.id, QueueStatus.COMPLETED).onFailure { err ->
        _events.tryEmit(
          CoordinatorEvent.SupabaseErrorToast(err.message ?: "Failed to complete fueling")
        )
      }
    }
  }

  fun cancelVehicle(entry: QueueEntry) {
    viewModelScope.launch {
      queueService.updateQueueStatus(entry.id, QueueStatus.CANCELLED).onFailure { err ->
        _events.tryEmit(
          CoordinatorEvent.SupabaseErrorToast(err.message ?: "Failed to cancel queue entry")
        )
      }
    }
  }

  fun toggleMasterFuel() {
    val config = uiState.value.stationConfig ?: return
    viewModelScope.launch {
      queueService.toggleMasterFuel(config.station_id, !config.is_fuel_available)
    }
  }

  fun toggleBenzene() {
    val config = uiState.value.stationConfig ?: return
    viewModelScope.launch {
      queueService.toggleBenzene(config.station_id, !config.benzene_available)
    }
  }

  fun toggleDiesel() {
    val config = uiState.value.stationConfig ?: return
    viewModelScope.launch {
      queueService.toggleDiesel(config.station_id, !config.diesel_available)
    }
  }

  fun refreshSync() {
    viewModelScope.launch {
      queueService.startLiveSync()
      queueService.refreshFromSupabase()
    }
  }

  private fun triggerCallFeedback(entry: QueueEntry) {
    highlightedEntryIdFlow.value = entry.id
    audioAnnouncer.announceVehicleCalled(
      queueNumber = entry.queue_number,
      plateNumber = entry.plate_number,
      enabled = uiState.value.voiceEnabled,
    )
    _events.tryEmit(CoordinatorEvent.VehicleCalledToast(entry.queue_number, entry.plate_number))
    viewModelScope.launch {
      delay(4_500L)
      if (highlightedEntryIdFlow.value == entry.id) {
        highlightedEntryIdFlow.value = null
      }
    }
  }

  private fun filterAndSortEntries(
    entries: List<QueueEntry>,
    query: String,
    statusFilter: QueueStatus?,
    fuelFilter: FuelType?,
  ): List<QueueEntry> {
    val trimmedQuery = query.trim().removePrefix("#")
    return entries
      .filter { entry ->
        val statusOk =
          when (statusFilter) {
            null ->
              entry.statusEnum == QueueStatus.CALLED ||
                entry.statusEnum == QueueStatus.FUELING ||
                entry.statusEnum == QueueStatus.WAITING
            else -> entry.statusEnum == statusFilter
          }
        val fuelOk = fuelFilter == null || entry.fuelTypeEnum == fuelFilter
        val queryOk =
          trimmedQuery.isEmpty() ||
            entry.plate_number.contains(trimmedQuery, ignoreCase = true) ||
            entry.queue_number.toString().contains(trimmedQuery) ||
            entry.station_id.contains(trimmedQuery, ignoreCase = true) ||
            (entry.phone_number?.contains(trimmedQuery) == true)
        statusOk && fuelOk && queryOk
      }
      .sortedWith(
        compareBy<QueueEntry> { statusPriority(it.statusEnum) }.thenBy { it.queue_number }
      )
  }

  private fun statusPriority(status: QueueStatus): Int =
    when (status) {
      QueueStatus.CALLED -> 0
      QueueStatus.FUELING -> 1
      QueueStatus.WAITING -> 2
      QueueStatus.COMPLETED -> 3
      QueueStatus.CANCELLED -> 4
    }

  override fun onCleared() {
    super.onCleared()
    queueService.stopRealtimeSync()
    audioAnnouncer.shutdown()
  }

  private data class FilterParams(
    val searchQuery: String,
    val statusFilter: QueueStatus?,
    val fuelFilter: FuelType?,
    val onlyCurrentStation: Boolean,
    val highlightedEntryId: String?,
  )

  private data class SyncInfo(
    val syncState: SyncConnectionState,
    val lastSyncError: String?,
    val isFetchingInitial: Boolean,
    val loginError: AuthErrorReason?,
  )

  private data class AuxState(
    val filters: FilterParams,
    val now: Long,
    val syncInfo: SyncInfo,
    val walkInState: Triple<Boolean, Boolean, String?>,
  )

  class Factory(
    private val queueService: QueueService,
    private val audioAnnouncer: AudioAnnouncer,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return CoordinatorViewModel(queueService, audioAnnouncer) as T
    }
  }
}
