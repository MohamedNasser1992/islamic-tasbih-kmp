package com.islamic.tasbih.shared.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val EmeraldPrimary = Color(0xFF0D5C46)
private val EmeraldContainer = Color(0xFFD4F1E5)
private val GoldSecondary = Color(0xFFB5892F)
private val GoldContainer = Color(0xFFF6E7C1)
private val CreamBackground = Color(0xFFFBF9F4)
private val SurfaceTint = Color(0xFFF3EFE6)

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = Color(0xFF062E22),
    secondary = GoldSecondary,
    onSecondary = Color.White,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = Color(0xFF3E2B05),
    background = CreamBackground,
    onBackground = Color(0xFF181D1B),
    surface = CreamBackground,
    onSurface = Color(0xFF181D1B),
    surfaceContainer = SurfaceTint
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6DD4B0),
    onPrimary = Color(0xFF04382A),
    primaryContainer = Color(0xFF0B4E3B),
    onPrimaryContainer = Color(0xFFD4F1E5),
    secondary = Color(0xFFE7C46C),
    onSecondary = Color(0xFF3B2903),
    secondaryContainer = Color(0xFF563E0A),
    onSecondaryContainer = Color(0xFFF6E7C1),
    background = Color(0xFF0D1512),
    onBackground = Color(0xFFE9F0EC),
    surface = Color(0xFF0D1512),
    onSurface = Color(0xFFE9F0EC),
    surfaceContainer = Color(0xFF16221D)
)

@Composable
fun SharedIslamicTasbihTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
