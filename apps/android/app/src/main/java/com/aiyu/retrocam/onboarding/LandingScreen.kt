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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.CropPortrait
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.annotation.StringRes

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
            Spacer(Modifier.height(28.dp))
            Column(Modifier.widthIn(max = 420.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Feature(Icons.Rounded.FilterVintage, R.string.feature_cameras_title, R.string.feature_cameras_body)
                Feature(Icons.Rounded.CropPortrait, R.string.feature_frame_title, R.string.feature_frame_body)
                Feature(Icons.Rounded.ZoomIn, R.string.feature_camera_title, R.string.feature_camera_body)
            }
        }
    }
}

/** One thing the app does: icon in an amber circle, a title and a line. */
@Composable
private fun Feature(icon: ImageVector, @StringRes title: Int, @StringRes body: Int) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().background(colors.surfaceContainer, RoundedCornerShape(20.dp)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.foundation.layout.Box(Modifier.size(44.dp).background(colors.primary, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = colors.onPrimary)
        }
        Spacer(Modifier.size(16.dp))
        Column {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall, color = colors.onSurface)
            Text(stringResource(body), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }
    }
}
