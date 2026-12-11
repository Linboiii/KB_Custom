package com.example.keyconfig.ui.visualizer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyconfig.KeyboardViewModel
import com.example.keyconfig.SwitchHousing
import com.example.keyconfig.SwitchSpec
import com.example.keyconfig.SwitchStem
import com.example.keyconfig.SwitchType
import com.example.keyconfig.ui.common.GlassPanel
import com.example.keyconfig.ui.common.HardwareSegmented
import com.example.keyconfig.ui.common.HardwareSlider
import com.example.keyconfig.ui.common.MonoBadge
import com.example.keyconfig.ui.common.SectionLabel
import com.example.keyconfig.ui.theme.KC

private fun SwitchType.led(): Color = when (this) {
    SwitchType.LINEAR -> Color(0xFFFF4F5E)
    SwitchType.TACTILE -> Color(0xFFB07A4A)
    SwitchType.CLICKY -> Color(0xFF4F8BFF)
}

@Composable
fun SwitchStudioDeck(vm: KeyboardViewModel) {
    val spec = vm.switchSpec
    val led = spec.type.led()

    GlassPanel {
        SectionLabel("Switch type", trailing = { MonoBadge(spec.type.api.uppercase(), color = KC.TextHi, accent = led) })
        HardwareSegmented(
            options = SwitchType.entries.map { it.api },
            selectedIndex = spec.type.ordinal,
            onSelect = { vm.changeSwitchType(SwitchType.entries[it]) },
            ledColor = led
        )
        Text(spec.type.blurb, style = MaterialTheme.typography.bodySmall, color = KC.TextMid)
    }

    GlassPanel {
        SectionLabel("Force curve", trailing = { MonoBadge("${spec.springWeight}G · ${spec.weightClass().uppercase()}", color = KC.TextHi) })
        ForceCurve(spec, led)
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("0 mm", fontFamily = KC.Mono, fontSize = 10.sp, color = KC.TextLo)
            Text("travel →", fontFamily = KC.Mono, fontSize = 10.sp, color = KC.TextLo)
            Text("4 mm", fontFamily = KC.Mono, fontSize = 10.sp, color = KC.TextLo)
        }
    }

    GlassPanel(spacing = 18.dp) {
        HardwareSlider(
            label = "Spring weight",
            valueText = "${spec.springWeight} g",
            value = spec.springWeight.toFloat(),
            onValueChange = vm::changeSpringWeight,
            valueRange = SwitchSpec.MIN_WEIGHT.toFloat()..SwitchSpec.MAX_WEIGHT.toFloat(),
            accent = led
        )
    }

    GlassPanel {
        SectionLabel("Housing")
        ChoiceRow(
            options = SwitchHousing.entries,
            selected = spec.housing,
            label = { it.api },
            onPick = vm::changeHousing,
            led = led
        )
        Text("Sound: ${spec.housing.sound}", style = MaterialTheme.typography.bodySmall, color = KC.TextMid)
        Spacer(Modifier.height(4.dp))
        SectionLabel("Stem")
        ChoiceRow(
            options = SwitchStem.entries,
            selected = spec.stem,
            label = { it.api },
            onPick = vm::changeStem,
            led = led
        )
        Text("Feel: ${spec.stem.feel}", style = MaterialTheme.typography.bodySmall, color = KC.TextMid)
    }

    GlassPanel {
        SectionLabel("Mods")
        ToggleRow("Lubed", "Grease on the stem and spring for a smoother press.", spec.isLubed, vm::changeLubed, led)
        ToggleRow("Filmed", "A thin film between housing halves to stop wobble.", spec.isFilmed, vm::changeFilmed, led)
    }

    GlassPanel {
        SectionLabel("Sound profile")
        Text(spec.soundProfile(), style = MaterialTheme.typography.titleMedium, color = KC.TextHi, fontWeight = FontWeight.SemiBold)
        Text(
            "${spec.type.api} · ${spec.housing.api} housing · ${spec.stem.api} stem · ${spec.springWeight} g" +
                (if (spec.isLubed) " · lubed" else "") + (if (spec.isFilmed) " · filmed" else ""),
            fontFamily = KC.Mono, fontSize = 11.sp, color = KC.TextMid
        )
        Text("Press Save / Update at the top to store these switch settings with the build.",
            style = MaterialTheme.typography.bodySmall, color = KC.TextLo)
    }
}

@Composable
private fun ForceCurve(spec: SwitchSpec, color: Color) {
    val weight by animateFloatAsState(
        (spec.springWeight - SwitchSpec.MIN_WEIGHT).toFloat() / (SwitchSpec.MAX_WEIGHT - SwitchSpec.MIN_WEIGHT),
        label = "spring"
    )
    Canvas(
        Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.35f))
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
        val ax = w * 0.5f
        drawLine(Color.White.copy(alpha = 0.25f), Offset(ax, 0f), Offset(ax, h),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f)))
        drawCircle(color, radius = 7f, center = Offset(ax, h - force(0.5f) * h))
    }
}

@Composable
private fun <T> ChoiceRow(options: List<T>, selected: T, label: (T) -> String, onPick: (T) -> Unit, led: Color) {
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
                Box(Modifier.size(8.dp).clip(CircleShape).background(if (active) led else Color.White.copy(alpha = 0.15f)))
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
        val knob by animateFloatAsState(if (checked) 1f else 0f, label = "toggle")
        Box(
            Modifier.size(width = 48.dp, height = 26.dp).clip(CircleShape)
                .background(if (checked) led.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.45f))
                .border(1.dp, if (checked) led.copy(alpha = 0.8f) else KC.Hairline, CircleShape)
                .padding(3.dp)
        ) {
            Box(
                Modifier.padding(start = (22 * knob).dp).size(20.dp).clip(CircleShape)
                    .background(if (checked) led else KC.TextLo)
            )
        }
    }
}
