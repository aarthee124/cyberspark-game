package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme =
  darkColorScheme(
    primary = RescueRed,
    onPrimary = Color.White,
    secondary = SkyBright,
    onSecondary = AsphaltDark,
    tertiary = CoinGold,
    onTertiary = AsphaltDark,
    background = AsphaltDark,
    onBackground = TextOnDark,
    surface = SurfaceCardDark,
    onSurface = TextOnDark,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = RescueRed,
    onPrimary = Color.White,
    secondary = SkyCobalt,
    onSecondary = Color.White,
    tertiary = CoinGold,
    onTertiary = AsphaltDark,
    background = SurfaceCardLight,
    onBackground = AsphaltDark,
    surface = Color.White,
    onSurface = AsphaltDark,
  )

@Composable
fun RescueRushTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
