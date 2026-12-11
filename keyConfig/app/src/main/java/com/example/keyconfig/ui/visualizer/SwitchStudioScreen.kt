package com.example.keyconfig.ui.visualizer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyconfig.KeyboardViewModel
import com.example.keyconfig.SwitchHousing
import com.example.keyconfig.SwitchSound
import com.example.keyconfig.SwitchSpec
import com.example.keyconfig.SwitchStem
import com.example.keyconfig.SwitchType
import com.example.keyconfig.ui.common.GhostButton
import com.example.keyconfig.ui.common.GlassPanel
import com.example.keyconfig.ui.common.GlowButton
import com.example.keyconfig.ui.common.HardwareSegmented
import com.example.keyconfig.ui.common.HardwareSlider
import com.example.keyconfig.ui.common.MonoBadge
import com.example.keyconfig.ui.common.SectionLabel
import com.example.keyconfig.ui.theme.KC
import kotlinx.coroutines.launch

fun SwitchType.led(): Color = when (this) {
    SwitchType.LINEAR -> Color(0xFFFF4F5E)
    SwitchType.TACTILE -> Color(0xFFB07A4A)
    SwitchType.CLICKY -> Color(0xFF4F8BFF)
}

private fun SwitchSpec.stemColor(): Color = when (stem) {
    SwitchStem.POM -> type.led()
    SwitchStem.NYLON -> type.led().copy(alpha = 0.85f)
    SwitchStem.UHMWPE -> Color(0xFFEDEFF2)
    SwitchStem.LY -> Color(0xFFF2C94C)
}

private fun SwitchHousing.color(): Color = when (this) {
    SwitchHousing.POLYCARBONATE -> Color(0xFFD9ECFF).copy(alpha = 0.28f)
    SwitchHousing.NYLON -> Color(0xFFE8DFCB)
    SwitchHousing.POM -> Color(0xFF3A3F4A)
    SwitchHousing.UHMWPE -> Color(0xFFF3F4F6).copy(alpha = 0.8f)
}

private val Gold = Color(0xFFE2B33C)

@Composable
fun SwitchStudioScreen(vm: KeyboardViewModel, onEquip: () -> Unit) {
    val spec = vm.switchSpec
    val led = spec.type.led()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(vm) { vm.messages.collect { snackbar.showSnackbar(it) } }

    Scaffold(containerColor = KC.Obsidian, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp)
                .padding(top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("SWITCH LAB", fontFamily = KC.Mono, fontSize = 11.sp, letterSpacing = 3.sp, color = KC.Cyan)
                    Text(vm.buildName.ifBlank { "Untitled build" }, style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold, color = KC.TextHi, maxLines = 1)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MonoBadge(vm.switchBadge().uppercase(), color = KC.TextHi, accent = led)
                    if (vm.hasUnsavedChanges) MonoBadge("UNSAVED", color = KC.Amber, accent = KC.Amber)
                }
            }

            GlassPanel {
                SectionLabel("Cross-section", trailing = { MonoBadge("TAP TO PRESS", color = KC.TextMid) })
                SwitchCrossSection(spec, onBottomOut = { scope.launch { SwitchSound.play(spec) } })
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Readout("ACTUATION", "${spec.actuationForce()} g", led, Modifier.weight(1f))
                    Readout("BOTTOM-OUT", "${spec.bottomOutForce()} g", led, Modifier.weight(1f))
                    Readout("PRE-TRAVEL", "%.1f mm".format(spec.preTravelMm()), led, Modifier.weight(1f))
                }
            }

            GlassPanel {
                SectionLabel("Switch type", trailing = { MonoBadge(spec.type.api.uppercase(), color = KC.TextHi, accent = led) })
                HardwareSegmented(
                    options = SwitchType.entries.map { it.api },
                    selectedIndex = spec.type.ordinal,
                    onSelect = { vm.changeSwitchType(SwitchType.entries[it]) },
                    ledColor = led
                )
                Text(spec.type.blurb, style = MaterialTheme.typography.bodySmall, color = KC.TextMid)
                ForceCurve(spec, led)
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("0 mm", fontFamily = KC.Mono, fontSize = 10.sp, color = KC.TextLo)
                    Text("force vs travel", fontFamily = KC.Mono, fontSize = 10.sp, color = KC.TextLo)
                    Text("4 mm", fontFamily = KC.Mono, fontSize = 10.sp, color = KC.TextLo)
                }
            }

            GlassPanel(spacing = 18.dp) {
                HardwareSlider(
                    label = "Spring weight",
                    valueText = "${spec.springWeight} g · ${spec.weightClass().uppercase()}",
                    value = spec.springWeight.toFloat(),
                    onValueChange = vm::changeSpringWeight,
                    valueRange = SwitchSpec.MIN_WEIGHT.toFloat()..SwitchSpec.MAX_WEIGHT.toFloat(),
                    accent = led
                )
            }

            GlassPanel {
                SectionLabel("Housing material")
                ChoiceRow(SwitchHousing.entries, spec.housing, { it.api }, vm::changeHousing, led, swatch = { it.color() })
                Text("Sound: ${spec.housing.sound}", style = MaterialTheme.typography.bodySmall, color = KC.TextMid)
                Spacer(Modifier.height(4.dp))
                SectionLabel("Stem material")
                ChoiceRow(SwitchStem.entries, spec.stem, { it.api }, vm::changeStem, led,
                    swatch = { spec.copy(stem = it).stemColor() })
                Text("Feel: ${spec.stem.feel}", style = MaterialTheme.typography.bodySmall, color = KC.TextMid)
            }

            GlassPanel {
                SectionLabel("Mods")
                ToggleRow("Krytox 205g0 Hand-Lubed", "Grease on the stem rails and spring for a smoother, deeper press.",
                    spec.isLubed, vm::changeLubed, led)
                ToggleRow("Deskeys Filmed", "Thin film between the housing halves to kill wobble and rattle.",
                    spec.isFilmed, vm::changeFilmed, led)
            }

            GlassPanel {
                SectionLabel("Sound signature", trailing = { MonoBadge(spec.soundProfile().substringBefore(" ·").uppercase(), color = KC.TextHi) })
                SignatureBar("THOCK", spec.thock(), Color(0xFF8E7CFF))
                SignatureBar("CLACK", spec.clack(), KC.Cyan)
                SignatureBar("SMOOTHNESS", spec.smoothness(), Color(0xFF39D98A))
                SignatureBar("TACTILITY", spec.tactility(), KC.Amber)
                Text(spec.soundProfile(), style = MaterialTheme.typography.bodySmall, color = KC.TextMid)
            }

            GlassPanel {
                SectionLabel("Equip")
                Text(
                    "These switch settings are already live on \"${vm.buildName.ifBlank { "your build" }}\". " +
                        "Save to store them with the board in your account.",
                    style = MaterialTheme.typography.bodySmall, color = KC.TextMid
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    GhostButton("TO BOARD", onEquip, color = KC.Cyan)
                    GlowButton(
                        text = if (vm.presetId == null) "Equip & Save" else "Equip & Update",
                        onClick = vm::saveToCloud,
                        loading = vm.saving,
                        loadingText = "Saving",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun Readout(label: String, value: String, accent: Color, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.3f))
            .border(1.dp, KC.Hairline, RoundedCornerShape(12.dp)).padding(vertical = 8.dp, horizontal = 10.dp)
    ) {
        Text(label, fontFamily = KC.Mono, fontSize = 9.sp, letterSpacing = 1.sp, color = KC.TextLo, maxLines = 1)
        Text(value, fontFamily = KC.Mono, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = accent, maxLines = 1)
    }
}

@Composable
private fun SignatureBar(label: String, value: Float, color: Color) {
    val v by animateFloatAsState(value, spring(dampingRatio = 0.7f, stiffness = 200f), label = label)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontFamily = KC.Mono, fontSize = 10.sp, letterSpacing = 1.sp, color = KC.TextMid, modifier = Modifier.width(92.dp))
        Box(Modifier.weight(1f).height(10.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.4f))) {
            Box(
                Modifier.fillMaxWidth(v.coerceIn(0f, 1f)).height(10.dp).clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.5f), color)))
            )
        }
        Text("%2d".format((v * 10).toInt()), fontFamily = KC.Mono, fontSize = 11.sp, color = KC.TextHi,
            modifier = Modifier.padding(start = 8.dp).width(18.dp))
    }
}

@Composable
private fun SwitchCrossSection(spec: SwitchSpec, onBottomOut: () -> Unit) {
    val press = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val measurer = rememberTextMeasurer()
    val actuationPoint = spec.preTravelMm() / spec.totalTravelMm()

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(250.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF0E1420), Color(0xFF070A10))))
            .pointerInput(spec) {
                detectTapGestures(onPress = {
                    scope.launch {
                        press.animateTo(1f, tween(durationMillis = 70 + spec.springWeight))
                        onBottomOut()
                    }
                    tryAwaitRelease()
                    scope.launch { press.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = 500f)) }
                })
            }
    ) {
        drawCrossSection(spec, press.value, actuationPoint, measurer)
    }
}

private fun DrawScope.drawCrossSection(spec: SwitchSpec, p: Float, actuationPoint: Float, measurer: TextMeasurer) {
    for (i in 1..4) {
        val y = size.height * i / 5f
        drawLine(Color.White.copy(alpha = 0.04f), Offset(0f, y), Offset(size.width, y))
    }
    val cx = size.width * 0.38f
    val u = size.height / 10f
    val housing = spec.housing.color()
    val outline = Color.White.copy(alpha = 0.35f)
    val sw = 1.2.dp.toPx()

    val baseY = u * 9f
    val midY = u * 5.6f
    val topY = u * 3.3f
    val halfW = u * 2.6f
    val travel = u * 1.4f
    val dy = travel * p

    val springTop = midY - u * 0.2f + dy
    val springBottom = baseY - u * 0.6f
    val coils = 7
    val coilW = u * 0.75f
    val coil = Path().apply {
        moveTo(cx - coilW, springBottom)
        for (i in 1..coils * 2) {
            val y = springBottom - (springBottom - springTop) * i / (coils * 2f)
            lineTo(if (i % 2 == 0) cx - coilW else cx + coilW, y)
        }
    }

    val bottom = Path().apply {
        moveTo(cx - halfW, midY)
        lineTo(cx + halfW, midY)
        lineTo(cx + halfW * 0.85f, baseY)
        lineTo(cx - halfW * 0.85f, baseY)
        close()
    }
    drawPath(bottom, housing.copy(alpha = housing.alpha * 0.75f))
    drawPath(bottom, outline, style = Stroke(sw))
    drawRect(Color.Black.copy(alpha = 0.35f), Offset(cx - coilW * 1.4f, midY), Size(coilW * 2.8f, baseY - midY - u * 0.4f))
    drawPath(coil, Color(0xFFB8C2CF), style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round))
    drawRect(outline, Offset(cx - u * 0.25f, baseY), Size(u * 0.5f, u * 0.5f))

    val leafX = cx + halfW * 0.55f
    val actuated = p >= actuationPoint
    if (actuated) {
        val c = Offset(leafX, midY + u * 1.6f)
        drawCircle(Brush.radialGradient(listOf(Gold.copy(alpha = 0.55f), Color.Transparent), center = c, radius = u * 1.8f), radius = u * 1.8f, center = c)
    }
    val leafBend = if (actuated) 0f else u * 0.35f
    drawLine(Gold, Offset(leafX + u * 0.3f, baseY - u * 0.2f), Offset(leafX + u * 0.3f, midY + u * 0.4f), 2.dp.toPx())
    drawLine(if (actuated) Gold else Gold.copy(alpha = 0.8f), Offset(leafX - u * 0.1f, baseY - u * 0.2f),
        Offset(leafX - u * 0.1f + leafBend, midY + u * 0.6f), 2.dp.toPx())

    val stemColor = spec.stemColor()
    val sliderTop = topY + u * 0.6f + dy
    val sliderH = u * 2.4f
    drawRoundRect(stemColor, Offset(cx - u * 1.2f, sliderTop), Size(u * 2.4f, sliderH), CornerRadius(3.dp.toPx()))
    drawRoundRect(Color.White.copy(alpha = 0.18f), Offset(cx - u * 1.2f, sliderTop), Size(u * 2.4f, u * 0.25f), CornerRadius(3.dp.toPx()))
    if (spec.type != SwitchType.LINEAR) {
        val bump = Path().apply {
            moveTo(cx + u * 1.2f, sliderTop + sliderH * 0.55f)
            lineTo(cx + u * 1.55f, sliderTop + sliderH * 0.72f)
            lineTo(cx + u * 1.2f, sliderTop + sliderH * 0.9f)
            close()
        }
        drawPath(bump, stemColor)
    }
    if (spec.type == SwitchType.CLICKY) {
        drawRect(Color(0xFF2D6BFF), Offset(cx - u * 1.45f, sliderTop + sliderH * 0.6f), Size(u * 0.25f, sliderH * 0.4f))
    }
    val crossTop = topY - u * 1.3f + dy
    drawRect(stemColor, Offset(cx - u * 0.18f, crossTop), Size(u * 0.36f, u * 1.95f))
    drawRect(stemColor, Offset(cx - u * 0.6f, crossTop + u * 0.25f), Size(u * 1.2f, u * 0.32f))

    val top = Path().apply {
        moveTo(cx - halfW, midY)
        lineTo(cx - halfW * 0.78f, topY)
        lineTo(cx - u * 0.75f, topY)
        lineTo(cx - u * 0.75f, topY + u * 0.5f)
        lineTo(cx - u * 1.35f, topY + u * 0.5f)
        lineTo(cx - u * 1.35f, midY)
        close()
        moveTo(cx + halfW, midY)
        lineTo(cx + halfW * 0.78f, topY)
        lineTo(cx + u * 0.75f, topY)
        lineTo(cx + u * 0.75f, topY + u * 0.5f)
        lineTo(cx + u * 1.35f, topY + u * 0.5f)
        lineTo(cx + u * 1.35f, midY)
        close()
    }
    drawPath(top, housing)
    drawPath(top, outline, style = Stroke(sw))
    if (spec.isFilmed) {
        drawLine(Color(0xFF9AE6B4), Offset(cx - halfW, midY), Offset(cx - u * 1.35f, midY), 2.5.dp.toPx())
        drawLine(Color(0xFF9AE6B4), Offset(cx + u * 1.35f, midY), Offset(cx + halfW, midY), 2.5.dp.toPx())
    }
    if (spec.isLubed) {
        drawLine(Color.White.copy(alpha = 0.35f), Offset(cx - u * 1.25f, sliderTop + u * 0.3f),
            Offset(cx - u * 1.25f, sliderTop + sliderH - u * 0.3f), 1.5.dp.toPx())
    }

    val labelX = size.width * 0.7f
    val style = TextStyle(fontFamily = KC.Mono, fontSize = 9.sp, color = KC.TextMid, letterSpacing = 1.sp)
    fun label(text: String, y: Float, anchorX: Float, color: Color = KC.TextMid) {
        drawLine(Color.White.copy(alpha = 0.18f), Offset(anchorX, y), Offset(labelX - 4.dp.toPx(), y), 1f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
        drawText(measurer, text, Offset(labelX, y - 6.dp.toPx()), style.copy(color = color))
    }
    label("STEM ${spec.stem.api.uppercase()}", topY - u * 0.9f, cx + u * 0.6f)
    label("TOP HOUSING", topY + u * 0.9f, cx + halfW * 0.9f)
    label(if (actuated) "LEAF ● CLOSED" else "GOLD LEAF", midY + u * 1.75f, leafX + u * 0.4f, if (actuated) Gold else KC.TextMid)
    label("SPRING ${spec.springWeight}G", midY + u * 0.45f, cx + coilW)
    label("BOTTOM HOUSING", baseY - u * 0.35f, cx + halfW * 0.86f)

    drawText(measurer, "%.1f / %.1f mm".format(spec.totalTravelMm() * p, spec.totalTravelMm()), Offset(10.dp.toPx(), 8.dp.toPx()),
        style.copy(color = if (actuated) Gold else KC.TextLo))
}

@Composable
private fun ForceCurve(spec: SwitchSpec, color: Color) {
    val weight by animateFloatAsState(
        (spec.springWeight - SwitchSpec.MIN_WEIGHT).toFloat() / (SwitchSpec.MAX_WEIGHT - SwitchSpec.MIN_WEIGHT),
        label = "spring"
    )
    Canvas(
        Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.35f))
    ) {
        val w = size.width
        val h = size.height
        for (i in 1..3) {
            val y = h * i / 4f
            drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, y), Offset(w, y),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
        }
        val start = 0.25f + 0.25f * weight
        val end = 0.55f + 0.35f * weight
        fun force(x: Float): Float {
            val base = start + (end - start) * x
            val bump = when (spec.type) {
                SwitchType.LINEAR -> 0f
                SwitchType.TACTILE -> 0.18f * kotlin.math.exp(-((x - 0.35f) * (x - 0.35f)) / 0.012f)
                SwitchType.CLICKY -> if (x < 0.4f) 0.25f * (x / 0.4f) * (x / 0.4f) else -0.08f * kotlin.math.exp(-(x - 0.4f) / 0.08f)
            }
            return (base + bump).coerceIn(0.05f, 0.98f)
        }
        val path = Path()
        val steps = 60
        for (i in 0..steps) {
            val x = i / steps.toFloat()
            val px = x * w
            val py = h - force(x) * h
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        drawPath(path, color.copy(alpha = 0.25f), style = Stroke(width = 10f))
        drawPath(path, color, style = Stroke(width = 4f))
        val ax = w * spec.preTravelMm() / spec.totalTravelMm()
        drawLine(Color.White.copy(alpha = 0.25f), Offset(ax, 0f), Offset(ax, h),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f)))
        drawCircle(color, radius = 7f, center = Offset(ax, h - force(ax / w) * h))
    }
}

@Composable
private fun <T> ChoiceRow(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onPick: (T) -> Unit,
    led: Color,
    swatch: (T) -> Color
) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            val active = option == selected
            val shape = RoundedCornerShape(12.dp)
            Row(
                Modifier
                    .clip(shape)
                    .background(if (active) KC.PanelRaised else Color.Black.copy(alpha = 0.3f))
                    .border(1.dp, if (active) led.copy(alpha = 0.7f) else KC.Hairline, shape)
                    .clickable { onPick(option) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(12.dp).clip(CircleShape).background(swatch(option))
                        .border(1.dp, if (active) led else Color.White.copy(alpha = 0.25f), CircleShape)
                )
                Spacer(Modifier.width(8.dp))
                Text(label(option).uppercase(), fontFamily = KC.Mono, fontSize = 11.sp, letterSpacing = 1.sp,
                    color = if (active) KC.TextHi else KC.TextMid)
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit, led: Color) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onChange(!checked) }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = KC.TextHi, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, color = KC.TextMid, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.width(12.dp))
        val knob by animateFloatAsState(if (checked) 1f else 0f, spring(dampingRatio = 0.6f), label = "toggle")
        Box(
            Modifier.size(width = 48.dp, height = 26.dp).clip(CircleShape)
                .background(if (checked) led.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.45f))
                .border(1.dp, if (checked) led.copy(alpha = 0.8f) else KC.Hairline, CircleShape)
                .padding(3.dp)
        ) {
            Box(
                Modifier.offset(x = (22 * knob).dp).size(20.dp).clip(CircleShape)
                    .background(if (checked) led else KC.TextLo)
            )
        }
    }
}
