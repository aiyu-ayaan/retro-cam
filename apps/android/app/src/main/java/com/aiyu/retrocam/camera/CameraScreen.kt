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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FilterVintage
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aiyu.retrocam.R
import com.aiyu.retrocam.SharedKeys
import com.aiyu.retrocam.core.camera.CameraController
import com.aiyu.retrocam.core.camera.DateStamp
import com.aiyu.retrocam.core.camera.FaceBox
import com.aiyu.retrocam.filter.Filter
import com.aiyu.retrocam.ui.components.ModeStrip
import com.aiyu.retrocam.ui.components.Shutter
import com.aiyu.retrocam.ui.motion.rememberReducedMotion
import com.aiyu.retrocam.ui.motion.sharedBoundsOrSelf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Phone-camera layout (docs/06): controls bar on top, edge-to-edge 3:4 viewfinder with zoom stops, a swipeable
 * strip of cameras (each look is a camera), then gallery, shutter and lens flip.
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
    var dateOn by rememberSaveable(filter.stock.id) { mutableStateOf(filter.stock.dateStamp) } // each camera sets its default
    var picker by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var lastUri by remember { mutableStateOf<Uri?>(null) }
    var thumb by remember { mutableStateOf<Bitmap?>(null) }
    var hasFront by remember { mutableStateOf(false) }
    var zoomStops by remember { mutableStateOf(listOf(1f)) }
    var zoomRange by remember { mutableStateOf(1f..1f) }
    var zoom by rememberSaveable(front) { mutableFloatStateOf(1f) }
    var tap by remember { mutableStateOf<Offset?>(null) }
    val flashOverlay = remember { Animatable(0f) }

    val controller = remember { CameraController(context, filter) }
    DisposableEffect(controller) { onDispose { controller.release() } }
    val faces by controller.faces.collectAsState()
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE // TextureView: clips with the viewfinder
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val cameraFailed = stringResource(R.string.camera_failed)
    LaunchedEffect(front) {
        runCatching {
            hasFront = controller.hasFrontCamera()
            controller.bind(owner, previewView.surfaceProvider, front)
            zoomStops = controller.zoomStops()
            zoomRange = controller.zoomRange()
            controller.setZoom(zoom)
        }.onFailure { snackbar.showSnackbar(cameraFailed) }
    }
    LaunchedEffect(filter) { controller.filter = filter }
    LaunchedEffect(flash) { controller.flashMode = flash }
    LaunchedEffect(zoom) { controller.setZoom(zoom) }
    LaunchedEffect(tap) { if (tap != null) { delay(1500); tap = null } }

    val saveFailed = stringResource(R.string.save_failed)
    val retry = stringResource(R.string.retry)
    fun shoot() {
        if (busy) return
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        busy = true
        scope.launch {
            if (!reduced) launch { flashOverlay.snapTo(0.85f); flashOverlay.animateTo(0f, tween(150)) }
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
    fun pick(i: Int) {
        if (i != index) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        index = i
    }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Column(Modifier.fillMaxSize().safeDrawingPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
            TopControls(
                flash = flash, flashEnabled = !front, onFlash = { flash = nextFlash(flash) },
                dateOn = dateOn, onDate = { dateOn = !dateOn },
                onCameras = { picker = true },
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .sharedBoundsOrSelf(SharedKeys.LENS, RoundedCornerShape(4.dp))
                    .clip(RoundedCornerShape(4.dp)),
            ) {
                AndroidView({ previewView }, Modifier.fillMaxSize())
                Overlays(faces, tap, busy)
                if (dateOn) {
                    Text(
                        DateStamp.format(LocalDate.now()),
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                        color = Color(DateStamp.COLOR),
                        modifier = Modifier.align(Alignment.BottomEnd).padding(14.dp),
                    )
                }
                // Tap to focus and meter there; pinch to zoom across the whole range.
                Box(
                    Modifier.fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures { p ->
                                controller.focus(previewView.meteringPointFactory.createPoint(p.x, p.y))
                                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                                tap = p
                            }
                        }
                        .pointerInput(zoomRange) {
                            detectTransformGestures { _, _, scale, _ ->
                                zoom = (zoom * scale).coerceIn(zoomRange.start, zoomRange.endInclusive)
                            }
                        },
                )
                if (zoomStops.size > 1) {
                    ZoomStops(zoomStops, zoom, onPick = {
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        zoom = it
                    }, Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp))
                }
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = flashOverlay.value }.background(Color.White))
            }
            Spacer(Modifier.weight(1f))
            ModeStrip(filters.map { it.stock.name }, index, onSelect = ::pick, onTick = { haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) })
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LastPhoto(thumb, enabled = lastUri != null) {
                    lastUri?.let { context.startActivity(Intent(Intent.ACTION_VIEW, it).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
                }
                Shutter(::shoot, busy, stringResource(R.string.shutter))
                FlipButton(hasFront, onFlip = { front = !front })
            }
            Spacer(Modifier.weight(1f))
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 140.dp))
    }

    if (picker) CameraPicker(filters, index, onPick = { pick(it); picker = false }, onDismiss = { picker = false })
}

@Composable
private fun TopControls(flash: Int, flashEnabled: Boolean, onFlash: () -> Unit, dateOn: Boolean, onDate: () -> Unit, onCameras: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val (icon, label) = flashIcon(flash)
        // shortcut: no flash on the front camera until the screen flash lands (Phase 3 TODO).
        IconButton(onFlash, enabled = flashEnabled) {
            Icon(icon, stringResource(label), tint = if (flash == ImageCapture.FLASH_MODE_ON) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
        }
        Spacer(Modifier.weight(1f))
        // Date stamp: a small pill, lit in the stamp's orange when on.
        IconToggleButton(dateOn, { onDate() }, Modifier.size(width = 88.dp, height = 48.dp)) {
            Text(
                stringResource(R.string.date_short),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp),
                color = if (dateOn) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .background(if (dateOn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .semantics { contentDescription = "Date stamp" },
            )
        }
        Spacer(Modifier.weight(1f))
        IconButton(onCameras) { Icon(Icons.Rounded.FilterVintage, stringResource(R.string.choose_camera), tint = MaterialTheme.colorScheme.onSurface) }
    }
}

/** Zoom stops on the picture: a dark capsule of small circles; the active one shows the exact ratio. */
@Composable
private fun ZoomStops(stops: List<Float>, zoom: Float, onPick: (Float) -> Unit, modifier: Modifier = Modifier) {
    // The active stop is the highest one at or below the current zoom (pinching between stops keeps it lit).
    val active = stops.lastOrNull { it <= zoom + 0.01f } ?: stops.first()
    Row(
        modifier.background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.35f), CircleShape).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        stops.forEach { stop ->
            val on = stop == active
            val size by animateFloatAsState(if (on) 40f else 32f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "stop")
            Box(Modifier.size(48.dp).clickable(role = Role.RadioButton) { onPick(stop) }.semantics { selected = on }, contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(size.dp).background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (on) zoomLabel(zoom) else zoomLabel(stop).removeSuffix("×").removePrefix("0"),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontSize = if (on) 13.sp else 11.sp),
                        color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

/** Face frames and the tap-to-focus square, in the picture's own coordinates. */
@Composable
private fun Overlays(faces: List<FaceBox>, tap: Offset?, busy: Boolean) {
    val accent = MaterialTheme.colorScheme.primary
    BoxWithConstraints(Modifier.fillMaxSize()) {
        faces.forEach { f ->
            Box(
                Modifier.offset(maxWidth * f.left, maxHeight * f.top)
                    .size(maxWidth * (f.right - f.left), maxHeight * (f.bottom - f.top))
                    .border(if (busy) 2.dp else 1.5.dp, accent, RoundedCornerShape(2.dp)),
            )
        }
        AnimatedVisibility(tap != null, enter = fadeIn(), exit = fadeOut()) {
            val p = tap ?: Offset.Zero
            with(LocalDensity.current) {
                Box(Modifier.offset(p.x.toDp() - 36.dp, p.y.toDp() - 36.dp).size(72.dp).border(1.5.dp, accent))
            }
        }
    }
}

@Composable
private fun LastPhoto(thumb: Bitmap?, enabled: Boolean, onOpen: () -> Unit) {
    val desc = stringResource(R.string.last_photo)
    Box(
        Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onOpen)
            .semantics { contentDescription = desc },
    ) {
        AnimatedContent(thumb, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "thumb") { t ->
            if (t != null) Image(t.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun FlipButton(enabled: Boolean, onFlip: () -> Unit) {
    var turns by remember { mutableIntStateOf(0) }
    val angle by animateFloatAsState(turns * 180f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "flip")
    FilledTonalIconButton({ turns++; onFlip() }, enabled = enabled, modifier = Modifier.size(52.dp)) {
        Icon(Icons.Rounded.Cameraswitch, stringResource(R.string.flip_camera), Modifier.rotate(angle))
    }
}

private fun flashIcon(mode: Int) = when (mode) {
    ImageCapture.FLASH_MODE_AUTO -> Icons.Rounded.FlashAuto to R.string.flash_auto
    ImageCapture.FLASH_MODE_ON -> Icons.Rounded.FlashOn to R.string.flash_on
    else -> Icons.Rounded.FlashOff to R.string.flash_off
}

private fun nextFlash(mode: Int) = when (mode) {
    ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_AUTO
    ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
    else -> ImageCapture.FLASH_MODE_OFF
}

private fun zoomLabel(zoom: Float): String {
    val r = Math.round(zoom * 10) / 10f
    return if (r % 1f == 0f) "${r.toInt()}×" else "%.1f×".format(r)
}
