package com.evstigneev.intervaltimer

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable

private val spark = Path().apply {
    moveTo(0f, -1.15f)
    quadTo(0.18f, -0.18f, 1f, 0f)
    quadTo(0.18f, 0.18f, 0f, 1.15f)
    quadTo(-0.18f, 0.18f, -1f, 0f)
    quadTo(-0.18f, -0.18f, 0f, -1.15f)
    close()
}

fun Canvas.star(x: Float, y: Float, size: Float, paint: Paint) {
    save()
    translate(x, y)
    scale(size, size)
    drawPath(spark, paint)
    restore()
}

/** Небо остаётся за элементами управления и не требует растровых изображений. */
class SkyBackground(private val night: Boolean, private val density: Float) : Drawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sky = Paint()
    private val clouds = Path().apply {
        moveTo(-20f, 65f)
        cubicTo(16f, 57f, 32f, 69f, 41f, 86f)
        cubicTo(65f, 76f, 83f, 87f, 91f, 97f)
        cubicTo(110f, 96f, 125f, 105f, 134f, 116f)
        cubicTo(160f, 102f, 181f, 110f, 192f, 120f)
        cubicTo(205f, 110f, 216f, 110f, 229f, 111f)
        cubicTo(234f, 96f, 258f, 86f, 278f, 96f)
        cubicTo(290f, 79f, 310f, 71f, 324f, 76f)
        cubicTo(334f, 53f, 358f, 47f, 376f, 51f)
        cubicTo(386f, 34f, 408f, 20f, 428f, 16f)
        lineTo(445f, 240f)
        lineTo(-40f, 240f)
        close()
    }

    override fun onBoundsChange(bounds: Rect) {
        sky.shader = if (night) {
            LinearGradient(0f, 0f, 0f, bounds.height().toFloat().coerceAtLeast(1f),
                0xFF18263D.toInt(), 0xFF0D1422.toInt(), Shader.TileMode.CLAMP)
        } else {
            LinearGradient(0f, 0f, 0f, 340f * density,
                0xFF76B5EE.toInt(), 0xFFDEEFFD.toInt(), Shader.TileMode.CLAMP)
        }
    }

    override fun draw(canvas: Canvas) {
        canvas.drawRect(bounds, sky)
        canvas.save()
        canvas.scale(bounds.width() / 400f, density)
        val height = bounds.height() / density
        if (night) {
            paint.color = 0x0CDEEAFF
            for (r in 1..3) canvas.drawCircle(330f, 60f, 34f + 63f * r, paint)
            paint.color = 0xCEECF4FF.toInt()
            canvas.star(163f, 56f, 3.8f, paint)
            canvas.star(368f, 157f, 3.5f, paint)
            canvas.star(44f, 166f, 2.4f, paint)
            canvas.star(322f, height - 90f, 3f, paint)
            canvas.star(87f, height - 54f, 2.6f, paint)
            for (i in 0..53) {
                val x = (73 * i + 19) % 400
                val y = (37 * i + 11) % 196
                paint.alpha = 60 + (i * 13) % 130
                canvas.drawCircle(x.toFloat(), if (i % 3 == 0) height - y else y.toFloat(),
                    if (i % 5 == 0) 1.35f else 0.78f, paint)
            }
        } else {
            paint.color = 0x21FFFFFF
            for (r in 1..3) canvas.drawCircle(284f, 68f, r * 76f, paint)
            canvas.translate(0f, 34f)
            paint.color = 0x85D1E8FF.toInt()
            canvas.drawPath(clouds, paint)
            canvas.translate(-12f, 32f)
            paint.alpha = 255
            paint.shader = LinearGradient(0f, 40f, 0f, 235f, 0xFFF6FCFF.toInt(),
                0xFFE4F0FC.toInt(), Shader.TileMode.CLAMP)
            canvas.drawPath(clouds, paint)
            paint.shader = null
            paint.color = 0xFFE4F0FC.toInt()
            canvas.drawRect(0f, 239f, 440f, height, paint)
        }
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) { sky.alpha = alpha }
    override fun setColorFilter(filter: ColorFilter?) { sky.colorFilter = filter }
    @Deprecated("Deprecated in Android")
    override fun getOpacity() = PixelFormat.OPAQUE
}
