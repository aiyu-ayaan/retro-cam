package com.aiyu.retrocam.camera

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.aiyu.retrocam.Prefs
import com.aiyu.retrocam.R
import com.aiyu.retrocam.core.camera.Aspect
import com.aiyu.retrocam.core.camera.Finish
import com.aiyu.retrocam.core.camera.WatermarkSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * How photos will come out: a sample scene run through the same finishing code as a real capture ([Finish]), with
 * the shape, frame, date stamp and watermark controls beside it. Changes are saved as they are made.
 */
@Composable
fun PrintScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var s by remember { mutableStateOf(Prefs.settings(context)) }
    var landscape by remember { mutableStateOf(false) }
    LaunchedEffect(s) { Prefs.saveSettings(context, s) }

    val sample = remember(landscape) { sampleScene(landscape) }
    val preview by produceState<Bitmap?>(null, sample, s.aspect, s.frame, s.date, s.watermarkSpec) {
        // Finish recycles or draws on its input, so it always gets a fresh copy.
        value = withContext(Dispatchers.Default) {
            Finish.apply(sample.copy(Bitmap.Config.ARGB_8888, true), s.aspect, s.date, s.frame, s.watermarkSpec)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.print_title)) },
                navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
            )
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // The print on a dark table.
            Box(
                Modifier.fillMaxWidth().heightIn(min = 320.dp).height(420.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(24.dp))
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(preview, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "print") { p ->
                    if (p != null) {
                        Image(
                            p.asImageBitmap(), stringResource(R.string.print_sample),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.shadow(12.dp, RoundedCornerShape(2.dp)),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.print_sample_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))

            Column(Modifier.widthIn(max = 560.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Segments(
                    listOf(stringResource(R.string.print_portrait), stringResource(R.string.print_landscape)),
                    if (landscape) 1 else 0,
                ) { landscape = it == 1 }
                Segments(Aspect.entries.map { it.label }, s.aspect.ordinal) { s = s.copy(aspect = Aspect.entries[it]) }

                Toggle(stringResource(R.string.more_frame), stringResource(R.string.print_frame_body), s.frame) { s = s.copy(frame = it) }
                Toggle(stringResource(R.string.date_stamp), stringResource(R.string.print_stamp_body), s.date) { s = s.copy(date = it) }
                Toggle(stringResource(R.string.more_watermark), stringResource(R.string.print_watermark_body), s.watermark) { s = s.copy(watermark = it) }
                Toggle(stringResource(R.string.print_wm_date), null, s.wmDate, enabled = s.watermark) { s = s.copy(wmDate = it) }
                OutlinedTextField(
                    value = s.wmText,
                    onValueChange = { s = s.copy(wmText = it.replace("\n", "").take(WatermarkSpec.MAX_TEXT)) },
                    enabled = s.watermark,
                    singleLine = true,
                    label = { Text(stringResource(R.string.print_wm_text)) },
                    supportingText = { Text("${s.wmText.length} / ${WatermarkSpec.MAX_TEXT}") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun Segments(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        labels.forEachIndexed { i, label ->
            SegmentedButton(i == selected, { onSelect(i) }, SegmentedButtonDefaults.itemShape(i, labels.size)) { Text(label) }
        }
    }
}

@Composable
private fun Toggle(title: String, body: String?, on: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = body?.let { { Text(it) } },
        trailingContent = { Switch(on, onChange, enabled = enabled) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(16.dp)),
    )
}

/** A sunset over hills, drawn rather than shipped: the stand-in photo for the preview. 4:3 sensor proportions. */
private fun sampleScene(landscape: Boolean): Bitmap {
    val w = if (landscape) 1600 else 1200
    val h = if (landscape) 1200 else 1600
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.shader = LinearGradient(0f, 0f, 0f, h * 0.7f, intArrayOf(0xFF2B3A67.toInt(), 0xFFE0736B.toInt(), 0xFFF6C27A.toInt()), null, Shader.TileMode.CLAMP)
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
    p.shader = null
    p.color = 0xFFFFE3A8.toInt()
    c.drawCircle(w * 0.62f, h * 0.55f, minOf(w, h) * 0.11f, p)
    fun hill(y: Float, amp: Float, color: Long) {
        val path = Path().apply {
            moveTo(0f, h.toFloat()); lineTo(0f, y)
            var x = 0f
            while (x <= w) { lineTo(x, y - amp * kotlin.math.sin(x / w * 6.2f + y)); x += w / 40f }
            lineTo(w.toFloat(), h.toFloat()); close()
        }
        p.color = color.toInt(); c.drawPath(path, p)
    }
    hill(h * 0.68f, h * 0.04f, 0xFF6B4A5E)
    hill(h * 0.78f, h * 0.05f, 0xFF3D2C3E)
    hill(h * 0.9f, h * 0.03f, 0xFF1E1724)
    return bmp
}
