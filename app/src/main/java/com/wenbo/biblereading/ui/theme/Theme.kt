package com.wenbo.biblereading.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val White = Color(0xFFFFFFFF)

private val LightColors = lightColorScheme(
    primary = Pine,
    onPrimary = White,
    primaryContainer = PineContainer,
    onPrimaryContainer = PineOnContainer,
    secondary = Bronze,
    onSecondary = White,
    secondaryContainer = BronzeContainer,
    onSecondaryContainer = PineOnContainer,
    tertiary = Gold,
    onTertiary = White,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = Color(0xFF3B2808),
    background = PaperBackground,
    onBackground = PaperInk,
    surface = PaperSurface,
    onSurface = PaperInk,
    surfaceVariant = PaperVariant,
    onSurfaceVariant = PaperInkSoft,
    outline = PaperOutline,
    outlineVariant = PaperOutlineVariant,
    error = Color(0xFFB3261E),
    onError = White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFBF7F0),
    surfaceContainer = Color(0xFFF5F0E6),
    surfaceContainerHigh = Color(0xFFEFE9DD),
    surfaceContainerHighest = Color(0xFFE9E2D5),
    inverseSurface = Color(0xFF322F2A),
    inverseOnSurface = Color(0xFFF4EEE3),
    inversePrimary = Color(0xFF9ED1BC),
)

private val DarkColors = darkColorScheme(
    primary = NightPrimary,
    onPrimary = NightOnPrimary,
    primaryContainer = NightPrimaryContainer,
    onPrimaryContainer = NightOnPrimaryContainer,
    secondary = NightSecondary,
    onSecondary = Color(0xFF3A2E1B),
    secondaryContainer = NightSecondaryContainer,
    onSecondaryContainer = Color(0xFFF1DFC4),
    tertiary = NightTertiary,
    onTertiary = Color(0xFF402C0B),
    tertiaryContainer = NightTertiaryContainer,
    onTertiaryContainer = Color(0xFFF8E1BD),
    background = NightBackground,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightVariant,
    onSurfaceVariant = NightInkSoft,
    outline = NightOutline,
    outlineVariant = NightOutlineVariant,
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    surfaceContainerLowest = Color(0xFF141311),
    surfaceContainerLow = Color(0xFF24231F),
    surfaceContainer = Color(0xFF282621),
    surfaceContainerHigh = Color(0xFF322F2A),
    surfaceContainerHighest = Color(0xFF3C3933),
    inverseSurface = Color(0xFFEDE7DB),
    inverseOnSurface = Color(0xFF322F2A),
    inversePrimary = Pine,
)

@Composable
fun BibleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = BibleTypography,
        content = content,
    )
}
