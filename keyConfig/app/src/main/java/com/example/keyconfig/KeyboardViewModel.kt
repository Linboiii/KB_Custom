package com.example.keyconfig

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import org.json.JSONObject

class KeyboardViewModel : ViewModel() {

    var layoutName by mutableStateOf("60%"); private set
    var colorway by mutableStateOf(Presets.all[0].colorway); private set
    var rgbMode by mutableStateOf(RgbMode.RAINBOW); private set
    var rgbColor by mutableStateOf(0xFF00BCD4.toInt()); private set
    var layer by mutableStateOf(0); private set
    var selected by mutableStateOf<KeyDef?>(null)

    /** Keymap override. Key: "<layer>:<keyId>" -> keycode. */
    val keymap = mutableStateMapOf<String, String>()

    val keys: List<KeyDef> get() = Layouts.get(layoutName)

    private val fnDefaults: Map<String, String> = buildMap {
        "1234567890".forEachIndexed { i, c -> put(c.toString(), "F${i + 1}") }
        put("-", "F11"); put("=", "F12")
        put("↑", "PgUp"); put("↓", "PgDn"); put("←", "Home"); put("→", "End")
    }

    fun labelFor(k: KeyDef, l: Int = layer): String =
        keymap["$l:${k.id}"] ?: if (l == 1) fnDefaults[k.label] ?: "" else k.label

    fun setLayout(name: String) {
        if (name == layoutName) return
        layoutName = name; keymap.clear(); selected = null
    }

    fun changeLayer (l: Int) { layer = l }
    fun changeRgbMode (m: RgbMode) { rgbMode = m }
    fun changeRgbColor (c: Int) { rgbColor = c }
    fun applyPreset(p: Preset) { colorway = p.colorway }

    fun setColor(t: ColorTarget, c: Int) {
        colorway = when (t) {
            ColorTarget.CASE -> colorway.copy(case = c)
            ColorTarget.ALPHAS -> colorway.copy(alphas = c)
            ColorTarget.MODS -> colorway.copy(mods = c)
            ColorTarget.ACCENTS -> colorway.copy(accents = c)
        }
    }

    fun remap(k: KeyDef, value: String) {
        if (value.isBlank()) keymap.remove("$layer:${k.id}") else keymap["$layer:${k.id}"] = value.trim()
    }

    fun resetKey(k: KeyDef) { keymap.remove("$layer:${k.id}") }

    // ---------- Save / Load (JSON) ----------
    fun toJson(): String = JSONObject().apply {
        put("version", 1)
        put("layout", layoutName)
        put("colorway", JSONObject().apply {
            put("case", colorway.case); put("alphas", colorway.alphas)
            put("mods", colorway.mods); put("accents", colorway.accents)
        })
        put("rgb", JSONObject().apply { put("mode", rgbMode.name); put("color", rgbColor) })
        put("keymap", JSONObject().apply { keymap.forEach { (k, v) -> put(k, v) } })
    }.toString(2)

    /** Melempar exception jika format tidak valid; state tidak berubah jika gagal. */
    fun loadJson(json: String) {
        val o = JSONObject(json)
        val ln = o.getString("layout")
        require(ln in Layouts.names) { "Layout tidak dikenal: $ln" }
        val c = o.getJSONObject("colorway")
        val newCw = Colorway(c.getInt("case"), c.getInt("alphas"), c.getInt("mods"), c.getInt("accents"))
        val r = o.getJSONObject("rgb")
        val mode = RgbMode.valueOf(r.getString("mode"))
        val color = r.getInt("color")
        val km = o.getJSONObject("keymap")

        layoutName = ln; colorway = newCw; rgbMode = mode; rgbColor = color
        keymap.clear()
        km.keys().forEach { keymap[it] = km.getString(it) }
        selected = null
    }
}
