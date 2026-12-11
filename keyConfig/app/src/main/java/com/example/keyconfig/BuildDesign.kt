package com.example.keyconfig

import com.example.keyconfig.data.remote.PresetDto
import com.example.keyconfig.data.remote.PresetRequest
import org.json.JSONObject

data class BuildDesign(
    val name: String = "My Build",
    val layoutName: String = "65%",
    val colorway: Colorway = Presets.all[0].colorway,
    val rgbMode: RgbMode = RgbMode.RAINBOW_WAVE,
    val rgbColor: Int = Presets.all[0].rgbColor,
    val rgbBrightness: Float = 0.8f,
    val rgbSpeed: Float = 1f,
    val caseMaterial: CaseMaterial = CaseMaterial.ANODIZED,
    val keyColors: Map<String, Int> = emptyMap(),
    val keymap: Map<String, String> = emptyMap(),
    val switch: SwitchSpec = SwitchSpec()
) {
    fun toRequest() = PresetRequest(
        name = name.trim(),
        layoutType = layoutName,
        alphaColor = colorway.alphas.toHex(),
        modifierColor = colorway.mods.toHex(),
        accentColor = colorway.accents.toHex(),
        caseColor = colorway.case.toHex(),
        rgbMode = rgbMode.name,
        rgbBrightness = rgbBrightness.coerceIn(0f, 1f),
        customKeycapsJson = keycapsJson(),
        switchType = switch.type.api,
        switchHousing = switch.housing.api,
        switchStem = switch.stem.api,
        springWeight = switch.springWeight.coerceIn(SwitchSpec.MIN_WEIGHT, SwitchSpec.MAX_WEIGHT),
        isLubed = switch.isLubed,
        isFilmed = switch.isFilmed
    )

    private fun keycapsJson(): String {
        val keys = JSONObject()
        val ids = keyColors.keys + keymap.keys.map { it.substringAfter(':') }
        ids.forEach { id ->
            val entry = JSONObject()
            keyColors[id]?.let { entry.put("color", it.toHex()) }
            keymap["0:$id"]?.let { entry.put("label", it) }
            keymap["1:$id"]?.let { entry.put("fnLabel", it) }
            if (entry.length() > 0) keys.put(id, entry)
        }
        return JSONObject()
            .put("version", 1)
            .put("rgbColor", rgbColor.toHex())
            .put("caseMaterial", caseMaterial.name)
            .put("rgbSpeed", rgbSpeed.toDouble())
            .put("keys", keys)
            .toString()
    }

    companion object {
        const val MIN_SPEED = 0.25f
        const val MAX_SPEED = 2.5f

        fun fromPreset(p: PresetDto): BuildDesign {
            val d = BuildDesign()
            val json = runCatching { JSONObject(p.customKeycapsJson ?: "{}") }.getOrDefault(JSONObject())
            val keyColors = mutableMapOf<String, Int>()
            val keymap = mutableMapOf<String, String>()
            json.optJSONObject("keys")?.let { keys ->
                keys.keys().forEach { id ->
                    val e = keys.optJSONObject(id) ?: return@forEach
                    parseHex(e.optString("color"))?.let { keyColors[id] = it }
                    e.optString("label").takeIf { it.isNotEmpty() }?.let { keymap["0:$id"] = it }
                    e.optString("fnLabel").takeIf { it.isNotEmpty() }?.let { keymap["1:$id"] = it }
                }
            }
            return BuildDesign(
                name = p.name,
                layoutName = p.layoutType.takeIf { it in Layouts.names } ?: d.layoutName,
                colorway = Colorway(
                    case = parseHex(p.caseColor) ?: d.colorway.case,
                    alphas = parseHex(p.alphaColor) ?: d.colorway.alphas,
                    mods = parseHex(p.modifierColor) ?: d.colorway.mods,
                    accents = parseHex(p.accentColor) ?: d.colorway.accents
                ),
                rgbMode = RgbMode.fromApi(p.rgbMode),
                rgbColor = parseHex(json.optString("rgbColor")) ?: d.rgbColor,
                rgbBrightness = p.rgbBrightness.coerceIn(0f, 1f),
                rgbSpeed = json.optDouble("rgbSpeed", 1.0).toFloat().coerceIn(MIN_SPEED, MAX_SPEED),
                caseMaterial = CaseMaterial.fromKey(json.optString("caseMaterial")),
                keyColors = keyColors,
                keymap = keymap,
                switch = SwitchSpec.fromPreset(p)
            )
        }
    }
}

fun Int.toHex(): String {
    val alpha = (this ushr 24) and 0xFF
    return if (alpha == 0xFF) String.format("#%06X", this and 0xFFFFFF)
    else String.format("#%08X", this)
}

fun parseHex(value: String?): Int? {
    if (value.isNullOrBlank()) return null
    val hex = value.trim().removePrefix("#")
    return when (hex.length) {
        6 -> hex.toLongOrNull(16)?.let { (0xFF000000 or it).toInt() }
        8 -> hex.toLongOrNull(16)?.toInt()
        else -> null
    }
}
