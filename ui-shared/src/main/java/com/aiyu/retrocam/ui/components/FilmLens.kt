package com.aiyu.retrocam.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.graphics.shapes.Morph
import com.aiyu.retrocam.ui.motion.rememberReducedMotion

private val LensShapes = listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Sunny, MaterialShapes.Cookie12Sided, MaterialShapes.Flower)
private const val HOLD_AND_MORPH_MILLIS = 2400
private const val TURN_MILLIS = 24_000

/**
 * The brand hero: a lens whose ring is the film swatches of every installed look, slowly turning and
 * morphing between expressive shapes. Static under reduced motion. Decorative: give it semantics at the call site.
 * [swatches] needs at least two colours (film swatches are content colours, the one exception to scheme-only colour).
 */
@Composable
fun FilmLens(swatches: List<Color>, modifier: Modifier = Modifier, animate: Boolean = true) {
    val morphs = remember { LensShapes.indices.map { Morph(LensShapes[it], LensShapes[(it + 1) % LensShapes.size]) } }
    val live = animate && !rememberReducedMotion()
    val transition = rememberInfiniteTransition(label = "lens")
    val t by transition.animateFloat(
        0f, if (live) LensShapes.size.toFloat() else 0f,
        infiniteRepeatable(tween(HOLD_AND_MORPH_MILLIS * LensShapes.size, easing = LinearEasing)), label = "morph",
    )
    val turn by transition.animateFloat(
        0f, if (live) 360f else 0f, infiniteRepeatable(tween(TURN_MILLIS, easing = LinearEasing)), label = "turn",
    )
    val ring = remember(swatches) { Brush.sweepGradient(swatches + swatches.first()) }
    val glass = MaterialTheme.colorScheme.surfaceContainerLowest
    val glint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
    val path = remember { Path() }
    val matrix = remember { Matrix() }

    Canvas(modifier) {
        val index = t.toInt() % morphs.size
        // Hold each shape, then morph in the last 40 % of its slot.
        val progress = FastOutSlowInEasing.transform(((t - t.toInt() - 0.6f) / 0.4f).coerceIn(0f, 1f))
        path.rewind()
        morphs[index].toPath(progress, path)
        matrix.reset()
        matrix.scale(size.width, size.height) // polygons live in the unit square
        path.transform(matrix)
        rotate(turn) { drawPath(path, ring) }
        val d = size.minDimension
        drawCircle(glass, radius = d * 0.3f)
        drawCircle(glint, radius = d * 0.055f, center = center + Offset(-d * 0.1f, -d * 0.1f))
    }
}
