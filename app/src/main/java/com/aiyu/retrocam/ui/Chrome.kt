package com.aiyu.retrocam.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Shared look of every screen (docs/06 "One system"): the warm amber glow at the top of the landing page fading
 * into the darkest surface, the same round controls, the same corner radii.
 */
object Chrome {
    /** Cards, panels, sheets. */
    val CardShape = RoundedCornerShape(20.dp)
    /** The viewfinder and photos shown large. */
    val PictureShape = RoundedCornerShape(20.dp)
    /** Grid tiles and thumbnails. */
    val TileShape = RoundedCornerShape(8.dp)
}

/** The app backdrop. */
@Composable
fun Modifier.retroBackground(): Modifier {
    val c = MaterialTheme.colorScheme
    return background(
        Brush.verticalGradient(
            0f to c.primaryContainer.copy(alpha = 0.38f),
            0.38f to c.surfaceContainerLowest,
            1f to c.surfaceContainerLowest,
        ),
    )
}

/** The spaced amber wordmark of the landing page, small, for top bars. */
@Composable
fun WordmarkSmall(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 5.sp),
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier,
    )
}

/** A round 48 dp control on a tonal disc, as on the camera's top bar. [active] turns it amber. */
@Composable
fun RoundIcon(
    icon: ImageVector, description: String, onClick: () -> Unit,
    modifier: Modifier = Modifier, active: Boolean = false, enabled: Boolean = true,
) {
    val c = MaterialTheme.colorScheme
    IconButton(
        onClick, modifier.size(48.dp), enabled = enabled,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = if (active) c.primary else c.surfaceContainerHigh,
            contentColor = if (active) c.onPrimary else c.onSurface,
            disabledContainerColor = c.surfaceContainerHigh.copy(alpha = 0.5f),
        ),
        shape = CircleShape,
    ) { Icon(icon, description) }
}

/**
 * Top bar for the screens past the camera: a round back control, the wordmark over a title, and actions.
 * Height 72 dp, no container: it sits on [retroBackground].
 */
@Composable
fun RetroTopBar(
    brand: String, title: String, subtitle: String? = null,
    navigation: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        navigation?.invoke()
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            WordmarkSmall(brand)
            Text(
                title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() },
            )
            subtitle?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

/** A labelled round action for bottom bars (Share, Edit, Delete). */
@Composable
fun LabelledAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        RoundIcon(icon, label, onClick, enabled = enabled)
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Tonal rounded panel the bottom controls sit on. */
@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    // Text inside takes the panel's on-colour (a bare Box leaves it black).
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainer, Chrome.CardShape)) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurface, content = content,
        )
    }
}
