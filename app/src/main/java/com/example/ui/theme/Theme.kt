package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.example.model.AppThemeMode

private val PixelDarkColorScheme =
  darkColorScheme(
    primary = PixelDarkPrimary,
    onPrimary = PixelDarkOnPrimary,
    primaryContainer = PixelDarkPrimaryContainer,
    onPrimaryContainer = PixelDarkOnPrimaryContainer,
    secondary = PixelDarkSecondary,
    onSecondary = PixelDarkOnSecondary,
    secondaryContainer = PixelDarkSecondaryContainer,
    onSecondaryContainer = PixelDarkOnSecondaryContainer,
    tertiary = PixelDarkTertiary,
    onTertiary = PixelDarkOnTertiary,
    tertiaryContainer = PixelDarkTertiaryContainer,
    onTertiaryContainer = PixelDarkOnTertiaryContainer,
    background = PixelDarkBackground,
    onBackground = PixelDarkOnBackground,
    surface = PixelDarkSurface,
    onSurface = PixelDarkOnSurface,
    surfaceVariant = PixelDarkSurfaceVariant,
    onSurfaceVariant = PixelDarkOnSurfaceVariant,
    surfaceContainerLowest = PixelDarkSurfaceContainerLowest,
    surfaceContainerLow = PixelDarkSurfaceContainerLow,
    surfaceContainer = PixelDarkSurfaceContainer,
    surfaceContainerHigh = PixelDarkSurfaceContainerHigh,
    surfaceContainerHighest = PixelDarkSurfaceContainerHighest,
    outline = PixelDarkOutline,
    outlineVariant = PixelDarkOutlineVariant,
    error = PixelDarkError,
    onError = PixelDarkOnError,
  )

private val PixelLightColorScheme =
  lightColorScheme(
    primary = PixelLightPrimary,
    onPrimary = PixelLightOnPrimary,
    primaryContainer = PixelLightPrimaryContainer,
    onPrimaryContainer = PixelLightOnPrimaryContainer,
    secondary = PixelLightSecondary,
    onSecondary = PixelLightOnSecondary,
    secondaryContainer = PixelLightSecondaryContainer,
    onSecondaryContainer = PixelLightOnSecondaryContainer,
    tertiary = PixelLightTertiary,
    onTertiary = PixelLightOnTertiary,
    tertiaryContainer = PixelLightTertiaryContainer,
    onTertiaryContainer = PixelLightOnTertiaryContainer,
    background = PixelLightBackground,
    onBackground = PixelLightOnBackground,
    surface = PixelLightSurface,
    onSurface = PixelLightOnSurface,
    surfaceVariant = PixelLightSurfaceVariant,
    onSurfaceVariant = PixelLightOnSurfaceVariant,
    surfaceContainerLowest = PixelLightSurfaceContainerLowest,
    surfaceContainerLow = PixelLightSurfaceContainerLow,
    surfaceContainer = PixelLightSurfaceContainer,
    surfaceContainerHigh = PixelLightSurfaceContainerHigh,
    surfaceContainerHighest = PixelLightSurfaceContainerHighest,
    outline = PixelLightOutline,
    outlineVariant = PixelLightOutlineVariant,
    error = PixelLightError,
    onError = PixelLightOnError,
  )

@Composable
fun EdgeDockTheme(
  themeMode: AppThemeMode = AppThemeMode.PIXEL_DARK,
  content: @Composable () -> Unit,
) {
  val systemDark = isSystemInDarkTheme()
  val context = LocalContext.current

  val colorScheme =
    when (themeMode) {
      AppThemeMode.DYNAMIC -> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
          if (systemDark) PixelDarkColorScheme else PixelLightColorScheme
        }
      }
      AppThemeMode.PIXEL_DARK -> PixelDarkColorScheme
      AppThemeMode.PIXEL_LIGHT -> PixelLightColorScheme
    }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = EdgeDockTypography,
    shapes = EdgeDockShapes,
    content = content,
  )
}
