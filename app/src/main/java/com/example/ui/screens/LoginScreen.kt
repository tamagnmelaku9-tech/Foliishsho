package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.service.AuthErrorReason
import com.example.data.service.SyncConnectionState
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.BrandAmberBright
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalFoliishoColors

@Composable
fun LoginScreen(
  strings: AppStrings,
  highContrastDark: Boolean,
  loginError: AuthErrorReason?,
  syncState: SyncConnectionState,
  lastSyncError: String?,
  onToggleLanguage: () -> Unit,
  onToggleTheme: () -> Unit,
  onClearError: () -> Unit,
  onLogin: (stationId: String, pin: String) -> Unit,
  onQuickConnectLive: () -> Unit,
) {
  var stationId by rememberSaveable { mutableStateOf("") }
  var pin by rememberSaveable { mutableStateOf("") }
  var pinVisible by rememberSaveable { mutableStateOf(false) }

  val extColors = LocalFoliishoColors.current

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .systemBarsPadding()
        .imePadding(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 520.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Top controls row: Brand mark + Language & Theme switchers
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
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
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = strings.coordinatorTagline,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onToggleLanguage,
            modifier = Modifier.height(48.dp).testTag("login_language_toggle"),
            shape = RoundedCornerShape(12.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Translate,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(text = strings.languageSwitchLabel, fontWeight = FontWeight.Bold)
          }

          Surface(
            onClick = onToggleTheme,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(48.dp).testTag("login_theme_toggle"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = if (highContrastDark) Icons.Default.LightMode else Icons.Default.DarkMode,
                contentDescription = "Theme toggle",
                tint = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }
      }

      // Live Supabase sync status indicator
      val isErrorOrMissing =
        syncState == SyncConnectionState.MISSING_KEY || syncState == SyncConnectionState.ERROR
      val bannerPalette = if (isErrorOrMissing) extColors.cancelled else extColors.called
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = bannerPalette.container,
        border = BorderStroke(1.dp, bannerPalette.border.copy(alpha = 0.6f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Sync,
            contentDescription = null,
            tint = bannerPalette.accent,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = lastSyncError?.takeIf { isErrorOrMissing } ?: strings.syncBadgeLocalReady,
            style = MaterialTheme.typography.labelMedium,
            color = bannerPalette.accent,
          )
        }
      }

      // Main Station Login Card
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, extColors.borderStrong),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Text(
            text = strings.loginTitle,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = strings.loginSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          // Station ID Input
          OutlinedTextField(
            value = stationId,
            onValueChange = {
              stationId = it
              onClearError()
            },
            label = { Text(strings.stationIdLabel) },
            placeholder = { Text(strings.stationIdPlaceholder) },
            leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
            singleLine = true,
            keyboardOptions =
              KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                imeAction = ImeAction.Next,
              ),
            modifier = Modifier.fillMaxWidth().testTag("station_id_input"),
            shape = RoundedCornerShape(14.dp),
          )

          // Quick Station ID Preset Chips
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            listOf("STN-BOLE-04", "STN-PIASSA-01").forEach { preset ->
              FilterChip(
                selected = stationId.equals(preset, ignoreCase = true),
                onClick = {
                  stationId = preset
                  onClearError()
                },
                label = {
                  Text(
                    text = preset,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                  )
                },
              )
            }
          }

          // 4- or 6-Digit PIN Input
          OutlinedTextField(
            value = pin,
            onValueChange = { next ->
              if (next.length <= 6 && next.all { it.isDigit() }) {
                pin = next
                onClearError()
              }
            },
            label = { Text(strings.accessPinLabel) },
            placeholder = { Text(strings.accessPinHint) },
            leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
            trailingIcon = {
              IconButton(onClick = { pinVisible = !pinVisible }) {
                Icon(
                  imageVector =
                    if (pinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                  contentDescription = null,
                )
              }
            },
            visualTransformation =
              if (pinVisible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            keyboardOptions =
              KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Done,
              ),
            keyboardActions = KeyboardActions(onDone = { onLogin(stationId, pin) }),
            modifier = Modifier.fillMaxWidth().testTag("pin_input"),
            shape = RoundedCornerShape(14.dp),
          )

          if (loginError != null) {
            val message =
              when (loginError) {
                AuthErrorReason.EMPTY_STATION_ID -> strings.errorEmptyStation
                AuthErrorReason.INVALID_PIN_FORMAT -> strings.errorPinFormat
                AuthErrorReason.INVALID_CREDENTIALS -> strings.errorInvalidCredentials
              }
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = extColors.cancelled.container,
              border = BorderStroke(1.dp, extColors.cancelled.border),
            ) {
              Text(
                text = message,
                color = extColors.cancelled.accent,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.fillMaxWidth().padding(12.dp),
              )
            }
          }

          Button(
            onClick = { onLogin(stationId, pin) },
            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("login_button"),
            shape = RoundedCornerShape(14.dp),
          ) {
            Text(text = strings.signInButton, style = MaterialTheme.typography.titleMedium)
          }

          Text(
            text = strings.presetHint,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Quick Live Connect Card (Supabase public.queues)
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = extColors.fueling.container),
        border = BorderStroke(2.dp, extColors.fueling.border),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = strings.quickLiveSectionTitle,
            style = MaterialTheme.typography.titleLarge,
            color = extColors.fueling.accent,
          )
          Text(
            text = strings.quickLiveSectionSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          FilledTonalButton(
            onClick = onQuickConnectLive,
            colors =
              ButtonDefaults.filledTonalButtonColors(
                containerColor = BrandAmberBright,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("demo_login_button"),
          ) {
            Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
              text = strings.quickLiveButton,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}
