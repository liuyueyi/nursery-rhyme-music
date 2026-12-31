package com.hui.littlepiano

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.view.View
import kotlin.math.min

val ink = 0xff24345a.toInt()
val teal = 0xff5340b8.toInt()
val muted = 0xff56748a.toInt()
val mint = 0xffede9ff.toInt()
val colors = intArrayOf(0xffff7a76.toInt(), 0xffffa54f.toInt(), 0xffffd459.toInt(),
    0xff8cda85.toInt(), 0xff4fd5c0.toInt(), 0xff6eb9ff.toInt(), 0xffa595fa.toInt(), 0xffff94be.toInt())

fun Context.dp(n: Int) = (n * resources.displayMetrics.density + .5f).toInt()
fun Paint.label(c: Canvas, txt: String, x: Float, y: Float, size: Float, tint: Int, bold: Boolean = false) {
    color = tint
    textSize = size
    textAlign = Paint.Align.CENTER
    typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    style = Paint.Style.FILL
    c.drawText(txt, x, y - (ascent() + descent()) * .5f, this)
}

// The same tiger and rainbow mark the song picker and the music stand.
class SongHeader(context: Context) : View(context) {
    private val brush = Paint(Paint.ANTI_ALIAS_FLAG)
    var subtitle = ""
        set(value) { if (value != field) { field = value; invalidate() } }
    var title = ""
        set(value) {
            if (value == field) return
            field = value
            contentDescription = value
            invalidate()
        }

    override fun onDraw(c: Canvas) {
        val u = min(width / 360f, height / 94f)
        c.translate(width / 2f, height.toFloat())
        c.scale(u, u)
        val edge = width / (2 * u)
        cloud(c, -edge, -25f)
        brush.style = Paint.Style.STROKE
        brush.strokeWidth = 7f
        for (i in 0..4) {
            val r = 42f - 6*i
            brush.color = colors[i]
            c.drawArc(143-r,-21-r,143+r,-21+r,180f,180f,false,brush)
        }
        brush.style = Paint.Style.FILL
        cloud(c, edge, -20f)
        c.save()
        c.translate(122f,-18f)
        c.scale(.85f,.85f)
        cloud(c,0f,0f)
        for (sign in listOf(-1,1)) {
            brush.color = ink
            c.drawCircle(sign*12f,0f,2.4f,brush)
            brush.color = 0xffffaca8.toInt()
            c.drawOval(sign*16f-5f,4f,sign*16f+5f,9f,brush)
        }
        brush.color = ink
        brush.style = Paint.Style.STROKE
        brush.strokeWidth = 2f
        c.drawArc(-4f,-1f,4f,7f,0f,180f,false,brush)
        brush.style = Paint.Style.FILL
        c.restore()
        brush.tiger(c, -124f)
        brush.label(c, "♪", -79f, -72f, 25f, teal, true)
        brush.label(c, "♫", 87f, -60f, 20f, 0xffe15369.toInt(), true)
        star(c, -46f, -78f, 5f)
        star(c, 54f, -76f, 6f)
        brush.typeface = Typeface.DEFAULT_BOLD
        brush.textSize = 28f
        val size = min(28f, 28f * 166f / brush.measureText(title).coerceAtLeast(1f))
        brush.label(c, title, 0f, -49f, size, ink, true)
        brush.label(c, subtitle, 0f, -19f, 13.5f, 0xff445887.toInt(), true)
    }

    private fun cloud(c: Canvas, x: Float, y: Float) {
        brush.color = 0xefffffff.toInt()
        c.drawCircle(x, y, 23f, brush)
        c.drawCircle(x + 25f, y + 5f, 15f, brush)
        c.drawCircle(x - 23f, y + 6f, 14f, brush)
        c.drawRoundRect(x - 40f, y + 3f, x + 41f, y + 23f, 10f, 10f, brush)
    }

    private fun star(c: Canvas, x: Float, y: Float, r: Float) {
        brush.color = 0xffffb733.toInt()
        c.drawPath(Path().apply {
            moveTo(x, y - r * 1.35f)
            quadTo(x + 1, y - 1, x + r, y)
            quadTo(x + 1, y + 1, x, y + r * 1.35f)
            quadTo(x - 1, y + 1, x - r, y)
            quadTo(x - 1, y - 1, x, y - r * 1.35f)
        }, brush)
    }


}

fun Paint.tiger(c: Canvas, x: Float) {
    val brush = this
    c.save()
    c.translate(x, -27f)
    c.rotate(-7f)
    val fur = 0xffffbd54.toInt()
    val brown = 0xff633a31.toInt()
    val cream = 0xfffff5d9.toInt()
    fun dot(x: Float, y: Float, r: Float, color: Int) {
        brush.color = color
        c.drawCircle(x, y, r, brush)
    }
    for (side in listOf(-1f, 1f)) {
        dot(24f * side, -21f, 11f, brown)
        dot(24f * side, -21f, 8.8f, fur)
        dot(24f * side, -21f, 5f, 0xffff8973.toInt())
    }
    brush.color = brown
    c.drawRoundRect(-34f, -30f, 34f, 30f, 28f, 28f, brush)
    brush.color = fur
    c.drawRoundRect(-32f, -28f, 32f, 28f, 26f, 26f, brush)
    for (i in -1..1) {
        brush.color = brown
        c.drawRoundRect(i * 9f - 2.5f, -29f, i * 9f + 2.5f,
            if (i == 0) -17f else -21f, 3f, 3f, brush)
    }
    brush.style = Paint.Style.STROKE
    brush.color = ink
    brush.strokeWidth = 7f
    c.drawArc(-36f,-41f,36f,38f,180f,180f,false,brush)
    brush.style = Paint.Style.FILL
    for (s in listOf(-1f, 1f)) {
        c.save()
        c.scale(s, 1f)
        brush.color = brown
        c.drawRoundRect(23f, -9f, 33f, -5f, 3f, 3f, brush)
        c.drawRoundRect(26f, -2f, 33f, 1.5f, 3f, 3f, brush)
        brush.color = ink
        c.drawRoundRect(29f,-12f,43f,14f,7f,7f,brush)
        brush.color = 0xff9486ff.toInt()
        c.drawRoundRect(32f,-9f,40f,11f,5f,5f,brush)
        brush.color = brown
        if (s < 0) {
            brush.style = Paint.Style.STROKE
            brush.strokeCap = Paint.Cap.ROUND
            brush.strokeWidth = 2.8f
            c.drawArc(8f, -4f, 16f, 5f, 200f, 140f, false, brush)
            brush.style = Paint.Style.FILL
        } else {
            dot(12f, -2f, 3.7f, brown)
            dot(11f, -3.4f, 1.1f, Color.WHITE)
        }
        dot(19f, 6f, 4.7f, 0xffff8666.toInt())
        dot(5.5f, 10f, 9.4f, cream)
        brush.color = brown
        brush.style = Paint.Style.STROKE
        brush.strokeWidth = 1.8f
        c.drawArc(0f, 4f, 10f, 11f, 0f, 180f, false, brush)
        brush.style = Paint.Style.FILL
        dot(20f, 27f, 10f, brown)
        dot(20f, 27f, 8f, cream)
        c.restore()
    }
    brush.color = brown
    c.drawOval(-4f, 1f, 4f, 6.5f, brush)
    c.restore()
}
