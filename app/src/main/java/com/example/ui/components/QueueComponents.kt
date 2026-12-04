package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirportShuttle
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ElectricRickshaw
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.FuelType
import com.example.data.model.QueueEntry
import com.example.data.model.QueueStatus
import com.example.data.model.StationConfig
import com.example.data.model.VehicleType
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalFoliishoColors
import com.example.ui.theme.StatusPalette
import kotlin.math.max

@Composable
fun SummaryMetricCard(
  title: String,
  count: Int,
  palette: StatusPalette,
  isSelected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  testTag: String,
) {
  Card(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    colors =
      CardDefaults.cardColors(
        containerColor = if (isSelected) palette.container else MaterialTheme.colorScheme.surface
      ),
    border =
      BorderStroke(
        width = if (isSelected) 2.5.dp else 1.5.dp,
        color = if (isSelected) palette.border else LocalFoliishoColors.current.borderStrong,
      ),
    modifier = modifier.testTag(testTag),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier.size(width = 28.dp, height = 6.dp)
              .background(palette.border, RoundedCornerShape(3.dp))
        )
        Text(
          text = count.toString(),
          fontFamily = JetBrainsMonoFamily,
          style = MaterialTheme.typography.headlineMedium,
          color = palette.accent,
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun QueueEntryCard(
  entry: QueueEntry,
  strings: AppStrings,
  nowMillis: Long,
  isHighlighted: Boolean,
  onCallNext: () -> Unit,
  onRecall: () -> Unit,
  onStartFueling: () -> Unit,
  onComplete: () -> Unit,
  onRequestCancel: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val extColors = LocalFoliishoColors.current
  val status = entry.statusEnum
  val palette = extColors.forStatus(status)
  val fuelPalette = extColors.forFuel(entry.fuelTypeEnum)

  val infiniteTransition = rememberInfiniteTransition(label = "calledPulse")
  val pulseAlpha by
    infiniteTransition.animateFloat(
      initialValue = 0.45f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
      label = "pulseAlpha",
    )

  val borderColor by
    animateColorAsState(
      targetValue =
        if (isHighlighted) palette.border.copy(alpha = pulseAlpha)
        else if (status == QueueStatus.CALLED || status == QueueStatus.FUELING) palette.border
        else extColors.borderStrong,
      label = "cardBorder",
    )

  val borderWidth =
    when {
      isHighlighted -> 3.dp
      status == QueueStatus.CALLED || status == QueueStatus.FUELING -> 2.dp
      else -> 1.5.dp
    }

  val waitingMins = max(0L, (nowMillis - entry.created_at) / 60_000L).toInt()
  val waitText =
    if (waitingMins == 0) strings.justArrived
    else String.format(strings.waitingMinutesFormat, waitingMins)

  Card(
    shape = RoundedCornerShape(18.dp),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (isHighlighted) palette.container.copy(alpha = 0.45f)
          else MaterialTheme.colorScheme.surface
      ),
    border = BorderStroke(borderWidth, borderColor),
    modifier = modifier.fillMaxWidth().testTag("queue_card_${entry.queue_number}"),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Top Row: Queue Number Badge + Plate + Status Pill
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Queue Number Badge
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = palette.container,
          border = BorderStroke(1.5.dp, palette.border),
        ) {
          Text(
            text = "#${entry.queue_number.toString().padStart(2, '0')}",
            fontFamily = JetBrainsMonoFamily,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = palette.accent,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }

        // Plate & Vehicle Type
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.dp, extColors.borderStrong),
            ) {
              Text(
                text = entry.plate_number,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = vehicleIcon(entry.vehicleTypeEnum),
              contentDescription = strings.vehicleLabel(entry.vehicleTypeEnum),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = strings.vehicleLabel(entry.vehicleTypeEnum),
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.Medium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            // Fuel Badge
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = fuelPalette.container,
            ) {
              Text(
                text = strings.fuelLabel(entry.fuelTypeEnum),
                style = MaterialTheme.typography.labelSmall,
                color = fuelPalette.accent,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
              )
            }
          }
        }

        // Status Pill
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = palette.container,
          border = BorderStroke(1.dp, palette.border),
        ) {
          Text(
            text = strings.statusLabel(status),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = palette.accent,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

      // Meta row: Wait time + optional phone + Called highlight banner
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Schedule,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = waitText,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          if (!entry.phone_number.isNullOrBlank()) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Phone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = entry.phone_number,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        if (status == QueueStatus.CALLED) {
          Text(
            text = strings.calledHighlightBadge,
            style = MaterialTheme.typography.labelSmall,
            color = extColors.called.accent,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      // One-Tap Outdoor Action Row (Min 48dp touch targets)
      if (status == QueueStatus.WAITING || status == QueueStatus.CALLED || status == QueueStatus.FUELING) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          when (status) {
            QueueStatus.WAITING -> {
              Button(
                onClick = onCallNext,
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = extColors.called.border,
                    contentColor = Color.White,
                  ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier =
                  Modifier.weight(1f).height(48.dp).testTag("call_button_${entry.queue_number}"),
              ) {
                Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                  text = strings.callNextButton,
                  style = MaterialTheme.typography.labelLarge,
                  maxLines = 1,
                )
              }
            }
            QueueStatus.CALLED -> {
              Button(
                onClick = onStartFueling,
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = extColors.fueling.border,
                    contentColor = Color.White,
                  ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier =
                  Modifier.weight(1.25f)
                    .height(48.dp)
                    .testTag("start_fueling_button_${entry.queue_number}"),
              ) {
                Icon(
                  Icons.Default.LocalGasStation,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                  text = strings.startFuelingButton,
                  style = MaterialTheme.typography.labelLarge,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              OutlinedButton(
                onClick = onRecall,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, extColors.called.border),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier =
                  Modifier.weight(1f).height(48.dp).testTag("recall_button_${entry.queue_number}"),
              ) {
                Icon(
                  Icons.Default.Refresh,
                  contentDescription = null,
                  tint = extColors.called.accent,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                  text = strings.recallButton,
                  color = extColors.called.accent,
                  style = MaterialTheme.typography.labelLarge,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            QueueStatus.FUELING -> {
              Button(
                onClick = onComplete,
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = extColors.fueling.accent,
                    contentColor = Color.White,
                  ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier =
                  Modifier.weight(1f)
                    .height(48.dp)
                    .testTag("complete_button_${entry.queue_number}"),
              ) {
                Icon(
                  Icons.Default.CheckCircle,
                  contentDescription = null,
                  modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = strings.completeButton,
                  style = MaterialTheme.typography.labelLarge,
                  maxLines = 1,
                )
              }
            }
            else -> Unit
          }

          // Cancel action button (48dp minimum touch target)
          Surface(
            onClick = onRequestCancel,
            shape = RoundedCornerShape(12.dp),
            color = extColors.cancelled.container,
            border = BorderStroke(1.dp, extColors.cancelled.border.copy(alpha = 0.6f)),
            modifier = Modifier.height(48.dp).testTag("cancel_button_${entry.queue_number}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = strings.cancelButton,
                tint = extColors.cancelled.accent,
                modifier = Modifier.size(18.dp),
              )
              if (status != QueueStatus.CALLED) {
                Text(
                  text = strings.cancelButton,
                  color = extColors.cancelled.accent,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun CancelConfirmationDialog(
  entry: QueueEntry,
  strings: AppStrings,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  val extColors = LocalFoliishoColors.current
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(text = strings.cancelDialogTitle, style = MaterialTheme.typography.titleLarge) },
    text = {
      Text(
        text = String.format(strings.cancelDialogMessage, entry.plate_number, entry.queue_number),
        style = MaterialTheme.typography.bodyLarge,
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = extColors.cancelled.border,
            contentColor = Color.White,
          ),
        modifier = Modifier.height(48.dp).testTag("confirm_cancel_dialog_button"),
      ) {
        Text(strings.cancelDialogConfirm)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
        Text(strings.cancelDialogDismiss)
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddWalkInVehicleSheet(
  strings: AppStrings,
  nextQueueNumber: Int,
  stationConfig: StationConfig?,
  isSubmitting: Boolean,
  errorMessage: String?,
  onDismiss: () -> Unit,
  onSubmit: (plateNumber: String, vehicleType: VehicleType, fuelType: FuelType, phone: String?) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var plateNumber by rememberSaveable { mutableStateOf("") }
  var selectedVehicle by rememberSaveable { mutableStateOf(VehicleType.AUTOMOBILE) }
  var selectedFuel by rememberSaveable { mutableStateOf(FuelType.BENZENE) }
  var phoneNumber by rememberSaveable { mutableStateOf("") }
  var showPlateError by remember { mutableStateOf(false) }

  val extColors = LocalFoliishoColors.current

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(text = strings.addSheetTitle, style = MaterialTheme.typography.titleLarge)
          Text(
            text = strings.addSheetSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = extColors.waiting.container,
          border = BorderStroke(1.5.dp, extColors.waiting.border),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          ) {
            Text(
              text = strings.nextQueuePreviewLabel,
              style = MaterialTheme.typography.labelSmall,
              color = extColors.waiting.accent,
            )
            Text(
              text = "#${nextQueueNumber.toString().padStart(2, '0')}",
              fontFamily = JetBrainsMonoFamily,
              style = MaterialTheme.typography.titleLarge,
              color = extColors.waiting.accent,
            )
          }
        }
      }

      // Plate Number + Quick Ethiopian Prefix Chips
      OutlinedTextField(
        value = plateNumber,
        onValueChange = {
          plateNumber = it.uppercase()
          showPlateError = false
        },
        label = { Text(strings.plateNumberLabel) },
        placeholder = { Text(strings.plateNumberPlaceholder) },
        isError = showPlateError,
        supportingText = if (showPlateError) { { Text(strings.plateRequiredError) } } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
        modifier = Modifier.fillMaxWidth().testTag("walkin_plate_input"),
        shape = RoundedCornerShape(14.dp),
      )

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
          val selected = selectedVehicle == type
          FilterChip(
            selected = selected,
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
            modifier = Modifier.height(44.dp),
          )
        }
      }

      // Fuel Type Selector (Large 2-column tap targets)
      Text(text = strings.fuelTypeLabel, style = MaterialTheme.typography.titleMedium)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FuelType.entries.forEach { fuel ->
          val selected = selectedFuel == fuel
          val fuelPalette = extColors.forFuel(fuel)
          val inStock =
            when (fuel) {
              FuelType.BENZENE -> stationConfig?.benzene_available ?: true
              FuelType.DIESEL -> stationConfig?.diesel_available ?: true
            }
          Surface(
            onClick = { selectedFuel = fuel },
            shape = RoundedCornerShape(14.dp),
            color =
              if (selected) fuelPalette.container else MaterialTheme.colorScheme.surfaceVariant,
            border =
              BorderStroke(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) fuelPalette.border else extColors.borderStrong,
              ),
            modifier = Modifier.weight(1f).height(54.dp).testTag("walkin_fuel_${fuel.wireValue}"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
              modifier = Modifier.padding(horizontal = 12.dp),
            ) {
              Icon(
                imageVector = Icons.Default.LocalGasStation,
                contentDescription = null,
                tint = if (selected) fuelPalette.accent else MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(Modifier.width(8.dp))
              Column {
                Text(
                  text = strings.fuelLabel(fuel),
                  style = MaterialTheme.typography.labelLarge,
                  color =
                    if (selected) fuelPalette.accent else MaterialTheme.colorScheme.onSurface,
                )
                if (!inStock) {
                  Text(
                    text = strings.stationOutOfStockLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = extColors.cancelled.accent,
                  )
                }
              }
            }
          }
        }
      }

      // Optional Driver Phone
      OutlinedTextField(
        value = phoneNumber,
        onValueChange = { phoneNumber = it },
        label = { Text(strings.phoneOptionalLabel) },
        placeholder = { Text(strings.phonePlaceholder) },
        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
        singleLine = true,
        enabled = !isSubmitting,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        modifier = Modifier.fillMaxWidth().testTag("walkin_phone_input"),
        shape = RoundedCornerShape(14.dp),
      )

      if (!errorMessage.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = extColors.cancelled.container,
          border = BorderStroke(1.5.dp, extColors.cancelled.border),
          modifier = Modifier.fillMaxWidth().testTag("walkin_supabase_error"),
        ) {
          SelectionContainer {
            Text(
              text = errorMessage,
              fontFamily = JetBrainsMonoFamily,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = FontWeight.SemiBold,
              color = extColors.cancelled.accent,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      }

      // Action Buttons
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          enabled = !isSubmitting,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).height(52.dp),
        ) {
          Text(strings.cancelSheetButton)
        }
        Button(
          onClick = {
            if (plateNumber.trim().isEmpty()) {
              showPlateError = true
            } else {
              onSubmit(plateNumber, selectedVehicle, selectedFuel, phoneNumber)
            }
          },
          enabled = !isSubmitting,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1.5f).height(52.dp).testTag("submit_walkin_button"),
        ) {
          if (isSubmitting) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              strokeWidth = 2.5.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(Modifier.width(8.dp))
            Text(strings.submittingButton, style = MaterialTheme.typography.titleMedium)
          } else {
            Text(strings.submitVehicleButton, style = MaterialTheme.typography.titleMedium)
          }
        }
      }
    }
  }
}

fun vehicleIcon(type: VehicleType): ImageVector =
  when (type) {
    VehicleType.BAJAJ -> Icons.Default.ElectricRickshaw
    VehicleType.AUTOMOBILE -> Icons.Default.DirectionsCar
    VehicleType.MINIBUS -> Icons.Default.AirportShuttle
    VehicleType.TRUCK -> Icons.Default.LocalShipping
    VehicleType.MOTORBIKE -> Icons.Default.TwoWheeler
  }
