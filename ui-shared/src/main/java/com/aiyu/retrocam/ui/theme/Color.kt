package com.aiyu.retrocam.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

// Warm dark scheme (docs/06): craft-gold primary, film red-orange tertiary, brown-black surfaces.
// Every on-pair is at least 4.5:1 (checked 2026-12-20; lowest is inverseSurface/inversePrimary at 4.99).
internal val RetroCamColors = darkColorScheme(
    primary = Color(0xFFF2B84B),
    onPrimary = Color(0xFF422C00),
    primaryContainer = Color(0xFF5F4100),
    onPrimaryContainer = Color(0xFFFFDEA6),
    inversePrimary = Color(0xFF7E5700),
    secondary = Color(0xFFD9C4A0),
    onSecondary = Color(0xFF3B2F16),
    secondaryContainer = Color(0xFF53452A),
    onSecondaryContainer = Color(0xFFF6E0BB),
    tertiary = Color(0xFFFF8F75),
    onTertiary = Color(0xFF5C1405),
    tertiaryContainer = Color(0xFF7A2716),
    onTertiaryContainer = Color(0xFFFFDAD2),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF1A120E),
    onBackground = Color(0xFFF0DFD5),
    surface = Color(0xFF1A120E),
    onSurface = Color(0xFFF0DFD5),
    surfaceVariant = Color(0xFF52443A),
    onSurfaceVariant = Color(0xFFD7C3B5),
    surfaceTint = Color(0xFFF2B84B),
    inverseSurface = Color(0xFFF0DFD5),
    inverseOnSurface = Color(0xFF382E28),
    outline = Color(0xFFA08D80),
    outlineVariant = Color(0xFF52443A),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF42362F),
    surfaceDim = Color(0xFF1A120E),
    surfaceContainerLowest = Color(0xFF140D09),
    surfaceContainerLow = Color(0xFF231A15),
    surfaceContainer = Color(0xFF2A1F19),
    surfaceContainerHigh = Color(0xFF33281F),
    surfaceContainerHighest = Color(0xFF3A2C24),
)
