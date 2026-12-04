package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.model.AppLanguage
import com.example.data.model.FuelType
import com.example.data.model.QueueStatus

@Immutable
data class StatusPalette(
  val accent: Color,
  val container: Color,
  val border: Color,
)

@Immutable
data class FoliishoExtendedColors(
  val isDark: Boolean,
  val borderStrong: Color,
  val waiting: StatusPalette,
  val called: StatusPalette,
  val fueling: StatusPalette,
  val completed: StatusPalette,
  val cancelled: StatusPalette,
  val benzene: StatusPalette,
  val diesel: StatusPalette,
) {
  fun forStatus(status: QueueStatus): StatusPalette =
    when (status) {
      QueueStatus.WAITING -> waiting
      QueueStatus.CALLED -> called
      QueueStatus.FUELING -> fueling
      QueueStatus.COMPLETED -> completed
      QueueStatus.CANCELLED -> cancelled
    }

  fun forFuel(fuelType: FuelType): StatusPalette =
    when (fuelType) {
      FuelType.BENZENE -> benzene
      FuelType.DIESEL -> diesel
    }
}

private val LightExtendedColors =
  FoliishoExtendedColors(
    isDark = false,
    borderStrong = DaylightBorder,
    waiting = StatusPalette(WaitingAccentLight, WaitingContainerLight, WaitingBorderLight),
    called = StatusPalette(CalledAccentLight, CalledContainerLight, CalledBorderLight),
    fueling = StatusPalette(FuelingAccentLight, FuelingContainerLight, FuelingBorderLight),
    completed = StatusPalette(CompletedAccentLight, CompletedContainerLight, CompletedBorderLight),
    cancelled = StatusPalette(CancelledAccentLight, CancelledContainerLight, CancelledBorderLight),
    benzene = StatusPalette(BenzeneBadgeLight, BenzeneContainerLight, BenzeneBadgeLight),
    diesel = StatusPalette(DieselBadgeLight, DieselContainerLight, DieselBadgeLight),
  )

private val DarkExtendedColors =
  FoliishoExtendedColors(
    isDark = true,
    borderStrong = NightBorder,
    waiting = StatusPalette(WaitingAccentDark, WaitingContainerDark, WaitingBorderDark),
    called = StatusPalette(CalledAccentDark, CalledContainerDark, CalledBorderDark),
    fueling = StatusPalette(FuelingAccentDark, FuelingContainerDark, FuelingBorderDark),
    completed = StatusPalette(CompletedAccentDark, CompletedContainerDark, CompletedBorderDark),
    cancelled = StatusPalette(CancelledAccentDark, CancelledContainerDark, CancelledBorderDark),
    benzene = StatusPalette(BenzeneBadgeDark, BenzeneContainerDark, BenzeneBadgeDark),
    diesel = StatusPalette(DieselBadgeDark, DieselContainerDark, DieselBadgeDark),
  )

val LocalFoliishoColors = staticCompositionLocalOf { LightExtendedColors }

private val DaylightColorScheme =
  lightColorScheme(
    primary = BrandNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = BrandNavy,
    secondary = BrandAmber,
    onSecondary = Color.White,
    secondaryContainer = WaitingContainerLight,
    onSecondaryContainer = WaitingAccentLight,
    tertiary = FuelingAccentLight,
    onTertiary = Color.White,
    background = DaylightCanvas,
    onBackground = DaylightInk,
    surface = DaylightSurface,
    onSurface = DaylightInk,
    surfaceVariant = DaylightSurfaceElevated,
    onSurfaceVariant = DaylightInkSecondary,
    outline = DaylightBorder,
    error = CancelledAccentLight,
    onError = Color.White,
    errorContainer = CancelledContainerLight,
    onErrorContainer = CancelledAccentLight,
  )

private val NightColorScheme =
  darkColorScheme(
    primary = BrandAmberBright,
    onPrimary = NightCanvas,
    primaryContainer = Color(0xFF1E293B),
    onPrimaryContainer = NightInk,
    secondary = CalledAccentDark,
    onSecondary = NightCanvas,
    secondaryContainer = CalledContainerDark,
    onSecondaryContainer = CalledAccentDark,
    tertiary = FuelingAccentDark,
    onTertiary = NightCanvas,
    background = NightCanvas,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSurfaceElevated,
    onSurfaceVariant = NightInkSecondary,
    outline = NightBorder,
    error = CancelledAccentDark,
    onError = NightCanvas,
    errorContainer = CancelledContainerDark,
    onErrorContainer = CancelledAccentDark,
  )

@Composable
fun FoliishoTheme(
  highContrastDark: Boolean = false,
  language: AppLanguage = AppLanguage.ENGLISH,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (highContrastDark) NightColorScheme else DaylightColorScheme
  val extendedColors = if (highContrastDark) DarkExtendedColors else LightExtendedColors
  val typography = createFoliishoTypography(language)

  CompositionLocalProvider(LocalFoliishoColors provides extendedColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = typography,
      content = content,
    )
  }
}
