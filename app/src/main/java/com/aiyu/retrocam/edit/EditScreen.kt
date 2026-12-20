package com.aiyu.retrocam.edit

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Rotate90DegreesCcw
import androidx.compose.material.icons.rounded.Rotate90DegreesCw
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Vignette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aiyu.retrocam.R
import com.aiyu.retrocam.core.edit.Adjust
import com.aiyu.retrocam.core.edit.Crop
import com.aiyu.retrocam.core.edit.Edit
import com.aiyu.retrocam.core.edit.PhotoEditor
import com.aiyu.retrocam.filter.Filter
import com.aiyu.retrocam.ui.Chrome
import com.aiyu.retrocam.ui.Panel
import com.aiyu.retrocam.ui.RetroTopBar
import com.aiyu.retrocam.ui.RoundIcon
import com.aiyu.retrocam.ui.retroBackground
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** One adjustment slider: label, icon, range (signed -1..1 or 0..1) and where it lives in [Adjust]. */
private enum class Tool(@StringRes val label: Int, val icon: ImageVector, val signed: Boolean, val get: (Adjust) -> Float, val set: (Adjust, Float) -> Adjust) {
    EXPOSURE(R.string.adj_exposure, Icons.Rounded.Exposure, true, { it.exposure }, { a, v -> a.copy(exposure = v) }),
    CONTRAST(R.string.adj_contrast, Icons.Rounded.Contrast, true, { it.contrast }, { a, v -> a.copy(contrast = v) }),
    SATURATION(R.string.adj_saturation, Icons.Rounded.Palette, true, { it.saturation }, { a, v -> a.copy(saturation = v) }),
    WARMTH(R.string.adj_warmth, Icons.Rounded.Thermostat, true, { it.warmth }, { a, v -> a.copy(warmth = v) }),
    TINT(R.string.adj_tint, Icons.Rounded.ColorLens, true, { it.tint }, { a, v -> a.copy(tint = v) }),
    FADE(R.string.adj_fade, Icons.Rounded.Gradient, false, { it.fade }, { a, v -> a.copy(fade = v) }),
    GLOW(R.string.adj_glow, Icons.Rounded.AutoAwesome, false, { it.glow }, { a, v -> a.copy(glow = v) }),
    SHARPNESS(R.string.adj_sharpness, Icons.Rounded.BlurOn, true, { it.sharpness }, { a, v -> a.copy(sharpness = v) }),
    GRAIN(R.string.adj_grain, Icons.Rounded.Grain, false, { it.grain }, { a, v -> a.copy(grain = v) }),
    VIGNETTE(R.string.adj_vignette, Icons.Rounded.Vignette, false, { it.vignette }, { a, v -> a.copy(vignette = v) }),
    LEAK(R.string.adj_leak, Icons.Rounded.Flare, false, { it.leak }, { a, v -> a.copy(leak = v) }),
    DUST(R.string.adj_dust, Icons.Rounded.BubbleChart, false, { it.dust }, { a, v -> a.copy(dust = v) }),
}

/**
 * Edit a photo and save the result as a new photo (the original is never changed): a look with its strength,
 * twelve adjustments, rotate / flip / crop, and the date stamp and instant frame. The preview renders on the GPU
 * at 1600 px with the same shaders as the camera; saving renders the full-size photo.
 */
@Composable
fun EditScreen(uri: Uri, filters: List<Filter>, onClose: () -> Unit, onSaved: (Uri) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val editor = remember { PhotoEditor() }
    DisposableEffect(editor) { onDispose { editor.close() } }

    var base by remember { mutableStateOf<Bitmap?>(null) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(uri) { runCatching { editor.load(context, uri, PREVIEW_SIDE) }.onSuccess { base = it }.onFailure { failed = true } }
    var edit by remember { mutableStateOf(Edit()) }
    var preview by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(base, edit) {
        val b = base ?: return@LaunchedEffect
        delay(24) // coalesce slider ticks
        preview = editor.render(b.copy(Bitmap.Config.ARGB_8888, true), edit).asImageBitmap()
    }
    var comparing by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }
    var tool by remember { mutableStateOf(Tool.EXPOSURE) }
    var saving by remember { mutableStateOf(false) }
    var confirmDiscard by remember { mutableStateOf(false) }
    val changed = edit != Edit()
    BackHandler(changed && !saving) { confirmDiscard = true }
    val saveFailed = stringResource(R.string.edit_failed)

    fun save() {
        if (saving) return
        saving = true
        scope.launch {
            runCatching { editor.saveCopy(context, uri, edit) }
                .onSuccess(onSaved)
                .onFailure {
                    android.util.Log.e("EditScreen", "Save failed", it)
                    snackbar.showSnackbar(saveFailed)
                }
            saving = false
        }
    }

    Box(Modifier.fillMaxSize().retroBackground()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            RetroTopBar(
                stringResource(R.string.brand), stringResource(R.string.edit_title),
                subtitle = stringResource(R.string.edit_subtitle),
                navigation = { RoundIcon(Icons.Rounded.Close, stringResource(R.string.close), { if (changed) confirmDiscard = true else onClose() }) },
            ) {
                RoundIcon(Icons.Rounded.RestartAlt, stringResource(R.string.reset_all), { edit = Edit() }, enabled = changed && !saving)
                Spacer(Modifier.width(8.dp))
                Button(::save, enabled = changed && !saving && base != null) {
                    if (saving) LoadingIndicator(Modifier.size(20.dp)) else Text(stringResource(R.string.save_copy))
                }
            }
            // The photo. Hold to see the original.
            Box(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                    .pointerInput(Unit) { detectTapGestures(onPress = { comparing = true; tryAwaitRelease(); comparing = false }) },
                contentAlignment = Alignment.Center,
            ) {
                val shown = if (comparing) base?.asImageBitmap() else preview
                when {
                    failed -> Text(stringResource(R.string.edit_load_failed), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    shown == null -> LoadingIndicator()
                    else -> Image(shown, stringResource(R.string.edit_preview), contentScale = ContentScale.Fit, modifier = Modifier.clip(Chrome.PictureShape))
                }
                if (comparing) {
                    Text(
                        stringResource(R.string.original),
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape).padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
            Text(
                stringResource(R.string.hold_compare), style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Panel(Modifier.fillMaxWidth().padding(12.dp)) {
                Column(Modifier.padding(vertical = 12.dp)) {
                    AnimatedContent(tab, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "tab") { t ->
                        Box(Modifier.fillMaxWidth().heightIn(min = 132.dp), contentAlignment = Alignment.Center) {
                            when (t) {
                                0 -> LooksTab(filters, edit) { edit = it }
                                1 -> AdjustTab(edit.adjust, tool, onTool = { tool = it }) { edit = edit.copy(adjust = it) }
                                2 -> CropTab(edit) { edit = it }
                                else -> PrintTab(edit) { edit = it }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    val tabs = listOf(R.string.tab_looks, R.string.tab_adjust, R.string.tab_crop, R.string.tab_print)
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                        tabs.forEachIndexed { i, label ->
                            SegmentedButton(i == tab, { tab = i }, SegmentedButtonDefaults.itemShape(i, tabs.size)) { Text(stringResource(label), maxLines = 1) }
                        }
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 240.dp))
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text(stringResource(R.string.discard_title)) },
            text = { Text(stringResource(R.string.discard_body)) },
            confirmButton = { TextButton({ confirmDiscard = false; onClose() }) { Text(stringResource(R.string.discard)) } },
            dismissButton = { TextButton({ confirmDiscard = false }) { Text(stringResource(R.string.keep_editing)) } },
        )
    }
}

@Composable
private fun LooksTab(filters: List<Filter>, edit: Edit, onChange: (Edit) -> Unit) {
    Column {
        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            item { LookChip(stringResource(R.string.look_none), null, edit.look == null) { onChange(edit.copy(look = null)) } }
            items(filters, key = { it.stock.id }) { f ->
                LookChip(f.stock.name, Color(f.stock.swatch.first) to Color(f.stock.swatch.second), edit.look?.stock?.id == f.stock.id) {
                    onChange(edit.copy(look = f))
                }
            }
        }
        if (edit.look != null) {
            LabelledSlider(stringResource(R.string.strength), edit.strength, 0f..1f, "${(edit.strength * 100).roundToInt()}%") {
                onChange(edit.copy(strength = it))
            }
        }
    }
}

/** A look as a round swatch "lens" with its name, ringed in amber when chosen (as on the camera). */
@Composable
private fun LookChip(name: String, swatch: Pair<Color, Color>?, on: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(
        Modifier.width(76.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { selected = on }.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(52.dp).border(2.dp, if (on) c.primary else Color.Transparent, CircleShape).padding(4.dp)
                .background(swatch?.let { Brush.linearGradient(listOf(it.first, it.second)) } ?: Brush.linearGradient(listOf(c.surfaceContainerHighest, c.surfaceContainerHighest)), CircleShape),
        )
        Spacer(Modifier.height(4.dp))
        Text(name, style = MaterialTheme.typography.labelSmall, color = if (on) c.primary else c.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AdjustTab(adjust: Adjust, tool: Tool, onTool: (Tool) -> Unit, onChange: (Adjust) -> Unit) {
    Column {
        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            items(Tool.entries) { t ->
                val on = t == tool
                val set = t.get(adjust) != 0f
                val c = MaterialTheme.colorScheme
                Column(
                    Modifier.width(72.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.RadioButton) { onTool(t) }
                        .semantics { selected = on }.padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier.size(44.dp).background(if (on) c.primary else c.surfaceContainerHigh, CircleShape)
                            .border(if (set && !on) 1.5.dp else 0.dp, if (set && !on) c.primary else Color.Transparent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Icon(t.icon, null, tint = if (on) c.onPrimary else if (set) c.primary else c.onSurface) }
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(t.label), style = MaterialTheme.typography.labelSmall, color = if (on) c.primary else c.onSurfaceVariant, maxLines = 1)
                }
            }
        }
        val v = tool.get(adjust)
        LabelledSlider(
            stringResource(tool.label), v, if (tool.signed) -1f..1f else 0f..1f,
            (if (tool.signed && v > 0f) "+" else "") + (v * 100).roundToInt(),
            onReset = { onChange(tool.set(adjust, 0f)) },
        ) { onChange(tool.set(adjust, it)) }
    }
}

@Composable
private fun CropTab(edit: Edit, onChange: (Edit) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            RoundIcon(Icons.Rounded.Rotate90DegreesCcw, stringResource(R.string.rotate_left), { onChange(edit.copy(rotation = (edit.rotation + 270) % 360)) })
            RoundIcon(Icons.Rounded.Rotate90DegreesCw, stringResource(R.string.rotate_right), { onChange(edit.copy(rotation = (edit.rotation + 90) % 360)) })
            RoundIcon(Icons.Rounded.Flip, stringResource(R.string.flip), { onChange(edit.copy(flip = !edit.flip)) }, active = edit.flip)
        }
        Spacer(Modifier.height(12.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Crop.entries) { c ->
                FilterChip(
                    edit.crop == c, { onChange(edit.copy(crop = c)) },
                    label = { Text(if (c == Crop.ORIGINAL) stringResource(R.string.original) else c.label) },
                )
            }
        }
    }
}

@Composable
private fun PrintTab(edit: Edit, onChange: (Edit) -> Unit) {
    Column(Modifier.padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ToggleRow(stringResource(R.string.date_stamp), stringResource(R.string.print_stamp_body), edit.dateStamp) { onChange(edit.copy(dateStamp = it)) }
        ToggleRow(stringResource(R.string.more_frame), stringResource(R.string.print_frame_body), edit.frame) { onChange(edit.copy(frame = it)) }
    }
}

@Composable
private fun ToggleRow(title: String, body: String, on: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(body, maxLines = 2) },
        trailingContent = { Switch(on, onChange) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.clip(RoundedCornerShape(16.dp)),
    )
}

@Composable
private fun LabelledSlider(
    label: String, value: Float, range: ClosedFloatingPointRange<Float>, valueText: String,
    onReset: (() -> Unit)? = null, onChange: (Float) -> Unit,
) {
    Column(Modifier.padding(horizontal = 20.dp).padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(valueText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            if (onReset != null) TextButton(onReset, enabled = value != 0f) { Text(stringResource(R.string.reset)) }
        }
        Slider(value, onChange, valueRange = range)
    }
}

private const val PREVIEW_SIDE = 1600
