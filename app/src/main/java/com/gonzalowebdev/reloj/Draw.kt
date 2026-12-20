package com.gonzalowebdev.reloj

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import java.time.ZonedDateTime
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// ---------- Colores ----------
fun col(rgb: Int): Int = rgb or (0xFF shl 24)
fun withAlpha(color: Int, a: Float): Int =
    (color and 0x00FFFFFF) or ((a.coerceIn(0f, 1f) * 255f).toInt() shl 24)

// ---------- Tipografías (del sistema, sin dependencias) ----------
val TF_SANS: Typeface = Typeface.create("sans-serif", Typeface.NORMAL)
val TF_MEDIUM: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
val TF_LIGHT: Typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
val TF_BOLD: Typeface = Typeface.create("sans-serif", Typeface.BOLD)
val TF_BLACK: Typeface = Typeface.create("sans-serif-black", Typeface.NORMAL)
val TF_COND: Typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
val TF_MONO: Typeface = Typeface.create("monospace", Typeface.BOLD)

// Alineaciones
const val AL = -1
const val AC = 0
const val AR = 1
const val VT = -1
const val VM = 0
const val VB = 1

// ---------- Formas ----------
fun newPaint(color: Int = 0, style: Paint.Style = Paint.Style.FILL): Paint {
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.color = color
    p.style = style
    return p
}

fun inset(r: RectF, dx: Float, dy: Float = dx): RectF = RectF(r.left + dx, r.top + dy, r.right - dx, r.bottom - dy)

fun fillR(c: Canvas, r: RectF, rad: Float, color: Int) {
    c.drawRoundRect(r, rad, rad, newPaint(color))
}

fun strokeR(c: Canvas, r: RectF, rad: Float, color: Int, sw: Float) {
    val p = newPaint(color, Paint.Style.STROKE)
    p.strokeWidth = sw
    c.drawRoundRect(r, rad, rad, p)
}

fun gradR(c: Canvas, r: RectF, rad: Float, c1: Int, c2: Int, horizontal: Boolean = false) {
    val p = newPaint()
    p.shader = if (horizontal) {
        LinearGradient(r.left, r.top, r.right, r.top, c1, c2, Shader.TileMode.CLAMP)
    } else {
        LinearGradient(r.left, r.top, r.left, r.bottom, c1, c2, Shader.TileMode.CLAMP)
    }
    c.drawRoundRect(r, rad, rad, p)
}

fun disc(c: Canvas, cx: Float, cy: Float, rad: Float, color: Int) {
    c.drawCircle(cx, cy, rad, newPaint(color))
}

fun ring(c: Canvas, cx: Float, cy: Float, rad: Float, color: Int, sw: Float) {
    val p = newPaint(color, Paint.Style.STROKE)
    p.strokeWidth = sw
    c.drawCircle(cx, cy, rad, p)
}

fun ln(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, color: Int, sw: Float, round: Boolean = true) {
    val p = newPaint(color, Paint.Style.STROKE)
    p.strokeWidth = sw
    p.strokeCap = if (round) Paint.Cap.ROUND else Paint.Cap.BUTT
    c.drawLine(x1, y1, x2, y2, p)
}

// ---------- Texto que se ajusta a un rectángulo ----------
fun fitSize(s: String, r: RectF, tf: Typeface, maxSize: Float = 1e6f): Float {
    if (s.isEmpty() || r.width() <= 0f || r.height() <= 0f) return 1f
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.typeface = tf
    p.textSize = 100f
    val b = Rect()
    p.getTextBounds(s, 0, s.length, b)
    val w = max(p.measureText(s), 1f)
    val hh = max(b.height(), 1)
    val size = min(100f * r.width() / w, 100f * r.height() / hh)
    return min(size, maxSize).coerceAtLeast(1f)
}

fun txtS(
    c: Canvas, s: String, r: RectF, size: Float, color: Int, tf: Typeface,
    h: Int = AC, v: Int = VM, glow: Float = 0f
) {
    if (s.isEmpty()) return
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.typeface = tf
    p.textSize = size
    p.color = color
    val b = Rect()
    p.getTextBounds(s, 0, s.length, b)
    val w = p.measureText(s)
    val x = when (h) {
        AL -> r.left
        AR -> r.right - w
        else -> r.centerX() - w / 2f
    }
    val y = when (v) {
        VT -> r.top - b.top
        VB -> r.bottom - b.bottom
        else -> r.centerY() - (b.top + b.bottom) / 2f
    }
    if (glow > 0f) {
        val g = Paint(p)
        g.maskFilter = BlurMaskFilter(max(size * glow, 1f), BlurMaskFilter.Blur.NORMAL)
        c.drawText(s, x, y, g)
        c.drawText(s, x, y, g)
    }
    c.drawText(s, x, y, p)
}

fun txt(
    c: Canvas, s: String, r: RectF, color: Int, tf: Typeface,
    h: Int = AC, v: Int = VM, maxSize: Float = 1e6f, glow: Float = 0f
) {
    txtS(c, s, r, fitSize(s, r, tf, maxSize), color, tf, h, v, glow)
}

fun pillText(c: Canvas, r: RectF, s: String, bg: Int, fg: Int, tf: Typeface = TF_MEDIUM) {
    fillR(c, r, r.height() / 2f, bg)
    txt(c, s, inset(r, r.height() * 0.32f, r.height() * 0.24f), fg, tf, AC, VM)
}

// ---------- Relojes analógicos ----------
fun polar(cx: Float, cy: Float, angDeg: Float, r: Float): PointF {
    val a = Math.toRadians(angDeg - 90.0)
    return PointF(cx + (cos(a) * r).toFloat(), cy + (sin(a) * r).toFloat())
}

fun hand(c: Canvas, cx: Float, cy: Float, angDeg: Float, len: Float, tail: Float, width: Float, color: Int) {
    val a = polar(cx, cy, angDeg, len)
    val t = polar(cx, cy, angDeg + 180f, tail)
    ln(c, t.x, t.y, a.x, a.y, color, width)
}

fun ticks(
    c: Canvas, cx: Float, cy: Float, r: Float,
    minorColor: Int, majorColor: Int,
    minorLen: Float, majorLen: Float, minorW: Float, majorW: Float,
    drawMinor: Boolean = true
) {
    for (i in 0 until 60) {
        val major = i % 5 == 0
        if (!major && !drawMinor) continue
        val len = if (major) majorLen else minorLen
        val p1 = polar(cx, cy, i * 6f, r)
        val p2 = polar(cx, cy, i * 6f, r - len)
        ln(c, p1.x, p1.y, p2.x, p2.y, if (major) majorColor else minorColor, if (major) majorW else minorW, false)
    }
}

fun hourAngle(t: ZonedDateTime): Float = ((t.hour % 12) + t.minute / 60f) * 30f
fun minuteAngle(t: ZonedDateTime): Float = t.minute * 6f

// ---------- Matriz de puntos 5x7 ----------
val GLYPHS: Map<Char, List<String>> = mapOf(
    '0' to listOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
    '1' to listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
    '2' to listOf("01110", "10001", "00001", "00010", "00100", "01000", "11111"),
    '3' to listOf("11110", "00001", "00001", "01110", "00001", "00001", "11110"),
    '4' to listOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
    '5' to listOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
    '6' to listOf("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
    '7' to listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
    '8' to listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
    '9' to listOf("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
    ':' to listOf("0", "0", "1", "0", "1", "0", "0"),
    ' ' to listOf("0", "0", "0", "0", "0", "0", "0")
)

private fun lineCols(line: String): Int {
    var n = 0
    for (ch in line) {
        val g = GLYPHS[ch] ?: continue
        n += g[0].length + 1
    }
    return max(n - 1, 0)
}

fun dots(c: Canvas, r: RectF, lines: List<String>, on: Int, off: Int, gapRows: Int = 2) {
    if (lines.isEmpty()) return
    var totalCols = 1
    for (l in lines) totalCols = max(totalCols, lineCols(l))
    val totalRows = lines.size * 7 + (lines.size - 1) * gapRows
    val cell = min(r.width() / totalCols, r.height() / totalRows)
    val ox = r.centerX() - totalCols * cell / 2f
    val oy = r.centerY() - totalRows * cell / 2f
    val size = cell * 0.78f
    val rad = size * 0.3f
    val off0 = (cell - size) / 2f
    val offP = newPaint(off)
    val onP = newPaint(on)
    for (row in 0 until totalRows) {
        for (cl in 0 until totalCols) {
            val x = ox + cl * cell + off0
            val y = oy + row * cell + off0
            c.drawRoundRect(RectF(x, y, x + size, y + size), rad, rad, offP)
        }
    }
    var row0 = 0
    for (l in lines) {
        var col0 = (totalCols - lineCols(l)) / 2
        for (ch in l) {
            val g = GLYPHS[ch] ?: continue
            val gw = g[0].length
            for (rr in 0 until 7) {
                for (cc in 0 until gw) {
                    if (g[rr][cc] == '1') {
                        val x = ox + (col0 + cc) * cell + off0
                        val y = oy + (row0 + rr) * cell + off0
                        c.drawRoundRect(RectF(x, y, x + size, y + size), rad, rad, onP)
                    }
                }
            }
            col0 += gw + 1
        }
        row0 += 7 + gapRows
    }
}
