package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioAnnouncer
import com.example.data.model.AppLanguage
import com.example.data.model.FuelStation
import com.example.data.model.FuelType
import com.example.data.model.QueueEntry
import com.example.data.model.QueueStatus
import com.example.data.model.VehicleType
import com.example.data.service.DriverPreferences
import com.example.data.service.DriverQueueService
import com.example.data.service.SyncConnectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DriverUiState(
  val isReady: Boolean = false,
  val language: AppLanguage = AppLanguage.ENGLISH,
  val highContrastDark: Boolean = false,
  val soundAlertEnabled: Boolean = true,
  val stations: List<FuelStation> = emptyList(),
  val stationSearchQuery: String = "",
  val fuelFilter: FuelType? = null,
  val selectedStation: FuelStation? = null,
  val activeTicket: QueueEntry? = null,
  val activeTicketStation: FuelStation? = null,
  val carsAhead: Int = 0,
  val estimatedWaitMinutes: Int = 0,
  val syncState: SyncConnectionState = SyncConnectionState.MISSING_KEY,
)

class DriverViewModel(
  private val driverQueueService: DriverQueueService,
  private val audioAnnouncer: AudioAnnouncer,
) : ViewModel() {

  private val readyFlow = MutableStateFlow(false)
  private val stationSearchFlow = MutableStateFlow("")
  private val fuelFilterFlow = MutableStateFlow<FuelType?>(null)
  private val selectedStationIdFlow = MutableStateFlow<String?>(null)

  private var lastAlertedCallKey: String? = null

  private val filterFlow =
    combine(stationSearchFlow, fuelFilterFlow, selectedStationIdFlow) { search, fuel, selectedId ->
      Triple(search, fuel, selectedId)
    }

  val uiState: StateFlow<DriverUiState> =
    combine(
        readyFlow,
        driverQueueService.preferencesFlow,
        driverQueueService.stationsWithLiveCountsFlow,
        driverQueueService.allQueuesFlow,
        combine(filterFlow, driverQueueService.syncState) { filters, sync -> filters to sync },
      ) { ready, prefs: DriverPreferences, allStations, allQueues, (filters, syncState) ->
        val (query, fuelFilter, selectedStationId) = filters
        val trimmed = query.trim()

        val filteredStations =
          allStations.filter { st ->
            val fuelOk =
              when (fuelFilter) {
                FuelType.BENZENE -> st.benzene_available
                FuelType.DIESEL -> st.diesel_available
                null -> true
              }
            val queryOk =
              trimmed.isEmpty() ||
                st.name.contains(trimmed, ignoreCase = true) ||
                st.name_am.contains(trimmed, ignoreCase = true) ||
                st.area_or_landmark.contains(trimmed, ignoreCase = true) ||
                st.area_or_landmark_am.contains(trimmed, ignoreCase = true)
            fuelOk && queryOk
          }

        val activeTicket =
          prefs.activeTicketId?.let { id -> allQueues.firstOrNull { it.id == id } }
        val activeTicketStation =
          activeTicket?.let { ticket -> allStations.firstOrNull { it.id == ticket.station_id } }
        val selectedStation =
          selectedStationId?.let { id -> allStations.firstOrNull { it.id == id } }

        val carsAhead =
          if (activeTicket != null) driverQueueService.computeCarsAhead(activeTicket, allQueues)
          else 0

        val estWait = if (carsAhead == 0) 0 else carsAhead * 4

        if (activeTicket != null && activeTicket.statusEnum == QueueStatus.CALLED) {
          val callKey = "${activeTicket.id}_${activeTicket.updated_at}"
          if (lastAlertedCallKey != callKey) {
            lastAlertedCallKey = callKey
            audioAnnouncer.alertDriverTurnArrived(
              queueNumber = activeTicket.queue_number,
              plateNumber = activeTicket.plate_number,
              soundEnabled = prefs.soundAlertEnabled,
            )
          }
        }

        DriverUiState(
          isReady = ready,
          language = prefs.language,
          highContrastDark = prefs.highContrastDark,
          soundAlertEnabled = prefs.soundAlertEnabled,
          stations = filteredStations,
          stationSearchQuery = query,
          fuelFilter = fuelFilter,
          selectedStation = selectedStation,
          activeTicket = activeTicket,
          activeTicketStation = activeTicketStation,
          carsAhead = carsAhead,
          estimatedWaitMinutes = estWait,
          syncState = syncState,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DriverUiState(),
      )

  init {
    viewModelScope.launch {
      driverQueueService.initialize()
      readyFlow.value = true
    }
  }

  fun toggleLanguage() {
    val next =
      if (uiState.value.language == AppLanguage.ENGLISH) AppLanguage.AMHARIC
      else AppLanguage.ENGLISH
    viewModelScope.launch { driverQueueService.setLanguage(next) }
  }

  fun toggleTheme() {
    val next = !uiState.value.highContrastDark
    viewModelScope.launch { driverQueueService.setHighContrastDark(next) }
  }

  fun toggleSound() {
    val next = !uiState.value.soundAlertEnabled
    viewModelScope.launch { driverQueueService.setSoundAlertEnabled(next) }
  }

  fun setStationSearch(query: String) {
    stationSearchFlow.value = query
  }

  fun setFuelFilter(fuel: FuelType?) {
    fuelFilterFlow.value = if (fuelFilterFlow.value == fuel) null else fuel
  }

  fun selectStation(stationId: String) {
    selectedStationIdFlow.value = stationId
  }

  fun joinQueue(
    stationId: String,
    plateNumber: String,
    vehicleType: VehicleType,
    fuelType: FuelType,
    phoneNumber: String?,
    onJoined: () -> Unit,
  ) {
    viewModelScope.launch {
      lastAlertedCallKey = null
      driverQueueService.joinQueue(
        stationId = stationId,
        plateNumber = plateNumber,
        vehicleType = vehicleType,
        fuelType = fuelType,
        phoneNumber = phoneNumber,
      )
      onJoined()
    }
  }

  fun leaveActiveQueue() {
    val ticket = uiState.value.activeTicket ?: return
    viewModelScope.launch { driverQueueService.leaveQueue(ticket.id) }
  }

  fun startNewQueueFlow(onNavigateToStations: () -> Unit) {
    viewModelScope.launch {
      driverQueueService.clearActiveTicket()
      lastAlertedCallKey = null
      onNavigateToStations()
    }
  }

  fun simulateCoordinatorStatus(newStatus: QueueStatus) {
    val ticket = uiState.value.activeTicket ?: return
    viewModelScope.launch {
      if (newStatus == QueueStatus.CALLED) {
        lastAlertedCallKey = null
      }
      driverQueueService.simulateCoordinatorStatus(ticket.id, newStatus)
    }
  }

  fun simulateAdvanceQueueAhead() {
    val ticket = uiState.value.activeTicket ?: return
    viewModelScope.launch { driverQueueService.simulateAdvanceQueueAhead(ticket) }
  }

  override fun onCleared() {
    super.onCleared()
    driverQueueService.stopRealtimeSync()
    audioAnnouncer.shutdown()
  }

  class Factory(
    private val driverQueueService: DriverQueueService,
    private val audioAnnouncer: AudioAnnouncer,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return DriverViewModel(driverQueueService, audioAnnouncer) as T
    }
  }
}
