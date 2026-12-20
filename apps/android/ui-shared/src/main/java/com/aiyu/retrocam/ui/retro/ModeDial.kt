package com.aiyu.retrocam.ui.retro

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlin.math.abs

private val ItemWidth = 112.dp

/**
 * The camera picker as a knurled thumb dial: drag it and it snaps camera by camera; the one under the notch is
 * selected when the dial settles. [onTick] fires as each camera passes the notch (for a haptic click).
 */
@Composable
fun ModeDial(names: List<String>, selected: Int, onSelect: (Int) -> Unit, onTick: () -> Unit, modifier: Modifier = Modifier) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selected)
    val fling = rememberSnapFlingBehavior(state, SnapPosition.Center)
    val select by rememberUpdatedState(onSelect)
    val tick by rememberUpdatedState(onTick)
    val current by rememberUpdatedState(selected)
    val centre by remember {
        derivedStateOf {
            val info = state.layoutInfo
            val mid = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - mid) }?.index ?: selected
        }
    }
    LaunchedEffect(Unit) { snapshotFlow { centre }.distinctUntilChanged().collect { if (state.isScrollInProgress) tick() } }
    LaunchedEffect(Unit) {
        snapshotFlow { state.isScrollInProgress }.filter { !it }.collect { if (centre != current) select(centre) }
    }
    LaunchedEffect(selected) { if (centre != selected) state.animateScrollToItem(selected) }

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF15161A), DigicamColors.rubber, Color(0xFF15161A))))
            .knurl(),
    ) {
        val side = (maxWidth - ItemWidth) / 2
        LazyRow(
            state = state,
            flingBehavior = fling,
            contentPadding = PaddingValues(horizontal = side),
            modifier = Modifier.fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(names) { i, name ->
                val on = i == centre
                Box(
                    Modifier
                        .width(ItemWidth)
                        .fillMaxHeight()
                        .clickable(role = Role.RadioButton) { select(i) }
                        .semantics { this.selected = i == selected; contentDescription = name },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        name.uppercase(),
                        style = LcdStyle,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        color = if (on) DigicamColors.ledBusy else DigicamColors.rubberLabel.copy(alpha = 0.55f),
                        modifier = Modifier.graphicsLayer { val s = if (on) 1.08f else 0.92f; scaleX = s; scaleY = s },
                    )
                }
            }
        }
        // Notch pointer at the centre, like the index mark on a mode dial.
        Box(Modifier.align(Alignment.TopCenter).width(14.dp).height(7.dp).drawWithCache {
            val p = Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2, size.height); close() }
            onDrawBehind { drawPath(p, DigicamColors.ledBusy) }
        })
    }
}

/** Fine vertical ridges along the dial's edge, fading toward the sides so it reads as a cylinder. */
private fun Modifier.knurl() = drawWithCache {
    val step = 5.dp.toPx()
    onDrawWithContent {
        drawContent()
        var x = 0f
        while (x < size.width) {
            val edge = 1f - abs(x / size.width - 0.5f) * 2f
            val c = Color.White.copy(alpha = 0.05f + 0.07f * edge)
            drawLine(c, Offset(x, 0f), Offset(x, 6.dp.toPx()), 1f)
            drawLine(c, Offset(x, size.height - 6.dp.toPx()), Offset(x, size.height), 1f)
            x += step
        }
        drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.6f))))
    }
}
