package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.audio.AudioAnnouncer
import com.example.data.local.FoliishoDatabase
import com.example.data.service.QueueService
import com.example.ui.i18n.stringsFor
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.theme.FoliishoTheme
import com.example.ui.viewmodel.CoordinatorEvent
import com.example.ui.viewmodel.CoordinatorViewModel

const val ROUTE_LOGIN = "login"
const val ROUTE_DASHBOARD = "dashboard"

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val database = FoliishoDatabase.getInstance(applicationContext)
    val queueService = QueueService(applicationContext, database.queueDao())
    val audioAnnouncer = AudioAnnouncer(applicationContext)
    val viewModel =
      ViewModelProvider(
        this,
        CoordinatorViewModel.Factory(queueService, audioAnnouncer),
      )[CoordinatorViewModel::class.java]

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val strings = stringsFor(uiState.language)
      val navController = rememberNavController()
      val snackbarHostState = remember { SnackbarHostState() }

      LaunchedEffect(uiState.isReady, uiState.session.isAuthenticated) {
        if (!uiState.isReady) return@LaunchedEffect
        val target = if (uiState.session.isAuthenticated) ROUTE_DASHBOARD else ROUTE_LOGIN
        val current = navController.currentDestination?.route
        if (current != target) {
          navController.navigate(target) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
          }
        }
      }

      LaunchedEffect(strings) {
        viewModel.events.collect { event ->
          when (event) {
            is CoordinatorEvent.VehicleCalledToast -> {
              snackbarHostState.showSnackbar(
                String.format(strings.calledToastFormat, event.queueNumber, event.plateNumber)
              )
            }
            is CoordinatorEvent.VehicleAddedToast -> {
              snackbarHostState.showSnackbar(
                String.format(strings.addedToastFormat, event.queueNumber, event.plateNumber)
              )
            }
            is CoordinatorEvent.SupabaseErrorToast -> {
              snackbarHostState.showSnackbar(event.message)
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
          val startRoute =
            if (uiState.session.isAuthenticated) ROUTE_DASHBOARD else ROUTE_LOGIN

          NavHost(navController = navController, startDestination = startRoute) {
            composable(ROUTE_LOGIN) {
              LoginScreen(
                strings = strings,
                highContrastDark = uiState.highContrastDark,
                loginError = uiState.loginError,
                syncState = uiState.syncState,
                lastSyncError = uiState.lastSyncError,
                onToggleLanguage = viewModel::toggleLanguage,
                onToggleTheme = viewModel::toggleTheme,
                onClearError = viewModel::clearLoginError,
                onLogin = viewModel::login,
                onQuickConnectLive = viewModel::quickConnectLiveStation,
              )
            }

            composable(ROUTE_DASHBOARD) {
              DashboardScreen(
                uiState = uiState,
                strings = strings,
                snackbarHostState = snackbarHostState,
                onToggleLanguage = viewModel::toggleLanguage,
                onToggleTheme = viewModel::toggleTheme,
                onToggleVoice = viewModel::toggleVoice,
                onLogout = viewModel::logout,
                onToggleMasterFuel = viewModel::toggleMasterFuel,
                onToggleBenzene = viewModel::toggleBenzene,
                onToggleDiesel = viewModel::toggleDiesel,
                onSearchChange = viewModel::setSearchQuery,
                onStatusFilterSelect = viewModel::setStatusFilter,
                onFuelFilterSelect = viewModel::setFuelFilter,
                onToggleStationScope = viewModel::toggleOnlyCurrentStation,
                onOpenAddWalkIn = viewModel::openAddWalkInSheet,
                onDismissAddWalkIn = viewModel::closeAddWalkInSheet,
                onAddWalkIn = viewModel::addWalkInVehicle,
                onCallNext = viewModel::callVehicle,
                onRecall = viewModel::recallVehicle,
                onStartFueling = viewModel::startFueling,
                onComplete = viewModel::completeFueling,
                onCancel = viewModel::cancelVehicle,
                onRefreshSync = viewModel::refreshSync,
                onDismissSyncError = viewModel::dismissSyncError,
              )
            }
          }
        }
      }
    }
  }
}
