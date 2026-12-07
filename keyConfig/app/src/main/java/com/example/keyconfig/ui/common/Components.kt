package com.example.keyconfig.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyconfig.parseHex
import com.example.keyconfig.toHex
import com.example.keyconfig.ui.theme.KC
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// ---------------------------------------------------------------- panels & labels

/** Elevated glass panel: #111827 at 85% with a hairline border. */
@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    spacing: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(KC.PanelRaised.copy(alpha = 0.9f), KC.Panel)))
            .border(1.dp, KC.Hairline, shape)
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(spacing),
        content = content
    )
}

/** Small uppercase monospace label, optionally with something on the right. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, trailing: (@Composable RowScope.() -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(KC.Cyan))
        Spacer(Modifier.width(8.dp))
        Text(text.uppercase(), fontFamily = KC.Mono, fontSize = 11.sp, letterSpacing = 1.6.sp, color = KC.TextMid, modifier = Modifier.weight(1f))
        trailing?.invoke(this)
    }
}

/** Monospace technical badge (hex codes, dimensions, layout codes). */
@Composable
fun MonoBadge(text: String, modifier: Modifier = Modifier, color: Color = KC.TextMid, accent: Color? = null) {
    val shape = RoundedCornerShape(6.dp)
    Row(
        modifier
            .clip(shape)
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, (accent ?: Color.White).copy(alpha = if (accent != null) 0.35f else 0.08f), shape)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (accent != null) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
            Spacer(Modifier.width(5.dp))
        }
        Text(text, fontFamily = KC.Mono, fontSize = 10.sp, letterSpacing = 0.8.sp, color = color, maxLines = 1)
    }
}

/** Floating translucent pill used on the deskmat HUD. */
@Composable
fun HudPill(
    text: String,
    modifier: Modifier = Modifier,
    dot: Color? = null,
    active: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val shape = CircleShape
    Row(
        modifier
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.5f))
            .border(1.dp, if (active) KC.Cyan.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.12f), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (dot != null) {
            Box(Modifier.size(7.dp).drawBehind { drawCircle(dot.copy(alpha = 0.35f), radius = size.minDimension) }.clip(CircleShape).background(dot))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, fontFamily = KC.Mono, fontSize = 11.sp, letterSpacing = 1.sp, color = if (active) KC.Cyan else KC.TextHi, fontWeight = FontWeight.Medium)
    }
}

// ---------------------------------------------------------------- buttons

/** Primary action: glowing cyan pill. */
@Composable
fun GlowButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    loadingText: String = text
) {
    val shape = RoundedCornerShape(14.dp)
    val alpha by animateFloatAsState(if (enabled) 1f else 0.5f, label = "glow-alpha")
    Box(
        modifier
            .alpha(alpha)
            .shadow(if (enabled) 18.dp else 0.dp, shape, ambientColor = KC.Cyan, spotColor = KC.Cyan)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF8BEBFF), KC.Cyan, KC.CyanDeep)))
            .border(1.dp, Color.White.copy(alpha = 0.35f), shape)
            .clickable(enabled = enabled && !loading, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (loading) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF00222B))
                Spacer(Modifier.width(10.dp))
            }
            Text(if (loading) loadingText else text, color = Color(0xFF00222B), fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 0.5.sp)
        }
    }
}

/** Secondary hardware-style button with hairline border. */
@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = KC.TextHi,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, color.copy(alpha = 0.25f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = color, fontFamily = KC.Mono, fontSize = 12.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Medium)
    }
}

// ---------------------------------------------------------------- segmented hardware control

/** Hardware-style segmented control. The active segment lights an LED and lifts. */
@Composable
fun HardwareSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    ledColor: Color = KC.Cyan
) {
    val outer = RoundedCornerShape(16.dp)
    Row(
        modifier
            .clip(outer)
            .background(Color(0xFF05080D))
            .border(1.dp, KC.Hairline, outer)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { i, label ->
            val active = i == selectedIndex
            val bg by animateColorAsState(if (active) KC.PanelRaised else Color.Transparent, label = "seg-bg")
            val inner = RoundedCornerShape(12.dp)
            Column(
                Modifier
                    .weight(1f)
                    .clip(inner)
                    .background(bg)
                    .then(if (active) Modifier.border(1.dp, KC.HairlineStrong, inner) else Modifier)
                    .clickable { onSelect(i) }
                    .padding(vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    Modifier.width(14.dp).height(3.dp)
                        .drawBehind {
                            if (active) drawRoundRect(ledColor.copy(alpha = 0.35f), topLeft = Offset(-6f, -4f), size = Size(size.width + 12f, size.height + 8f), cornerRadius = CornerRadius(8f))
                        }
                        .clip(CircleShape)
                        .background(if (active) ledColor else Color.White.copy(alpha = 0.1f))
                )
                Text(
                    label.uppercase(), fontFamily = KC.Mono, fontSize = 10.sp, letterSpacing = 1.2.sp,
                    color = if (active) KC.TextHi else KC.TextLo, maxLines = 1, overflow = TextOverflow.Clip
                )
            }
        }
    }
}

// ---------------------------------------------------------------- slider

/**
 * Thick hardware fader: recessed groove with tick marks, cyan fill and a machined thumb.
 * Tap or drag anywhere on the track.
 */
@Composable
fun HardwareSlider(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    accent: Color = KC.Cyan
) {
    val onChange by rememberUpdatedState(onValueChange)
    val span = valueRange.endInclusive - valueRange.start
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Column(modifier.alpha(if (enabled) 1f else 0.4f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label.uppercase(), fontFamily = KC.Mono, fontSize = 11.sp, letterSpacing = 1.4.sp, color = KC.TextMid, modifier = Modifier.weight(1f))
            MonoBadge(valueText, color = KC.TextHi)
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(34.dp)
                .pointerInput(enabled, valueRange) {
                    if (!enabled) return@pointerInput
                    val thumbW = 22.dp.toPx()
                    fun update(x: Float) {
                        val f = ((x - thumbW / 2) / (size.width - thumbW)).coerceIn(0f, 1f)
                        onChange(valueRange.start + f * span)
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        update(down.position.x)
                        drag(down.id) { change -> update(change.position.x); change.consume() }
                    }
                }
        ) {
            val thumbW = 22.dp.toPx()
            val grooveH = 10.dp.toPx()
            val cy = size.height / 2
            val left = thumbW / 2
            val right = size.width - thumbW / 2
            // ticks
            for (i in 0..10) {
                val x = left + (right - left) * i / 10f
                val h = if (i % 5 == 0) 7.dp.toPx() else 4.dp.toPx()
                drawLine(Color.White.copy(alpha = 0.12f), Offset(x, cy + grooveH / 2 + 3.dp.toPx()), Offset(x, cy + grooveH / 2 + 3.dp.toPx() + h), strokeWidth = 1.dp.toPx())
            }
            // groove
            drawRoundRect(Color(0xFF04060A), topLeft = Offset(left, cy - grooveH / 2), size = Size(right - left, grooveH), cornerRadius = CornerRadius(grooveH / 2))
            drawRoundRect(Color.Black.copy(alpha = 0.6f), topLeft = Offset(left, cy - grooveH / 2), size = Size(right - left, grooveH / 2), cornerRadius = CornerRadius(grooveH / 2))
            // fill
            val tx = left + (right - left) * fraction
            if (tx > left) {
                drawRoundRect(
                    Brush.horizontalGradient(listOf(accent.copy(alpha = 0.35f), accent), startX = left, endX = tx),
                    topLeft = Offset(left, cy - grooveH / 2 + 2f), size = Size(tx - left, grooveH - 4f), cornerRadius = CornerRadius(grooveH / 2)
                )
                drawCircle(accent.copy(alpha = 0.25f), radius = grooveH * 1.4f, center = Offset(tx, cy))
            }
            // thumb
            val th = 30.dp.toPx()
            drawRoundRect(Color.Black.copy(alpha = 0.5f), topLeft = Offset(tx - thumbW / 2, cy - th / 2 + 3f), size = Size(thumbW, th), cornerRadius = CornerRadius(6.dp.toPx()))
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFFDCE2EA), Color(0xFF8A94A3)), startY = cy - th / 2, endY = cy + th / 2),
                topLeft = Offset(tx - thumbW / 2, cy - th / 2), size = Size(thumbW, th), cornerRadius = CornerRadius(6.dp.toPx())
            )
            for (i in -1..1) {
                val gy = cy + i * 5.dp.toPx()
                drawLine(Color.Black.copy(alpha = 0.35f), Offset(tx - 6.dp.toPx(), gy), Offset(tx + 6.dp.toPx(), gy), strokeWidth = 1.dp.toPx())
            }
            drawLine(accent, Offset(tx, cy - th / 2 + 4.dp.toPx()), Offset(tx, cy - th / 2 + 8.dp.toPx()), strokeWidth = 2.dp.toPx())
        }
    }
}

// ---------------------------------------------------------------- color

/** Circular keycap-style color swatch with a top highlight. */
@Composable
fun KeycapSwatch(color: Int, selected: Boolean, onClick: () -> Unit, size: Dp = 36.dp) {
    Box(
        Modifier
            .size(size)
            .drawBehind {
                if (selected) drawCircle(KC.Cyan.copy(alpha = 0.3f), radius = this.size.minDimension / 2 + 5.dp.toPx())
                drawCircle(Color.Black.copy(alpha = 0.5f), radius = this.size.minDimension / 2, center = center + Offset(0f, 2.dp.toPx()))
            }
            .clip(CircleShape)
            .background(Color(color))
            .drawBehind {
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.38f), Color.Transparent),
                        center = Offset(this.size.width * 0.32f, this.size.height * 0.28f),
                        radius = this.size.width * 0.6f
                    )
                )
            }
            .border(if (selected) 2.dp else 1.dp, if (selected) KC.Cyan else Color.White.copy(alpha = 0.15f), CircleShape)
            .clickable(onClick = onClick)
    )
}

/** Row of keycap swatches plus a rainbow "+" that opens the full picker. */
@Composable
fun SwatchRow(colors: List<Int>, selected: Int?, onPick: (Int) -> Unit, enabled: Boolean = true) {
    var showPicker by remember { mutableStateOf(false) }
    Row(
        Modifier.alpha(if (enabled) 1f else 0.4f).horizontalScroll(rememberScrollState()).padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        colors.forEach { c -> KeycapSwatch(c, c == selected, onClick = { if (enabled) onPick(c) }) }
        Box(
            Modifier.size(36.dp).clip(CircleShape)
                .background(Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)))
                .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                .clickable(enabled = enabled) { showPicker = true },
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(22.dp).clip(CircleShape).background(KC.PanelSolid), contentAlignment = Alignment.Center) {
                Text("+", color = KC.TextHi, fontWeight = FontWeight.Bold)
            }
        }
    }
    if (showPicker) {
        ColorPickerDialog(
            initial = selected ?: 0xFFFFFFFF.toInt(),
            onDismiss = { showPicker = false },
            onPick = { onPick(it); showPicker = false }
        )
    }
}

/** Hue ring for RGB light color. Tap or drag around the ring; the center shows the current color. */
@Composable
fun ColorWheel(color: Int, onPick: (Int) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, size: Dp = 128.dp) {
    val onPickLatest by rememberUpdatedState(onPick)
    val hsv = remember(color) { FloatArray(3).also { android.graphics.Color.colorToHSV(color, it) } }
    val hues = remember { List(13) { Color.hsv((it * 30f) % 360f, 1f, 1f) } }
    Canvas(
        modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.35f)
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                fun pick(o: Offset) {
                    val dx = o.x - this.size.width / 2f
                    val dy = o.y - this.size.height / 2f
                    val deg = ((Math.toDegrees(atan2(dy, dx).toDouble()) + 360.0) % 360.0).toFloat()
                    onPickLatest(android.graphics.Color.HSVToColor(floatArrayOf(deg, 1f, 1f)))
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    pick(down.position)
                    drag(down.id) { pick(it.position); it.consume() }
                }
            }
    ) {
        val ring = 16.dp.toPx()
        val r = min(this.size.width, this.size.height) / 2f - ring / 2f - 4.dp.toPx()
        drawCircle(Color.Black.copy(alpha = 0.5f), radius = r + ring / 2 + 3.dp.toPx())
        drawCircle(Brush.sweepGradient(hues, center), radius = r, style = Stroke(ring))
        // center: current color as a glowing LED
        drawCircle(Color(color).copy(alpha = 0.25f), radius = r - ring)
        drawCircle(Color(color), radius = (r - ring) * 0.62f)
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.55f), Color.Transparent), center = center - Offset(r * 0.15f, r * 0.15f), radius = r * 0.5f), radius = (r - ring) * 0.62f)
        // knob
        val a = hsv[0] / 180f * PI.toFloat()
        val knob = center + Offset(cos(a) * r, sin(a) * r)
        drawCircle(Color.Black.copy(alpha = 0.5f), radius = ring * 0.62f, center = knob + Offset(0f, 2f))
        drawCircle(Color.White, radius = ring * 0.58f, center = knob)
        drawCircle(Color.hsv(hsv[0], 1f, 1f), radius = ring * 0.4f, center = knob)
    }
}

/** HSV sliders + hex field. */
@Composable
fun ColorPickerDialog(initial: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    val start = remember(initial) { FloatArray(3).also { android.graphics.Color.colorToHSV(initial, it) } }
    var hue by remember { mutableFloatStateOf(start[0]) }
    var sat by remember { mutableFloatStateOf(start[1]) }
    var value by remember { mutableFloatStateOf(start[2]) }
    val color = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))
    var hexText by remember { mutableStateOf(initial.toHex()) }
    var hexError by remember { mutableStateOf(false) }

    fun setFrom(c: Int) {
        val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(c, it) }
        hue = hsv[0]; sat = hsv[1]; value = hsv[2]
    }
    fun syncHex(h: Float, s: Float, v: Float) { hexText = android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)).toHex(); hexError = false }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KC.PanelSolid,
        title = { Text("Custom color", color = KC.TextHi) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(14.dp))
                        .background(Color(color)).border(1.dp, KC.HairlineStrong, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.BottomEnd
                ) { MonoBadge(color.toHex(), Modifier.padding(8.dp), color = KC.TextHi) }
                Text("HUE", style = androidx.compose.material3.MaterialTheme.typography.labelSmall, color = KC.TextMid)
                Slider(hue, { hue = it; syncHex(it, sat, value) }, valueRange = 0f..360f)
                Text("SATURATION", style = androidx.compose.material3.MaterialTheme.typography.labelSmall, color = KC.TextMid)
                Slider(sat, { sat = it; syncHex(hue, it, value) })
                Text("VALUE", style = androidx.compose.material3.MaterialTheme.typography.labelSmall, color = KC.TextMid)
                Slider(value, { value = it; syncHex(hue, sat, it) })
                OutlinedTextField(
                    value = hexText,
                    onValueChange = { t ->
                        hexText = t.take(9)
                        val parsed = parseHex(t)
                        hexError = parsed == null
                        parsed?.let { setFrom(it) }
                    },
                    label = { Text("HEX") },
                    isError = hexError,
                    supportingText = { if (hexError) Text("Use #RRGGBB") },
                    singleLine = true,
                    colors = studioFieldColors()
                )
            }
        },
        confirmButton = { TextButton(onClick = { onPick(color) }) { Text("Use color") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ---------------------------------------------------------------- fields

@Composable
fun studioFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = KC.Cyan,
    unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
    focusedLabelColor = KC.Cyan,
    unfocusedLabelColor = KC.TextMid,
    cursorColor = KC.Cyan,
    focusedContainerColor = Color.Black.copy(alpha = 0.25f),
    unfocusedContainerColor = Color.Black.copy(alpha = 0.2f),
    errorContainerColor = KC.Danger.copy(alpha = 0.06f)
)

/** Hairline border for cards that need one without a full GlassPanel. */
val HairlineBorder = BorderStroke(1.dp, KC.Hairline)
