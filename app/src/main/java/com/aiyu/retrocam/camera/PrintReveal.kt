package com.aiyu.retrocam.camera

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aiyu.retrocam.filter.Filter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Where the last-photo thumbnail sits on screen, so the print can fly into it. */
class PrintHome { var bounds by mutableStateOf(Rect.Zero) }

fun Modifier.sharedHome(home: PrintHome) = onGloballyPositioned { home.bounds = it.boundsInRoot() }

/**
 * The shot as an instant print: it rises from the shutter, develops out of white (and from grey to colour), rests a
 * moment, then shrinks into the gallery thumbnail. Tap to file it at once.
 */
@Composable
fun PrintReveal(photo: Bitmap, home: PrintHome, onDone: () -> Unit) {
    val rise = remember { Animatable(0f) }
    val develop = remember { Animatable(0f) }
    val file = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var filing by remember { mutableStateOf(false) }
    fun fileAway() {
        if (filing) return
        filing = true
        scope.launch { file.animateTo(1f, tween(420)); onDone() }
    }
    LaunchedEffect(photo) {
        launch { rise.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 220f)) }
        launch { develop.animateTo(1f, tween(1600)) }
        delay(2100)
        fileAway()
    }
    BoxWithConstraints(
        Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, indication = null) { fileAway() },
        contentAlignment = Alignment.Center,
    ) {
        val w = maxWidth * 0.7f
        val h = w * photo.height / photo.width
        val screenW = constraints.maxWidth.toFloat()
        val screenH = constraints.maxHeight.toFloat()
        val saturation = ColorMatrix().apply { setToSaturation(0.15f + 0.85f * develop.value) }
        Image(
            photo.asImageBitmap(), null,
            colorFilter = ColorFilter.colorMatrix(saturation),
            modifier = Modifier
                .size(w, h)
                .graphicsLayer {
                    val f = file.value
                    val target = home.bounds
                    val toX = if (target == Rect.Zero) 0f else target.center.x - screenW / 2f
                    val toY = if (target == Rect.Zero) screenH / 2f else target.center.y - screenH / 2f
                    val end = if (target == Rect.Zero) 0.2f else target.width / w.toPx()
                    translationX = toX * f
                    translationY = (1f - rise.value) * screenH * 0.6f + toY * f
                    rotationZ = (-9f + 6f * rise.value) * (1f - f)
                    val s = (0.75f + 0.25f * rise.value) * (1f - f) + end * f
                    scaleX = s
                    scaleY = s
                    alpha = 1f - 0.3f * f
                }
                .shadow(16.dp, RoundedCornerShape(3.dp))
                // Developing: the picture comes up out of white.
                .drawWithContent {
                    drawContent()
                    drawRect(Color.White.copy(alpha = (1f - develop.value).coerceIn(0f, 1f) * 0.9f))
                },
        )
    }
}

/** On a camera change: its name, a one-line badge and page dots, centred on the picture, then fading away. */
@Composable
fun CameraName(filters: List<Filter>, index: Int) {
    var shown by remember { mutableStateOf(false) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(index) {
        if (first) { first = false; return@LaunchedEffect }
        shown = true
        delay(1300)
        shown = false
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AnimatedVisibility(shown, enter = fadeIn() + scaleIn(initialScale = 0.9f), exit = fadeOut() + scaleOut(targetScale = 1.05f)) {
            val stock = filters[index].stock
            val shadow = Shadow(Color.Black.copy(alpha = 0.6f), blurRadius = 8f)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stock.name, style = MaterialTheme.typography.headlineSmall.copy(shadow = shadow), color = Color.White)
                Spacer(Modifier.height(6.dp))
                Text(
                    stock.tagline.substringBefore(","),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.background(MaterialTheme.colorScheme.inverseSurface, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
                Spacer(Modifier.height(12.dp))
                // Page dots: a window of five around the current camera, smaller toward the edges.
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    for (k in (index - 2)..(index + 2)) {
                        if (k !in filters.indices) { Spacer(Modifier.width(6.dp)); continue }
                        val d = kotlin.math.abs(k - index)
                        Box(
                            Modifier.size(if (d == 0) 8.dp else if (d == 1) 6.dp else 4.dp)
                                .background(Color.White.copy(alpha = if (d == 0) 1f else 0.5f), CircleShape),
                        )
                    }
                }
            }
        }
    }
}
