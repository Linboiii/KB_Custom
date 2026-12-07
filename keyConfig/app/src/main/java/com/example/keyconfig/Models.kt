package com.example.keyconfig

enum class KeyType { ALPHA, MOD, ACCENT }

/** Names match the backend's rgbMode values exactly. */
enum class RgbMode(val label: String) {
    OFF("Off"), SOLID("Solid"), BREATHING("Breathing"), RAINBOW_WAVE("Rainbow Wave"), PULSING("Pulsing");

    companion object {
        fun fromApi(value: String?) = entries.firstOrNull { it.name == value } ?: RAINBOW_WAVE
    }
}

/** Case finish. Anodized uses the colorway's case color; the others have fixed looks. */
enum class CaseMaterial(val label: String, val code: String) {
    ANODIZED("Anodized Aluminum", "AL-6063"),
    POLYCARBONATE("Frosted Polycarbonate", "PC-FROST"),
    BRASS("Brass", "CuZn-260"),
    NAVY("Navy Anodized", "AL-NAVY"),
    CARBON("Matte Carbon", "CF-MATTE");

    companion object {
        fun fromKey(value: String?) = entries.firstOrNull { it.name == value } ?: ANODIZED
    }
}

enum class ColorTarget(val label: String) { ALPHAS("Alphas"), MODS("Modifiers"), ACCENTS("Accents"), CASE("Case") }

/** Satu keycap pada grid. x, y, w dalam satuan "u" (1u = keycap standar). */
data class KeyDef(
    val id: String,
    val label: String,
    val x: Float,
    val y: Float,
    val w: Float,
    val type: KeyType
)

/** Warna ARGB (Int). Warna legend dipilih otomatis berdasarkan kontras. */
data class Colorway(val case: Int, val alphas: Int, val mods: Int, val accents: Int)

/** Built-in colorway preset (not the same as a cloud-saved build). */
data class ColorPreset(val name: String, val colorway: Colorway, val rgbColor: Int)

object Presets {
    val all = listOf(
        ColorPreset("Cyberpunk", Colorway(0xFF0F0F1A.toInt(), 0xFF1B1B2F.toInt(), 0xFF2D1B4E.toInt(), 0xFFFF2A6D.toInt()), 0xFF05D9E8.toInt()),
        ColorPreset("Botanical", Colorway(0xFFDAD7CD.toInt(), 0xFFF2F0E6.toInt(), 0xFF8FA98F.toInt(), 0xFF3A5A40.toInt()), 0xFF95D5B2.toInt()),
        ColorPreset("Retro 9009", Colorway(0xFFC9C3B6.toInt(), 0xFFE3DED1.toInt(), 0xFF9B9A96.toInt(), 0xFFB5463A.toInt()), 0xFF7FB89A.toInt()),
        ColorPreset("Stealth", Colorway(0xFF0B0B0B.toInt(), 0xFF1C1C1C.toInt(), 0xFF151515.toInt(), 0xFF2B2B2B.toInt()), 0xFFB0B0B0.toInt()),
        ColorPreset("Sakura", Colorway(0xFFF5E1E7.toInt(), 0xFFFFFFFF.toInt(), 0xFFF4B6C8.toInt(), 0xFFD64F7A.toInt()), 0xFFFF8FB1.toInt())
    )
    val palette = listOf(
        0xFFFFFFFF, 0xFFE8E4D8, 0xFF9A9A9A, 0xFF333333, 0xFF111111, 0xFFC0392B, 0xFFFF2A6D, 0xFFE67E22,
        0xFFF1C40F, 0xFF27AE60, 0xFF8FA98F, 0xFF05D9E8, 0xFF2980B9, 0xFF8E44AD, 0xFFF4B6C8
    ).map { it.toInt() }
}

object Layouts {
    val names = listOf("60%", "65%", "75%", "TKL", "100%")

    private val cache = mutableMapOf<String, List<KeyDef>>()
    fun get(name: String): List<KeyDef> = cache.getOrPut(name) { build(rowsOf(name)) }

    // ---------- Definisi baris (format: "Label" atau "Label:lebar", "_:lebar" = jarak kosong) ----------
    private const val NUM = "1 2 3 4 5 6 7 8 9 0 - = Bksp:2"
    private const val TAB = "Tab:1.5 Q W E R T Y U I O P [ ] \\:1.5"
    private const val CAPS = "Caps:1.75 A S D F G H J K L ; ' Enter:2.25"

    private fun rowsOf(name: String): List<String> = when (name) {
        "60%" -> listOf(
            "Esc $NUM", TAB, CAPS,
            "Shift:2.25 Z X C V B N M , . / Shift:2.75",
            "Ctrl:1.25 Win:1.25 Alt:1.25 Space:6.25 Alt:1.25 FN:1.25 Menu:1.25 Ctrl:1.25"
        )
        "65%" -> listOf(
            "Esc $NUM Del", "$TAB PgUp", "$CAPS PgDn",
            "Shift:2.25 Z X C V B N M , . / Shift:1.75 ↑ End",
            "Ctrl:1.25 Win:1.25 Alt:1.25 Space:6.25 Alt FN Ctrl ← ↓ →"
        )
        "75%" -> listOf(
            "Esc F1 F2 F3 F4 F5 F6 F7 F8 F9 F10 F11 F12 PrtSc Ins Del",
            "` $NUM Home", "$TAB PgUp", "$CAPS PgDn",
            "Shift:2.25 Z X C V B N M , . / Shift:1.75 ↑ End",
            "Ctrl:1.25 Win:1.25 Alt:1.25 Space:6.25 Alt FN Ctrl ← ↓ →"
        )
        "TKL" -> tkl()
        else -> tkl().let { t ->
            val extra = listOf(
                "", " _:0.25 NumLk / * -", " _:0.25 7 8 9 +", " _:3.5 4 5 6 =",
                " _:1.25 1 2 3 Ent", " _:0.25 0:2 . ,"
            )
            t.mapIndexed { i, r -> r + extra[i] }
        }
    }

    private fun tkl() = listOf(
        "Esc _:1 F1 F2 F3 F4 _:0.5 F5 F6 F7 F8 _:0.5 F9 F10 F11 F12 _:0.25 PrtSc ScrLk Pause",
        "` $NUM _:0.25 Ins Home PgUp",
        "$TAB _:0.25 Del End PgDn",
        CAPS,
        "Shift:2.25 Z X C V B N M , . / Shift:2.75 _:1.25 ↑",
        "Ctrl:1.25 Win:1.25 Alt:1.25 Space:6.25 Alt:1.25 Win:1.25 Menu:1.25 Ctrl:1.25 _:0.25 ← ↓ →"
    )

    private val accents = setOf("Esc", "Enter", "Ent", "Bksp", "FN")
    private val arrows = setOf("←", "↑", "↓", "→")

    private fun typeOf(label: String) = when {
        label in accents -> KeyType.ACCENT
        label == "Space" -> KeyType.ALPHA
        label in arrows -> KeyType.MOD
        label.length > 1 -> KeyType.MOD
        else -> KeyType.ALPHA
    }

    private fun build(rows: List<String>): List<KeyDef> {
        val out = mutableListOf<KeyDef>()
        rows.forEachIndexed { r, row ->
            var x = 0f
            row.trim().split(Regex("\\s+")).forEachIndexed { c, tok ->
                val w = tok.substringAfterLast(':', "").toFloatOrNull()
                val label = if (w != null) tok.substringBeforeLast(':') else tok
                val width = w ?: 1f
                if (label != "_") out += KeyDef("r${r}c$c", label, x, r.toFloat(), width, typeOf(label))
                x += width
            }
        }
        return out
    }
}
