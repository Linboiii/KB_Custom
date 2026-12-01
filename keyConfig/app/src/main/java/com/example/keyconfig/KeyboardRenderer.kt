package com.example.keyconfig

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.graphics.ColorUtils
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

/** Menghitung ukuran & posisi keycap dari lebar canvas (piksel). */
class BoardGeometry(val keys: List<KeyDef>, widthPx: Float) {
    private val totalW = keys.maxOf { it.x + it.w }
    private val rows = keys.maxOf { it.y } + 1f
    val unit = widthPx / (totalW + 0.8f)
    private val pad = unit * 0.4f
    val width = widthPx
    val height = (rows + 0.8f) * unit

    fun rect(k: KeyDef) = RectF(
        pad + k.x * unit, pad + k.y * unit,
        pad + (k.x + k.w) * unit, pad + (k.y + 1f) * unit
    )

    fun hitTest(px: Float, py: Float): KeyDef? = keys.firstOrNull { rect(it).contains(px, py) }

    companion object {
        fun aspect(keys: List<KeyDef>): Float {
            val w = keys.maxOf { it.x + it.w } + 0.8f
            val h = keys.maxOf { it.y } + 1f + 0.8f
            return w / h
        }
    }
}

private fun Int.shade(f: Float) =
    Color.rgb((Color.red(this) * f).toInt(), (Color.green(this) * f).toInt(), (Color.blue(this) * f).toInt())

private fun Int.withAlpha(a: Int) =
    Color.argb(a.coerceIn(0, 255), Color.red(this), Color.green(this), Color.blue(this))

/** Warna RGB per keycap. Nilai alpha = intensitas cahaya (0 = mati). */
private fun glow(mode: RgbMode, base: Int, xn: Float, phase: Float): Int = when (mode) {
    RgbMode.OFF -> 0
    RgbMode.STATIC -> base
    RgbMode.RAINBOW -> Color.HSVToColor(255, floatArrayOf((((xn + phase) % 1f) * 360f), 1f, 1f))
    RgbMode.BREATHING -> base.withAlpha((255 * (0.5f + 0.5f * sin(phase * 2f * PI.toFloat()))).toInt())
    RgbMode.WAVE -> base.withAlpha((255 * (0.5f + 0.5f * sin((xn - phase) * 2f * PI.toFloat() * 1.5f))).toInt())
}

fun renderKeyboard(
    canvas: Canvas,
    geo: BoardGeometry,
    cw: Colorway,
    mode: RgbMode,
    rgbColor: Int,
    phase: Float,
    labelOf: (KeyDef) -> String,
    selectedId: String?
) {
    val u = geo.unit
    val p = Paint(Paint.ANTI_ALIAS_FLAG)

    // Case
    p.color = cw.case.shade(0.8f)
    canvas.drawRoundRect(RectF(0f, 0f, geo.width, geo.height), u * 0.3f, u * 0.3f, p)
    p.color = cw.case
    canvas.drawRoundRect(
        RectF(u * 0.06f, u * 0.06f, geo.width - u * 0.06f, geo.height - u * 0.1f),
        u * 0.28f, u * 0.28f, p
    )

    val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    for (k in geo.keys) {
        val r = geo.rect(k)
        val gap = u * 0.05f
        val outer = RectF(r.left + gap, r.top + gap, r.right - gap, r.bottom - gap)
        val base = when (k.type) {
            KeyType.ALPHA -> cw.alphas
            KeyType.MOD -> cw.mods
            KeyType.ACCENT -> cw.accents
        }
        val rgb = glow(mode, rgbColor, r.centerX() / geo.width, phase)

        // Underglow (beberapa lapisan transparan)
        if (Color.alpha(rgb) > 0) {
            for (i in 3 downTo 1) {
                p.color = rgb.withAlpha((Color.alpha(rgb) * 0.16f).toInt())
                val e = u * 0.07f * i
                canvas.drawRoundRect(
                    RectF(outer.left - e, outer.top - e, outer.right + e, outer.bottom + e),
                    u * 0.2f, u * 0.2f, p
                )
            }
        }

        // Badan & permukaan keycap
        p.color = base.shade(0.7f)
        canvas.drawRoundRect(outer, u * 0.12f, u * 0.12f, p)
        val face = RectF(outer.left + u * 0.07f, outer.top + u * 0.04f, outer.right - u * 0.07f, outer.bottom - u * 0.14f)
        p.color = if (Color.alpha(rgb) > 0)
            ColorUtils.blendARGB(base, rgb or (0xFF shl 24), 0.15f * Color.alpha(rgb) / 255f) else base
        canvas.drawRoundRect(face, u * 0.1f, u * 0.1f, p)

        // Legend
        val label = labelOf(k)
        if (label.isNotEmpty()) {
            text.color = if (ColorUtils.calculateLuminance(base) > 0.5) 0xFF1A1A1A.toInt() else 0xFFF0F0F0.toInt()
            text.textSize = face.height() * when {
                label.length <= 1 -> 0.5f
                label.length <= 3 -> 0.34f
                else -> 0.26f
            }
            while (text.measureText(label) > face.width() * 0.9f && text.textSize > 6f) text.textSize -= 1f
            val ty = face.centerY() - (text.ascent() + text.descent()) / 2f
            canvas.drawText(label, face.centerX(), ty, text)
        }

        // Highlight keycap terpilih
        if (k.id == selectedId) {
            p.style = Paint.Style.STROKE
            p.strokeWidth = max(2f, u * 0.05f)
            p.color = 0xFF00E5FF.toInt()
            canvas.drawRoundRect(outer, u * 0.12f, u * 0.12f, p)
            p.style = Paint.Style.FILL
        }
    }
}
