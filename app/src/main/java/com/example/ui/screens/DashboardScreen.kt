package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.FuelType
import com.example.data.model.QueueEntry
import com.example.data.model.QueueStatus
import com.example.data.model.VehicleType
import com.example.data.service.SyncConnectionState
import com.example.ui.components.AddWalkInVehicleSheet
import com.example.ui.components.CancelConfirmationDialog
import com.example.ui.components.QueueEntryCard
import com.example.ui.components.SummaryMetricCard
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrandAmberBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalFoliishoColors
import com.example.ui.viewmodel.CoordinatorUiState

@Composable
fun DashboardScreen(
  uiState: CoordinatorUiState,
  strings: AppStrings,
  snackbarHostState: SnackbarHostState,
  onToggleLanguage: () -> Unit,
  onToggleTheme: () -> Unit,
  onToggleVoice: () -> Unit,
  onLogout: () -> Unit,
  onToggleMasterFuel: () -> Unit,
  onToggleBenzene: () -> Unit,
  onToggleDiesel: () -> Unit,
  onSearchChange: (String) -> Unit,
  onStatusFilterSelect: (QueueStatus?) -> Unit,
  onFuelFilterSelect: (FuelType?) -> Unit,
  onToggleStationScope: () -> Unit,
  onOpenAddWalkIn: () -> Unit,
  onDismissAddWalkIn: () -> Unit,
  onAddWalkIn: (String, VehicleType, FuelType, String?) -> Unit,
  onCallNext: (QueueEntry) -> Unit,
  onRecall: (QueueEntry) -> Unit,
  onStartFueling: (QueueEntry) -> Unit,
  onComplete: (QueueEntry) -> Unit,
  onCancel: (QueueEntry) -> Unit,
  onRefreshSync: () -> Unit,
  onDismissSyncError: () -> Unit,
) {
  var pendingCancelEntry by remember { mutableStateOf<QueueEntry?>(null) }
  var showOverflowMenu by remember { mutableStateOf(false) }

  val extColors = LocalFoliishoColors.current
  val config = uiState.stationConfig
  val stationDisplayName =
    if (uiState.language == AppLanguage.AMHARIC) {
      uiState.session.stationNameAm.ifBlank { uiState.session.stationName }
    } else {
      uiState.session.stationName
    }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 960.dp).fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // 1. Top Station Header + Language / Audio / Theme / Menu
        item {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, extColors.borderStrong),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    val syncPalette =
                      when (uiState.syncState) {
                        SyncConnectionState.CONNECTED -> extColors.fueling
                        SyncConnectionState.CONNECTING -> extColors.called
                        SyncConnectionState.MISSING_KEY -> extColors.waiting
                        SyncConnectionState.ERROR -> extColors.cancelled
                      }
                    val syncLabel =
                      when (uiState.syncState) {
                        SyncConnectionState.CONNECTED -> strings.syncConnectedBadge
                        SyncConnectionState.CONNECTING -> strings.syncConnectingBadge
                        SyncConnectionState.MISSING_KEY -> strings.syncMissingKeyBadge
                        SyncConnectionState.ERROR -> strings.syncErrorBadge
                      }

                    Surface(
                      onClick = onRefreshSync,
                      shape = RoundedCornerShape(6.dp),
                      color = syncPalette.container,
                      modifier = Modifier.testTag("supabase_sync_badge"),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                      ) {
                        Box(
                          modifier = Modifier.size(7.dp).background(syncPalette.border, CircleShape)
                        )
                        Text(
                          text = syncLabel,
                          style = MaterialTheme.typography.labelSmall,
                          color = syncPalette.accent,
                        )
                      }
                    }

                    Text(
                      text = uiState.session.stationId,
                      fontFamily = JetBrainsMonoFamily,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }

                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = stationDisplayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                // Overflow Menu (Refresh & Sign Out)
                Box {
                  IconButton(
                    onClick = { showOverflowMenu = true },
                    modifier = Modifier.size(48.dp).testTag("header_menu_button"),
                  ) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Menu")
                  }
                  DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false },
                  ) {
                    DropdownMenuItem(
                      text = { Text(strings.refreshQueuesLabel) },
                      leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                      onClick = {
                        showOverflowMenu = false
                        onRefreshSync()
                      },
                    )
                    DropdownMenuItem(
                      text = { Text(strings.logoutLabel) },
                      leadingIcon = {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                      },
                      onClick = {
                        showOverflowMenu = false
                        onLogout()
                      },
                      modifier = Modifier.testTag("logout_button"),
                    )
                  }
                }
              }

              if (uiState.isFetchingInitial) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
              }

              // Quick Utility Controls Row: Bilingual, Voice Chime/TTS, Sunlight/Night
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  onClick = onToggleLanguage,
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.primaryContainer,
                  modifier = Modifier.height(42.dp).testTag("language_toggle_button"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      Icons.Default.Translate,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = strings.languageSwitchLabel,
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                  }
                }

                Surface(
                  onClick = onToggleVoice,
                  shape = RoundedCornerShape(10.dp),
                  color =
                    if (uiState.voiceEnabled) extColors.called.container
                    else MaterialTheme.colorScheme.surfaceVariant,
                  border =
                    BorderStroke(
                      1.dp,
                      if (uiState.voiceEnabled) extColors.called.border else extColors.borderStrong,
                    ),
                  modifier = Modifier.height(42.dp).testTag("voice_toggle_button"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector =
                        if (uiState.voiceEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                      contentDescription = null,
                      tint =
                        if (uiState.voiceEnabled) extColors.called.accent
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = if (uiState.voiceEnabled) strings.voiceOnLabel else strings.voiceOffLabel,
                      style = MaterialTheme.typography.labelMedium,
                      color =
                        if (uiState.voiceEnabled) extColors.called.accent
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                Surface(
                  onClick = onToggleTheme,
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  border = BorderStroke(1.dp, extColors.borderStrong),
                  modifier = Modifier.height(42.dp).testTag("theme_toggle_button"),
                ) {
                  Box(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      imageVector =
                        if (uiState.highContrastDark) Icons.Default.LightMode
                        else Icons.Default.DarkMode,
                      contentDescription = "Contrast mode",
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }

              // Pump & Fuel Stock Availability Toggles
              val masterAvailable = config?.is_fuel_available ?: true
              val benzeneAvailable = config?.benzene_available ?: true
              val dieselAvailable = config?.diesel_available ?: true

              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                FuelAvailabilityToggleChip(
                  label =
                    if (masterAvailable) strings.stationOpenLabel
                    else strings.stationOutOfStockLabel,
                  available = masterAvailable,
                  onClick = onToggleMasterFuel,
                  testTag = "master_fuel_toggle",
                )
                FuelAvailabilityToggleChip(
                  label = strings.benzeneAvailableLabel,
                  available = benzeneAvailable,
                  onClick = onToggleBenzene,
                  testTag = "benzene_toggle",
                )
                FuelAvailabilityToggleChip(
                  label = strings.dieselAvailableLabel,
                  available = dieselAvailable,
                  onClick = onToggleDiesel,
                  testTag = "diesel_toggle",
                )
              }

              if (!masterAvailable) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = extColors.cancelled.container,
                  border = BorderStroke(1.5.dp, extColors.cancelled.border),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.Warning,
                      contentDescription = null,
                      tint = extColors.cancelled.accent,
                    )
                    Text(
                      text = strings.outOfStockBanner,
                      style = MaterialTheme.typography.labelLarge,
                      color = extColors.cancelled.accent,
                    )
                  }
                }
              }
            }
          }
        }

        // Prominent Supabase Error Banner if any read/write/realtime error occurs
        if (!uiState.lastSyncError.isNullOrBlank()) {
          item {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = extColors.cancelled.container,
              border = BorderStroke(2.dp, extColors.cancelled.border),
              modifier = Modifier.fillMaxWidth().testTag("supabase_error_banner"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.ErrorOutline,
                  contentDescription = null,
                  tint = extColors.cancelled.accent,
                )
                Text(
                  text = uiState.lastSyncError,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = extColors.cancelled.accent,
                  modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRefreshSync) {
                  Text(strings.retryButton, color = extColors.cancelled.accent)
                }
                IconButton(onClick = onDismissSyncError, modifier = Modifier.size(36.dp)) {
                  Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = "Dismiss error",
                    tint = extColors.cancelled.accent,
                  )
                }
              }
            }
          }
        }

        // 2. Top Summary Cards
        item {
          BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = maxWidth >= 600.dp
            if (isWide) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                SummaryMetricCard(
                  title = strings.summaryWaiting,
                  count = uiState.summary.waiting,
                  palette = extColors.waiting,
                  isSelected = uiState.statusFilter == QueueStatus.WAITING,
                  onClick = { onStatusFilterSelect(QueueStatus.WAITING) },
                  modifier = Modifier.weight(1f),
                  testTag = "summary_card_waiting",
                )
                SummaryMetricCard(
                  title = strings.summaryCalled,
                  count = uiState.summary.called,
                  palette = extColors.called,
                  isSelected = uiState.statusFilter == QueueStatus.CALLED,
                  onClick = { onStatusFilterSelect(QueueStatus.CALLED) },
                  modifier = Modifier.weight(1f),
                  testTag = "summary_card_called",
                )
                SummaryMetricCard(
                  title = strings.summaryFueling,
                  count = uiState.summary.fueling,
                  palette = extColors.fueling,
                  isSelected = uiState.statusFilter == QueueStatus.FUELING,
                  onClick = { onStatusFilterSelect(QueueStatus.FUELING) },
                  modifier = Modifier.weight(1f),
                  testTag = "summary_card_fueling",
                )
                SummaryMetricCard(
                  title = strings.summaryCompleted,
                  count = uiState.summary.completed,
                  palette = extColors.completed,
                  isSelected = uiState.statusFilter == QueueStatus.COMPLETED,
                  onClick = { onStatusFilterSelect(QueueStatus.COMPLETED) },
                  modifier = Modifier.weight(1f),
                  testTag = "summary_card_completed",
                )
              }
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  SummaryMetricCard(
                    title = strings.summaryWaiting,
                    count = uiState.summary.waiting,
                    palette = extColors.waiting,
                    isSelected = uiState.statusFilter == QueueStatus.WAITING,
                    onClick = { onStatusFilterSelect(QueueStatus.WAITING) },
                    modifier = Modifier.weight(1f),
                    testTag = "summary_card_waiting",
                  )
                  SummaryMetricCard(
                    title = strings.summaryCalled,
                    count = uiState.summary.called,
                    palette = extColors.called,
                    isSelected = uiState.statusFilter == QueueStatus.CALLED,
                    onClick = { onStatusFilterSelect(QueueStatus.CALLED) },
                    modifier = Modifier.weight(1f),
                    testTag = "summary_card_called",
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  SummaryMetricCard(
                    title = strings.summaryFueling,
                    count = uiState.summary.fueling,
                    palette = extColors.fueling,
                    isSelected = uiState.statusFilter == QueueStatus.FUELING,
                    onClick = { onStatusFilterSelect(QueueStatus.FUELING) },
                    modifier = Modifier.weight(1f),
                    testTag = "summary_card_fueling",
                  )
                  SummaryMetricCard(
                    title = strings.summaryCompleted,
                    count = uiState.summary.completed,
                    palette = extColors.completed,
                    isSelected = uiState.statusFilter == QueueStatus.COMPLETED,
                    onClick = { onStatusFilterSelect(QueueStatus.COMPLETED) },
                    modifier = Modifier.weight(1f),
                    testTag = "summary_card_completed",
                  )
                }
              }
            }
          }
        }

        // 3. Prominent Add Walk-In Vehicle CTA + Search & Filter Chips
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
              onClick = onOpenAddWalkIn,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = BrandAmberBright,
                  contentColor = Color(0xFF0A1220),
                ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(54.dp).testTag("add_walkin_button"),
            ) {
              Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(22.dp))
              Spacer(Modifier.width(8.dp))
              Text(
                text = strings.addWalkInButton,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }

            OutlinedTextField(
              value = uiState.searchQuery,
              onValueChange = onSearchChange,
              placeholder = { Text(strings.searchPlaceholder) },
              leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
              trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                  IconButton(onClick = { onSearchChange("") }) {
                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                  }
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("search_input"),
            )

            // Status Filter Chips
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilterChip(
                selected = uiState.statusFilter == null,
                onClick = { onStatusFilterSelect(null) },
                label = { Text(strings.filterAllStatus) },
              )
              listOf(
                  QueueStatus.WAITING,
                  QueueStatus.CALLED,
                  QueueStatus.FUELING,
                  QueueStatus.COMPLETED,
                )
                .forEach { st ->
                  FilterChip(
                    selected = uiState.statusFilter == st,
                    onClick = { onStatusFilterSelect(st) },
                    label = { Text(strings.statusLabel(st)) },
                  )
                }
            }

            // Fuel & Station Scope Filter Chips
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilterChip(
                selected = !uiState.onlyCurrentStation,
                onClick = { if (uiState.onlyCurrentStation) onToggleStationScope() },
                label = { Text(strings.filterAllStations) },
              )
              FilterChip(
                selected = uiState.onlyCurrentStation,
                onClick = { if (!uiState.onlyCurrentStation) onToggleStationScope() },
                label = { Text(strings.filterThisStationOnly) },
              )
              FilterChip(
                selected = uiState.fuelFilter == null,
                onClick = { onFuelFilterSelect(null) },
                label = { Text(strings.filterAllFuels) },
              )
              FuelType.entries.forEach { fuel ->
                FilterChip(
                  selected = uiState.fuelFilter == fuel,
                  onClick = { onFuelFilterSelect(fuel) },
                  leadingIcon = {
                    Icon(
                      Icons.Default.LocalGasStation,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  label = { Text(strings.fuelLabel(fuel)) },
                )
              }
            }
          }
        }

        // 4. Queue List Header
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = strings.queueListTitle,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "${uiState.visibleEntries.size}",
              fontFamily = JetBrainsMonoFamily,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // 5. Queue Cards or Empty State
        if (uiState.visibleEntries.isEmpty()) {
          item {
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.5.dp, extColors.borderStrong),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.LocalGasStation,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(40.dp),
                )
                Text(
                  text = strings.emptyQueueTitle,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = strings.emptyQueueSubtitle,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          items(items = uiState.visibleEntries, key = { it.id }) { entry ->
            QueueEntryCard(
              entry = entry,
              strings = strings,
              nowMillis = uiState.nowMillis,
              isHighlighted = uiState.highlightedEntryId == entry.id,
              onCallNext = { onCallNext(entry) },
              onRecall = { onRecall(entry) },
              onStartFueling = { onStartFueling(entry) },
              onComplete = { onComplete(entry) },
              onRequestCancel = { pendingCancelEntry = entry },
              modifier = Modifier.animateItem(),
            )
          }
        }
      }
    }
  }

  if (uiState.showAddWalkInSheet) {
    AddWalkInVehicleSheet(
      strings = strings,
      nextQueueNumber = uiState.nextQueueNumber,
      stationConfig = uiState.stationConfig,
      isSubmitting = uiState.isSubmittingWalkIn,
      errorMessage = uiState.walkInError,
      onDismiss = onDismissAddWalkIn,
      onSubmit = onAddWalkIn,
    )
  }

  pendingCancelEntry?.let { entry ->
    CancelConfirmationDialog(
      entry = entry,
      strings = strings,
      onConfirm = {
        onCancel(entry)
        pendingCancelEntry = null
      },
      onDismiss = { pendingCancelEntry = null },
    )
  }
}

@Composable
private fun FuelAvailabilityToggleChip(
  label: String,
  available: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val extColors = LocalFoliishoColors.current
  val palette = if (available) extColors.fueling else extColors.cancelled

  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = palette.container,
    border = BorderStroke(1.5.dp, palette.border),
    modifier = Modifier.height(40.dp).testTag(testTag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(modifier = Modifier.size(8.dp).background(palette.border, CircleShape))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = palette.accent,
      )
    }
  }
}
