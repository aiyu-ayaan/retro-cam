package com.aiyu.retrocam.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aiyu.retrocam.R

/** First launch only: wordmark, the turning film lens, one promise and one action. */
@Composable
fun LandingScreen(swatches: List<Color>, onStart: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(colors.primaryContainer.copy(alpha = 0.45f), colors.surface, colors.surface))),
    ) {
        // A fixed share of the window (min 200 dp) so the page scrolls instead of clipping at large text sizes.
        val hero = (maxHeight * 0.34f).coerceAtLeast(200.dp).coerceAtMost(maxWidth * 0.72f)
        OnboardingPage(action = {
            Button(
                onClick = onStart,
                modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp).heightIn(min = ButtonDefaults.MediumContainerHeight),
                contentPadding = ButtonDefaults.MediumContentPadding,
            ) {
                Text(stringResource(R.string.landing_start), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.size(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
            }
        }) {
            Wordmark(Modifier.padding(top = 32.dp))
            Spacer(Modifier.height(40.dp))
            Lens(swatches, Modifier.size(hero))
            Spacer(Modifier.height(40.dp))
            Text(
                stringResource(R.string.landing_title),
                style = MaterialTheme.typography.displaySmall,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 420.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.landing_body),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 360.dp),
            )
            Spacer(Modifier.height(24.dp))
            SwatchStrip(swatches)
        }
    }
}
