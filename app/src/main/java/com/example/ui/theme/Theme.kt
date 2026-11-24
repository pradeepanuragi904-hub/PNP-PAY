package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PnpWhiteGreenColorScheme =
  lightColorScheme(
    primary = PnpGreen,
    onPrimary = Color.White,
    primaryContainer = PnpGreenLight,
    onPrimaryContainer = PnpGreenDark,
    secondary = PnpGreenDark,
    onSecondary = Color.White,
    secondaryContainer = PnpGreenSoft,
    onSecondaryContainer = PnpTextPrimary,
    tertiary = PnpGreenDeep,
    onTertiary = Color.White,
    background = PnpBackground,
    onBackground = PnpTextPrimary,
    surface = PnpCardWhite,
    onSurface = PnpTextPrimary,
    surfaceVariant = PnpBackgroundSecondary,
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
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun PnpPayTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = PnpWhiteGreenColorScheme,
    typography = PnpTypography,
    shapes = PnpShapes,
    content = content,
  )
}
