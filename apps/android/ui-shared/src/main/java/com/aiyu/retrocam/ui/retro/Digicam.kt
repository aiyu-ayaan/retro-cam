package com.aiyu.retrocam.ui.retro

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aiyu.retrocam.ui.motion.rememberReducedMotion
import kotlin.random.Random

/**
 * The back of a 2000s CCD pocket camera. These are material colours (metal, rubber, LED), content like the film
 * swatches, so they sit outside the Material scheme. Text pairs are checked: engraved ink on mid silver is 5.6:1,
 * rubber labels 9:1, LCD text sits on near-black.
 */
object DigicamColors {
    val metalHighlight = Color(0xFFE9EBEE)
    val metalLight = Color(0xFFD3D6DA)
    val metalMid = Color(0xFFB9BDC2)
    val metalDark = Color(0xFF8F949A)
    val engraved = Color(0xFF34373C)
    val rubber = Color(0xFF26282C)
    val rubberHighlight = Color(0xFF3A3D42)
    val rubberLabel = Color(0xFFDADCDF)
    val bezel = Color(0xFF0A0B0D)
    val lcdText = Color(0xFFF2F4F5)
    val ledReady = Color(0xFF39E26B)
    val ledBusy = Color(0xFFFF9F1C)
    val focus = Color(0xFFF2F4F5)
}

/** OSD and engraving type: mono digits, like the camera's own font. */
val LcdStyle = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp, letterSpacing = 0.5.sp)
val EngravedStyle = TextStyle(fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 1.5.sp)

/** Brushed aluminium: a soft vertical sheen plus fine horizontal streaks (seeded, so it never shimmers). */
fun Modifier.brushedMetal(shape: Shape? = null): Modifier = (if (shape != null) clip(shape) else this).drawWithCache {
    val sheen = Brush.verticalGradient(
        0f to DigicamColors.metalLight, 0.18f to DigicamColors.metalHighlight, 0.35f to DigicamColors.metalMid,
        0.55f to DigicamColors.metalLight, 0.75f to DigicamColors.metalMid, 1f to DigicamColors.metalDark,
    )
    val rnd = Random(7)
    val streaks = List((size.height / 2.5f).toInt()) { i -> Triple(i * 2.5f, rnd.nextFloat(), rnd.nextBoolean()) }
    onDrawBehind {
        drawRect(sheen)
        streaks.forEach { (y, a, light) ->
            val c = if (light) Color.White.copy(alpha = 0.05f + 0.10f * a) else Color.Black.copy(alpha = 0.02f + 0.05f * a)
            drawLine(c, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }
    }
}

/** Text stamped into metal: dark ink with a one-pixel highlight underneath. */
@Composable
fun Engraved(text: String, modifier: Modifier = Modifier, style: TextStyle = EngravedStyle) {
    Box(modifier) {
        Text(text, style = style, color = Color.White.copy(alpha = 0.55f), modifier = Modifier.graphicsLayer { translationY = 1.5f })
        Text(text, style = style, color = DigicamColors.engraved)
    }
}

/** Status LED: green when ready, blinking orange while a photo is being written. Solid under reduced motion. */
@Composable
fun Led(busy: Boolean, modifier: Modifier = Modifier) {
    val blink = if (busy && !rememberReducedMotion()) {
        rememberInfiniteTransition(label = "led").animateFloat(1f, 0.25f, infiniteRepeatable(tween(280), RepeatMode.Reverse), label = "blink").value
    } else 1f
    val color = if (busy) DigicamColors.ledBusy else DigicamColors.ledReady
    Box(
        modifier
            .size(8.dp)
            .graphicsLayer { alpha = blink }
            .shadow(6.dp, CircleShape, ambientColor = color, spotColor = color)
            .background(Brush.radialGradient(listOf(Color.White, color, color.copy(alpha = 0.7f))), CircleShape),
    )
}

/** The rear screen: black bezel, rounded glass, a faint diagonal reflection drawn over the picture. */
@Composable
fun LcdBezel(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val glass = RoundedCornerShape(6.dp)
    Box(
        modifier
            .shadow(6.dp, RoundedCornerShape(18.dp))
            .background(DigicamColors.bezel, RoundedCornerShape(18.dp))
            .padding(10.dp)
            .clip(glass)
            .background(Color.Black),
    ) {
        content()
        Box(
            Modifier.fillMaxSize().background(
                Brush.linearGradient(0f to Color.White.copy(alpha = 0.07f), 0.35f to Color.Transparent, 1f to Color.Transparent),
            ),
        )
    }
}

/** Centre AF brackets of the OSD. */
@Composable
fun FocusBrackets(modifier: Modifier = Modifier, color: Color = DigicamColors.focus) {
    Canvas(modifier.size(width = 120.dp, height = 90.dp)) {
        val l = 18.dp.toPx()
        val w = 2.dp.toPx()
        val r = size
        listOf(
            Offset(0f, 0f) to Offset(1f, 1f), Offset(r.width, 0f) to Offset(-1f, 1f),
            Offset(0f, r.height) to Offset(1f, -1f), Offset(r.width, r.height) to Offset(-1f, -1f),
        ).forEach { (p, d) ->
            drawLine(color, p, Offset(p.x + d.x * l, p.y), w)
            drawLine(color, p, Offset(p.x, p.y + d.y * l), w)
        }
    }
}

/** Three-bar battery glyph of the OSD. */
@Composable
fun BatteryGlyph(percent: Int, modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = 26.dp, height = 13.dp).semantics { contentDescription = "Battery $percent percent" }) {
        val s = 1.5.dp.toPx()
        val body = size.width - 3.dp.toPx()
        drawRoundRect(DigicamColors.lcdText, size = androidx.compose.ui.geometry.Size(body, size.height), style = Stroke(s), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
        drawRect(DigicamColors.lcdText, Offset(body, size.height * 0.3f), androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height * 0.4f))
        val bars = when { percent > 66 -> 3; percent > 33 -> 2; percent > 10 -> 1; else -> 0 }
        val gap = 2.dp.toPx()
        val barW = (body - 2 * s - 4 * gap) / 3
        repeat(bars) { i ->
            drawRect(
                if (bars == 1) DigicamColors.ledBusy else DigicamColors.lcdText,
                Offset(s + gap + i * (barW + gap), s + gap), androidx.compose.ui.geometry.Size(barW, size.height - 2 * (s + gap)),
            )
        }
    }
}

/**
 * Small rubber key with its name engraved below, like PLAY / MENU / FLASH on a compact. The whole column is the
 * touch target (≥ 48 dp); the key sinks while pressed.
 */
@Composable
fun RubberButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = label,
    enabled: Boolean = true,
    active: Boolean = false,
    keySize: Dp = 44.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateFloatAsState(if (pressed) 0.92f else 1f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "sink")
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(interaction, ripple(bounded = false), enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(4.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier
                .size(keySize)
                .graphicsLayer { scaleX = sink; scaleY = sink }
                .shadow(if (pressed) 1.dp else 4.dp, CircleShape)
                .background(Brush.verticalGradient(listOf(DigicamColors.rubberHighlight, DigicamColors.rubber)), CircleShape)
                .border(1.5.dp, if (active) DigicamColors.ledBusy else Color.Black.copy(alpha = 0.4f), CircleShape)
                .clip(CircleShape),
            contentAlignment = Alignment.Center,
            content = content,
        )
        Engraved(label, style = EngravedStyle.copy(fontSize = 10.sp, textAlign = TextAlign.Center))
    }
}

/** Chrome shutter release: knurled ring, domed cap that sinks on press, LoadingIndicator while saving. */
@Composable
fun ChromeShutter(onClick: () -> Unit, busy: Boolean, description: String, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sink by animateFloatAsState(if (pressed) 0.9f else 1f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "shutter")
    Box(
        modifier
            .size(96.dp)
            .shadow(10.dp, CircleShape)
            .background(Brush.sweepGradient(listOf(DigicamColors.metalDark, DigicamColors.metalHighlight, DigicamColors.metalDark, DigicamColors.metalLight, DigicamColors.metalDark)), CircleShape)
            .padding(9.dp)
            .clip(CircleShape)
            .clickable(interaction, ripple(), enabled = !busy, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(busy, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "busy") { working ->
            if (working) {
                Box(Modifier.fillMaxSize().background(DigicamColors.rubber, CircleShape), contentAlignment = Alignment.Center) {
                    LoadingIndicator(Modifier.size(52.dp), color = DigicamColors.ledBusy)
                }
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { scaleX = sink; scaleY = sink }
                        .background(
                            Brush.radialGradient(
                                0f to DigicamColors.metalHighlight, 0.55f to DigicamColors.metalLight,
                                0.85f to DigicamColors.metalMid, 1f to DigicamColors.metalDark,
                                center = Offset(60f, 55f),
                            ),
                            CircleShape,
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                )
            }
        }
    }
}
