package com.aiyu.retrocam.gallery

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.aiyu.retrocam.R
import com.aiyu.retrocam.core.gallery.Photo
import com.aiyu.retrocam.core.gallery.PhotoStore
import com.aiyu.retrocam.ui.Chrome
import com.aiyu.retrocam.ui.LabelledAction
import com.aiyu.retrocam.ui.Panel
import com.aiyu.retrocam.ui.RetroTopBar
import com.aiyu.retrocam.ui.RoundIcon
import com.aiyu.retrocam.ui.retroBackground
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Date
import java.util.Locale

/** The app's photos, reloaded each time the screen comes back (after a capture, an edit or a delete elsewhere). */
class PhotoList(val photos: State<List<Photo>?>, val refresh: () -> Unit)

@Composable
fun rememberPhotoList(): PhotoList {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { mutableStateOf<List<Photo>?>(null) }
    val refresh = remember { { scope.launch { state.value = withContext(Dispatchers.IO) { PhotoStore.list(context) } }; Unit } }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh() }
    return remember { PhotoList(state, refresh) }
}

/** A thumbnail from MediaStore's cache, [px] on the long side. */
@Composable
fun rememberThumbnail(uri: Uri, px: Int): State<ImageBitmap?> {
    val context = LocalContext.current
    return produceState<ImageBitmap?>(null, uri, px) {
        value = withContext(Dispatchers.IO) {
            runCatching { context.contentResolver.loadThumbnail(uri, Size(px, px), null).asImageBitmap() }.getOrNull()
        }
    }
}

/** Every photo RetroCam took, newest first, under day headings. */
@Composable
fun GalleryScreen(onBack: () -> Unit, onOpen: (Photo) -> Unit) {
    val list = rememberPhotoList()
    val photos = list.photos.value
    val brand = stringResource(R.string.brand)
    Column(Modifier.fillMaxSize().retroBackground().safeDrawingPadding()) {
        RetroTopBar(
            brand, stringResource(R.string.gallery_title),
            subtitle = photos?.let { pluralStringResource(R.plurals.gallery_count, it.size, it.size) },
            navigation = { RoundIcon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), onBack) },
        )
        when {
            photos == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
            photos.isEmpty() -> EmptyRoll(onBack)
            else -> {
                val today = stringResource(R.string.today)
                val yesterday = stringResource(R.string.yesterday)
                val groups = remember(photos) { photos.groupBy { dayLabel(it.takenAt, today, yesterday) } }
                LazyVerticalGrid(
                    GridCells.Adaptive(104.dp),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    groups.forEach { (day, items) ->
                        item(key = "day-$day", span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                day, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 6.dp),
                            )
                        }
                        items(items, key = { it.id }) { p -> Tile(p) { onOpen(p) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun Tile(photo: Photo, onClick: () -> Unit) {
    val thumb by rememberThumbnail(photo.uri, 320)
    val desc = stringResource(R.string.photo_from, timeLabel(photo.takenAt))
    Box(
        Modifier.aspectRatio(1f).clip(Chrome.TileShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick).semantics { contentDescription = desc },
    ) {
        thumb?.let { Image(it, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) }
    }
}

@Composable
private fun EmptyRoll(onCamera: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(72.dp).background(MaterialTheme.colorScheme.primary, androidx.compose.foundation.shape.CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PhotoCamera, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(stringResource(R.string.gallery_empty_title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.gallery_empty_body), style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(onCamera) {
            Icon(Icons.Rounded.CameraAlt, null)
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.open_camera))
        }
    }
}

/**
 * One photo at a time, swipe for the next. Tap hides the controls, pinch or double-tap zooms. Share, edit, delete
 * and details sit on a panel at the bottom.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewerScreen(photoId: Long, onBack: () -> Unit, onGrid: () -> Unit, onEdit: (Photo) -> Unit) {
    val context = LocalContext.current
    val list = rememberPhotoList()
    val photos = list.photos.value
    if (photos == null) {
        Box(Modifier.fillMaxSize().retroBackground(), contentAlignment = Alignment.Center) { LoadingIndicator() }
        return
    }
    if (photos.isEmpty()) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val start = remember { photos.indexOfFirst { it.id == photoId }.coerceAtLeast(0) }
    val pager = rememberPagerState(initialPage = start) { photos.size }
    val current = photos[pager.currentPage.coerceIn(0, photos.lastIndex)]
    var chrome by remember { mutableStateOf(true) }
    var confirmDelete by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf(false) }
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        if (it.resultCode == Activity.RESULT_OK) list.refresh()
    }
    val brand = stringResource(R.string.brand)

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLowest)) {
        HorizontalPager(pager, Modifier.fillMaxSize(), key = { photos[it].id }) { page ->
            ZoomableImage(photos[page], onTap = { chrome = !chrome })
        }
        AnimatedVisibility(chrome, Modifier.align(Alignment.TopCenter), enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxWidth().retroBackground().statusBarsPadding()) {
                RetroTopBar(
                    brand, dayLabel(current.takenAt, stringResource(R.string.today), stringResource(R.string.yesterday)),
                    subtitle = stringResource(R.string.photo_n_of, pager.currentPage + 1, photos.size),
                    navigation = { RoundIcon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back), onBack) },
                ) {
                    RoundIcon(Icons.Rounded.GridView, stringResource(R.string.all_photos), onGrid)
                }
            }
        }
        AnimatedVisibility(chrome, Modifier.align(Alignment.BottomCenter), enter = fadeIn(), exit = fadeOut()) {
            Panel(Modifier.navigationBarsPadding().padding(16.dp).fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    LabelledAction(Icons.Rounded.Share, stringResource(R.string.share), { share(context, current.uri) })
                    LabelledAction(Icons.Rounded.Tune, stringResource(R.string.edit), { onEdit(current) })
                    LabelledAction(Icons.Rounded.Info, stringResource(R.string.info), { info = true })
                    LabelledAction(Icons.Rounded.Delete, stringResource(R.string.delete), { confirmDelete = true })
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_title)) },
            text = { Text(stringResource(R.string.delete_body)) },
            confirmButton = {
                TextButton({
                    confirmDelete = false
                    val target = current
                    if (PhotoStore.delete(context, target.uri)) list.refresh()
                    else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        // A photo from an earlier install: MediaStore asks the user itself.
                        val request = MediaStore.createDeleteRequest(context.contentResolver, listOf(target.uri))
                        consent.launch(IntentSenderRequest.Builder(request.intentSender).build())
                    }
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton({ confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (info) {
        ModalBottomSheet(onDismissRequest = { info = false }, containerColor = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(stringResource(R.string.info), style = MaterialTheme.typography.titleLarge)
                InfoRow(stringResource(R.string.info_taken), DateFormat.getDateTimeInstance(DateFormat.LONG, DateFormat.SHORT).format(Date(current.takenAt)))
                InfoRow(stringResource(R.string.info_resolution), "${current.width} × ${current.height} · %.1f MP".format(Locale.getDefault(), current.width * current.height / 1e6))
                InfoRow(stringResource(R.string.info_size), "%.1f MB".format(Locale.getDefault(), current.bytes / 1_048_576.0))
                InfoRow(stringResource(R.string.info_name), current.name)
                InfoRow(stringResource(R.string.info_folder), "Pictures/RetroCam")
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

/** The photo fitted to the screen; pinch or double-tap to zoom, drag while zoomed. At 1x drags go to the pager. */
@Composable
private fun ZoomableImage(photo: Photo, onTap: () -> Unit) {
    val image by rememberThumbnail(photo.uri, 2560)
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier.fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { p ->
                        if (scale > 1f) { scale = 1f; offset = Offset.Zero }
                        else { scale = 2.5f; offset = (Offset(size.width / 2f, size.height / 2f) - p) * 1.5f }
                    },
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pinch = event.changes.count { it.pressed } >= 2
                        if (pinch || scale > 1f) {
                            scale = (scale * event.calculateZoom()).coerceIn(1f, 6f)
                            val max = Offset(size.width * (scale - 1f) / 2f, size.height * (scale - 1f) / 2f)
                            val next = offset + event.calculatePan()
                            offset = if (scale == 1f) Offset.Zero else Offset(next.x.coerceIn(-max.x, max.x), next.y.coerceIn(-max.y, max.y))
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val bmp = image
        if (bmp == null) LoadingIndicator()
        else Image(
            bmp, stringResource(R.string.photo_from, timeLabel(photo.takenAt)),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y
            },
        )
    }
}

fun share(context: Context, uri: Uri) {
    val send = Intent(Intent.ACTION_SEND).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, null))
}

private fun dayLabel(millis: Long, today: String, yesterday: String): String {
    val day = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()
    val now = LocalDate.now()
    return when (day) {
        now -> today
        now.minusDays(1) -> yesterday
        else -> day.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    }
}

private fun timeLabel(millis: Long): String = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(millis))
