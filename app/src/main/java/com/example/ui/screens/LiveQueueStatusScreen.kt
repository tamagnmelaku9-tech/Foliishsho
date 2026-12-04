package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.FuelStation
import com.example.data.model.QueueEntry
import com.example.data.model.QueueStatus
import com.example.ui.components.vehicleIcon
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrandAmberBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalFoliishoColors

@Composable
fun LiveQueueStatusScreen(
  ticket: QueueEntry,
  station: FuelStation?,
  carsAhead: Int,
  estimatedWaitMinutes: Int,
  language: AppLanguage,
  soundAlertEnabled: Boolean,
  strings: AppStrings,
  onToggleLanguage: () -> Unit,
  onToggleSound: () -> Unit,
  onBackToStations: () -> Unit,
  onLeaveQueue: () -> Unit,
  onJoinAnother: () -> Unit,
  onSimAdvanceAhead: () -> Unit,
  onSimStatus: (QueueStatus) -> Unit,
) {
  BackHandler(onBack = onBackToStations)

  var showLeaveConfirmDialog by remember { mutableStateOf(false) }
  var demoDrawerExpanded by rememberSaveable { mutableStateOf(false) }

  val extColors = LocalFoliishoColors.current
  val status = ticket.statusEnum
  val statusPalette = extColors.forStatus(status)
  val fuelPalette = extColors.forFuel(ticket.fuelTypeEnum)

  val stationName =
    if (station == null) ticket.station_id
    else if (language == AppLanguage.AMHARIC) station.name_am else station.name

  val infiniteTransition = rememberInfiniteTransition(label = "calledTurnPulse")
  val pulseAlpha by
    infiniteTransition.animateFloat(
      initialValue = 0.55f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
      label = "pulseAlpha",
    )

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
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
        // Top Header Controls
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedButton(
            onClick = onBackToStations,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(48.dp).testTag("live_back_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(strings.backToStationsLabel)
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
              onClick = onToggleSound,
              shape = RoundedCornerShape(12.dp),
              color =
                if (soundAlertEnabled) extColors.called.container
                else MaterialTheme.colorScheme.surfaceVariant,
              border =
                BorderStroke(
                  1.dp,
                  if (soundAlertEnabled) extColors.called.border else extColors.borderStrong,
                ),
              modifier = Modifier.size(48.dp).testTag("live_sound_toggle"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector =
                    if (soundAlertEnabled) Icons.AutoMirrored.Filled.VolumeUp
                    else Icons.AutoMirrored.Filled.VolumeOff,
                  contentDescription =
                    if (soundAlertEnabled) strings.soundOnLabel else strings.soundOffLabel,
                  tint =
                    if (soundAlertEnabled) extColors.called.accent
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            Surface(
              onClick = onToggleLanguage,
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.height(48.dp).testTag("live_language_toggle"),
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
        }

        // Prominent Visual Alert Banner when status == "called"
        AnimatedVisibility(visible = status == QueueStatus.CALLED) {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = extColors.called.border.copy(alpha = pulseAlpha),
            border = BorderStroke(3.dp, BrandAmberBright),
            modifier = Modifier.fillMaxWidth().testTag("called_turn_alert_banner"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(18.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              Surface(
                shape = CircleShape,
                color = Color.White,
                modifier = Modifier.size(48.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Default.Campaign,
                    contentDescription = null,
                    tint = extColors.called.border,
                    modifier = Modifier.size(28.dp),
                  )
                }
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.calledAlertTitle,
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
                Text(
                  text = String.format(strings.calledAlertBody, ticket.queue_number),
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                  color = Color.White,
                )
              }
            }
          }
        }

        // Fueling / Completed / Cancelled Contextual Banners
        if (status == QueueStatus.FUELING) {
          StatusHighlightBanner(
            title = strings.fuelingProgressTitle,
            body = strings.fuelingProgressBody,
            icon = Icons.Default.LocalGasStation,
            palette = extColors.fueling,
          )
        } else if (status == QueueStatus.COMPLETED) {
          StatusHighlightBanner(
            title = strings.completedTitle,
            body = strings.completedBody,
            icon = Icons.Default.CheckCircle,
            palette = extColors.fueling,
          )
        } else if (status == QueueStatus.CANCELLED) {
          StatusHighlightBanner(
            title = strings.cancelledTitle,
            body = strings.cancelledBody,
            icon = Icons.Default.Close,
            palette = extColors.cancelled,
          )
        }

        // Core Ticket Hero Card
        Card(
          shape = RoundedCornerShape(24.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border =
            BorderStroke(
              width = if (status == QueueStatus.CALLED) 3.dp else 2.dp,
              color =
                if (status == QueueStatus.CALLED) statusPalette.border.copy(alpha = pulseAlpha)
                else statusPalette.border,
            ),
          modifier = Modifier.fillMaxWidth().testTag("driver_ticket_card"),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Text(
              text = stationName,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )

            Text(
              text = strings.yourQueueNumberLabel,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Huge Queue Number Badge
            Surface(
              shape = RoundedCornerShape(20.dp),
              color = statusPalette.container,
              border = BorderStroke(2.dp, statusPalette.border),
            ) {
              Text(
                text = "#${ticket.queue_number.toString().padStart(2, '0')}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 54.sp,
                fontWeight = FontWeight.Bold,
                color = statusPalette.accent,
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 14.dp).testTag("ticket_queue_number"),
              )
            }

            // Current Status Pill
            Surface(
              shape = RoundedCornerShape(999.dp),
              color = statusPalette.container,
              border = BorderStroke(1.5.dp, statusPalette.border),
              modifier = Modifier.testTag("ticket_status_badge"),
            ) {
              Text(
                text = strings.statusLabel(status),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = statusPalette.accent,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
              )
            }

            // Plate, Vehicle & Fuel Info Row
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, extColors.borderStrong),
              ) {
                Text(
                  text = ticket.plate_number,
                  fontFamily = JetBrainsMonoFamily,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
              Spacer(Modifier.width(8.dp))
              Icon(
                imageVector = vehicleIcon(ticket.vehicleTypeEnum),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = strings.vehicleLabel(ticket.vehicleTypeEnum),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Spacer(Modifier.width(8.dp))
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = fuelPalette.container,
              ) {
                Text(
                  text = strings.fuelLabel(ticket.fuelTypeEnum),
                  style = MaterialTheme.typography.labelLarge,
                  color = fuelPalette.accent,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }

            // 4-step Status Stepper
            if (status != QueueStatus.CANCELLED) {
              QueueProgressStepper(currentStatus = status)
            }
          }
        }

        // Cars Ahead & Estimated Wait Row (shown while active)
        if (status.isActive) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.5.dp, extColors.borderStrong),
              modifier = Modifier.weight(1f).testTag("cars_ahead_card"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.DirectionsCar,
                    contentDescription = null,
                    tint = extColors.waiting.accent,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = strings.carsAheadTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text =
                    if (carsAhead == 0) strings.nextInLineLabel
                    else String.format(strings.carsAheadFormat, carsAhead),
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color =
                    if (carsAhead == 0) extColors.fueling.accent else MaterialTheme.colorScheme.onSurface,
                )
              }
            }

            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.5.dp, extColors.borderStrong),
              modifier = Modifier.weight(1f).testTag("est_wait_card"),
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = extColors.called.accent,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = strings.estWaitTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text =
                    if (estimatedWaitMinutes == 0) strings.justUnderMin
                    else "~$estimatedWaitMinutes min",
                  fontFamily = JetBrainsMonoFamily,
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }

        // Primary Driver Action: Leave Queue OR Join Another
        if (status == QueueStatus.WAITING || status == QueueStatus.CALLED) {
          OutlinedButton(
            onClick = { showLeaveConfirmDialog = true },
            border = BorderStroke(1.5.dp, extColors.cancelled.border),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = extColors.cancelled.accent),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("leave_queue_button"),
          ) {
            Icon(Icons.Default.Close, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
              text = strings.leaveQueueButton,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        } else if (status == QueueStatus.COMPLETED || status == QueueStatus.CANCELLED) {
          Button(
            onClick = onJoinAnother,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = BrandAmberBright,
                contentColor = Color(0xFF0A1220),
              ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp).testTag("join_another_button"),
          ) {
            Text(
              text = strings.joinAnotherButton,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        // Hidden-by-default Demo / Test Controls Drawer for simulating Coordinator updates
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
          border = BorderStroke(1.dp, extColors.borderStrong),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Surface(
              onClick = { demoDrawerExpanded = !demoDrawerExpanded },
              color = Color.Transparent,
              modifier = Modifier.fillMaxWidth().height(52.dp).testTag("demo_controls_toggle"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Build,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = strings.demoControlsToggle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
                Icon(
                  imageVector =
                    if (demoDrawerExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                  contentDescription = null,
                )
              }
            }

            AnimatedVisibility(visible = demoDrawerExpanded) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = strings.demoControlsSubtitle,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedButton(
                  onClick = onSimAdvanceAhead,
                  enabled = carsAhead > 0,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sim_advance_ahead"),
                ) {
                  Text(strings.simAdvanceAhead)
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Button(
                    onClick = { onSimStatus(QueueStatus.CALLED) },
                    colors = ButtonDefaults.buttonColors(containerColor = extColors.called.border),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("sim_call_button"),
                  ) {
                    Text(strings.simCallMyTurn, style = MaterialTheme.typography.labelMedium)
                  }
                  Button(
                    onClick = { onSimStatus(QueueStatus.FUELING) },
                    colors = ButtonDefaults.buttonColors(containerColor = extColors.fueling.border),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("sim_fueling_button"),
                  ) {
                    Text(strings.simStartFueling, style = MaterialTheme.typography.labelMedium)
                  }
                }

                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  OutlinedButton(
                    onClick = { onSimStatus(QueueStatus.COMPLETED) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("sim_complete_button"),
                  ) {
                    Text(strings.simComplete, style = MaterialTheme.typography.labelMedium)
                  }
                  OutlinedButton(
                    onClick = { onSimStatus(QueueStatus.CANCELLED) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("sim_cancel_button"),
                  ) {
                    Text(strings.simCancel, style = MaterialTheme.typography.labelMedium)
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showLeaveConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showLeaveConfirmDialog = false },
      title = { Text(strings.leaveDialogTitle) },
      text = {
        Text(String.format(strings.leaveDialogMessage, ticket.queue_number, ticket.plate_number))
      },
      confirmButton = {
        Button(
          onClick = {
            showLeaveConfirmDialog = false
            onLeaveQueue()
          },
          colors = ButtonDefaults.buttonColors(containerColor = extColors.cancelled.border),
          modifier = Modifier.height(48.dp).testTag("confirm_leave_queue_button"),
        ) {
          Text(strings.leaveDialogConfirm)
        }
      },
      dismissButton = {
        TextButton(
          onClick = { showLeaveConfirmDialog = false },
          modifier = Modifier.height(48.dp),
        ) {
          Text(strings.leaveDialogDismiss)
        }
      },
    )
  }
}

@Composable
private fun StatusHighlightBanner(
  title: String,
  body: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  palette: com.example.ui.theme.StatusPalette,
) {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = palette.container,
    border = BorderStroke(2.dp, palette.border),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = palette.accent,
        modifier = Modifier.size(28.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = palette.accent,
        )
        Text(
          text = body,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }
  }
}

@Composable
private fun QueueProgressStepper(currentStatus: QueueStatus) {
  val extColors = LocalFoliishoColors.current
  val steps = listOf(QueueStatus.WAITING, QueueStatus.CALLED, QueueStatus.FUELING, QueueStatus.COMPLETED)
  val activeIdx = steps.indexOf(currentStatus).coerceAtLeast(0)

  Row(
    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    steps.forEachIndexed { idx, step ->
      val filled = idx <= activeIdx
      val color = if (filled) extColors.forStatus(step).border else extColors.borderStrong
      Box(
        modifier = Modifier.weight(1f).height(6.dp).background(color, RoundedCornerShape(3.dp))
      )
    }
  }
}
