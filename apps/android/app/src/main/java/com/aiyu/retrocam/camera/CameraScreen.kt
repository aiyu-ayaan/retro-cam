package com.aiyu.retrocam.camera

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.util.Size
import androidx.activity.compose.LocalActivity
import androidx.camera.core.ImageCapture
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.aiyu.retrocam.core.camera.FaceBox
import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.compose.animation.core.animateFloatAsState
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aiyu.retrocam.R
import com.aiyu.retrocam.SharedKeys
import com.aiyu.retrocam.core.camera.CameraController
import com.aiyu.retrocam.core.camera.DateStamp
import com.aiyu.retrocam.filter.Filter
import com.aiyu.retrocam.ui.motion.rememberReducedMotion
import com.aiyu.retrocam.ui.motion.sharedBoundsOrSelf
import com.aiyu.retrocam.ui.retro.BatteryGlyph
import com.aiyu.retrocam.ui.retro.ChromeShutter
import com.aiyu.retrocam.ui.retro.DigicamColors
import com.aiyu.retrocam.ui.retro.Engraved
import com.aiyu.retrocam.ui.retro.EngravedStyle
import com.aiyu.retrocam.ui.retro.FocusBrackets
import com.aiyu.retrocam.ui.retro.LcdBezel
import com.aiyu.retrocam.ui.retro.LcdStyle
import com.aiyu.retrocam.ui.retro.Led
import com.aiyu.retrocam.ui.retro.ModeDial
import com.aiyu.retrocam.ui.retro.RubberButton
import com.aiyu.retrocam.ui.retro.brushedMetal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * The back of a 2000s CCD pocket camera (docs/06): brushed-silver body, brand plate with the status LED, the rear
 * LCD showing the live filtered picture with its on-screen display, rubber keys, a mode dial to choose the camera
 * (each look is a camera), and a chrome shutter release.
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
    var shotsLeft by remember { mutableIntStateOf(shotsLeft()) }
    var zoomStops by remember { mutableStateOf(listOf(1f)) }
    var zoom by rememberSaveable(front) { mutableFloatStateOf(1f) }
    var tap by remember { mutableStateOf<Offset?>(null) }
    val battery = remember { batteryPercent(context) }
    val flashOverlay = remember { Animatable(0f) }

    LightStatusBar()

    val controller = remember { CameraController(context, filter) }
    DisposableEffect(controller) { onDispose { controller.release() } }
    val faces by controller.faces.collectAsState()
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE // TextureView: clips to the LCD glass
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val cameraFailed = stringResource(R.string.camera_failed)
    LaunchedEffect(front) {
        runCatching {
            hasFront = controller.hasFrontCamera()
            controller.bind(owner, previewView.surfaceProvider, front)
            zoomStops = controller.zoomStops()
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
                shotsLeft = shotsLeft()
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

    Box(Modifier.fillMaxSize().brushedMetal()) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BrandPlate(filter, busy, onChoose = { picker = true })
            LcdBezel(
                Modifier
                    .weight(1f, fill = false)
                    .aspectRatio(3f / 4f)
                    .sharedBoundsOrSelf(SharedKeys.LENS, RoundedCornerShape(18.dp)),
            ) {
                AndroidView({ previewView }, Modifier.fillMaxSize())
                Osd(filter, flash, front, dateOn, battery, shotsLeft, busy, zoom, faces, tap)
                // Tap to focus and meter there, like half-pressing on a spot.
                Box(
                    Modifier.fillMaxSize().pointerInput(Unit) {
                        detectTapGestures { p ->
                            controller.focus(previewView.meteringPointFactory.createPoint(p.x, p.y))
                            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                            tap = p
                        }
                    },
                )
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = flashOverlay.value }.background(Color.White))
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                val (flashIcon, flashLabel) = flashIcon(flash)
                // shortcut: no flash on the front camera until the screen flash lands (Phase 3 TODO).
                RubberButton(stringResource(R.string.key_flash), { flash = nextFlash(flash) }, description = stringResource(flashLabel), enabled = !front) {
                    KeyIcon(flashIcon)
                }
                RubberButton(stringResource(R.string.key_date), { dateOn = !dateOn }, description = stringResource(R.string.date_stamp) + if (dateOn) ", on" else ", off", active = dateOn) {
                    KeyIcon(Icons.Rounded.CalendarToday, if (dateOn) DigicamColors.ledBusy else DigicamColors.rubberLabel)
                }
                if (zoomStops.size > 1) {
                    RubberButton(
                        stringResource(R.string.key_zoom),
                        { zoom = zoomStops[(zoomStops.indexOf(zoom) + 1) % zoomStops.size] },
                        description = stringResource(R.string.zoom_description, zoomLabel(zoom)),
                    ) {
                        Text(zoomLabel(zoom), style = LcdStyle.copy(fontSize = 13.sp), color = DigicamColors.rubberLabel)
                    }
                }
                RubberButton(stringResource(R.string.key_menu), { picker = true }, description = stringResource(R.string.choose_camera)) {
                    KeyIcon(Icons.Rounded.Menu)
                }
            }
            Spacer(Modifier.height(6.dp))
            ModeDial(filters.map { it.stock.name }, index, onSelect = ::pick, onTick = { haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) })
            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RubberButton(
                    stringResource(R.string.key_play), {
                        lastUri?.let { context.startActivity(Intent(Intent.ACTION_VIEW, it).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)) }
                    },
                    description = stringResource(R.string.last_photo), enabled = lastUri != null, keySize = 52.dp,
                ) {
                    AnimatedContent(thumb, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "thumb") { t ->
                        if (t != null) Image(t.asImageBitmap(), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        else KeyIcon(Icons.Rounded.PlayArrow)
                    }
                }
                ChromeShutter(::shoot, busy, stringResource(R.string.shutter))
                FlipKey(hasFront, onFlip = { front = !front })
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 140.dp))
    }

    if (picker) CameraPicker(filters, index, onPick = { pick(it); picker = false }, onDismiss = { picker = false })
}

/** Top plate: status LED, engraved brand, and the current camera's model name (tap to choose another). */
@Composable
private fun BrandPlate(filter: Filter, busy: Boolean, onChoose: () -> Unit) {
    val choose = stringResource(R.string.choose_camera)
    Row(
        Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Led(busy)
        Spacer(Modifier.width(10.dp))
        Engraved("RETROCAM", style = EngravedStyle.copy(fontSize = 13.sp, letterSpacing = 3.sp), modifier = Modifier.clearAndSetSemantics {})
        Spacer(Modifier.weight(1f).width(12.dp))
        AnimatedContent(filter.stock.name, Modifier.padding(end = 2.dp), transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(120)) }, label = "model") { name ->
            Box(
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onChoose)
                    .semantics { contentDescription = "$name. $choose" }
                    .border(1.dp, DigicamColors.engraved.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Engraved(name.uppercase(), style = EngravedStyle.copy(fontSize = 10.sp, letterSpacing = 1.sp))
            }
        }
    }
}

/** On-screen display over the live picture, white mono text with a drop shadow like a real camera LCD. */
@Composable
private fun Osd(
    filter: Filter, flash: Int, front: Boolean, dateOn: Boolean, battery: Int, shots: Int, busy: Boolean,
    zoom: Float, faces: List<FaceBox>, tap: Offset?,
) {
    val shadow = LcdStyle.copy(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, blurRadius = 4f))
    // Face frames sit on the picture itself, so they are laid out on the full LCD, not inside the OSD padding.
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        faces.forEach { f ->
            FaceFrame(maxWidth * f.left, maxHeight * f.top, maxWidth * (f.right - f.left), maxHeight * (f.bottom - f.top), busy)
        }
        tap?.let { p ->
            with(density) { FocusBrackets(Modifier.offset(p.x.toDp() - 40.dp, p.y.toDp() - 30.dp).size(80.dp, 60.dp), DigicamColors.ledReady) }
        }
    }
    Box(Modifier.fillMaxSize().padding(10.dp)) {
        Row(Modifier.align(Alignment.TopStart), verticalAlignment = Alignment.CenterVertically) {
            Text("P", style = shadow, color = DigicamColors.lcdText, modifier = Modifier.border(1.5.dp, DigicamColors.lcdText, RoundedCornerShape(3.dp)).padding(horizontal = 5.dp))
            Spacer(Modifier.width(8.dp))
            Text(filter.stock.name.uppercase(), style = shadow, color = DigicamColors.lcdText)
            if (zoom != 1f) {
                Spacer(Modifier.width(8.dp))
                Text(zoomLabel(zoom), style = shadow, color = DigicamColors.lcdText)
            }
        }
        Row(Modifier.align(Alignment.TopEnd), verticalAlignment = Alignment.CenterVertically) {
            Text("[%04d]".format(shots), style = shadow, color = DigicamColors.lcdText, modifier = Modifier.semantics { contentDescription = "$shots shots left" })
            Spacer(Modifier.width(8.dp))
            BatteryGlyph(battery)
        }
        if (faces.isEmpty() && tap == null) {
            FocusBrackets(Modifier.align(Alignment.Center), if (busy) DigicamColors.ledReady else DigicamColors.focus)
        }
        Row(Modifier.align(Alignment.BottomStart), verticalAlignment = Alignment.CenterVertically) {
            Icon(flashIcon(flash).first, null, tint = DigicamColors.lcdText, modifier = Modifier.size(16.dp))
            Text(
                when { front -> "—"; flash == ImageCapture.FLASH_MODE_AUTO -> "AUTO"; flash == ImageCapture.FLASH_MODE_ON -> "ON"; else -> "OFF" },
                style = shadow, color = DigicamColors.lcdText,
            )
        }
        if (dateOn) {
            Text(
                DateStamp.format(LocalDate.now()),
                style = shadow.copy(fontSize = 16.sp), color = Color(DateStamp.COLOR),
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }
}

/** A digicam face-detection frame: thin white box, green once the shutter is pressed. */
@Composable
private fun FaceFrame(x: Dp, y: Dp, w: Dp, h: Dp, locked: Boolean) {
    Box(
        Modifier.offset(x, y).size(w, h)
            .border(2.dp, if (locked) DigicamColors.ledReady else DigicamColors.focus, RoundedCornerShape(2.dp)),
    )
}

private fun zoomLabel(zoom: Float) = if (zoom % 1f == 0f) "${zoom.toInt()}×" else "%.1f×".format(zoom)

@Composable
private fun KeyIcon(icon: ImageVector, tint: Color = DigicamColors.rubberLabel) =
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))

@Composable
private fun FlipKey(enabled: Boolean, onFlip: () -> Unit) {
    var turns by remember { mutableIntStateOf(0) }
    val angle by animateFloatAsState(turns * 180f, androidx.compose.material3.MaterialTheme.motionScheme.defaultSpatialSpec(), label = "flip")
    RubberButton(stringResource(R.string.key_swap), { turns++; onFlip() }, description = stringResource(R.string.flip_camera), enabled = enabled, keySize = 52.dp) {
        Icon(Icons.Rounded.Cameraswitch, null, tint = DigicamColors.rubberLabel, modifier = Modifier.size(24.dp).rotate(angle))
    }
}

/** The body is light metal: dark status-bar icons while the camera is open, restored when leaving. */
@Composable
private fun LightStatusBar() {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    DisposableEffect(window) {
        val controller = WindowCompat.getInsetsController(window, view)
        val before = controller.isAppearanceLightStatusBars to controller.isAppearanceLightNavigationBars
        controller.isAppearanceLightStatusBars = true
        controller.isAppearanceLightNavigationBars = true
        onDispose {
            controller.isAppearanceLightStatusBars = before.first
            controller.isAppearanceLightNavigationBars = before.second
        }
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

/** Shots left, like the digicam counter: free space over ~8 MB per full-size JPEG 100. */
private fun shotsLeft(): Int =
    (StatFs(Environment.getExternalStorageDirectory().path).availableBytes / (8L * 1024 * 1024)).toInt().coerceIn(0, 9999)

private fun batteryPercent(context: Context): Int =
    (context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
