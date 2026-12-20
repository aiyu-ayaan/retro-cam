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
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.text.drawText
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import kotlin.math.roundToInt
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CropPortrait
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Grid3x3
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.Settings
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
import com.aiyu.retrocam.core.gallery.PhotoStore
import com.aiyu.retrocam.ui.Chrome
import com.aiyu.retrocam.ui.WordmarkSmall
import com.aiyu.retrocam.ui.retroBackground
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
fun CameraScreen(filters: List<Filter>, onOpenPrint: () -> Unit, onOpenSettings: () -> Unit, onOpenPhoto: (Long?) -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val systemHaptics = LocalHapticFeedback.current
    // Settings -> Haptics is read at each use, so it takes effect without reopening the camera.
    val haptics = remember(systemHaptics) {
        object : androidx.compose.ui.hapticfeedback.HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                if (Prefs.haptics(context)) systemHaptics.performHapticFeedback(hapticFeedbackType)
            }
        }
    }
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
    var tap by remember { mutableStateOf<Offset?>(null) } // focus point while the focus box shows
    var locked by remember { mutableStateOf(false) } // AE/AF lock
    var ev by remember { mutableFloatStateOf(0f) } // exposure compensation, -1..1 of the camera's range
    var evRange by remember { mutableStateOf(0..0) }
    var focusTouch by remember { mutableIntStateOf(0) }
    var dial by remember { mutableStateOf(false) } // the zoom dial, open while a finger holds the zoom stops // bumps on every focus interaction, restarts the hide timer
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
            evRange = controller.exposureRange()
            tap = null; locked = false; ev = 0f
            controller.setZoom(zoom)
        }.onFailure { snackbar.showSnackbar(cameraFailed) }
    }
    LaunchedEffect(filter) { controller.filter = filter }
    LaunchedEffect(flash) { controller.flashMode = flash }
    LaunchedEffect(rotation) { controller.targetRotation = surfaceRotation(rotation) }
    LaunchedEffect(zoom) { controller.setZoom(zoom) }
    LaunchedEffect(tap, locked, focusTouch) { if (tap != null && !locked) { delay(3000); tap = null } }
    LaunchedEffect(ev, evRange) {
        // Slider 0 is the camera's metered exposure; the ends are its compensation limits.
        val idx = if (ev >= 0f) (ev * evRange.last).roundToInt() else (-ev * evRange.first).roundToInt()
        controller.setExposure(idx)
    }

    // The newest photo on the roll, so the gallery button has a picture from the start.
    LaunchedEffect(Unit) {
        val latest = withContext(Dispatchers.IO) { runCatching { PhotoStore.list(context).firstOrNull() }.getOrNull() } ?: return@LaunchedEffect
        if (lastUri == null) {
            lastUri = latest.uri
            thumb = withContext(Dispatchers.IO) { runCatching { context.contentResolver.loadThumbnail(latest.uri, Size(320, 320), null) }.getOrNull() }
        }
    }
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
                val uri = controller.capture(
                    dateOn, aspect, frame, Prefs.settings(context).watermarkSpec,
                    location = if (Prefs.geotag(context)) com.aiyu.retrocam.core.camera.LastLocation.get(context) else null,
                )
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

    Box(Modifier.fillMaxSize().retroBackground()) {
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
                        .padding(horizontal = 8.dp) // before aspectRatio: the picture keeps the capture's shape
                        .aspectRatio(shape)
                        .sharedBoundsOrSelf(SharedKeys.LENS, Chrome.PictureShape)
                        .clip(Chrome.PictureShape),
                ) {
                    run {
                        Viewfinder(
                            previewView, faces, busy, dateOn, grid, countdown, zoom, zoomRange,
                            focus = FocusState(tap, locked, ev, evRange.first != evRange.last),
                            onSwipe = { d -> pick((index + d).coerceIn(0, filters.lastIndex)) },
                            onTap = { p ->
                                // A new point starts over: unlocked, metered exposure.
                                locked = false; ev = 0f; focusTouch++
                                controller.focus(previewView.meteringPointFactory.createPoint(p.x, p.y))
                                haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                                tap = p
                            },
                            onLongPress = { p ->
                                ev = 0f; focusTouch++
                                controller.focus(previewView.meteringPointFactory.createPoint(p.x, p.y), lock = true)
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                tap = p; locked = true
                            },
                            onLock = {
                                val p = tap ?: return@Viewfinder
                                locked = !locked; focusTouch++
                                haptics.performHapticFeedback(HapticFeedbackType.ToggleOn)
                                if (locked) controller.focus(previewView.meteringPointFactory.createPoint(p.x, p.y), lock = true)
                                else controller.unlockFocus()
                            },
                            onEv = { ev = (ev + it).coerceIn(-1f, 1f); focusTouch++ },
                            onZoom = { zoom = it },
                        )
                        CameraName(filters, index)
                        androidx.compose.animation.AnimatedVisibility(
                            dial, Modifier.align(Alignment.BottomCenter),
                            enter = fadeIn() + slideInVertically { it / 3 }, exit = fadeOut() + slideOutVertically { it / 3 },
                        ) { ZoomDial(zoom, zoomRange, zoomStops) }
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
                        else if (zoomStops.size > 1) ZoomStops(
                            zoomStops, zoom, iconAngle,
                            onPick = { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); zoom = it },
                            modifier = Modifier.zoomDialGesture(zoom, zoomRange, zoomStops,
                                onOpen = { dial = it; if (it) { tap = null; locked = false; haptics.performHapticFeedback(HapticFeedbackType.LongPress) } },
                                onTick = { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick) },
                                onZoom = { zoom = it }),
                        )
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
                LastPhoto(thumb, enabled = true, modifier = Modifier.sharedHome(printHome).rotate(iconAngle)) {
                    onOpenPhoto(lastUri?.let { runCatching { android.content.ContentUris.parseId(it) }.getOrNull() })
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
                    MoreItem(Icons.Rounded.Settings, stringResource(R.string.settings_title), null, false) { more = false; onOpenSettings() },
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
    previewView: PreviewView, faces: List<FaceBox>, busy: Boolean, dateOn: Boolean, grid: Boolean, countdown: Int,
    zoom: Float, zoomRange: ClosedFloatingPointRange<Float>, focus: FocusState,
    onSwipe: (Int) -> Unit, onTap: (Offset) -> Unit, onLongPress: (Offset) -> Unit, onLock: () -> Unit,
    onEv: (Float) -> Unit, onZoom: (Float) -> Unit,
) {
    val current by androidx.compose.runtime.rememberUpdatedState(zoom)
    Box(Modifier.fillMaxSize()) {
        AndroidView({ previewView }, Modifier.fillMaxSize())
        if (grid) ThirdsGrid()
        Overlays(faces, busy)
        if (dateOn) {
            Text(
                DateStamp.format(LocalDate.now()),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                color = Color(DateStamp.COLOR),
                modifier = Modifier.align(Alignment.BottomEnd).padding(14.dp),
            )
        }
        // One gesture handler: tap focuses, long press locks focus and exposure, a vertical drag while the focus box
        // shows sets brightness, pinch zooms, a sideways swipe changes camera.
        val swipe by rememberUpdatedState(onSwipe)
        val tapUp by rememberUpdatedState(onTap)
        val hold by rememberUpdatedState(onLongPress)
        val brighten by rememberUpdatedState(onEv)
        val zoomTo by rememberUpdatedState(onZoom)
        val focusShown by rememberUpdatedState(focus.point != null && focus.evEnabled)
        Box(
            Modifier.fillMaxSize().pointerInput(zoomRange) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val slop = viewConfiguration.touchSlop
                    var panX = 0f
                    var panY = 0f
                    var travel = 0f
                    var pinched = false
                    var evDrag = false
                    fun handle(event: androidx.compose.ui.input.pointer.PointerEvent) {
                        if (event.changes.count { it.pressed } >= 2) {
                            pinched = true
                            val z = event.calculateZoom()
                            if (z != 1f) zoomTo((current * z).coerceIn(zoomRange.start, zoomRange.endInclusive))
                        } else if (!pinched) {
                            val pan = event.calculatePan()
                            panX += pan.x
                            panY += pan.y
                            travel += pan.getDistance()
                            if (!evDrag && focusShown && travel > slop && abs(panY) > abs(panX)) evDrag = true
                            if (evDrag) brighten(-pan.y / (size.height * 0.6f)) // up = brighter, 60 % of the height = full range
                        }
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                    }
                    // Still for the long-press timeout: lock. Moving or lifting first: an ordinary gesture.
                    val early = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                        var first: androidx.compose.ui.input.pointer.PointerEvent? = null
                        while (first == null) {
                            val event = awaitPointerEvent()
                            handle(event)
                            if (event.changes.none { it.pressed } || pinched || travel > slop) first = event
                        }
                        first
                    }
                    val long = early == null
                    if (long) hold(down.position)
                    var pressed = early?.changes?.any { it.pressed } ?: true
                    while (pressed) {
                        val event = awaitPointerEvent()
                        handle(event)
                        pressed = event.changes.any { it.pressed }
                    }
                    if (!pinched && !long && !evDrag) when {
                        abs(panX) > 56.dp.toPx() -> swipe(if (panX < 0) 1 else -1) // swipe left: next camera
                        travel < slop -> tapUp(down.position)
                    }
                }
            },
        )
        FocusOverlay(focus, onLock, onEv)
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
        // The landing page's wordmark: the same brand on every screen.
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { WordmarkSmall(stringResource(R.string.brand)) }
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
private fun Overlays(faces: List<FaceBox>, busy: Boolean) {
    val accent = MaterialTheme.colorScheme.primary
    BoxWithConstraints(Modifier.fillMaxSize()) {
        faces.forEach { f ->
            Box(
                Modifier.offset(maxWidth * f.left, maxHeight * f.top)
                    .size(maxWidth * (f.right - f.left), maxHeight * (f.bottom - f.top))
                    .border(if (busy) 2.dp else 1.5.dp, accent, RoundedCornerShape(2.dp)),
            )
        }
    }
}

@Composable
private fun LastPhoto(thumb: Bitmap?, enabled: Boolean, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    val desc = stringResource(R.string.last_photo)
    Box(
        modifier
            .size(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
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

/** Where focus was set, whether AE/AF is locked, and the brightness slider (-1..1). */
@androidx.compose.runtime.Immutable
private data class FocusState(val point: Offset?, val locked: Boolean, val ev: Float, val evEnabled: Boolean)

/**
 * The focus box at the tapped point with a lock above a brightness slider beside it (the slider moves to the left
 * near the right edge). An "AE/AF LOCK" label shows at the top while locked.
 */
@Composable
private fun FocusOverlay(focus: FocusState, onLock: () -> Unit, onEv: (Float) -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    var last by remember { mutableStateOf(Offset.Zero) }
    focus.point?.let { last = it }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        AnimatedVisibility(focus.locked, Modifier.align(Alignment.TopCenter).padding(top = 12.dp), enter = fadeIn(), exit = fadeOut()) {
            Text(
                stringResource(R.string.focus_locked),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.background(accent, RoundedCornerShape(6.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        AnimatedVisibility(focus.point != null, enter = fadeIn() + scaleIn(initialScale = 1.3f), exit = fadeOut()) {
            val density = LocalDensity.current
            val box = 76.dp
            val railH = 152.dp
            val px = with(density) { last.x.toDp() }
            val py = with(density) { last.y.toDp() }
            val left = (px - box / 2).coerceIn(0.dp, maxWidth - box)
            val top = (py - box / 2).coerceIn(0.dp, maxHeight - box)
            val railOnLeft = left + box + 64.dp > maxWidth
            val railX = if (railOnLeft) left - 52.dp else left + box + 4.dp
            val railY = (top + box / 2 - railH / 2 - 24.dp).coerceIn(0.dp, (maxHeight - railH - 48.dp).coerceAtLeast(0.dp))
            Box(Modifier.fillMaxSize()) {
                Canvas(Modifier.offset(left, top).size(box)) {
                    val w = 1.5.dp.toPx()
                    val arm = size.minDimension * 0.28f
                    val color = accent
                    for ((cx, cy) in listOf(0f to 0f, size.width to 0f, 0f to size.height, size.width to size.height)) {
                        val dx = if (cx == 0f) arm else -arm
                        val dy = if (cy == 0f) arm else -arm
                        drawLine(color, GOffset(cx, cy), GOffset(cx + dx, cy), w)
                        drawLine(color, GOffset(cx, cy), GOffset(cx, cy + dy), w)
                    }
                }
                Column(Modifier.offset(railX, railY).width(48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(onLock, Modifier.size(48.dp)) {
                        Icon(
                            if (focus.locked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                            stringResource(if (focus.locked) R.string.focus_unlock else R.string.focus_lock),
                            tint = accent,
                        )
                    }
                    if (focus.evEnabled) EvRail(focus.ev, railH, accent, onEv)
                }
            }
        }
    }
}

/** Vertical line with a sun on it: drag up for brighter. Also adjustable with accessibility actions. */
@Composable
private fun EvRail(ev: Float, height: androidx.compose.ui.unit.Dp, accent: Color, onEv: (Float) -> Unit) {
    val desc = stringResource(R.string.brightness)
    val change by rememberUpdatedState(onEv)
    Box(
        Modifier.width(48.dp).height(height)
            .pointerInput(Unit) {
                detectVerticalDragGestures { change2, dy -> change2.consume(); change(-dy / (size.height * 0.5f)) }
            }
            .semantics {
                contentDescription = desc
                progressBarRangeInfo = androidx.compose.ui.semantics.ProgressBarRangeInfo(ev, -1f..1f)
                setProgress { change(it - ev); true }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val x = size.width / 2
            val thumbY = size.height / 2 - ev * (size.height / 2 - 14.dp.toPx())
            val gap = 14.dp.toPx()
            val w = 1.5.dp.toPx()
            if (thumbY - gap > 0f) drawLine(accent, GOffset(x, 0f), GOffset(x, thumbY - gap), w)
            if (thumbY + gap < size.height) drawLine(accent, GOffset(x, thumbY + gap), GOffset(x, size.height), w)
        }
        val offset = (height / 2 - 14.dp) * -ev
        Icon(
            Icons.Rounded.LightMode, null, tint = accent,
            modifier = Modifier.align(Alignment.Center).offset(y = offset).size(22.dp),
        )
    }
}

/**
 * Hold or slide on the zoom stops to open the dial (like a phone camera): sliding left zooms in, right zooms out,
 * on a log scale across the whole range in about 90 % of the screen width; a tick at each stop; lifting closes it.
 * Taps still go to the stops. Runs in the Initial pass so the stop under the finger never sees a drag as a click.
 */
private fun Modifier.zoomDialGesture(
    zoom: Float, range: ClosedFloatingPointRange<Float>, stops: List<Float>,
    onOpen: (Boolean) -> Unit, onTick: () -> Unit, onZoom: (Float) -> Unit,
): Modifier = composed {
    val current by rememberUpdatedState(zoom)
    val open by rememberUpdatedState(onOpen)
    val tick by rememberUpdatedState(onTick)
    val set by rememberUpdatedState(onZoom)
    val screen = with(LocalDensity.current) { androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp.toPx() }
    pointerInput(range, stops) {
        val lnSpan = kotlin.math.ln(range.endInclusive / range.start).coerceAtLeast(0.01f)
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var travel = 0f
            withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis / 2) {
                var done = false
                while (!done) {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    val c = e.changes.first()
                    travel += kotlin.math.abs(c.position.x - c.previousPosition.x)
                    if (!c.pressed || travel > viewConfiguration.touchSlop) done = true
                }
                true
            }
            val pressed = currentEvent.changes.any { it.pressed }
            if (!pressed) return@awaitEachGesture // a tap: the stop handles it
            open(true)
            var ln = kotlin.math.ln(current)
            while (true) {
                val e = awaitPointerEvent(PointerEventPass.Initial)
                val c = e.changes.first()
                if (!c.pressed) { c.consume(); break }
                val dx = c.position.x - c.previousPosition.x
                c.consume()
                if (dx != 0f) {
                    val before = kotlin.math.exp(ln)
                    ln = (ln - dx / (screen * 0.9f) * lnSpan).coerceIn(kotlin.math.ln(range.start), kotlin.math.ln(range.endInclusive))
                    val after = kotlin.math.exp(ln)
                    if (stops.any { (before - it) * (after - it) < 0f }) tick()
                    set(after)
                }
            }
            open(false)
        }
    }
}

/**
 * The zoom dial: an arc of ticks on a log scale with the stops labelled, turning under a fixed amber mark that shows
 * the exact ratio.
 */
@Composable
private fun ZoomDial(zoom: Float, range: ClosedFloatingPointRange<Float>, stops: List<Float>) {
    val accent = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onSurface
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelLarge.copy(color = ink, fontWeight = FontWeight.Bold)
    val nowStyle = MaterialTheme.typography.titleMedium.copy(color = accent, fontWeight = FontWeight.Bold)
    val majors = remember(range, stops) {
        (stops + listOf(1f, 2f, 3f, 5f, 10f, 20f, range.endInclusive)).filter { it in range }.map { (it * 10).roundToInt() / 10f }.distinct()
    }
    Canvas(
        Modifier.fillMaxWidth().height(176.dp)
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))))
            .semantics { contentDescription = zoomLabel(zoom) },
    ) {
        val r = size.width * 0.78f
        val center = GOffset(size.width / 2f, 34.dp.toPx() + r)
        val lnMin = kotlin.math.ln(range.start)
        val lnMax = kotlin.math.ln(range.endInclusive)
        val degPerLn = (110f / (lnMax - lnMin).coerceAtLeast(0.5f)).coerceAtMost(80f)
        val lnZoom = kotlin.math.ln(zoom)
        fun at(ln: Float, inset: Float): GOffset {
            val a = Math.toRadians((-90f + (ln - lnZoom) * degPerLn).toDouble())
            return GOffset(center.x + (r - inset) * kotlin.math.cos(a).toFloat(), center.y + (r - inset) * kotlin.math.sin(a).toFloat())
        }
        drawCircle(ink.copy(alpha = 0.25f), r, center, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
        var ln = lnMin
        while (ln <= lnMax + 1e-4f) {
            drawLine(ink.copy(alpha = 0.55f), at(ln, 0f), at(ln, 7.dp.toPx()), 1.dp.toPx())
            ln += 0.035f
        }
        majors.forEach { v ->
            val l = kotlin.math.ln(v)
            drawLine(ink, at(l, 0f), at(l, 13.dp.toPx()), 1.5.dp.toPx())
            if (kotlin.math.abs((l - lnZoom) * degPerLn) > 5f) {
                val t = measurer.measure(zoomLabel(v).removeSuffix("×").removePrefix("0"), labelStyle)
                val p = at(l, 28.dp.toPx())
                drawText(t, topLeft = GOffset(p.x - t.size.width / 2f, p.y - t.size.height / 2f))
            }
        }
        // Fixed mark at the top: the current zoom.
        drawLine(accent, at(lnZoom, -4.dp.toPx()), at(lnZoom, 16.dp.toPx()), 2.5.dp.toPx())
        val now = measurer.measure(zoomLabel(zoom), nowStyle)
        drawText(now, topLeft = GOffset(size.width / 2f - now.size.width / 2f, 34.dp.toPx() + 20.dp.toPx()))
    }
}

