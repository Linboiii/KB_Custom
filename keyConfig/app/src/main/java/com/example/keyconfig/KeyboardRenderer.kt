package com.example.keyconfig

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.graphics.ColorUtils
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * Board layout in pixels. Around the keys there is a switch-plate rim, a CNC bezel
 * (taller at the top for the badge + LED bar) and an outer margin for the case shadow/underglow.
 */
class BoardGeometry(val keys: List<KeyDef>, widthPx: Float) {
    private val keysW = keys.maxOf { it.x + it.w }
    private val rows = keys.maxOf { it.y } + 1f
    val unit = widthPx / (keysW + 2 * (MARGIN + BEZEL_SIDE))
    val width = widthPx
    val height = (rows + 2 * MARGIN + BEZEL_TOP + BEZEL_BOTTOM) * unit
    private val ox = (MARGIN + BEZEL_SIDE) * unit
    private val oy = (MARGIN + BEZEL_TOP) * unit

    fun rect(k: KeyDef) = RectF(ox + k.x * unit, oy + k.y * unit, ox + (k.x + k.w) * unit, oy + (k.y + 1f) * unit)

    val caseRect get() = RectF(MARGIN * unit, MARGIN * unit, width - MARGIN * unit, height - MARGIN * unit)

    val plateRect
        get() = RectF(ox - PLATE_RIM * unit, oy - PLATE_RIM * unit, ox + (keysW + PLATE_RIM) * unit, oy + (rows + PLATE_RIM) * unit)

    fun hitTest(px: Float, py: Float): KeyDef? = keys.firstOrNull { rect(it).contains(px, py) }

    companion object {
        const val MARGIN = 0.32f
        const val BEZEL_SIDE = 0.5f
        const val BEZEL_TOP = 0.9f
        const val BEZEL_BOTTOM = 0.55f
        const val PLATE_RIM = 0.14f

        fun widthUnits(keys: List<KeyDef>) = keys.maxOf { it.x + it.w } + 2 * (MARGIN + BEZEL_SIDE)

        fun aspect(keys: List<KeyDef>): Float {
            val h = keys.maxOf { it.y } + 1f + 2 * MARGIN + BEZEL_TOP + BEZEL_BOTTOM
            return widthUnits(keys) / h
        }
    }
}

/** What to draw: colors, per-key paint, lighting and case finish. */
data class RenderStyle(
    val colorway: Colorway,
    val keyColors: Map<String, Int>,
    val rgbMode: RgbMode,
    val rgbColor: Int,
    val brightness: Float,
    val material: CaseMaterial = CaseMaterial.ANODIZED
)

const val PLATE_COLOR = 0xFF090D16.toInt()
private const val TWO_PI = (2 * PI).toFloat()

private fun Int.lighten(f: Float) = ColorUtils.blendARGB(this, Color.WHITE, f.coerceIn(0f, 1f))
private fun Int.darken(f: Float) = ColorUtils.blendARGB(this, Color.BLACK, f.coerceIn(0f, 1f))
private fun Int.withAlpha(a: Int) = Color.argb(a.coerceIn(0, 255), Color.red(this), Color.green(this), Color.blue(this))
private fun Int.opaque() = this or (0xFF shl 24)

/**
 * Lighting color for one point on the board. The alpha channel is the light intensity (0 = off).
 * xn / yn = position on the board, 0..1. phase loops 0..1.
 */
private fun glow(mode: RgbMode, base: Int, xn: Float, yn: Float, phase: Float, brightness: Float): Int {
    val level = when (mode) {
        RgbMode.OFF -> 0f
        RgbMode.SOLID -> 1f
        RgbMode.BREATHING -> 0.12f + 0.88f * (0.5f + 0.5f * sin(phase * TWO_PI - PI.toFloat() / 2))
        RgbMode.RAINBOW_WAVE -> 1f
        RgbMode.PULSING -> {
            val d = hypot((xn - 0.5f) * 1.6f, (yn - 0.5f) * 0.9f)
            val ring = (phase * 2f) % 1f
            0.18f + 0.82f * max(0f, 1f - abs(ring - d) * 5f)
        }
    }
    val color = if (mode == RgbMode.RAINBOW_WAVE) {
        val hue = (((xn * 0.9f - phase) % 1f) + 1f) % 1f * 360f
        Color.HSVToColor(floatArrayOf(hue, 1f, 1f))
    } else base
    return color.withAlpha((255 * level * brightness.coerceIn(0f, 1f)).toInt())
}

fun baseColorOf(k: KeyDef, style: RenderStyle): Int = style.keyColors[k.id] ?: when (k.type) {
    KeyType.ALPHA -> style.colorway.alphas
    KeyType.MOD -> style.colorway.mods
    KeyType.ACCENT -> style.colorway.accents
}

/** Top / bottom gradient colors and specular strength for each case finish. */
private data class Finish(val top: Int, val bottom: Int, val spec: Int, val brushed: Boolean)

private fun finishOf(style: RenderStyle): Finish = when (style.material) {
    CaseMaterial.ANODIZED -> style.colorway.case.let { Finish(it.lighten(0.16f), it.darken(0.3f), 150, true) }
    CaseMaterial.NAVY -> 0xFF1F2B4D.toInt().let { Finish(it.lighten(0.14f), it.darken(0.32f), 150, true) }
    CaseMaterial.BRASS -> Finish(0xFFE0C07F.toInt(), 0xFF7E5E2C.toInt(), 210, true)
    CaseMaterial.CARBON -> 0xFF1B1C1F.toInt().let { Finish(it.lighten(0.05f), it.darken(0.25f), 55, false) }
    CaseMaterial.POLYCARBONATE -> Finish(0xFFEEF2F6.toInt(), 0xFFCBD3DC.toInt(), 120, false)
}

/**
 * Draws the whole board.
 * primaryOf / fnOf give the top-left (layer 0) and bottom-right (layer 1) legends; activeLayer brightens one of them.
 * pressedId + pressProgress (0..1, may overshoot) sink that key's top face into its skirt by pressOffsetPx.
 * splashId + splashProgress (0..1) draw an expanding light ripple under a key.
 */
fun renderKeyboard(
    canvas: Canvas,
    geo: BoardGeometry,
    style: RenderStyle,
    phase: Float,
    primaryOf: (KeyDef) -> String,
    fnOf: (KeyDef) -> String,
    activeLayer: Int = 0,
    selectedId: String? = null,
    pressedId: String? = null,
    pressProgress: Float = 0f,
    pressOffsetPx: Float = 0f,
    splashId: String? = null,
    splashProgress: Float = 1f,
    capsLock: Boolean = false
) {
    val u = geo.unit
    val case = geo.caseRect
    val caseR = u * 0.42f
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    val rgbOn = style.rgbMode != RgbMode.OFF && style.brightness > 0.01f
    val finish = finishOf(style)
    fun glowAt(x: Float, y: Float) = glow(style.rgbMode, style.rgbColor, x / geo.width, y / geo.height, phase, style.brightness)

    // ---------- 1. Shadow + ambient underglow beneath the case ----------
    p.maskFilter = BlurMaskFilter(u * 0.32f, BlurMaskFilter.Blur.NORMAL)
    p.color = Color.argb(170, 0, 0, 0)
    canvas.drawRoundRect(RectF(case.left + u * 0.15f, case.top + u * 0.3f, case.right - u * 0.15f, case.bottom + u * 0.2f), caseR, caseR, p)
    if (rgbOn) {
        val samples = IntArray(7) { i ->
            val c = glowAt(case.left + case.width() * i / 6f, case.bottom)
            c.withAlpha((Color.alpha(c) * 0.6f).toInt())
        }
        p.shader = LinearGradient(case.left, 0f, case.right, 0f, samples, null, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(RectF(case.left - u * 0.1f, case.top + u * 0.4f, case.right + u * 0.1f, case.bottom + u * 0.22f), caseR, caseR, p)
        p.shader = null
    }
    p.maskFilter = null

    // ---------- 2. CNC case body ----------
    if (style.material == CaseMaterial.POLYCARBONATE) {
        // Light travels through frosted PC: paint the glow first, then a milky layer on top.
        if (rgbOn) {
            val samples = IntArray(7) { i -> glowAt(case.left + case.width() * i / 6f, case.centerY()).let { it.withAlpha(Color.alpha(it)) } }
            p.shader = LinearGradient(case.left, 0f, case.right, 0f, samples, null, Shader.TileMode.CLAMP)
            canvas.drawRoundRect(case, caseR, caseR, p)
        }
        p.shader = LinearGradient(0f, case.top, 0f, case.bottom, finish.top.withAlpha(if (rgbOn) 200 else 255), finish.bottom.withAlpha(if (rgbOn) 185 else 255), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(case, caseR, caseR, p)
    } else {
        p.shader = LinearGradient(0f, case.top, 0f, case.bottom, finish.top, finish.bottom, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(case, caseR, caseR, p)
    }
    p.shader = null

    // Surface texture: brushed metal or carbon weave
    canvas.save()
    canvas.clipRect(case)
    p.strokeWidth = max(1f, u * 0.012f)
    if (finish.brushed) {
        var y = case.top
        var i = 0
        while (y < case.bottom) {
            p.color = Color.WHITE.withAlpha(((i * 37) % 7) * 3)
            canvas.drawLine(case.left, y, case.right, y, p)
            y += u * 0.035f; i++
        }
    } else if (style.material == CaseMaterial.CARBON) {
        p.color = Color.WHITE.withAlpha(9)
        val step = u * 0.12f
        var x = case.left - case.height()
        while (x < case.right) {
            canvas.drawLine(x, case.bottom, x + case.height(), case.top, p)
            canvas.drawLine(x, case.top, x + case.height(), case.bottom, p)
            x += step
        }
    }
    canvas.restore()

    // Specular edge + chamfered top corners, darker bottom lip
    p.style = Paint.Style.STROKE
    p.strokeWidth = max(1.5f, u * 0.035f)
    val edge = RectF(case.left + p.strokeWidth, case.top + p.strokeWidth, case.right - p.strokeWidth, case.bottom - p.strokeWidth)
    canvas.save()
    canvas.clipRect(case.left, case.top, case.right, case.top + case.height() * 0.35f)
    p.shader = LinearGradient(
        case.left, 0f, case.right, 0f,
        intArrayOf(Color.WHITE.withAlpha(finish.spec / 3), Color.WHITE.withAlpha(finish.spec), Color.WHITE.withAlpha(finish.spec), Color.WHITE.withAlpha(finish.spec / 3)),
        floatArrayOf(0f, 0.2f, 0.8f, 1f), Shader.TileMode.CLAMP
    )
    canvas.drawRoundRect(edge, caseR, caseR, p)
    canvas.restore()
    p.shader = null
    canvas.save()
    canvas.clipRect(case.left, case.bottom - case.height() * 0.3f, case.right, case.bottom)
    p.color = Color.argb(110, 0, 0, 0)
    canvas.drawRoundRect(edge, caseR, caseR, p)
    canvas.restore()
    p.style = Paint.Style.FILL

    // ---------- 3. Recessed switch plate bed ----------
    val plate = geo.plateRect
    val plateR = u * 0.2f
    p.color = PLATE_COLOR
    canvas.drawRoundRect(plate, plateR, plateR, p)
    p.shader = RadialGradient(
        plate.centerX(), plate.centerY(), max(plate.width(), plate.height()) * 0.6f,
        intArrayOf(0x00000000, 0x00000000, 0x99000000.toInt()), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
    )
    canvas.drawRoundRect(plate, plateR, plateR, p)
    p.shader = LinearGradient(0f, plate.top, 0f, plate.top + u * 0.3f, 0xB0000000.toInt(), 0x00000000, Shader.TileMode.CLAMP)
    canvas.drawRoundRect(plate, plateR, plateR, p)
    p.shader = null
    p.style = Paint.Style.STROKE
    p.strokeWidth = max(1f, u * 0.02f)
    p.color = Color.WHITE.withAlpha(if (style.material == CaseMaterial.POLYCARBONATE) 60 else 28)
    canvas.save()
    canvas.clipRect(plate.left, plate.centerY(), plate.right, plate.bottom + u)
    canvas.drawRoundRect(plate, plateR, plateR, p)
    canvas.restore()
    p.style = Paint.Style.FILL

    // ---------- 4. Engraved badge + status LED bar in the top bezel ----------
    drawBadgeAndLeds(canvas, geo, style, finish, capsLock, activeLayer, rgbOn, glowAt(plate.right, case.top))

    // ---------- 5. Per-key backlight halos + press splash (on the plate, under the caps) ----------
    for (k in geo.keys) {
        val r = geo.rect(k)
        val rgb = glowAt(r.centerX(), r.centerY())
        val lit = Color.alpha(rgb)
        if (lit > 0) {
            val radius = r.height() * 0.78f
            canvas.save()
            canvas.scale(max(1f, r.width() / r.height() * 0.85f), 1f, r.centerX(), r.centerY())
            p.shader = RadialGradient(
                r.centerX(), r.centerY(), radius,
                intArrayOf(rgb.withAlpha((lit * 0.85f).toInt()), rgb.withAlpha((lit * 0.32f).toInt()), rgb.withAlpha(0)),
                floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
            )
            canvas.drawCircle(r.centerX(), r.centerY(), radius, p)
            canvas.restore()
        }
        if (k.id == splashId && splashProgress < 1f) {
            val sp = splashProgress.coerceIn(0f, 1f)
            val color = if (rgbOn) glowAt(r.centerX(), r.centerY()).opaque() else 0xFF5CE1FF.toInt()
            val radius = u * (0.55f + 1.9f * sp)
            val a = ((1f - sp) * 210).toInt()
            p.shader = RadialGradient(
                r.centerX(), r.centerY(), radius,
                intArrayOf(color.withAlpha(a / 3), color.withAlpha(a), color.withAlpha(0)),
                floatArrayOf(0.35f, 0.78f, 1f), Shader.TileMode.CLAMP
            )
            canvas.drawCircle(r.centerX(), r.centerY(), radius, p)
        }
    }
    p.shader = null

    // ---------- 6. Sculpted keycaps ----------
    val primaryText = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.LEFT; typeface = Typeface.DEFAULT_BOLD }
    val fnText = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.RIGHT }

    for (k in geo.keys) {
        val r = geo.rect(k)
        val gap = u * 0.05f
        val skirt = RectF(r.left + gap, r.top + gap, r.right - gap, r.bottom - gap)
        val rad = u * 0.16f
        val base = baseColorOf(k, style)
        val rgb = glowAt(r.centerX(), r.centerY())
        val lit = Color.alpha(rgb)

        // Drop shadow under the skirt
        p.color = Color.argb(150, 0, 0, 0)
        canvas.drawRoundRect(RectF(skirt.left, skirt.top + u * 0.05f, skirt.right, skirt.bottom + u * 0.05f), rad, rad, p)

        // Skirt / base wall
        p.shader = LinearGradient(0f, skirt.top, 0f, skirt.bottom, base.darken(0.24f), base.darken(0.42f), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(skirt, rad, rad, p)
        p.shader = null

        // Top dish / finger face, inset like a real keycap seen from above (more wall at the bottom)
        var face = RectF(skirt.left + u * 0.075f, skirt.top + u * 0.04f, skirt.right - u * 0.075f, skirt.bottom - u * 0.13f)
        val press = if (k.id == pressedId) pressProgress else 0f
        if (press != 0f) {
            val s = 1f - 0.04f * press
            val dw = face.width() * (1f - s) / 2f
            val dh = face.height() * (1f - s) / 2f
            val dy = pressOffsetPx * press
            face = RectF(face.left + dw, face.top + dh + dy, face.right - dw, face.bottom - dh + dy)
        }
        val faceBase = if (lit > 0) ColorUtils.blendARGB(base, rgb.opaque(), 0.14f * lit / 255f) else base
        val faceR = rad * 0.85f
        p.shader = LinearGradient(0f, face.top, 0f, face.bottom, faceBase.lighten(0.13f), faceBase.darken(0.05f), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(face, faceR, faceR, p)
        // Concave dish
        p.shader = RadialGradient(
            face.centerX(), face.centerY() + face.height() * 0.12f, max(face.width(), face.height()) * 0.62f,
            intArrayOf(0x00000000, 0x00000000, 0x1F000000), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(face, faceR, faceR, p)
        // Inner rim specular highlight (top edge)
        p.style = Paint.Style.STROKE
        p.strokeWidth = max(1f, u * 0.024f)
        p.shader = LinearGradient(0f, face.top, 0f, face.top + face.height() * 0.55f, Color.WHITE.withAlpha(90), Color.WHITE.withAlpha(0), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(face, faceR, faceR, p)
        p.shader = null
        p.style = Paint.Style.FILL

        // Double-shot legends
        val lightCap = ColorUtils.calculateLuminance(base) > 0.5
        val legend = if (lightCap) 0xFF15171C.toInt() else 0xFFF2F4F8.toInt()
        val inset = face.height() * 0.13f

        val primary = primaryOf(k)
        if (primary.isNotEmpty()) {
            primaryText.color = legend.withAlpha(if (activeLayer == 0) 255 else 105)
            primaryText.textSize = face.height() * when {
                primary.length <= 1 -> 0.42f
                primary.length <= 3 -> 0.31f
                else -> 0.24f
            }
            while (primaryText.measureText(primary) > face.width() - inset * 2 && primaryText.textSize > 6f) primaryText.textSize -= 1f
            canvas.drawText(primary, face.left + inset, face.top + inset - primaryText.ascent(), primaryText)
        }

        val fn = fnOf(k)
        if (fn.isNotEmpty()) {
            val active = activeLayer == 1
            fnText.color = if (active) (if (lightCap) 0xFF0B6E99.toInt() else 0xFF5CE1FF.toInt()) else legend.withAlpha(140)
            fnText.typeface = if (active) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            fnText.textSize = face.height() * if (active) 0.29f else 0.21f
            while (fnText.measureText(fn) > face.width() - inset * 2 && fnText.textSize > 5f) fnText.textSize -= 1f
            canvas.drawText(fn, face.right - inset, face.bottom - inset - fnText.descent(), fnText)
        }

        if (k.id == selectedId) {
            p.style = Paint.Style.STROKE
            p.strokeWidth = max(2f, u * 0.06f)
            p.color = 0xFF5CE1FF.toInt()
            canvas.drawRoundRect(skirt, rad, rad, p)
            p.style = Paint.Style.FILL
        }
    }
}

private fun drawBadgeAndLeds(
    canvas: Canvas, geo: BoardGeometry, style: RenderStyle, finish: Finish,
    capsLock: Boolean, activeLayer: Int, rgbOn: Boolean, rgbLed: Int
) {
    val u = geo.unit
    val case = geo.caseRect
    val plate = geo.plateRect
    val midY = (case.top + plate.top) / 2f
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    val darkCase = ColorUtils.calculateLuminance(ColorUtils.blendARGB(finish.top, finish.bottom, 0.5f)) < 0.45

    // Engraved badge: dark cut + light lower lip
    val badge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = u * 0.2f
        letterSpacing = 0.22f
    }
    val label = "KEYCRAFT · ${style.material.code}"
    val by = midY - (badge.ascent() + badge.descent()) / 2f
    badge.color = Color.WHITE.withAlpha(if (darkCase) 30 else 120)
    canvas.drawText(label, plate.left + u * 0.05f, by + max(1f, u * 0.015f), badge)
    badge.color = if (darkCase) Color.BLACK.withAlpha(150) else Color.BLACK.withAlpha(95)
    canvas.drawText(label, plate.left + u * 0.05f, by, badge)

    // Recessed LED slot
    val slotW = u * 2.5f
    val slotH = u * 0.36f
    val slot = RectF(plate.right - slotW, midY - slotH / 2, plate.right, midY + slotH / 2)
    p.color = 0xE605070B.toInt()
    canvas.drawRoundRect(slot, slotH / 2, slotH / 2, p)
    p.style = Paint.Style.STROKE
    p.strokeWidth = max(1f, u * 0.015f)
    p.color = Color.WHITE.withAlpha(if (darkCase) 22 else 70)
    canvas.drawRoundRect(slot, slotH / 2, slotH / 2, p)
    p.style = Paint.Style.FILL

    val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.MONOSPACE; textSize = u * 0.14f; letterSpacing = 0.1f }
    val leds = listOf(
        Triple("CAPS", capsLock, 0xFFE8F6FF.toInt()),
        Triple("FN", activeLayer == 1, 0xFFFF4FA3.toInt()),
        Triple("RGB", rgbOn, rgbLed.opaque())
    )
    val cell = slotW / leds.size
    leds.forEachIndexed { i, (name, on, color) ->
        val cx = slot.left + cell * i + u * 0.2f
        val ledR = u * 0.055f
        if (on) {
            p.shader = RadialGradient(cx, midY, ledR * 4f, intArrayOf(color.withAlpha(170), color.withAlpha(0)), null, Shader.TileMode.CLAMP)
            canvas.drawCircle(cx, midY, ledR * 4f, p)
            p.shader = null
        }
        p.color = if (on) color.lighten(0.35f) else 0xFF1C222C.toInt()
        canvas.drawCircle(cx, midY, ledR, p)
        text.color = if (on) 0xFFC9D2DE.toInt() else 0xFF566070.toInt()
        canvas.drawText(name, cx + ledR * 2.2f, midY - (text.ascent() + text.descent()) / 2f, text)
    }
}
