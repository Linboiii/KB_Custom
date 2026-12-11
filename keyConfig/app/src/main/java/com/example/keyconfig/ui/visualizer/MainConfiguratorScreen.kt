package com.example.keyconfig.ui.visualizer

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import com.example.keyconfig.ui.common.studioFieldColors
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyconfig.BoardGeometry
import com.example.keyconfig.BuildDesign
import com.example.keyconfig.CaseMaterial
import com.example.keyconfig.ColorPreset
import com.example.keyconfig.ColorTarget
import com.example.keyconfig.EditTool
import com.example.keyconfig.KeyDef
import com.example.keyconfig.KeyboardViewModel
import com.example.keyconfig.Layouts
import com.example.keyconfig.Presets
import com.example.keyconfig.RgbMode
import com.example.keyconfig.baseColorOf
import com.example.keyconfig.renderKeyboard
import com.example.keyconfig.toHex
import com.example.keyconfig.ui.common.ColorWheel
import com.example.keyconfig.ui.common.GhostButton
import com.example.keyconfig.ui.common.GlassPanel
import com.example.keyconfig.ui.common.GlowButton
import com.example.keyconfig.ui.common.HardwareSegmented
import com.example.keyconfig.ui.common.HardwareSlider
import com.example.keyconfig.ui.common.HudPill
import com.example.keyconfig.ui.common.KeycapSwatch
import com.example.keyconfig.ui.common.MonoBadge
import com.example.keyconfig.ui.common.SectionLabel
import com.example.keyconfig.ui.common.SwatchRow
import com.example.keyconfig.ui.common.studioFieldColors
import com.example.keyconfig.ui.theme.KC
import kotlinx.coroutines.launch
import kotlin.math.sin

private enum class DeckTarget(val label: String) { ALPHAS("Alphas"), MODS("Mods"), ACCENTS("Accents"), BRUSH("Brush") }

private val ZOOM_STEPS = listOf(1f, 1.4f, 1.8f, 2.4f)
private const val MAX_ZOOM = 2.6f

private val LED_PALETTE = listOf(
    0xFF05D9E8, 0xFFFF2A6D, 0xFF00FF9C, 0xFFFFB547, 0xFF8E44FF, 0xFFFFFFFF, 0xFF2D7BFF, 0xFFFF5A1F
).map { it.toInt() }

private fun EditTool.code() = when (this) { EditTool.PRESS -> "TEST"; EditTool.PAINT -> "PAINT"; EditTool.REMAP -> "REMAP" }
private fun EditTool.led() = when (this) { EditTool.PRESS -> KC.Cyan; EditTool.PAINT -> KC.Amber; EditTool.REMAP -> KC.Magenta }

@Composable
fun MainConfiguratorScreen(vm: KeyboardViewModel, onNewBuild: () -> Unit, onOpenSwitchLab: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var showSave by remember { mutableStateOf(false) }
    var deckTab by rememberSaveable { mutableIntStateOf(0) }
    var target by rememberSaveable { mutableStateOf(DeckTarget.ALPHAS) }
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()

    LaunchedEffect(vm) { vm.messages.collect { snackbar.showSnackbar(it) } }

    Scaffold(
        containerColor = KC.Obsidian,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = { StudioTopBar(vm, onNew = onNewBuild, onExport = { exportPng(ctx, vm) }, onSave = { showSave = true }) }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            DeskmatStage(
                vm = vm,
                zoom = zoom,
                hScroll = hScroll,
                vScroll = vScroll,
                onZoomCycle = { zoom = ZOOM_STEPS.firstOrNull { it > zoom + 0.05f } ?: 1f },
                onPinch = { factor -> zoom = (zoom * factor).coerceIn(1f, MAX_ZOOM) },
                onOpenSwitchLab = onOpenSwitchLab,
                onReset = {
                    zoom = 1f
                    scope.launch { hScroll.animateScrollTo(0) }
                    scope.launch { vScroll.animateScrollTo(0) }
                },
                modifier = Modifier.fillMaxWidth().weight(0.44f).padding(horizontal = 12.dp)
            )
            HardwareSegmented(
                options = listOf("Colorway", "Case", "RGB", "Keymap"),
                selectedIndex = deckTab,
                onSelect = { deckTab = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)
            )
            Column(
                Modifier
                    .weight(0.56f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (deckTab) {
                    0 -> ColorwayDeck(vm, target) { t ->
                        target = t
                        if (t == DeckTarget.BRUSH) vm.changeTool(EditTool.PAINT)
                        else if (vm.tool == EditTool.PAINT) vm.changeTool(EditTool.PRESS)
                    }
                    1 -> CaseDeck(vm)
                    2 -> RgbDeck(vm)
                    else -> KeymapDeck(vm)
                }
            }
        }
    }

    vm.editingKey?.let { key ->
        RemapSheet(
            key = key,
            primary = vm.primaryLabel(key),
            fn = vm.fnLabel(key),
            onDismiss = vm::dismissRemap,
            onSave = { p, f -> vm.saveLegends(key, p, f) },
            onReset = { vm.resetLegends(key) }
        )
    }

    if (showSave) {
        SaveBuildDialog(
            vm = vm,
            onDismiss = { showSave = false },
            onConfirm = { showSave = false; vm.saveToCloud() }
        )
    }
}

@Composable
private fun StudioTopBar(vm: KeyboardViewModel, onNew: () -> Unit, onExport: () -> Unit, onSave: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(KC.Panel)
                .border(1.dp, KC.Hairline, RoundedCornerShape(12.dp)).clickable(onClick = onNew),
            contentAlignment = Alignment.Center
        ) { Text("+", color = KC.Cyan, fontSize = 24.sp, fontWeight = FontWeight.Light, modifier = Modifier.offset(y = (-1).dp)) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MonoBadge(vm.presetId?.let { "BUILD #%03d".format(it) } ?: "NEW BUILD")
                if (vm.hasUnsavedChanges) MonoBadge("UNSAVED", color = KC.Amber, accent = KC.Amber)
            }
            Spacer(Modifier.height(2.dp))
            BasicTextField(
                value = vm.buildName,
                onValueChange = vm::changeName,
                singleLine = true,
                textStyle = TextStyle(color = KC.TextHi, fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
                cursorBrush = SolidColor(KC.Cyan),
                decorationBox = { inner ->
                    Box {
                        if (vm.buildName.isEmpty()) Text("Name your build", color = KC.TextLo, fontSize = 19.sp)
                        inner()
                    }
                }
            )
        }
        GhostButton("PNG", onExport)
        Spacer(Modifier.width(8.dp))
        GlowButton(
            text = if (vm.presetId == null) "Save" else "Update",
            onClick = onSave,
            loading = vm.saving,
            loadingText = "Saving"
        )
    }
}

@Composable
private fun DeskmatStage(
    vm: KeyboardViewModel,
    zoom: Float,
    hScroll: ScrollState,
    vScroll: ScrollState,
    onZoomCycle: () -> Unit,
    onPinch: (Float) -> Unit,
    onOpenSwitchLab: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(22.dp)
    val keys = vm.keys
    BoxWithConstraints(modifier.clip(shape).deskmat().border(1.dp, KC.Hairline, shape).pinchToZoom(onPinch)) {
        val boardW = boardWidthFor(keys, maxWidth - 24.dp) * zoom
        val boardH = boardW / BoardGeometry.aspect(keys)
        val topSpace = ((maxHeight - boardH) / 2).coerceAtLeast(46.dp)
        val scrollsSideways = boardW > maxWidth - 24.dp

        Column(Modifier.fillMaxSize().verticalScroll(vScroll)) {
            Spacer(Modifier.height(topSpace))
            Row(Modifier.horizontalScroll(hScroll).padding(horizontal = 12.dp)) {
                KeyboardCanvas(
                    keys = keys,
                    style = vm.renderStyle,
                    primaryOf = vm::primaryLabel,
                    fnOf = vm::fnLabel,
                    activeLayer = vm.layer,
                    selectedId = vm.editingKey?.id ?: if (vm.tool == EditTool.REMAP) vm.inspectedKey?.id else null,
                    capsLock = vm.capsLock,
                    rgbSpeed = vm.rgbSpeed,
                    boardWidth = boardW,
                    onKeyTap = vm::onKeyTap
                )
            }
            Spacer(Modifier.height(46.dp))
        }

        Row(Modifier.align(Alignment.TopStart).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            var layoutMenu by remember { mutableStateOf(false) }
            Box {
                HudPill("${vm.layoutName} ▾", dot = KC.Cyan, onClick = { layoutMenu = true })
                StudioMenu(layoutMenu, { layoutMenu = false }) {
                    Layouts.names.forEach { name ->
                        StudioMenuItem(name, selected = name == vm.layoutName) { vm.setLayout(name); layoutMenu = false }
                    }
                }
            }
            HudPill(
                if (vm.layer == 0) "L0 BASE" else "L1 FN",
                dot = if (vm.layer == 1) KC.Magenta else KC.TextLo,
                active = vm.layer == 1,
                onClick = { vm.changeLayer(1 - vm.layer) }
            )
        }
        Box(Modifier.align(Alignment.TopEnd).padding(10.dp)) {
            var modeMenu by remember { mutableStateOf(false) }
            HudPill("${vm.tool.code()} ▾", dot = vm.tool.led(), onClick = { modeMenu = true })
            StudioMenu(modeMenu, { modeMenu = false }) {
                EditTool.entries.forEach { t ->
                    StudioMenuItem(t.code(), selected = t == vm.tool, dot = t.led()) { vm.changeTool(t); modeMenu = false }
                }
            }
        }

        Row(Modifier.align(Alignment.BottomStart).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            HudPill("${vm.switchSpec.type.api.uppercase()} ${vm.switchSpec.springWeight}G", dot = vm.switchSpec.type.led(), onClick = onOpenSwitchLab)
            if (scrollsSideways) MonoBadge("⇆", color = KC.Cyan)
        }
        Row(Modifier.align(Alignment.BottomEnd).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            HudPill("%.1f×".format(zoom), active = zoom > 1f, onClick = onZoomCycle)
            HudPill("⌖ CENTER", onClick = onReset)
        }
    }
}

private fun Modifier.pinchToZoom(onPinch: (Float) -> Unit) = this.pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.count { it.pressed } >= 2) {
                val factor = event.calculateZoom()
                if (factor != 1f) onPinch(factor)
                event.changes.forEach { if (it.positionChanged()) it.consume() }
            }
        } while (event.changes.any { it.pressed })
    }
}

@Composable
private fun SaveBuildDialog(vm: KeyboardViewModel, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val spec = vm.switchSpec
    val cw = vm.colorway
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KC.PanelSolid,
        title = { Text(if (vm.presetId == null) "Save build to cloud" else "Update build", color = KC.TextHi) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = vm.buildName,
                    onValueChange = vm::changeName,
                    singleLine = true,
                    label = { Text("Build name") },
                    colors = studioFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                SummaryHeader("BOARD")
                SummaryRow("Layout", "${vm.layoutName} · ${vm.keys.size} keys")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Colorway", fontFamily = KC.Mono, fontSize = 11.sp, color = KC.TextLo, modifier = Modifier.width(96.dp))
                    listOf(cw.alphas, cw.mods, cw.accents, cw.case).forEach {
                        Box(Modifier.padding(end = 4.dp).size(16.dp).clip(RoundedCornerShape(4.dp)).background(Color(it))
                            .border(1.dp, KC.HairlineStrong, RoundedCornerShape(4.dp)))
                    }
                }
                SummaryRow("Case", vm.caseMaterial.label)
                SummaryRow("RGB", "${vm.rgbMode.label} · ${(vm.rgbBrightness * 100).toInt()}%")
                SummaryRow("Keymap", "${vm.keymap.size} remap(s) · ${vm.keyColors.size} painted key(s)")
                SummaryHeader("SWITCH LAB")
                SummaryRow("Type", "${spec.type.api} · ${spec.springWeight} g")
                SummaryRow("Housing", spec.housing.api)
                SummaryRow("Stem", spec.stem.api)
                SummaryRow("Mods", listOfNotNull(if (spec.isLubed) "Lubed" else null, if (spec.isFilmed) "Filmed" else null)
                    .ifEmpty { listOf("Stock") }.joinToString(" · "))
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = vm.buildName.isNotBlank()) {
                Text(if (vm.presetId == null) "Save" else "Update", color = KC.Cyan, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SummaryHeader(text: String) {
    Text(text, fontFamily = KC.Mono, fontSize = 10.sp, letterSpacing = 2.sp, color = KC.Cyan, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row {
        Text(label, fontFamily = KC.Mono, fontSize = 11.sp, color = KC.TextLo, modifier = Modifier.width(96.dp))
        Text(value, fontFamily = KC.Mono, fontSize = 11.sp, color = KC.TextHi)
    }
}

private fun Modifier.deskmat() = this.drawBehind {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF101725), Color(0xFF080B12))))
    val step = 18.dp.toPx()
    var x = 0f
    while (x < size.width) { drawLine(Color.White.copy(alpha = 0.022f), Offset(x, 0f), Offset(x, size.height)); x += step }
    var y = 0f
    while (y < size.height) { drawLine(Color.White.copy(alpha = 0.022f), Offset(0f, y), Offset(size.width, y)); y += step }
    for (i in 0..7) {
        val path = Path()
        val y0 = size.height * (0.08f + i * 0.12f)
        var px = 0f
        while (px <= size.width + 12f) {
            val t = px / size.width
            val py = y0 + sin(t * 8.2f + i * 0.9f) * size.height * 0.035f + sin(t * 19f + i * 2.1f) * size.height * 0.012f
            if (px == 0f) path.moveTo(px, py) else path.lineTo(px, py)
            px += 10f
        }
        drawPath(path, Color.White.copy(alpha = 0.035f), style = Stroke(1.dp.toPx()))
    }
    drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)), center = center, radius = size.maxDimension * 0.72f))
    val inset = 6.dp.toPx()
    drawRoundRect(
        color = Color.White.copy(alpha = 0.13f),
        topLeft = Offset(inset, inset),
        size = Size(size.width - inset * 2, size.height - inset * 2),
        cornerRadius = CornerRadius(17.dp.toPx()),
        style = Stroke(1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))
    )
}

@Composable
private fun StudioMenu(expanded: Boolean, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = KC.PanelSolid,
        shape = RoundedCornerShape(14.dp)
    ) { content() }
}

@Composable
private fun StudioMenuItem(label: String, selected: Boolean, dot: Color? = null, onClick: () -> Unit) {
    DropdownMenuItem(
        text = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(dot ?: if (selected) KC.Cyan else KC.TextLo))
                Spacer(Modifier.width(10.dp))
                Text(label, fontFamily = KC.Mono, letterSpacing = 1.sp, color = if (selected) KC.Cyan else KC.TextHi)
            }
        },
        onClick = onClick
    )
}

@Composable
private fun ColorwayDeck(vm: KeyboardViewModel, target: DeckTarget, onTarget: (DeckTarget) -> Unit) {
    GlassPanel {
        SectionLabel("Colorway kits", trailing = { MonoBadge("${Presets.all.size} KITS") })
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Presets.all.forEach { preset ->
                PresetCard(preset, selected = vm.colorway == preset.colorway) { vm.applyPreset(preset) }
            }
        }
    }
    val current = when (target) {
        DeckTarget.ALPHAS -> vm.colorway.alphas
        DeckTarget.MODS -> vm.colorway.mods
        DeckTarget.ACCENTS -> vm.colorway.accents
        DeckTarget.BRUSH -> vm.paintColor
    }
    GlassPanel {
        SectionLabel("Keycap color", trailing = { MonoBadge(current.toHex(), color = KC.TextHi, accent = Color(current)) })
        HardwareSegmented(
            options = DeckTarget.entries.map { it.label },
            selectedIndex = target.ordinal,
            onSelect = { onTarget(DeckTarget.entries[it]) },
            ledColor = if (target == DeckTarget.BRUSH) KC.Amber else KC.Cyan
        )
        SwatchRow(Presets.palette, current, onPick = { c ->
            when (target) {
                DeckTarget.ALPHAS -> vm.setColor(ColorTarget.ALPHAS, c)
                DeckTarget.MODS -> vm.setColor(ColorTarget.MODS, c)
                DeckTarget.ACCENTS -> vm.setColor(ColorTarget.ACCENTS, c)
                DeckTarget.BRUSH -> vm.changePaintColor(c)
            }
        })
        if (target == DeckTarget.BRUSH) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (vm.tool == EditTool.PAINT) "Tap keys on the board to paint them. Tap again to remove."
                    else "Paint mode is off. Switch the mode to PAINT to use the brush.",
                    style = MaterialTheme.typography.bodySmall, color = KC.TextMid, modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                GhostButton("CLEAR ${vm.keyColors.size}", vm::clearPaint, color = KC.Danger, enabled = vm.keyColors.isNotEmpty())
            }
        }
    }
}

@Composable
private fun PresetCard(preset: ColorPreset, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .width(132.dp)
            .clip(shape)
            .background(if (selected) KC.Cyan.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.25f))
            .border(1.dp, if (selected) KC.Cyan.copy(alpha = 0.7f) else KC.Hairline, shape)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.height(36.dp)) {
            listOf(preset.colorway.alphas, preset.colorway.mods, preset.colorway.accents).forEachIndexed { i, c ->
                KeycapDot(c, Modifier.offset(x = (i * 22).dp))
            }
        }
        Text(preset.name, color = KC.TextHi, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1)
        Text(preset.colorway.accents.toHex(), fontFamily = KC.Mono, fontSize = 10.sp, color = KC.TextLo, letterSpacing = 0.8.sp)
    }
}

@Composable
private fun KeycapDot(color: Int, modifier: Modifier = Modifier) {
    Canvas(modifier.size(36.dp)) {
        val r = size.minDimension / 2
        drawCircle(Color.Black.copy(alpha = 0.55f), radius = r, center = center + Offset(0f, 2.dp.toPx()))
        drawCircle(Color(0xFF0B0F17), radius = r)
        drawCircle(Color(color), radius = r - 2.dp.toPx())
        drawCircle(
            Brush.radialGradient(listOf(Color.White.copy(alpha = 0.4f), Color.Transparent), center = Offset(size.width * 0.35f, size.height * 0.3f), radius = r),
            radius = r - 2.dp.toPx()
        )
        drawCircle(Color.Black.copy(alpha = 0.18f), radius = r * 0.55f, center = center + Offset(0f, r * 0.1f))
    }
}

@Composable
private fun CaseDeck(vm: KeyboardViewModel) {
    GlassPanel {
        SectionLabel("Case material", trailing = { MonoBadge(vm.caseMaterial.code, color = KC.TextHi) })
        CaseMaterial.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { m ->
                    MaterialCard(m, vm.colorway.case, selected = m == vm.caseMaterial, modifier = Modifier.weight(1f)) { vm.changeMaterial(m) }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    if (vm.caseMaterial == CaseMaterial.ANODIZED) {
        GlassPanel {
            SectionLabel("Anodize color", trailing = { MonoBadge(vm.colorway.case.toHex(), color = KC.TextHi, accent = Color(vm.colorway.case)) })
            SwatchRow(Presets.palette, vm.colorway.case, onPick = { vm.setColor(ColorTarget.CASE, it) })
        }
    }
    GlassPanel {
        SectionLabel("Switch plate")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(10.dp))
                    .background(Brush.radialGradient(listOf(Color(0xFF111826), KC.Plate)))
                    .border(1.dp, KC.Hairline, RoundedCornerShape(10.dp))
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Recessed plate bed", color = KC.TextHi, fontWeight = FontWeight.SemiBold)
                Text(
                    if (vm.caseMaterial == CaseMaterial.POLYCARBONATE) "Frosted PC lets the underglow diffuse through the case walls."
                    else "Visible between keycaps; catches the per-key backlight.",
                    style = MaterialTheme.typography.bodySmall, color = KC.TextMid
                )
            }
            MonoBadge("#090D16")
        }
    }
}

@Composable
private fun MaterialCard(material: CaseMaterial, caseColor: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .clip(shape)
            .background(if (selected) KC.Cyan.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.25f))
            .border(1.dp, if (selected) KC.Cyan.copy(alpha = 0.7f) else KC.Hairline, shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MaterialSwatch(material, caseColor, Modifier.fillMaxWidth().height(46.dp))
        Text(material.label, color = KC.TextHi, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(material.code, fontFamily = KC.Mono, fontSize = 10.sp, color = if (selected) KC.Cyan else KC.TextLo, letterSpacing = 1.sp)
    }
}

@Composable
private fun MaterialSwatch(material: CaseMaterial, caseColor: Int, modifier: Modifier) {
    Canvas(modifier) {
        val r = CornerRadius(10.dp.toPx())
        val (top, bottom) = when (material) {
            CaseMaterial.ANODIZED -> Color(caseColor).let { lerpColor(it, Color.White, 0.18f) to lerpColor(it, Color.Black, 0.3f) }
            CaseMaterial.NAVY -> Color(0xFF2B3A63) to Color(0xFF141C33)
            CaseMaterial.BRASS -> Color(0xFFE6C886) to Color(0xFF7E5E2C)
            CaseMaterial.CARBON -> Color(0xFF26272B) to Color(0xFF111215)
            CaseMaterial.POLYCARBONATE -> Color(0xFFF1F4F8) to Color(0xFFC9D1DB)
        }
        if (material == CaseMaterial.POLYCARBONATE) {
            drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF05D9E8), Color(0xFF8E44FF), Color(0xFFFF2A6D))), cornerRadius = r)
            drawRoundRect(Brush.verticalGradient(listOf(top.copy(alpha = 0.82f), bottom.copy(alpha = 0.78f))), cornerRadius = r)
        } else {
            drawRoundRect(Brush.verticalGradient(listOf(top, bottom)), cornerRadius = r)
        }
        if (material == CaseMaterial.CARBON) {
            var x = -size.height
            while (x < size.width) {
                drawLine(Color.White.copy(alpha = 0.05f), Offset(x, size.height), Offset(x + size.height, 0f))
                drawLine(Color.White.copy(alpha = 0.05f), Offset(x, 0f), Offset(x + size.height, size.height))
                x += 6.dp.toPx()
            }
        } else if (material != CaseMaterial.POLYCARBONATE) {
            var y = 0f
            var i = 0
            while (y < size.height) {
                drawLine(Color.White.copy(alpha = ((i * 37) % 7) * 0.012f), Offset(0f, y), Offset(size.width, y))
                y += 2.dp.toPx(); i++
            }
        }
        drawRoundRect(Color.White.copy(alpha = 0.5f), topLeft = Offset(r.x, 1.dp.toPx()), size = Size(size.width - r.x * 2, 1.dp.toPx()))
        drawRoundRect(Color.Black.copy(alpha = 0.35f), cornerRadius = r, style = Stroke(1.dp.toPx()))
    }
}

private fun lerpColor(a: Color, b: Color, t: Float) = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = 1f
)

@Composable
private fun RgbDeck(vm: KeyboardViewModel) {
    val on = vm.rgbMode != RgbMode.OFF
    val usesColor = on && vm.rgbMode != RgbMode.RAINBOW_WAVE
    val animated = vm.rgbMode == RgbMode.BREATHING || vm.rgbMode == RgbMode.RAINBOW_WAVE || vm.rgbMode == RgbMode.PULSING
    GlassPanel {
        SectionLabel("Lighting mode", trailing = {
            MonoBadge(if (on) vm.rgbMode.name.replace('_', ' ') else "LEDS OFF", color = KC.TextHi, accent = if (on) Color(vm.rgbColor) else null)
        })
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RgbMode.entries.forEach { m -> ModePill(m, active = m == vm.rgbMode, color = Color(vm.rgbColor)) { vm.changeRgbMode(m) } }
        }
    }
    GlassPanel {
        SectionLabel("Light color", trailing = { MonoBadge(vm.rgbColor.toHex(), color = KC.TextHi, accent = Color(vm.rgbColor)) })
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ColorWheel(vm.rgbColor, vm::changeRgbColor, enabled = usesColor)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LED_PALETTE.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { c -> KeycapSwatch(c, c == vm.rgbColor, onClick = { if (usesColor) vm.changeRgbColor(c) }, size = 30.dp) }
                    }
                }
                Text(
                    when {
                        !on -> "Lighting is off."
                        vm.rgbMode == RgbMode.RAINBOW_WAVE -> "Rainbow Wave cycles every hue."
                        else -> "Drag around the ring or tap a swatch."
                    },
                    style = MaterialTheme.typography.bodySmall, color = KC.TextMid
                )
            }
        }
    }
    GlassPanel(spacing = 18.dp) {
        HardwareSlider("Brightness", "${(vm.rgbBrightness * 100).toInt()}%", vm.rgbBrightness, vm::changeBrightness, enabled = on)
        HardwareSlider(
            "Animation speed", "%.2f×".format(vm.rgbSpeed), vm.rgbSpeed, vm::changeSpeed,
            valueRange = BuildDesign.MIN_SPEED..BuildDesign.MAX_SPEED, enabled = animated, accent = KC.Magenta
        )
    }
}

@Composable
private fun ModePill(mode: RgbMode, active: Boolean, color: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val led = when (mode) {
        RgbMode.OFF -> KC.TextLo
        RgbMode.RAINBOW_WAVE -> KC.Magenta
        else -> color
    }
    Row(
        Modifier
            .clip(shape)
            .background(if (active) KC.PanelRaised else Color.Black.copy(alpha = 0.3f))
            .border(1.dp, if (active) led.copy(alpha = 0.7f) else KC.Hairline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(8.dp)
                .drawBehind { if (active) drawCircle(led.copy(alpha = 0.45f), radius = size.minDimension * 1.3f) }
                .clip(CircleShape)
                .background(if (active) led else Color.White.copy(alpha = 0.15f))
        )
        Spacer(Modifier.width(8.dp))
        Text(mode.label.uppercase(), fontFamily = KC.Mono, fontSize = 11.sp, letterSpacing = 1.sp, color = if (active) KC.TextHi else KC.TextMid)
    }
}

@Composable
private fun KeymapDeck(vm: KeyboardViewModel) {
    GlassPanel {
        SectionLabel("Active layer")
        HardwareSegmented(listOf("L0 Base", "L1 FN"), vm.layer, vm::changeLayer, ledColor = if (vm.layer == 1) KC.Magenta else KC.Cyan)
        SectionLabel("Interaction mode")
        HardwareSegmented(EditTool.entries.map { it.code() }, vm.tool.ordinal, { vm.changeTool(EditTool.entries[it]) }, ledColor = vm.tool.led())
    }
    val key = vm.inspectedKey
    GlassPanel {
        SectionLabel("Key inspector", trailing = {
            if (key != null) {
                val remapped = vm.isRemapped(key)
                MonoBadge(if (remapped) "REMAPPED" else "DEFAULT", color = if (remapped) KC.Magenta else KC.TextMid, accent = if (remapped) KC.Magenta else null)
            }
        })
        if (key == null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                KeyPreview("?", "", 0xFF2A3142.toInt())
                Text("Tap any key on the board to inspect its bindings.", color = KC.TextMid, style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                KeyPreview(vm.primaryLabel(key), vm.fnLabel(key), baseColorOf(key, vm.renderStyle))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InspectorRow("KEY ID", key.id)
                    InspectorRow("SIZE", "%.2fu".format(key.w))
                    InspectorRow("GROUP", key.type.name)
                }
            }
            BindingRow("LAYER 0 · BASE", vm.primaryLabel(key), active = vm.layer == 0, color = KC.Cyan)
            BindingRow("LAYER 1 · FN", vm.fnLabel(key).ifEmpty { "—" }, active = vm.layer == 1, color = KC.Magenta)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                GlowButton("Edit bindings", { vm.openRemap(key) }, Modifier.weight(1f))
                if (vm.isRemapped(key)) GhostButton("RESET", { vm.resetLegends(key) }, color = KC.Danger)
            }
        }
    }
}

@Composable
private fun InspectorRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontFamily = KC.Mono, fontSize = 10.sp, letterSpacing = 1.2.sp, color = KC.TextLo, modifier = Modifier.width(64.dp))
        Text(value, fontFamily = KC.Mono, fontSize = 13.sp, color = KC.TextHi)
    }
}

@Composable
private fun BindingRow(label: String, value: String, active: Boolean, color: Color) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (active) color.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.25f))
            .border(1.dp, if (active) color.copy(alpha = 0.5f) else KC.Hairline, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(if (active) color else KC.TextLo))
        Spacer(Modifier.width(10.dp))
        Text(label, fontFamily = KC.Mono, fontSize = 11.sp, letterSpacing = 1.2.sp, color = KC.TextMid, modifier = Modifier.weight(1f))
        Text(value, fontFamily = KC.Mono, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (active) KC.TextHi else KC.TextMid)
    }
}

@Composable
private fun KeyPreview(primary: String, fn: String, color: Int) {
    val base = Color(color)
    val light = (0.299f * base.red + 0.587f * base.green + 0.114f * base.blue) > 0.55f
    val legend = if (light) Color(0xFF15171C) else Color(0xFFF2F4F8)
    Box(Modifier.size(68.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val r = CornerRadius(10.dp.toPx())
            drawRoundRect(Color(0xFF05070B), cornerRadius = CornerRadius(14.dp.toPx()), topLeft = Offset(-4.dp.toPx(), -4.dp.toPx()), size = Size(size.width + 8.dp.toPx(), size.height + 8.dp.toPx()))
            drawRoundRect(Color.Black.copy(alpha = 0.5f), topLeft = Offset(0f, 3.dp.toPx()), size = size, cornerRadius = r)
            drawRoundRect(Brush.verticalGradient(listOf(lerpColor(base, Color.Black, 0.25f), lerpColor(base, Color.Black, 0.45f))), cornerRadius = r)
            val face = Size(size.width - 8.dp.toPx(), size.height - 12.dp.toPx())
            val tl = Offset(4.dp.toPx(), 3.dp.toPx())
            drawRoundRect(Brush.verticalGradient(listOf(lerpColor(base, Color.White, 0.14f), base), startY = tl.y, endY = tl.y + face.height), topLeft = tl, size = face, cornerRadius = CornerRadius(8.dp.toPx()))
            drawRoundRect(
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.4f), Color.Transparent), startY = tl.y, endY = tl.y + face.height * 0.5f),
                topLeft = tl, size = face, cornerRadius = CornerRadius(8.dp.toPx()), style = Stroke(1.dp.toPx())
            )
        }
        Text(primary, color = legend, fontWeight = FontWeight.Bold, fontSize = if (primary.length <= 2) 16.sp else 11.sp, maxLines = 1,
            modifier = Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 7.dp))
        if (fn.isNotEmpty()) {
            Text(fn, color = if (light) Color(0xFF0B6E99) else KC.Cyan, fontSize = 10.sp, maxLines = 1,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 9.dp, bottom = 13.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RemapSheet(
    key: KeyDef,
    primary: String,
    fn: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
    onReset: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var primaryText by remember(key.id) { mutableStateOf(primary) }
    var fnText by remember(key.id) { mutableStateOf(fn) }
    var fillFn by remember(key.id) { mutableIntStateOf(0) }
    val quick = listOf(
        "Esc", "Tab", "Ctrl", "Alt", "Shift", "Space", "Enter", "Del", "Home", "End", "PgUp", "PgDn",
        "Vol+", "Vol-", "Mute", "Play", "Next", "Prev", "PrtSc", "F1", "F5", "F12", "RGB", "Bri+", "Bri-"
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = KC.PanelSolid) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp).imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Remap key", style = MaterialTheme.typography.titleLarge, color = KC.TextHi, modifier = Modifier.weight(1f))
                MonoBadge(key.id, color = KC.TextHi)
                MonoBadge("%.2fu".format(key.w))
            }
            OutlinedTextField(
                value = primaryText,
                onValueChange = { primaryText = it.take(8); fillFn = 0 },
                label = { Text("Layer 0 · primary legend (top-left)") },
                singleLine = true,
                colors = studioFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = fnText,
                onValueChange = { fnText = it.take(8); fillFn = 1 },
                label = { Text("Layer 1 · FN legend (bottom-right)") },
                singleLine = true,
                colors = studioFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            HardwareSegmented(listOf("Quick fill → L0", "Quick fill → FN"), fillFn, { fillFn = it }, ledColor = if (fillFn == 1) KC.Magenta else KC.Cyan)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                quick.forEach { c -> HudPill(c, onClick = { if (fillFn == 1) fnText = c else primaryText = c }) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                GhostButton("RESET", onReset, color = KC.Danger)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("Cancel", color = KC.TextMid) }
                GlowButton("Apply", { onSave(primaryText, fnText) })
            }
        }
    }
}

private fun exportPng(ctx: Context, vm: KeyboardViewModel) {
    val geo = BoardGeometry(vm.keys, 2400f)
    val bmp = Bitmap.createBitmap(geo.width.toInt(), geo.height.toInt(), Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    canvas.drawColor(0xFF070A10.toInt())
    renderKeyboard(
        canvas = canvas, geo = geo, style = vm.renderStyle, phase = 0.25f,
        primaryOf = vm::primaryLabel, fnOf = vm::fnLabel, activeLayer = vm.layer, capsLock = vm.capsLock
    )
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "keycraft_${System.currentTimeMillis()}.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/KeyCraft")
    }
    val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
    val ok = uri != null && ctx.contentResolver.openOutputStream(uri)?.use {
        bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
    } == true
    Toast.makeText(ctx, if (ok) "Saved to Pictures/KeyCraft" else "Export failed", Toast.LENGTH_SHORT).show()
}
