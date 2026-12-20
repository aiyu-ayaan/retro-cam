package com.aiyu.retrocam.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em

/** Viewfinder corners: the expressive extra-large-increased token (32 dp). */
val ViewfinderShape = RoundedCornerShape(32.dp)

private val base = Typography()

// Expressive: heavier display and headline weights, tighter tracking. Roboto Flex (system default).
private val RetroCamTypography = base.copy(
    displayLarge = base.displayLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.02).em),
    displayMedium = base.displayMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.02).em),
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.01).em),
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
)

/** Material 3 Expressive, dark only, fixed warm scheme (no dynamic colour: the retro identity holds on every phone). */
@Composable
fun RetroCamTheme(content: @Composable () -> Unit) {
    MaterialExpressiveTheme(
        colorScheme = RetroCamColors,
        motionScheme = MotionScheme.expressive(),
        typography = RetroCamTypography,
        content = content,
    )
}
