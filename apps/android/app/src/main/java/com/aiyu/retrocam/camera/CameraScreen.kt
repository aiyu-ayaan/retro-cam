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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Approval
import android.view.OrientationEventListener
import android.view.Surface
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.runtime.rememberUpdatedState
import kotlin.math.abs
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CropPortrait
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Grid3x3
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ZoomIn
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
import com.aiyu.retrocam.core.camera.Aspect
import com.aiyu.retrocam.core.camera.InstantFrame
import com.aiyu.retrocam.Prefs
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset as GOffset
import com.aiyu.retrocam.core.camera.DateStamp
import com.aiyu.retrocam.core.camera.FaceBox
import com.aiyu.retrocam.filter.Filter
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
fun CameraScreen(filters: List<Filter>, onOpenPrint: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val reduced = rememberReducedMotion()

    // Settings survive restarts (Prefs); the date stamp is off until the user turns it on.
    val saved = remember { Prefs.settings(context) }
    var index by rememberSaveable { mutableIntStateOf(filters.indexOfFirst { it.stock.id == saved.camera }.coerceAtLeast(0)) }
    val filter = filters[index]
    var front by rememberSaveable { mutableStateOf(false) }
    var flash by rememberSaveable { mutableIntStateOf(saved.flash) }
    var dateOn by rememberSaveable { mutableStateOf(saved.date) }
    var picker by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var lastUri by remember { mutableStateOf<Uri?>(null) }
    var thumb by remember { mutableStateOf<Bitmap?>(null) }
    var hasFront by remember { mutableStateOf(false) }
    var zoomStops by remember { mutableStateOf(listOf(1f)) }
    var zoomRange by remember { mutableStateOf(1f..1f) }
    var zoom by rememberSaveable(front) { mutableFloatStateOf(1f) }
    var tap by remember { mutableStateOf<Offset?>(null) }
    var aspect by rememberSaveable { mutableStateOf(saved.aspect) }
    var frame by rememberSaveable { mutableStateOf(saved.frame) }
    var timer by rememberSaveable { mutableIntStateOf(saved.timer) } // seconds: 0, 3, 10
    var grid by rememberSaveable { mutableStateOf(saved.grid) }
    LaunchedEffect(index, flash, dateOn, aspect, frame, timer, grid) {
        // Watermark fields are edited on the print screen; keep what is stored.
        Prefs.saveSettings(context, Prefs.settings(context).copy(
            camera = filters[index].stock.id, flash = flash, date = dateOn, aspect = aspect, frame = frame, timer = timer, grid = grid,
        ))
    }
    // How the phone is held: captures come out upright, and the icons turn to stay readable.
    val rotation = rememberDeviceRotation()
    val iconAngle by animateFloatAsState(if (rotation == 270) -90f else rotation.toFloat() /* short way round */, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "icons")
    var more by rememberSaveable { mutableStateOf(false) }
    var tips by rememberSaveable { mutableStateOf(!Prefs.tipsSeen(context)) }
    var countdown by remember { mutableIntStateOf(0) }
    var print by remember { mutableStateOf<Bitmap?>(null) } // the just-taken photo, shown as a print, then filed away
    val printHome = remember { PrintHome() }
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
    LaunchedEffect(rotation) { controller.targetRotation = surfaceRotation(rotation) }
    LaunchedEffect(zoom) { controller.setZoom(zoom) }
    LaunchedEffect(tap) { if (tap != null) { delay(1500); tap = null } }

    val saveFailed = stringResource(R.string.save_failed)
    val retry = stringResource(R.string.retry)
    fun shoot() {
        if (busy) return
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        busy = true
        scope.launch {
            for (n in timer downTo 1) { countdown = n; haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); delay(1000) }
            countdown = 0
            if (!reduced) launch { flashOverlay.snapTo(0.85f); flashOverlay.animateTo(0f, tween(150)) }
            try {
                val uri = controller.capture(dateOn, aspect, frame, Prefs.settings(context).watermarkSpec)
                lastUri = uri
                val big = withContext(Dispatchers.IO) { runCatching { context.contentResolver.loadThumbnail(uri, Size(1080, 1080), null) }.getOrNull() }
                if (reduced || big == null) thumb = big else print = big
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
                iconAngle = iconAngle,
                flash = flash, flashEnabled = !front, onFlash = { flash = nextFlash(flash) },
                dateOn = dateOn, onDate = { dateOn = !dateOn },
                moreOpen = more, onMore = { more = !more },
            )
            // The viewfinder takes the space left over and morphs to the chosen shape. The frame is printed after the shot.
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                val shape by animateFloatAsState(aspect.ratio, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "aspect")
                Box(
                    Modifier
                        .aspectRatio(shape)
                        .sharedBoundsOrSelf(SharedKeys.LENS, RoundedCornerShape(4.dp))
                        .clip(RoundedCornerShape(4.dp)),
                ) {
                    run {
                        Viewfinder(
                            previewView, faces, tap, busy, dateOn, grid, countdown, zoom, zoomRange,
                            onSwipe = { d -> pick((index + d).coerceIn(0, filters.lastIndex)) },
                            onTap = { p ->
                                controller.focus(previewView.meteringPointFactory.createPoint(p.x, p.y))
                                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                                tap = p
                            },
                            onZoom = { zoom = it },
                        )
                        CameraName(filters, index)
                        Box(Modifier.fillMaxSize().graphicsLayer { alpha = flashOverlay.value }.background(Color.White))
                    }
                }
            }
            if (timer > 0) {
                Text(
                    "${timer}s",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.align(Alignment.Start).padding(start = 16.dp, top = 8.dp)
                        .background(MaterialTheme.colorScheme.primary, CircleShape).padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
            Row(
                Modifier.fillMaxWidth().height(96.dp).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.size(48.dp))
                // One slot: zoom stops, or the camera row while the stack button is on (like a phone's filter row).
                AnimatedContent(
                    picker, Modifier.weight(1f),
                    transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.96f)) togetherWith fadeOut() },
                    label = "slot",
                ) { open ->
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        if (open) CameraRow(filters, index, onPick = ::pick)
                        else if (zoomStops.size > 1) ZoomStops(zoomStops, zoom, iconAngle, onPick = { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); zoom = it })
                    }
                }
                IconToggleButton(
                    picker, { picker = it },
                    Modifier.background(if (picker) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape),
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesomeMotion, stringResource(R.string.choose_camera),
                        tint = if (picker) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LastPhoto(thumb, enabled = lastUri != null, modifier = Modifier.sharedHome(printHome).rotate(iconAngle)) {
                    lastUri?.let { context.startActivity(Intent(Intent.ACTION_VIEW, it).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
                }
                Shutter(::shoot, busy, stringResource(R.string.shutter))
                FlipButton(hasFront, onFlip = { front = !front }, Modifier.rotate(iconAngle))
            }
            Spacer(Modifier.height(24.dp))
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 180.dp))
        print?.let { p -> PrintReveal(p, printHome, onDone = { thumb = p; print = null }) }

        AnimatedVisibility(
            more,
            enter = fadeIn() + slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it / 4 } + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + slideOutVertically { it / 4 } + scaleOut(targetScale = 0.92f),
        ) {
            val off = stringResource(R.string.off)
            MorePanel(
                listOf(
                    MoreItem(Icons.Rounded.PhotoSizeSelectLarge, stringResource(R.string.more_aspect), aspect.label, false) { aspect = aspect.next() },
                    MoreItem(Icons.Rounded.CropPortrait, stringResource(R.string.more_frame), if (frame) stringResource(R.string.on) else off, frame) { frame = !frame },
                    MoreItem(Icons.Rounded.Timer, stringResource(R.string.more_timer), if (timer == 0) off else "${timer}s", timer > 0) {
                        timer = when (timer) { 0 -> 3; 3 -> 10; else -> 0 }
                    },
                    MoreItem(Icons.Rounded.Grid3x3, stringResource(R.string.more_grid), null, grid) { grid = !grid },
                    MoreItem(Icons.Rounded.CalendarToday, stringResource(R.string.more_date), null, dateOn) { dateOn = !dateOn },
                    MoreItem(Icons.Rounded.Approval, stringResource(R.string.more_watermark), null, saved.watermark) { more = false; onOpenPrint() },
                    MoreItem(Icons.Rounded.Lightbulb, stringResource(R.string.more_tips), null, false) { more = false; tips = true },
                ),
                onDismiss = { more = false },
            )
        }
        AnimatedVisibility(tips, enter = fadeIn(), exit = fadeOut()) {
            Tips(
                listOf(
                    Tip(Icons.Rounded.Swipe, stringResource(R.string.tip_cameras_title), stringResource(R.string.tip_cameras_body), Alignment.BottomCenter),
                    Tip(Icons.Rounded.ZoomIn, stringResource(R.string.tip_zoom_title), stringResource(R.string.tip_zoom_body), Alignment.BottomCenter),
                    Tip(Icons.Rounded.TouchApp, stringResource(R.string.tip_focus_title), stringResource(R.string.tip_focus_body), Alignment.Center),
                    Tip(Icons.Rounded.DragIndicator, stringResource(R.string.tip_more_title), stringResource(R.string.tip_more_body), Alignment.TopEnd),
                ),
                onDone = { tips = false; Prefs.setTipsSeen(context) },
            )
        }
    }

}

/** The live picture and everything drawn on it. */
@Composable
private fun Viewfinder(
    previewView: PreviewView, faces: List<FaceBox>, tap: Offset?, busy: Boolean, dateOn: Boolean, grid: Boolean, countdown: Int,
    zoom: Float, zoomRange: ClosedFloatingPointRange<Float>,
    onSwipe: (Int) -> Unit, onTap: (Offset) -> Unit, onZoom: (Float) -> Unit,
) {
    val current by androidx.compose.runtime.rememberUpdatedState(zoom)
    Box(Modifier.fillMaxSize()) {
        AndroidView({ previewView }, Modifier.fillMaxSize())
        if (grid) ThirdsGrid()
        Overlays(faces, tap, busy)
        if (dateOn) {
            Text(
                DateStamp.format(LocalDate.now()),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                color = Color(DateStamp.COLOR),
                modifier = Modifier.align(Alignment.BottomEnd).padding(14.dp),
            )
        }
        // One gesture handler: tap focuses, pinch zooms, a sideways swipe changes camera.
        val swipe by rememberUpdatedState(onSwipe)
        val tapUp by rememberUpdatedState(onTap)
        val zoomTo by rememberUpdatedState(onZoom)
        Box(
            Modifier.fillMaxSize().pointerInput(zoomRange) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var panX = 0f
                    var travel = 0f
                    var pinched = false
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.count { it.pressed } >= 2) {
                            pinched = true
                            val z = event.calculateZoom()
                            if (z != 1f) zoomTo((current * z).coerceIn(zoomRange.start, zoomRange.endInclusive))
                        } else if (!pinched) {
                            val pan = event.calculatePan()
                            panX += pan.x
                            travel += pan.getDistance()
                        }
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                    } while (event.changes.any { it.pressed })
                    if (!pinched) when {
                        abs(panX) > 56.dp.toPx() -> swipe(if (panX < 0) 1 else -1) // swipe left: next camera
                        travel < viewConfiguration.touchSlop -> tapUp(down.position)
                    }
                }
            },
        )
        if (countdown > 0) {
            Text(
                "$countdown",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

/** Rule-of-thirds lines. */
@Composable
private fun ThirdsGrid() {
    val line = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
    Canvas(Modifier.fillMaxSize()) {
        for (k in 1..2) {
            val x = size.width * k / 3f
            val y = size.height * k / 3f
            drawLine(line, GOffset(x, 0f), GOffset(x, size.height), 1.dp.toPx())
            drawLine(line, GOffset(0f, y), GOffset(size.width, y), 1.dp.toPx())
        }
    }
}

@Composable
private fun TopControls(
    iconAngle: Float,
    flash: Int, flashEnabled: Boolean, onFlash: () -> Unit, dateOn: Boolean, onDate: () -> Unit,
    moreOpen: Boolean, onMore: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        // Left pill: quick toggles.
        Row(Modifier.background(colors.surfaceContainerHigh, CircleShape).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            val (icon, label) = flashIcon(flash)
            // shortcut: no flash on the front camera until the screen flash lands (Phase 3 TODO).
            IconButton(onFlash, enabled = flashEnabled) {
                Icon(icon, stringResource(label), Modifier.rotate(iconAngle), tint = if (flash == ImageCapture.FLASH_MODE_ON) colors.primary else colors.onSurface)
            }
            IconToggleButton(dateOn, { onDate() }) {
                Icon(Icons.Rounded.CalendarToday, stringResource(R.string.date_stamp), Modifier.rotate(iconAngle), tint = if (dateOn) colors.primary else colors.onSurface)
            }
        }
        Spacer(Modifier.weight(1f))
        // Six dots: the quick-settings panel. White when open.
        IconToggleButton(
            moreOpen, { onMore() },
            Modifier.background(if (moreOpen) colors.onSurface else colors.surfaceContainerHigh, CircleShape),
        ) {
            Icon(Icons.Rounded.DragIndicator, stringResource(R.string.more), Modifier.rotate(90f + iconAngle), tint = if (moreOpen) colors.surface else colors.onSurface)
        }
    }
}

/** Zoom stops on the picture: a dark capsule of small circles; the active one shows the exact ratio. */
@Composable
private fun ZoomStops(stops: List<Float>, zoom: Float, angle: Float, onPick: (Float) -> Unit, modifier: Modifier = Modifier) {
    // The active stop is the highest one at or below the current zoom (pinching between stops keeps it lit).
    val active = stops.lastOrNull { it <= zoom + 0.01f } ?: stops.first()
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        stops.forEach { stop ->
            val on = stop == active
            val size by animateFloatAsState(if (on) 40f else 32f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "stop")
            Box(Modifier.size(48.dp).clickable(role = Role.RadioButton) { onPick(stop) }.semantics { selected = on }, contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(size.dp).rotate(angle).background(if (on) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent, CircleShape),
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
private fun LastPhoto(thumb: Bitmap?, enabled: Boolean, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    val desc = stringResource(R.string.last_photo)
    Box(
        modifier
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
private fun FlipButton(enabled: Boolean, onFlip: () -> Unit, modifier: Modifier = Modifier) {
    var turns by remember { mutableIntStateOf(0) }
    val angle by animateFloatAsState(turns * 180f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "flip")
    FilledTonalIconButton({ turns++; onFlip() }, enabled = enabled, modifier = modifier.size(52.dp)) {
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

/** The cameras as round chips (swatch as lens glass) with names; the current one ringed in amber, kept in view. */
@Composable
private fun CameraRow(filters: List<Filter>, index: Int, onPick: (Int) -> Unit) {
    val state = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = (index - 2).coerceAtLeast(0))
    LaunchedEffect(index) { state.animateScrollToItem((index - 2).coerceAtLeast(0)) }
    androidx.compose.foundation.lazy.LazyRow(
        state = state,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(filters.size) { i ->
            val stock = filters[i].stock
            val on = i == index
            androidx.compose.foundation.layout.Column(
                Modifier
                    .width(76.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(role = Role.RadioButton) { onPick(i) }
                    .semantics { selected = on }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(48.dp)
                        .border(2.dp, if (on) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
                        .padding(4.dp)
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(stock.swatch.first), Color(stock.swatch.second))),
                            CircleShape,
                        ),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stock.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Device rotation in degrees the UI should turn (0, 90, 180, 270), from the accelerometer; the activity itself stays
 * portrait like a camera app. 45 degree bands with the usual camera mapping.
 */
@Composable
private fun rememberDeviceRotation(): Int {
    val context = LocalContext.current
    var rotation by remember { mutableIntStateOf(0) }
    DisposableEffect(context) {
        val listener = object : OrientationEventListener(context) {
            override fun onOrientationChanged(o: Int) {
                if (o == ORIENTATION_UNKNOWN) return
                rotation = when (o) {
                    in 45 until 135 -> 270 // turned clockwise: top of the phone to the right, icons turn left
                    in 135 until 225 -> 180
                    in 225 until 315 -> 90
                    else -> 0
                }
            }
        }
        listener.enable()
        onDispose { listener.disable() }
    }
    return rotation
}

/** UI turn to the capture's target rotation: a phone turned to the left (icons +90) is Surface.ROTATION_90. */
private fun surfaceRotation(deg: Int) = when (deg) {
    90 -> Surface.ROTATION_90
    180 -> Surface.ROTATION_180
    270 -> Surface.ROTATION_270
    else -> Surface.ROTATION_0
}
