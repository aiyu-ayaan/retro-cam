package com.aiyu.retrocam.onboarding

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aiyu.retrocam.R
import com.aiyu.retrocam.SharedKeys
import com.aiyu.retrocam.ui.retroBackground
import com.aiyu.retrocam.ui.components.FilmLens
import com.aiyu.retrocam.ui.motion.rememberReducedMotion
import com.aiyu.retrocam.ui.motion.sharedBoundsOrSelf
import com.aiyu.retrocam.ui.motion.sharedElementOrSelf

/** The spaced wordmark above the lens. Shared, so it glides between onboarding screens instead of fading. */
@Composable
fun Wordmark(modifier: Modifier = Modifier) {
    Text(
        stringResource(R.string.brand).uppercase(),
        style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 6.sp),
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.sharedElementOrSelf(SharedKeys.BRAND).semantics { heading() },
    )
}

/** The lens hero, shared across screens. */
@Composable
fun Lens(swatches: List<Color>, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.lens_description)
    FilmLens(
        swatches,
        modifier.sharedBoundsOrSelf(SharedKeys.LENS, CircleShape).clearAndSetSemantics { contentDescription = description },
    )
}

/** One chip per installed look, popping in left to right (40 ms stagger). Decorative: the looks are named on the camera screen. */
@Composable
fun SwatchStrip(swatches: List<Color>, modifier: Modifier = Modifier) {
    val reduced = rememberReducedMotion()
    Row(modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        swatches.chunked(2).forEachIndexed { i, pair ->
            val state = remember { MutableTransitionState(reduced).apply { targetState = true } }
            AnimatedVisibility(
                visibleState = state,
                enter = fadeIn(tween(250, delayMillis = 300 + 40 * i)) + scaleIn(tween(350, delayMillis = 300 + 40 * i), initialScale = 0.4f),
            ) {
                Box(Modifier.size(20.dp).clip(CircleShape).background(Brush.linearGradient(pair)))
            }
        }
    }
}

/** Onboarding page: [content] scrolls (large text, landscape), [action] stays pinned at the bottom in thumb reach. */
@Composable
fun OnboardingPage(modifier: Modifier = Modifier, action: @Composable ColumnScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
    // The shared backdrop (ui/Chrome.kt): onboarding, camera, gallery and editor sit on the same amber glow.
    Column(modifier.fillMaxSize().retroBackground().safeDrawingPadding().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
        Column(Modifier.padding(top = 16.dp, bottom = 16.dp), horizontalAlignment = Alignment.CenterHorizontally, content = action)
    }
}
