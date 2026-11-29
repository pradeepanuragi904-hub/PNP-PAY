package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PnpAquaMintColorScheme =
  lightColorScheme(
    primary = PnpGreen,
    onPrimary = Color.White,
    primaryContainer = PnpGreenLight,
    onPrimaryContainer = PnpGreenDark,
    secondary = PnpGreenDark,
    onSecondary = Color.White,
    secondaryContainer = PnpGreenSoft,
    onSecondaryContainer = PnpTextPrimary,
    tertiary = PnpGreenLight,
    onTertiary = PnpTextPrimary,
    background = PnpBackground,
    onBackground = PnpTextPrimary,
    surface = PnpCardWhite,
    onSurface = PnpTextPrimary,
    surfaceVariant = PnpGreenSoft,
    onSurfaceVariant = PnpTextSecondary,
    outline = PnpGreenBorder,
    outlineVariant = PnpGreenBorder,
    error = PnpError,
    onError = Color.White,
    errorContainer = PnpErrorBg,
    onErrorContainer = PnpError,
  )

val PnpShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(24.dp),
  )

@Composable
fun PnpPayTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = PnpAquaMintColorScheme,
    typography = PnpTypography,
    shapes = PnpShapes,
    content = content,
  )
}
