package com.example.keyconfig

enum class KeyType { ALPHA, MOD, ACCENT }

enum class RgbMode(val label: String) {
    OFF("Off"), STATIC("Static"), RAINBOW("Rainbow"), BREATHING("Breathing"), WAVE("Wave")
}

enum class ColorTarget(val label: String) { CASE("Case"), ALPHAS("Alphas"), MODS("Mods"), ACCENTS("Accents") }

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

data class Preset(val name: String, val colorway: Colorway)

object Presets {
    val all = listOf(
        Preset("Classic", Colorway(0xFF333333.toInt(), 0xFFE8E4D8.toInt(), 0xFF9A9A9A.toInt(), 0xFFC0392B.toInt())),
        Preset("Dark Mode", Colorway(0xFF111111.toInt(), 0xFF2A2A2E.toInt(), 0xFF1A1A1D.toInt(), 0xFF00BCD4.toInt())),
        Preset("Sakura", Colorway(0xFFF5E1E7.toInt(), 0xFFFFFFFF.toInt(), 0xFFF4B6C8.toInt(), 0xFFD64F7A.toInt())),
        Preset("Forest", Colorway(0xFF1E3A2F.toInt(), 0xFF3B5B4A.toInt(), 0xFF2A4538.toInt(), 0xFFE0B04A.toInt()))
    )
    val palette = listOf(
        0xFFFFFFFF, 0xFFE8E4D8, 0xFF9A9A9A, 0xFF333333, 0xFF111111, 0xFFC0392B, 0xFFE67E22,
        0xFFF1C40F, 0xFF27AE60, 0xFF00BCD4, 0xFF2980B9, 0xFF8E44AD, 0xFFD64F7A, 0xFFF4B6C8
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
