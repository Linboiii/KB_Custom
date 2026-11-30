package com.example.keyconfig.model

import androidx.compose.ui.graphics.Color

enum class KeyboardLayoutType(val displayName: String, val isImplemented: Boolean = true) {
    LAYOUT_60("60% Compact", true),
    LAYOUT_65("65% Compact", true),
    LAYOUT_75("75% Compact", true),
    LAYOUT_TKL("TKL / 80% (Soon)", false),
    LAYOUT_100("100% Full (Soon)", false)
}

enum class KeyCategory {
    ALPHA, MODIFIER, ACCENT
}

enum class RgbMode(val label: String) {
    OFF("Off"),
    SOLID("Solid"),
    BREATHING("Breathing"),
    RAINBOW_WAVE("Rainbow Wave")
}

enum class InteractionMode(val label: String) {
    TEST("Test Mode"),
    REMAP("Remap Mode")
}

data class KeyModel(
    val id: String,
    val primaryLegend: String,
    val secondaryLegend: String = "",
    val widthUnit: Float = 1.0f,
    val category: KeyCategory = KeyCategory.ALPHA
)

data class KeyboardPreset(
    val name: String,
    val alphaColor: Color,
    val alphaTextColor: Color,
    val modifierColor: Color,
    val modifierTextColor: Color,
    val accentColor: Color,
    val accentTextColor: Color,
    val caseColor: Color,
    val defaultRgbColor: Color
)

data class KeyboardUiState(
    val layout: KeyboardLayoutType = KeyboardLayoutType.LAYOUT_65,
    val rows: List<List<KeyModel>> = LayoutRepository.getLayout(KeyboardLayoutType.LAYOUT_65),
    val selectedPresetName: String = "Cyberpunk Neon",
    val alphaColor: Color = Color(0xFF1E2235),
    val alphaTextColor: Color = Color(0xFF00F0FF),
    val modifierColor: Color = Color(0xFF131624),
    val modifierTextColor: Color = Color(0xFFFF2A85),
    val accentColor: Color = Color(0xFFFF2A85),
    val accentTextColor: Color = Color(0xFFFFFFFF),
    val caseColor: Color = Color(0xFF0D0F18),
    val rgbMode: RgbMode = RgbMode.RAINBOW_WAVE,
    val rgbColor: Color = Color(0xFF00F0FF),
    val rgbBrightness: Float = 0.85f,
    val isFnLayerActive: Boolean = false,
    val interactionMode: InteractionMode = InteractionMode.TEST,
    val lastTypedPreview: String = "",
    val remappingKey: KeyModel? = null
)

object PresetRepository {
    val presets = listOf(
        KeyboardPreset(
            name = "Cyberpunk Neon",
            alphaColor = Color(0xFF1E2235),
            alphaTextColor = Color(0xFF00F0FF),
            modifierColor = Color(0xFF131624),
            modifierTextColor = Color(0xFFFF2A85),
            accentColor = Color(0xFFFF2A85),
            accentTextColor = Color(0xFFFFFFFF),
            caseColor = Color(0xFF0D0F18),
            defaultRgbColor = Color(0xFF00F0FF)
        ),
        KeyboardPreset(
            name = "Botanical Green",
            alphaColor = Color(0xFFE8ECE6),
            alphaTextColor = Color(0xFF2D4739),
            modifierColor = Color(0xFF3E5C4B),
            modifierTextColor = Color(0xFFDCE4DC),
            accentColor = Color(0xFF88A896),
            accentTextColor = Color(0xFF1A2921),
            caseColor = Color(0xFF223329),
            defaultRgbColor = Color(0xFF6EE7B7)
        ),
        KeyboardPreset(
            name = "Retro Cream",
            alphaColor = Color(0xFFEBE4D5),
            alphaTextColor = Color(0xFF3B3731),
            modifierColor = Color(0xFFC4B9A5),
            modifierTextColor = Color(0xFF2B2823),
            accentColor = Color(0xFFD9534F),
            accentTextColor = Color(0xFFFFFFFF),
            caseColor = Color(0xFFA89E8C),
            defaultRgbColor = Color(0xFFF59E0B)
        ),
        KeyboardPreset(
            name = "Stealth Dark",
            alphaColor = Color(0xFF232529),
            alphaTextColor = Color(0xFF9CA3AF),
            modifierColor = Color(0xFF18191C),
            modifierTextColor = Color(0xFF6B7280),
            accentColor = Color(0xFF374151),
            accentTextColor = Color(0xFFF3F4F6),
            caseColor = Color(0xFF101113),
            defaultRgbColor = Color(0xFF818CF8)
        )
    )
}

object LayoutRepository {
    private fun k(
        id: String,
        primary: String,
        secondary: String = "",
        w: Float = 1.0f,
        cat: KeyCategory = KeyCategory.ALPHA
    ) = KeyModel(id, primary, secondary, w, cat)

    fun getLayout(type: KeyboardLayoutType): List<List<KeyModel>> {
        return when (type) {
            KeyboardLayoutType.LAYOUT_60 -> build60()
            KeyboardLayoutType.LAYOUT_65 -> build65()
            KeyboardLayoutType.LAYOUT_75 -> build75()
            else -> build65()
        }
    }

    private fun build60(): List<List<KeyModel>> = listOf(
        listOf(
            k("esc", "ESC", "~", 1f, KeyCategory.ACCENT),
            k("1", "1", "F1"), k("2", "2", "F2"), k("3", "3", "F3"), k("4", "4", "F4"),
            k("5", "5", "F5"), k("6", "6", "F6"), k("7", "7", "F7"), k("8", "8", "F8"),
            k("9", "9", "F9"), k("0", "0", "F10"), k("min", "-", "F11"), k("eq", "=", "F12"),
            k("bsp", "⌫", "DEL", 2.0f, KeyCategory.MODIFIER)
        ),
        listOf(
            k("tab", "TAB", "", 1.5f, KeyCategory.MODIFIER),
            k("q", "Q"), k("w", "W", "↑"), k("e", "E"), k("r", "R"), k("t", "T"),
            k("y", "Y"), k("u", "U"), k("i", "I"), k("o", "O"), k("p", "P"),
            k("lb", "[", "{"), k("rb", "]", "}"),
            k("bsl", "\\", "|", 1.5f, KeyCategory.MODIFIER)
        ),
        listOf(
            k("caps", "CAPS", "CTRL", 1.75f, KeyCategory.MODIFIER),
            k("a", "A", "←"), k("s", "S", "↓"), k("d", "D", "→"), k("f", "F"), k("g", "G"),
            k("h", "H"), k("j", "J"), k("k", "K"), k("l", "L"), k("sc", ";", ":"), k("qt", "'", "\""),
            k("ent", "ENTER", "", 2.25f, KeyCategory.ACCENT)
        ),
        listOf(
            k("lsh", "SHIFT", "", 2.25f, KeyCategory.MODIFIER),
            k("z", "Z"), k("x", "X"), k("c", "C"), k("v", "V"), k("b", "B"),
            k("n", "N"), k("m", "M"), k("cm", ",", "<"), k("dt", ".", ">"), k("sl", "/", "?"),
            k("rsh", "SHIFT", "", 2.75f, KeyCategory.MODIFIER)
        ),
        listOf(
            k("lctl", "CTRL", "", 1.25f, KeyCategory.MODIFIER),
            k("win", "WIN", "", 1.25f, KeyCategory.MODIFIER),
            k("lalt", "ALT", "", 1.25f, KeyCategory.MODIFIER),
            k("spc", "SPACE", "", 6.25f, KeyCategory.ALPHA),
            k("ralt", "ALT", "", 1.25f, KeyCategory.MODIFIER),
            k("fn", "FN", "", 1.25f, KeyCategory.ACCENT),
            k("menu", "MENU", "", 1.25f, KeyCategory.MODIFIER),
            k("rctl", "CTRL", "", 1.25f, KeyCategory.MODIFIER)
        )
    )

    private fun build65(): List<List<KeyModel>> = listOf(
        listOf(
            k("esc", "ESC", "~", 1f, KeyCategory.ACCENT),
            k("1", "1", "F1"), k("2", "2", "F2"), k("3", "3", "F3"), k("4", "4", "F4"),
            k("5", "5", "F5"), k("6", "6", "F6"), k("7", "7", "F7"), k("8", "8", "F8"),
            k("9", "9", "F9"), k("0", "0", "F10"), k("min", "-", "F11"), k("eq", "=", "F12"),
            k("bsp", "⌫", "", 2.0f, KeyCategory.MODIFIER),
            k("del", "DEL", "INS", 1f, KeyCategory.MODIFIER)
        ),
        listOf(
            k("tab", "TAB", "", 1.5f, KeyCategory.MODIFIER),
            k("q", "Q"), k("w", "W"), k("e", "E"), k("r", "R"), k("t", "T"),
            k("y", "Y"), k("u", "U"), k("i", "I"), k("o", "O"), k("p", "P"),
            k("lb", "[", "{"), k("rb", "]", "}"),
            k("bsl", "\\", "|", 1.5f, KeyCategory.MODIFIER),
            k("pgup", "PGUP", "HOME", 1f, KeyCategory.MODIFIER)
        ),
        listOf(
            k("caps", "CAPS", "", 1.75f, KeyCategory.MODIFIER),
            k("a", "A"), k("s", "S"), k("d", "D"), k("f", "F"), k("g", "G"),
            k("h", "H"), k("j", "J"), k("k", "K"), k("l", "L"), k("sc", ";", ":"), k("qt", "'", "\""),
            k("ent", "ENTER", "", 2.25f, KeyCategory.ACCENT),
            k("pgdn", "PGDN", "END", 1f, KeyCategory.MODIFIER)
        ),
        listOf(
            k("lsh", "SHIFT", "", 2.25f, KeyCategory.MODIFIER),
            k("z", "Z"), k("x", "X"), k("c", "C"), k("v", "V"), k("b", "B"),
            k("n", "N"), k("m", "M"), k("cm", ",", "<"), k("dt", ".", ">"), k("sl", "/", "?"),
            k("rsh", "SHIFT", "", 1.75f, KeyCategory.MODIFIER),
            k("up", "↑", "VOL+", 1f, KeyCategory.ACCENT),
            k("end", "END", "", 1f, KeyCategory.MODIFIER)
        ),
        listOf(
            k("lctl", "CTRL", "", 1.25f, KeyCategory.MODIFIER),
            k("win", "WIN", "", 1.25f, KeyCategory.MODIFIER),
            k("lalt", "ALT", "", 1.25f, KeyCategory.MODIFIER),
            k("spc", "SPACE", "", 6.25f, KeyCategory.ALPHA),
            k("ralt", "ALT", "", 1f, KeyCategory.MODIFIER),
            k("fn", "FN", "", 1f, KeyCategory.ACCENT),
            k("rctl", "CTRL", "", 1f, KeyCategory.MODIFIER),
            k("left", "←", "PREV", 1f, KeyCategory.ACCENT),
            k("down", "↓", "VOL-", 1f, KeyCategory.ACCENT),
            k("right", "→", "NEXT", 1f, KeyCategory.ACCENT)
        )
    )

    private fun build75(): List<List<KeyModel>> {
        val fRow = listOf(
            k("esc", "ESC", "", 1f, KeyCategory.ACCENT),
            k("f1", "F1", "BRI-", 1f, KeyCategory.ALPHA),
            k("f2", "F2", "BRI+", 1f, KeyCategory.ALPHA),
            k("f3", "F3", "", 1f, KeyCategory.ALPHA),
            k("f4", "F4", "", 1f, KeyCategory.ALPHA),
            k("f5", "F5", "", 1f, KeyCategory.MODIFIER),
            k("f6", "F6", "", 1f, KeyCategory.MODIFIER),
            k("f7", "F7", "PREV", 1f, KeyCategory.MODIFIER),
            k("f8", "F8", "PLAY", 1f, KeyCategory.MODIFIER),
            k("f9", "F9", "NEXT", 1f, KeyCategory.ALPHA),
            k("f10", "F10", "MUTE", 1f, KeyCategory.ALPHA),
            k("f11", "F11", "VOL-", 1f, KeyCategory.ALPHA),
            k("f12", "F12", "VOL+", 1f, KeyCategory.ALPHA),
            k("prt", "PRT", "", 1f, KeyCategory.MODIFIER),
            k("del75", "DEL", "", 1f, KeyCategory.ACCENT)
        )
        return listOf(fRow) + build65()
    }
}
