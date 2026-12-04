package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.FuelStation
import com.example.data.model.FuelType
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrandAmberBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalFoliishoColors
import com.example.ui.viewmodel.DriverUiState

@Composable
fun StationSelectionScreen(
  uiState: DriverUiState,
  strings: AppStrings,
  onToggleLanguage: () -> Unit,
  onToggleTheme: () -> Unit,
  onToggleSound: () -> Unit,
  onSearchChange: (String) -> Unit,
  onFuelFilterSelect: (FuelType?) -> Unit,
  onSelectStation: (FuelStation) -> Unit,
  onOpenActiveTicket: () -> Unit,
) {
  val extColors = LocalFoliishoColors.current

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Brand & Quick Utility Header
        item {
          Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, extColors.borderStrong),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Image(
                    painter = painterResource(id = R.drawable.foliisho_icon_fg_1796314378847),
                    contentDescription = strings.appTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)),
                  )
                  Column {
                    Text(
                      text = strings.appTitle,
                      style = MaterialTheme.typography.titleLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = strings.driverTagline,
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  onClick = onToggleLanguage,
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.primaryContainer,
                  modifier = Modifier.height(42.dp).testTag("driver_language_toggle"),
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
                  onClick = onToggleSound,
                  shape = RoundedCornerShape(10.dp),
                  color =
                    if (uiState.soundAlertEnabled) extColors.called.container
                    else MaterialTheme.colorScheme.surfaceVariant,
                  border =
                    BorderStroke(
                      1.dp,
                      if (uiState.soundAlertEnabled) extColors.called.border
                      else extColors.borderStrong,
                    ),
                  modifier = Modifier.height(42.dp).testTag("driver_sound_toggle"),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(
                      imageVector =
                        if (uiState.soundAlertEnabled) Icons.AutoMirrored.Filled.VolumeUp
                        else Icons.AutoMirrored.Filled.VolumeOff,
                      contentDescription = null,
                      tint =
                        if (uiState.soundAlertEnabled) extColors.called.accent
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text =
                        if (uiState.soundAlertEnabled) strings.soundOnLabel
                        else strings.soundOffLabel,
                      style = MaterialTheme.typography.labelMedium,
                      color =
                        if (uiState.soundAlertEnabled) extColors.called.accent
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }

                Surface(
                  onClick = onToggleTheme,
                  shape = RoundedCornerShape(10.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  border = BorderStroke(1.dp, extColors.borderStrong),
                  modifier = Modifier.height(42.dp).testTag("driver_theme_toggle"),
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
            }
          }
        }

        // Active Ticket Shortcut Card if Driver already joined a queue
        uiState.activeTicket?.let { ticket ->
          val statusPalette = extColors.forStatus(ticket.statusEnum)
          item {
            Card(
              onClick = onOpenActiveTicket,
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = statusPalette.container),
              border = BorderStroke(2.dp, statusPalette.border),
              modifier = Modifier.fillMaxWidth().testTag("active_ticket_banner"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.ConfirmationNumber,
                  contentDescription = null,
                  tint = statusPalette.accent,
                  modifier = Modifier.size(28.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text =
                      String.format(
                        strings.activeTicketBannerTitle,
                        ticket.queue_number,
                        strings.statusLabel(ticket.statusEnum),
                      ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = statusPalette.accent,
                  )
                  Text(
                    text = ticket.plate_number,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = statusPalette.border,
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Text(
                      text = strings.viewTicketButton,
                      style = MaterialTheme.typography.labelMedium,
                      color = Color.White,
                      fontWeight = FontWeight.Bold,
                    )
                    Icon(
                      imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(16.dp),
                    )
                  }
                }
              }
            }
          }
        }

        // Section Heading + Search + Fuel Filters
        item {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column {
              Text(
                text = strings.stationsScreenTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
              Text(
                text = strings.stationsScreenSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            OutlinedTextField(
              value = uiState.stationSearchQuery,
              onValueChange = onSearchChange,
              placeholder = { Text(strings.searchStationsPlaceholder) },
              leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
              trailingIcon = {
                if (uiState.stationSearchQuery.isNotEmpty()) {
                  IconButton(onClick = { onSearchChange("") }) {
                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                  }
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("station_search_input"),
            )

            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilterChip(
                selected = uiState.fuelFilter == null,
                onClick = { onFuelFilterSelect(null) },
                label = { Text(strings.filterAllFuels) },
                modifier = Modifier.testTag("fuel_filter_all"),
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
                  modifier = Modifier.testTag("fuel_filter_${fuel.wireValue}"),
                )
              }
            }
          }
        }

        // Station List
        if (uiState.stations.isEmpty()) {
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
                Text(strings.noStationsTitle, style = MaterialTheme.typography.titleMedium)
                Text(
                  strings.noStationsSubtitle,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        } else {
          items(items = uiState.stations, key = { it.id }) { station ->
            StationCard(
              station = station,
              language = uiState.language,
              strings = strings,
              onSelect = { onSelectStation(station) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun StationCard(
  station: FuelStation,
  language: AppLanguage,
  strings: AppStrings,
  onSelect: () -> Unit,
) {
  val extColors = LocalFoliishoColors.current
  val anyFuelAvailable = station.benzene_available || station.diesel_available
  val name = if (language == AppLanguage.AMHARIC) station.name_am else station.name
  val landmark =
    if (language == AppLanguage.AMHARIC) station.area_or_landmark_am
    else station.area_or_landmark

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border =
      BorderStroke(
        width = if (anyFuelAvailable) 1.5.dp else 1.dp,
        color = if (anyFuelAvailable) extColors.borderStrong else extColors.cancelled.border.copy(alpha = 0.4f),
      ),
    modifier = Modifier.fillMaxWidth().testTag("station_card_${station.id}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = name,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Default.LocationOn,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = landmark,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        // Active Queue Count Pill
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = extColors.waiting.container,
          border = BorderStroke(1.dp, extColors.waiting.border),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          ) {
            Text(
              text = station.active_queue_count.toString(),
              fontFamily = JetBrainsMonoFamily,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = extColors.waiting.accent,
            )
            Text(
              text = String.format(strings.inQueueFormat, station.active_queue_count)
                .replace("${station.active_queue_count} ", ""),
              style = MaterialTheme.typography.labelSmall,
              color = extColors.waiting.accent,
            )
          }
        }
      }

      // Benzene & Diesel Availability Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FuelStockBadge(
          fuelLabel = strings.fuelLabel(FuelType.BENZENE),
          available = station.benzene_available,
          statusText =
            if (station.benzene_available) strings.fuelAvailableTag else strings.fuelOutTag,
          modifier = Modifier.weight(1f),
        )
        FuelStockBadge(
          fuelLabel = strings.fuelLabel(FuelType.DIESEL),
          available = station.diesel_available,
          statusText =
            if (station.diesel_available) strings.fuelAvailableTag else strings.fuelOutTag,
          modifier = Modifier.weight(1f),
        )
      }

      if (anyFuelAvailable && station.active_queue_count > 0) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp),
          )
          Text(
            text = String.format(strings.estWaitFormat, station.active_queue_count * 4),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Button(
        onClick = onSelect,
        enabled = anyFuelAvailable,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = BrandAmberBright,
            contentColor = Color(0xFF0A1220),
          ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("select_station_${station.id}"),
      ) {
        Text(
          text =
            if (anyFuelAvailable) strings.selectStationButton else strings.stationClosedButton,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        if (anyFuelAvailable) {
          Spacer(Modifier.width(8.dp))
          Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
        }
      }
    }
  }
}

@Composable
private fun FuelStockBadge(
  fuelLabel: String,
  available: Boolean,
  statusText: String,
  modifier: Modifier = Modifier,
) {
  val extColors = LocalFoliishoColors.current
  val palette = if (available) extColors.fueling else extColors.cancelled

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = palette.container,
    border = BorderStroke(1.dp, palette.border),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Box(modifier = Modifier.size(8.dp).background(palette.border, CircleShape))
        Text(
          text = fuelLabel,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Text(
        text = statusText,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = palette.accent,
      )
    }
  }
}
