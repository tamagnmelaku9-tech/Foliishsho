package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.audio.AudioAnnouncer
import com.example.data.local.FoliishoDatabase
import com.example.data.service.DriverQueueService
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.JoinQueueScreen
import com.example.ui.screens.LiveQueueStatusScreen
import com.example.ui.screens.StationSelectionScreen
import com.example.ui.theme.FoliishoTheme
import com.example.ui.viewmodel.DriverViewModel

const val ROUTE_STATIONS = "stations"
const val ROUTE_JOIN = "join"
const val ROUTE_LIVE_STATUS = "live_status"

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val database = FoliishoDatabase.getInstance(applicationContext)
    val driverQueueService = DriverQueueService(applicationContext, database.queueDao())
    val audioAnnouncer = AudioAnnouncer(applicationContext)
    val viewModel =
      ViewModelProvider(
        this,
        DriverViewModel.Factory(driverQueueService, audioAnnouncer),
      )[DriverViewModel::class.java]

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val strings = stringsFor(uiState.language)
      val navController = rememberNavController()
      var initialRouteHandled by rememberSaveable { mutableStateOf(false) }

      LaunchedEffect(uiState.isReady) {
        if (uiState.isReady && !initialRouteHandled) {
          initialRouteHandled = true
          if (uiState.activeTicket?.statusEnum?.isActive == true) {
            navController.navigate(ROUTE_LIVE_STATUS) {
              launchSingleTop = true
            }
          }
        }
      }

      FoliishoTheme(
        highContrastDark = uiState.highContrastDark,
        language = uiState.language,
      ) {
        if (!uiState.isReady) {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        } else {
          NavHost(navController = navController, startDestination = ROUTE_STATIONS) {
            composable(ROUTE_STATIONS) {
              StationSelectionScreen(
                uiState = uiState,
                strings = strings,
                onToggleLanguage = viewModel::toggleLanguage,
                onToggleTheme = viewModel::toggleTheme,
                onToggleSound = viewModel::toggleSound,
                onSearchChange = viewModel::setStationSearch,
                onFuelFilterSelect = viewModel::setFuelFilter,
                onSelectStation = { station ->
                  viewModel.selectStation(station.id)
                  navController.navigate(ROUTE_JOIN) {
                    launchSingleTop = true
                  }
                },
                onOpenActiveTicket = {
                  if (uiState.activeTicket != null) {
                    navController.navigate(ROUTE_LIVE_STATUS) {
                      launchSingleTop = true
                    }
                  }
                },
              )
            }

            composable(ROUTE_JOIN) {
              val station = uiState.selectedStation
              if (station == null) {
                LaunchedEffect(Unit) {
                  navController.popBackStack(ROUTE_STATIONS, inclusive = false)
                }
              } else {
                JoinQueueScreen(
                  station = station,
                  language = uiState.language,
                  strings = strings,
                  onToggleLanguage = viewModel::toggleLanguage,
                  onBack = {
                    navController.popBackStack(ROUTE_STATIONS, inclusive = false)
                  },
                  onSubmitJoin = { plate, vehicle, fuel, phone ->
                    viewModel.joinQueue(
                      stationId = station.id,
                      plateNumber = plate,
                      vehicleType = vehicle,
                      fuelType = fuel,
                      phoneNumber = phone,
                    ) {
                      navController.navigate(ROUTE_LIVE_STATUS) {
                        popUpTo(ROUTE_STATIONS) { inclusive = false }
                        launchSingleTop = true
                      }
                    }
                  },
                )
              }
            }

            composable(ROUTE_LIVE_STATUS) {
              val ticket = uiState.activeTicket
              if (ticket == null) {
                LaunchedEffect(Unit) {
                  navController.popBackStack(ROUTE_STATIONS, inclusive = false)
                }
              } else {
                LiveQueueStatusScreen(
                  ticket = ticket,
                  station = uiState.activeTicketStation,
                  carsAhead = uiState.carsAhead,
                  estimatedWaitMinutes = uiState.estimatedWaitMinutes,
                  language = uiState.language,
                  soundAlertEnabled = uiState.soundAlertEnabled,
                  strings = strings,
                  onToggleLanguage = viewModel::toggleLanguage,
                  onToggleSound = viewModel::toggleSound,
                  onBackToStations = {
                    navController.popBackStack(ROUTE_STATIONS, inclusive = false)
                  },
                  onLeaveQueue = viewModel::leaveActiveQueue,
                  onJoinAnother = {
                    viewModel.startNewQueueFlow {
                      navController.navigate(ROUTE_STATIONS) {
                        popUpTo(ROUTE_STATIONS) { inclusive = true }
                        launchSingleTop = true
                      }
                    }
                  },
                  onSimAdvanceAhead = viewModel::simulateAdvanceQueueAhead,
                  onSimStatus = viewModel::simulateCoordinatorStatus,
                )
              }
            }
          }
        }
      }
    }
  }
}
