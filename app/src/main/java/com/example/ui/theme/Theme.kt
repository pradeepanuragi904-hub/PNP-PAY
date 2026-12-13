package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PnpRedPremiumColorScheme =
  lightColorScheme(
    primary = RedPremium,
    onPrimary = Color.White,
    primaryContainer = LightPink,
    onPrimaryContainer = RedDark,
    secondary = BlackPremium,
    onSecondary = Color.White,
    secondaryContainer = LightRedBackground,
    onSecondaryContainer = PrimaryTextDark,
    tertiary = RedBright,
    onTertiary = Color.White,
    tertiaryContainer = LightPink,
    onTertiaryContainer = RedDark,
    background = WhiteBackground,
    onBackground = PrimaryTextDark,
    surface = WhiteBackground,
    onSurface = PrimaryTextDark,
    surfaceVariant = LightRedBackground,
    onSurfaceVariant = SecondaryTextGray,
    outline = RedBorder,
    outlineVariant = LightPink,
    error = PnpError,
    onError = Color.White,
    errorContainer = PnpErrorBg,
    onErrorContainer = PnpError,
  )

private val PnpRedSelectionColors =
  TextSelectionColors(
    handleColor = RedPrimary,
    backgroundColor = RedPrimary.copy(alpha = 0.22f),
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
  CompositionLocalProvider(LocalTextSelectionColors provides PnpRedSelectionColors) {
    MaterialTheme(
      colorScheme = PnpRedPremiumColorScheme,
      typography = PnpTypography,
      shapes = PnpShapes,
      content = content,
    )
  }
}
