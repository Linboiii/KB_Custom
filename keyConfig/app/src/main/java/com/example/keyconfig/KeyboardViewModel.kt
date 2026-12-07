package com.example.keyconfig

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.keyconfig.data.KeyCraftRepository
import com.example.keyconfig.data.remote.ApiResult
import com.example.keyconfig.data.remote.PresetDto
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** What tapping a key does. */
enum class EditTool(val label: String) {
    PRESS("Test"), PAINT("Paint"), REMAP("Remap")
}

/**
 * State of the visualizer for one build. Created with the preset being opened,
 * or null for a brand-new build.
 */
class KeyboardViewModel(
    private val repository: KeyCraftRepository,
    initial: PresetDto?
) : ViewModel() {

    var presetId by mutableStateOf(initial?.id); private set
    var buildName by mutableStateOf("My Build")
    var layoutName by mutableStateOf("65%"); private set
    var colorway by mutableStateOf(Presets.all[0].colorway); private set
    var rgbMode by mutableStateOf(RgbMode.RAINBOW_WAVE); private set
    var rgbColor by mutableIntStateOf(Presets.all[0].rgbColor); private set
    var rgbBrightness by mutableFloatStateOf(0.8f); private set
    var rgbSpeed by mutableFloatStateOf(1f); private set
    var caseMaterial by mutableStateOf(CaseMaterial.ANODIZED); private set
    /** Last key tapped in any mode, shown in the Keymap inspector. */
    var inspectedKey by mutableStateOf<KeyDef?>(null); private set
    /** Toggled by tapping Caps in Test mode; lights the CAPS LED on the case. */
    var capsLock by mutableStateOf(false); private set
    var layer by mutableIntStateOf(0); private set
    var tool by mutableStateOf(EditTool.PRESS); private set
    var paintColor by mutableIntStateOf(0xFFFF2A6D.toInt()); private set
    var editingKey by mutableStateOf<KeyDef?>(null); private set
    var saving by mutableStateOf(false); private set
    var hasUnsavedChanges by mutableStateOf(false); private set

    /** "<layer>:<keyId>" -> custom legend */
    val keymap = mutableStateMapOf<String, String>()

    /** keyId -> painted ARGB color */
    val keyColors = mutableStateMapOf<String, Int>()

    private val _messages = Channel<String>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    val keys: List<KeyDef> get() = Layouts.get(layoutName)

    val renderStyle: RenderStyle
        get() = RenderStyle(colorway, keyColors, rgbMode, rgbColor, rgbBrightness, caseMaterial)

    init {
        if (initial != null) apply(BuildDesign.fromPreset(initial))
        else apply(BuildDesign())
        hasUnsavedChanges = false
    }

    // ---------- Legends ----------

    private val fnDefaults: Map<String, String> = buildMap {
        "1234567890".forEachIndexed { i, c -> put(c.toString(), "F${i + 1}") }
        put("-", "F11"); put("=", "F12")
        put("↑", "PgUp"); put("↓", "PgDn"); put("←", "Home"); put("→", "End")
        put("Esc", "`"); put("Bksp", "Del"); put("Caps", "FN")
        put("[", "Vol-"); put("]", "Vol+"); put("\\", "Mute")
        put("P", "Play"); put("O", "Prev"); put("I", "Next")
    }

    fun primaryLabel(k: KeyDef): String = keymap["0:${k.id}"] ?: k.label
    fun fnLabel(k: KeyDef): String = keymap["1:${k.id}"] ?: fnDefaults[k.label].orEmpty()

    // ---------- Edits ----------

    fun setLayout(name: String) {
        if (name == layoutName || name !in Layouts.names) return
        // Key ids differ per layout, so per-key edits can't carry over.
        layoutName = name
        keymap.clear()
        keyColors.clear()
        editingKey = null
        inspectedKey = null
        changed()
    }

    fun changeLayer(l: Int) { layer = l.coerceIn(0, 1) }
    fun changeTool(t: EditTool) { tool = t; editingKey = null }
    fun changeRgbMode(m: RgbMode) { rgbMode = m; changed() }
    fun changeRgbColor(c: Int) { rgbColor = c; changed() }
    fun changeBrightness(b: Float) { rgbBrightness = b.coerceIn(0f, 1f); changed() }
    fun changeSpeed(s: Float) { rgbSpeed = s.coerceIn(BuildDesign.MIN_SPEED, BuildDesign.MAX_SPEED); changed() }
    fun changeMaterial(m: CaseMaterial) { caseMaterial = m; changed() }
    fun changePaintColor(c: Int) { paintColor = c }
    fun changeName(n: String) { buildName = n.take(60); changed() }

    fun applyPreset(p: ColorPreset) {
        colorway = p.colorway
        rgbColor = p.rgbColor
        keyColors.clear()
        changed()
    }

    fun setColor(t: ColorTarget, c: Int) {
        colorway = when (t) {
            ColorTarget.CASE -> colorway.copy(case = c)
            ColorTarget.ALPHAS -> colorway.copy(alphas = c)
            ColorTarget.MODS -> colorway.copy(mods = c)
            ColorTarget.ACCENTS -> colorway.copy(accents = c)
        }
        changed()
    }

    fun colorOf(t: ColorTarget): Int = when (t) {
        ColorTarget.CASE -> colorway.case
        ColorTarget.ALPHAS -> colorway.alphas
        ColorTarget.MODS -> colorway.mods
        ColorTarget.ACCENTS -> colorway.accents
    }

    /** Called by the canvas after a tap on a key. */
    fun onKeyTap(k: KeyDef) {
        inspectedKey = k
        when (tool) {
            EditTool.PRESS -> if (k.label == "Caps") capsLock = !capsLock
            EditTool.PAINT -> {
                // Tapping with the same color again removes the paint
                if (keyColors[k.id] == paintColor) keyColors.remove(k.id) else keyColors[k.id] = paintColor
                changed()
            }
            EditTool.REMAP -> editingKey = k
        }
    }

    fun clearPaint() {
        if (keyColors.isEmpty()) return
        keyColors.clear()
        changed()
    }

    fun dismissRemap() { editingKey = null }

    /** Opens the remap sheet for a key from the Keymap inspector. */
    fun openRemap(k: KeyDef) { inspectedKey = k; editingKey = k }

    fun isRemapped(k: KeyDef) = keymap.containsKey("0:${k.id}") || keymap.containsKey("1:${k.id}")

    /** Saves both legends for a key. Blank or default text removes the override. */
    fun saveLegends(k: KeyDef, primary: String, fn: String) {
        setOverride("0:${k.id}", primary.trim(), k.label)
        setOverride("1:${k.id}", fn.trim(), fnDefaults[k.label].orEmpty())
        editingKey = null
        changed()
    }

    fun resetLegends(k: KeyDef) {
        keymap.remove("0:${k.id}")
        keymap.remove("1:${k.id}")
        editingKey = null
        changed()
    }

    private fun setOverride(key: String, value: String, default: String) {
        if (value.isEmpty() || value == default) keymap.remove(key) else keymap[key] = value
    }

    // ---------- Cloud save ----------

    fun design() = BuildDesign(
        name = buildName,
        layoutName = layoutName,
        colorway = colorway,
        rgbMode = rgbMode,
        rgbColor = rgbColor,
        rgbBrightness = rgbBrightness,
        rgbSpeed = rgbSpeed,
        caseMaterial = caseMaterial,
        keyColors = keyColors.toMap(),
        keymap = keymap.toMap()
    )

    /** POST for a new build, PUT for an existing one. */
    fun saveToCloud() {
        if (saving) return
        if (buildName.isBlank()) {
            _messages.trySend("Give your build a name first")
            return
        }
        saving = true
        viewModelScope.launch {
            val body = design().toRequest()
            val id = presetId
            val result = if (id == null) repository.createPreset(body) else repository.updatePreset(id, body)
            saving = false
            when (result) {
                is ApiResult.Success -> {
                    presetId = result.data.id
                    hasUnsavedChanges = false
                    _messages.send(if (id == null) "Saved \"${result.data.name}\" to the cloud" else "Build updated")
                }
                is ApiResult.Failure -> _messages.send(result.error.readable())
            }
        }
    }

    private fun apply(d: BuildDesign) {
        buildName = d.name
        layoutName = d.layoutName
        colorway = d.colorway
        rgbMode = d.rgbMode
        rgbColor = d.rgbColor
        rgbBrightness = d.rgbBrightness
        rgbSpeed = d.rgbSpeed
        caseMaterial = d.caseMaterial
        keyColors.clear(); keyColors.putAll(d.keyColors)
        keymap.clear(); keymap.putAll(d.keymap)
    }

    private fun changed() { hasUnsavedChanges = true }
}
