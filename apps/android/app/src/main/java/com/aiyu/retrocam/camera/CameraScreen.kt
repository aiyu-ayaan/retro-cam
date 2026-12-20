package com.aiyu.retrocam.camera

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Size
import androidx.camera.core.ImageCapture
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aiyu.retrocam.R
import com.aiyu.retrocam.SharedKeys
import com.aiyu.retrocam.core.camera.CameraController
import com.aiyu.retrocam.core.camera.DateStamp
import com.aiyu.retrocam.filter.Filter
import com.aiyu.retrocam.ui.components.ShutterButton
import com.aiyu.retrocam.ui.motion.rememberReducedMotion
import com.aiyu.retrocam.ui.motion.sharedBoundsOrSelf
import com.aiyu.retrocam.ui.theme.ViewfinderShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Camera-app layout (docs/06): controls on top, the 3:4 live film viewfinder, the film strip, then
 * last photo · shutter · switch camera in thumb reach.
 */
@Composable
fun CameraScreen(filters: List<Filter>) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val reduced = rememberReducedMotion()

    var index by rememberSaveable { mutableIntStateOf(0) }
    val filter = filters[index]
    var front by rememberSaveable { mutableStateOf(false) }
    var flash by rememberSaveable { mutableIntStateOf(ImageCapture.FLASH_MODE_OFF) }
    var dateOn by rememberSaveable(filter.stock.id) { mutableStateOf(filter.stock.dateStamp) } // each look sets its default
    var busy by remember { mutableStateOf(false) }
    var lastUri by remember { mutableStateOf<Uri?>(null) }
    var thumb by remember { mutableStateOf<Bitmap?>(null) }
    var hasFront by remember { mutableStateOf(false) }
    val flashOverlay = remember { Animatable(0f) }

    val controller = remember { CameraController(context, filter) }
    DisposableEffect(controller) { onDispose { controller.release() } }
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE // TextureView: clips to the rounded viewfinder
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val cameraFailed = stringResource(R.string.camera_failed)
    LaunchedEffect(front) {
        runCatching {
            hasFront = controller.hasFrontCamera()
            controller.bind(owner, previewView.surfaceProvider, front)
        }.onFailure { snackbar.showSnackbar(cameraFailed) }
    }
    LaunchedEffect(filter) { controller.filter = filter }
    LaunchedEffect(flash) { controller.flashMode = flash }

    val saveFailed = stringResource(R.string.save_failed)
    val retry = stringResource(R.string.retry)
    fun shoot() {
        if (busy) return
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        busy = true
        scope.launch {
            if (!reduced) launch { flashOverlay.snapTo(0.8f); flashOverlay.animateTo(0f, tween(150)) }
            try {
                val uri = controller.capture(dateOn)
                lastUri = uri
                thumb = withContext(Dispatchers.IO) { runCatching { context.contentResolver.loadThumbnail(uri, Size(192, 192), null) }.getOrNull() }
            } catch (e: Exception) {
                android.util.Log.e("CameraScreen", "Capture failed", e)
                scope.launch { if (snackbar.showSnackbar(saveFailed, retry, duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) shoot() }
            } finally {
                busy = false
            }
        }
    }

    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(colors.surfaceContainerLowest)) {
        Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            TopControls(
                flash = flash, flashAvailable = !front, onFlash = { flash = nextFlash(flash) },
                dateOn = dateOn, onDate = { dateOn = it },
            )
            Box(
                Modifier
                    .padding(horizontal = 8.dp)
                    .weight(1f, fill = false)
                    .aspectRatio(3f / 4f)
                    .sharedBoundsOrSelf(SharedKeys.LENS, ViewfinderShape)
                    .clip(ViewfinderShape)
                    .background(colors.surfaceContainer),
            ) {
                AndroidView({ previewView }, Modifier.fillMaxSize())
                if (dateOn) DateOverlay(Modifier.align(Alignment.BottomEnd).padding(20.dp))
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = flashOverlay.value }.background(colors.onSurface))
            }
            Spacer(Modifier.weight(0.0001f))
            FilmName(filter, Modifier.padding(top = 16.dp))
            FilmStrip(filters, index, onSelect = {
                if (it != index) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                index = it
            })
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LastPhoto(thumb, onOpen = {
                    lastUri?.let { context.startActivity(Intent(Intent.ACTION_VIEW, it).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
                })
                ShutterButton(onClick = ::shoot, busy = busy, label = stringResource(R.string.shutter))
                FlipButton(enabled = hasFront, onFlip = { front = !front })
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 120.dp))
    }
}

private fun nextFlash(mode: Int) = when (mode) {
    ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_AUTO
    ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
    else -> ImageCapture.FLASH_MODE_OFF
}

@Composable
private fun TopControls(flash: Int, flashAvailable: Boolean, onFlash: () -> Unit, dateOn: Boolean, onDate: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val (icon, label) = when (flash) {
            ImageCapture.FLASH_MODE_AUTO -> Icons.Rounded.FlashAuto to R.string.flash_auto
            ImageCapture.FLASH_MODE_ON -> Icons.Rounded.FlashOn to R.string.flash_on
            else -> Icons.Rounded.FlashOff to R.string.flash_off
        }
        // shortcut: no flash on the front camera until the screen flash lands (Phase 3 TODO).
        IconButton(onClick = onFlash, enabled = flashAvailable) {
            AnimatedContent(icon, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "flash") {
                Icon(it, contentDescription = stringResource(label))
            }
        }
        val dateLabel = stringResource(R.string.date_stamp)
        IconToggleButton(checked = dateOn, onCheckedChange = onDate, modifier = Modifier.semantics { contentDescription = dateLabel }) {
            Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = if (dateOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Live preview of the burned-in stamp, same colour as on the saved photo. */
@Composable
private fun DateOverlay(modifier: Modifier) {
    Text(
        DateStamp.format(LocalDate.now()),
        color = Color(DateStamp.COLOR), // the stamp is content, like a film swatch
        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
        modifier = modifier,
    )
}

@Composable
private fun FilmName(filter: Filter, modifier: Modifier = Modifier) {
    AnimatedContent(filter, modifier, transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(120)) }, label = "name") { f ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(f.stock.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                f.stock.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Mode strip: one swatch chip per look; the selected one grows, gets a ring and scrolls to the centre. */
@Composable
private fun FilmStrip(filters: List<Filter>, current: Int, onSelect: (Int) -> Unit) {
    val state = rememberLazyListState()
    val density = LocalDensity.current
    LaunchedEffect(current) {
        val half = state.layoutInfo.viewportSize.width / 2 - with(density) { 28.dp.roundToPx() }
        state.animateScrollToItem(current, -half)
    }
    LazyRow(
        state = state,
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        contentPadding = PaddingValues(horizontal = 160.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        itemsIndexed(filters, key = { _, f -> f.stock.id }) { i, f ->
            val isSelected = i == current
            val scale by animateFloatAsState(if (isSelected) 1.15f else 1f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "chip")
            val ring = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
            val label = "${f.stock.name}, ${f.stock.tagline}"
            Box(
                Modifier
                    .size(56.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .border(3.dp, ring, CircleShape)
                    .padding(5.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(f.stock.swatch.first), Color(f.stock.swatch.second))))
                    .clickable(role = Role.RadioButton) { onSelect(i) }
                    .semantics { selected = isSelected; contentDescription = label },
            )
        }
    }
}

@Composable
private fun LastPhoto(thumb: Bitmap?, onOpen: () -> Unit) {
    Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
        AnimatedVisibility(thumb != null, enter = scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec()) + fadeIn()) {
            val description = stringResource(R.string.last_photo)
            thumb?.let {
                Image(
                    it.asImageBitmap(), contentDescription = description, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(56.dp).clip(MaterialTheme.shapes.large).clickable(onClick = onOpen),
                )
            }
        }
    }
}

@Composable
private fun FlipButton(enabled: Boolean, onFlip: () -> Unit) {
    var turns by remember { mutableIntStateOf(0) }
    val angle by animateFloatAsState(turns * 180f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "flip")
    FilledTonalIconButton(onClick = { turns++; onFlip() }, enabled = enabled, modifier = Modifier.size(56.dp)) {
        Icon(Icons.Rounded.Cameraswitch, contentDescription = stringResource(R.string.flip_camera), modifier = Modifier.rotate(angle))
    }
}
