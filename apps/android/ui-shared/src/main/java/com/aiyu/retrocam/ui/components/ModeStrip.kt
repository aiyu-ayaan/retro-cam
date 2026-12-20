package com.aiyu.retrocam.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlin.math.abs

/**
 * Swipeable row of camera names under the viewfinder, like a phone camera's mode strip: it snaps name by name and
 * the centred one is selected when it settles; tapping a name selects it. [onTick] fires as each name passes.
 */
@Composable
fun ModeStrip(names: List<String>, selected: Int, onSelect: (Int) -> Unit, onTick: () -> Unit, modifier: Modifier = Modifier) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selected)
    val fling = rememberSnapFlingBehavior(state, SnapPosition.Center)
    val select by rememberUpdatedState(onSelect)
    val tick by rememberUpdatedState(onTick)
    val current by rememberUpdatedState(selected)
    val centre by remember {
        derivedStateOf {
            val info = state.layoutInfo
            val mid = (info.viewportStartOffset + info.viewportEndOffset) / 2
            info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - mid) }?.index ?: current
        }
    }
    LaunchedEffect(Unit) { snapshotFlow { centre }.distinctUntilChanged().collect { if (state.isScrollInProgress) tick() } }
    LaunchedEffect(Unit) {
        snapshotFlow { state.isScrollInProgress }.filter { !it }.collect { if (centre != current) select(centre) }
    }
    // Centre the selected name exactly (names differ in width): jump on first layout, glide afterwards.
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(selected) {
        snapshotFlow { state.layoutInfo.visibleItemsInfo.isNotEmpty() }.filter { it }.first()
        if (state.layoutInfo.visibleItemsInfo.none { it.index == selected }) state.scrollToItem(selected)
        val info = state.layoutInfo
        val item = info.visibleItemsInfo.firstOrNull { it.index == selected } ?: return@LaunchedEffect
        val delta = item.offset + item.size / 2f - (info.viewportStartOffset + info.viewportEndOffset) / 2f
        if (first) state.scrollBy(delta) else state.animateScrollBy(delta)
        first = false
    }

    BoxWithConstraints(modifier.fillMaxWidth().height(48.dp)) {
        // Wide side padding so the first and last names can reach the centre.
        LazyRow(
            state = state,
            flingBehavior = fling,
            contentPadding = PaddingValues(horizontal = maxWidth / 2 - 48.dp),
            modifier = Modifier.fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(names) { i, name ->
                val on = i == centre
                Box(
                    Modifier
                        .fillMaxHeight()
                        .padding(vertical = 4.dp)
                        .clip(CircleShape)
                        .background(if (on) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent)
                        .clickable(role = Role.RadioButton) { select(i) }
                        .semantics { this.selected = i == current }
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        name.uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 1.5.sp),
                        maxLines = 1,
                        color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
