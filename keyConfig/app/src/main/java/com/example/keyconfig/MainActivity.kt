package com.example.keyconfig

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    private val vm: KeyboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = darkColorScheme()) { AppScreen(vm) } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScreen(vm: KeyboardViewModel) {
    val ctx = LocalContext.current
    var target by remember { mutableStateOf(ColorTarget.ALPHAS) }

    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { ctx.contentResolver.openOutputStream(it)?.use { s -> s.write(vm.toJson().toByteArray()) } }
    }
    val loader = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            val text = ctx.contentResolver.openInputStream(it)?.bufferedReader()?.use { r -> r.readText() }
            runCatching { vm.loadJson(text ?: error("File kosong")) }
                .onFailure { e -> Toast.makeText(ctx, "Gagal memuat: ${e.message}", Toast.LENGTH_LONG).show() }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("Keyboard Configurator") }) }) { pad ->
        Column(
            Modifier.padding(pad).padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Layout switcher
            Section("Layout") {
                ChipRow(Layouts.names, vm.layoutName, { it }) { vm.setLayout(it) }
            }

            // 2. Preview
            KeyboardCanvas(vm)
            ChipRow(listOf(0, 1), vm.layer, { if (it == 0) "Layer 0" else "Layer 1 (FN)" }) { vm.changeLayer(it) }
            Text("Tap keycap untuk remap", style = MaterialTheme.typography.bodySmall)

            // 3. RGB
            Section("RGB Lighting") {
                ChipRow(RgbMode.values().toList(), vm.rgbMode, { it.label }) { vm.changeRgbMode(it) }
                if (vm.rgbMode != RgbMode.OFF && vm.rgbMode != RgbMode.RAINBOW)
                    SwatchRow(Presets.palette) { vm.changeRgbColor(it) }
            }

            // 4. Colorway
            Section("Colorway") {
                ChipRow(Presets.all, null, { it.name }) { vm.applyPreset(it) }
                ChipRow(ColorTarget.values().toList(), target, { it.label }) { target = it }
                SwatchRow(Presets.palette) { vm.setColor(target, it) }
            }

            // 5. File actions
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { saver.launch("keyboard_config.json") }) { Text("Save") }
                OutlinedButton(onClick = { loader.launch(arrayOf("application/json")) }) { Text("Load") }
                OutlinedButton(onClick = { exportPng(ctx, vm) }) { Text("Export PNG") }
            }
        }
    }

    vm.selected?.let { key ->
        RemapDialog(
            key = key, layer = vm.layer, current = vm.labelFor(key),
            onDismiss = { vm.selected = null },
            onSave = { vm.remap(key, it); vm.selected = null },
            onReset = { vm.resetKey(key); vm.selected = null }
        )
    }
}

@Composable
fun KeyboardCanvas(vm: KeyboardViewModel) {
    val keys = vm.keys
    val phase by rememberInfiniteTransition(label = "rgb").animateFloat(
        0f, 1f, infiniteRepeatable(tween(4000, easing = LinearEasing), RepeatMode.Restart), label = "phase"
    )
    Card {
        Canvas(
            Modifier.fillMaxWidth().aspectRatio(BoardGeometry.aspect(keys))
                .pointerInput(keys) {
                    detectTapGestures { off ->
                        vm.selected = BoardGeometry(keys, size.width.toFloat()).hitTest(off.x, off.y)
                    }
                }
        ) {
            val geo = BoardGeometry(keys, size.width)
            drawIntoCanvas {
                renderKeyboard(
                    it.nativeCanvas, geo, vm.colorway, vm.rgbMode, vm.rgbColor, phase,
                    { k -> vm.labelFor(k) }, vm.selected?.id
                )
            }
        }
    }
}

@Composable
fun RemapDialog(
    key: KeyDef, layer: Int, current: String,
    onDismiss: () -> Unit, onSave: (String) -> Unit, onReset: () -> Unit
) {
    var text by remember(key.id, layer) { mutableStateOf(current) }
    val common = listOf("Esc", "Tab", "Ctrl", "Alt", "Shift", "Space", "Enter", "Del", "Home", "End",
        "PgUp", "PgDn", "Vol+", "Vol-", "Mute", "Play", "F1", "F5", "F12")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Remap \"${key.label}\" · Layer $layer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(text, { text = it.take(8) }, label = { Text("Keycode") }, singleLine = true)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    common.forEach { c -> AssistChip(onClick = { text = c }, label = { Text(c) }) }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text("Save") } },
        dismissButton = {
            Row {
                TextButton(onClick = onReset) { Text("Reset") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

// ---------- Komponen kecil ----------
@Composable
fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ChipRow(items: List<T>, selected: T?, label: (T) -> String, onPick: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { FilterChip(selected = it == selected, onClick = { onPick(it) }, label = { Text(label(it)) }) }
    }
}

@Composable
fun SwatchRow(colors: List<Int>, onPick: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        colors.forEach {
            Box(
                Modifier.size(34.dp).clip(CircleShape).background(Color(it))
                    .border(1.dp, Color.Gray, CircleShape).clickable { onPick(it) }
            )
        }
    }
}

// ---------- Export PNG ke galeri (Pictures/KeyConfigurator) ----------
fun exportPng(ctx: Context, vm: KeyboardViewModel) {
    val geo = BoardGeometry(vm.keys, 1800f)
    val bmp = Bitmap.createBitmap(geo.width.toInt(), geo.height.toInt(), Bitmap.Config.ARGB_8888)
    renderKeyboard(android.graphics.Canvas(bmp), geo, vm.colorway, vm.rgbMode, vm.rgbColor, 0.25f,
        { vm.labelFor(it) }, null)

    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "keyboard_${System.currentTimeMillis()}.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/KeyConfigurator")
    }
    val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
    val ok = uri != null && ctx.contentResolver.openOutputStream(uri)?.use {
        bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
    } == true
    Toast.makeText(ctx, if (ok) "Tersimpan di Pictures/KeyConfigurator" else "Export gagal", Toast.LENGTH_SHORT).show()
}
