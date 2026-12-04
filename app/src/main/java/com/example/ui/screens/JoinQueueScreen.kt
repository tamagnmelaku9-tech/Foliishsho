package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.FuelStation
import com.example.data.model.FuelType
import com.example.data.model.VehicleType
import com.example.ui.components.vehicleIcon
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrandAmberBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalFoliishoColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JoinQueueScreen(
  station: FuelStation,
  language: AppLanguage,
  strings: AppStrings,
  onToggleLanguage: () -> Unit,
  onBack: () -> Unit,
  onSubmitJoin: (plateNumber: String, vehicleType: VehicleType, fuelType: FuelType, phone: String?) -> Unit,
) {
  BackHandler(onBack = onBack)

  val defaultFuel =
    if (station.benzene_available) FuelType.BENZENE else FuelType.DIESEL

  var plateNumber by rememberSaveable { mutableStateOf("") }
  var selectedVehicle by rememberSaveable { mutableStateOf(VehicleType.AUTOMOBILE) }
  var selectedFuel by rememberSaveable(station.id) { mutableStateOf(defaultFuel) }
  var phoneNumber by rememberSaveable { mutableStateOf("") }
  var showPlateError by remember { mutableStateOf(false) }

  val extColors = LocalFoliishoColors.current
  val stationName = if (language == AppLanguage.AMHARIC) station.name_am else station.name
  val stationArea =
    if (language == AppLanguage.AMHARIC) station.area_or_landmark_am else station.area_or_landmark

  val selectedFuelAvailable =
    when (selectedFuel) {
      FuelType.BENZENE -> station.benzene_available
      FuelType.DIESEL -> station.diesel_available
    }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding).imePadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.widthIn(max = 640.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Top Navigation & Language Toggle
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = onBack,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(48.dp).testTag("back_to_stations_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(strings.backToStationsLabel)
          }

          Surface(
            onClick = onToggleLanguage,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.height(48.dp).testTag("join_language_toggle"),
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
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = strings.languageSwitchLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }

        // Selected Station Summary Card
        Card(
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.5.dp, extColors.borderStrong),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = strings.joinScreenTitle,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.secondary,
            )
            Text(
              text = stationName,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                Icons.Default.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = stationArea,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Form Card
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.5.dp, extColors.borderStrong),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            OutlinedTextField(
              value = plateNumber,
              onValueChange = {
                plateNumber = it.uppercase()
                showPlateError = false
              },
              label = { Text(strings.plateNumberLabel) },
              placeholder = { Text(strings.plateNumberPlaceholder) },
              isError = showPlateError,
              supportingText =
                if (showPlateError) {
                  { Text(strings.plateRequiredError) }
                } else null,
              singleLine = true,
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("driver_plate_input"),
            )

            // Quick Ethiopian Plate Prefix Chips
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              listOf("AA-2-", "AA-3-", "OR-3-", "ET-3-").forEach { prefix ->
                FilterChip(
                  selected = plateNumber.startsWith(prefix),
                  onClick = {
                    plateNumber = prefix
                    showPlateError = false
                  },
                  label = { Text(prefix, fontFamily = JetBrainsMonoFamily) },
                )
              }
            }

            // Vehicle Type Selector
            Text(text = strings.vehicleTypeLabel, style = MaterialTheme.typography.titleMedium)
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              VehicleType.entries.forEach { type ->
                FilterChip(
                  selected = selectedVehicle == type,
                  onClick = { selectedVehicle = type },
                  leadingIcon = {
                    Icon(
                      imageVector = vehicleIcon(type),
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                  },
                  label = { Text(strings.vehicleLabel(type)) },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                      selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                  modifier = Modifier.height(46.dp).testTag("vehicle_chip_${type.wireValue}"),
                )
              }
            }

            // Fuel Type Selector
            Text(text = strings.fuelTypeLabel, style = MaterialTheme.typography.titleMedium)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              FuelType.entries.forEach { fuel ->
                val selected = selectedFuel == fuel
                val inStock =
                  when (fuel) {
                    FuelType.BENZENE -> station.benzene_available
                    FuelType.DIESEL -> station.diesel_available
                  }
                val fuelPalette = extColors.forFuel(fuel)

                Surface(
                  onClick = { selectedFuel = fuel },
                  shape = RoundedCornerShape(14.dp),
                  color =
                    if (selected) fuelPalette.container
                    else MaterialTheme.colorScheme.surfaceVariant,
                  border =
                    BorderStroke(
                      width = if (selected) 2.dp else 1.dp,
                      color = if (selected) fuelPalette.border else extColors.borderStrong,
                    ),
                  modifier = Modifier.weight(1f).height(58.dp).testTag("driver_fuel_${fuel.wireValue}"),
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 10.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.LocalGasStation,
                      contentDescription = null,
                      tint =
                        if (selected) fuelPalette.accent
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                      Text(
                        text = strings.fuelLabel(fuel),
                        style = MaterialTheme.typography.labelLarge,
                        color =
                          if (selected) fuelPalette.accent
                          else MaterialTheme.colorScheme.onSurface,
                      )
                      Text(
                        text = if (inStock) strings.fuelAvailableTag else strings.fuelOutTag,
                        style = MaterialTheme.typography.labelSmall,
                        color =
                          if (inStock) extColors.fueling.accent else extColors.cancelled.accent,
                      )
                    }
                  }
                }
              }
            }

            if (!selectedFuelAvailable) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = extColors.cancelled.container,
                border = BorderStroke(1.5.dp, extColors.cancelled.border),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = extColors.cancelled.accent,
                  )
                  Text(
                    text = strings.selectedFuelOutWarning,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = extColors.cancelled.accent,
                  )
                }
              }
            }

            // Optional Phone Number
            OutlinedTextField(
              value = phoneNumber,
              onValueChange = { phoneNumber = it },
              label = { Text(strings.phoneOptionalLabel) },
              placeholder = { Text(strings.phonePlaceholder) },
              leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("driver_phone_input"),
            )

            Button(
              onClick = {
                if (plateNumber.trim().isEmpty()) {
                  showPlateError = true
                } else {
                  onSubmitJoin(plateNumber, selectedVehicle, selectedFuel, phoneNumber)
                }
              },
              enabled = selectedFuelAvailable,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = BrandAmberBright,
                  contentColor = Color(0xFF0A1220),
                ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(56.dp).testTag("join_queue_submit_button"),
            ) {
              Text(
                text = strings.joinQueueButton,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }
}
