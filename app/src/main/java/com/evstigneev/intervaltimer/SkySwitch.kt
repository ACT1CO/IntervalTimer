package com.evstigneev.intervaltimer

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatCheckBox
import androidx.core.graphics.ColorUtils

/** Переключатель рисуется в координатах 250 × 100 независимо от плотности экрана. */
class SkySwitch(context: Context, attrs: AttributeSet) : AppCompatCheckBox(context, attrs) {
    var nightFraction = 0f
        set(value) {
            field = value
            invalidate()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val track = Path().apply { addRoundRect(1f, 2f, 249f, 98f, 48f, 48f, Path.Direction.CW) }
    private val shade = LinearGradient(
        0f, 2f, 0f, 98f, intArrayOf(0x720C1A31, 0x140C1A31, 0x00000000, 0x00192A48, 0x24192A48),
        floatArrayOf(0f, 0.1f, 0.24f, 0.89f, 1f), Shader.TileMode.CLAMP
    )
    private val halo = RadialGradient(
        2f, 4f, 46f, intArrayOf(0x66101A2C, 0x66101A2C, 0x00101A2C),
        floatArrayOf(0f, 0.78f, 1f), Shader.TileMode.CLAMP
    )
    private val sun = orb(0xFFFFE078.toInt(), 0xFFFFBE0D.toInt(), 0xFFE59B00.toInt())
    private val moon = orb(0xFFF9FCFF.toInt(), 0xFFC9D2E2.toInt(), 0xFF99A6BC.toInt())
    private val clouds = Path().apply {
        moveTo(-15f, 94f)
        cubicTo(4f, 81f, 20f, 77f, 38f, 82f)
        cubicTo(53f, 69f, 68f, 71f, 80f, 77f)
        cubicTo(90f, 57f, 113f, 55f, 127f, 66f)
        cubicTo(137f, 62f, 144f, 62f, 151f, 63f)
        cubicTo(163f, 52f, 175f, 51f, 186f, 54f)
        cubicTo(188f, 44f, 196f, 37f, 203f, 35f)
        cubicTo(205f, 20f, 220f, 9f, 239f, 4f)
        lineTo(285f, -8f)
        lineTo(285f, 140f)
        lineTo(-15f, 140f)
        close()
    }

    init {
        buttonDrawable = null
        background = null
        isSaveEnabled = false
        isChecked = context.isNight
        nightFraction = if (isChecked) 1f else 0f
    }

    override fun getAccessibilityClassName(): CharSequence = "android.widget.Switch"

    private fun orb(light: Int, middle: Int, edge: Int) = RadialGradient(
        -5f, -8f, 50f, intArrayOf(light, middle, middle, edge),
        floatArrayOf(0f, 0.47f, 0.78f, 1f), Shader.TileMode.CLAMP
    )

    override fun onDraw(canvas: Canvas) {
        val t = nightFraction
        val x = 52f + 141f * t
        canvas.save()
        canvas.scale(width / 250f, height / 100f)
        paint.color = if (isFocused) 0xFF4A98ED.toInt() else 0x72FFFFFF
        canvas.drawRoundRect(0f, 1f, 250f, 100f, 50f, 50f, paint)
        canvas.clipPath(track)
        paint.color = ColorUtils.blendARGB(0xFF2970B3.toInt(), 0xFF141D2D.toInt(), t)
        canvas.drawPaint(paint)
        paint.color = 0x17FFFFFF
        for (radius in 3 downTo 1) canvas.drawCircle(x, 50f, 41f + radius * 30f, paint)
        if (t < 1f) {
            canvas.save()
            canvas.translate(0f, 100f * t)
            paint.color = 0xFFA8CCEF.toInt()
            canvas.save()
            canvas.translate(-9f, -12f)
            canvas.drawPath(clouds, paint)
            canvas.restore()
            paint.color = 0xFFF0FAFF.toInt()
            canvas.translate(9f, 8f)
            canvas.drawPath(clouds, paint)
            canvas.restore()
        }
        if (t > 0f) {
            canvas.save()
            canvas.translate(0f, -74f * (1f - t))
            paint.color = Color.WHITE
            paint.alpha = (255 * t).toInt()
            canvas.star(57f, 21f, 4.5f, paint)
            canvas.star(138f, 35f, 5f, paint)
            canvas.star(111f, 74f, 3f, paint)
            canvas.drawCircle(30f, 35f, 1.5f, paint)
            canvas.drawCircle(58f, 47f, 1.4f, paint)
            canvas.drawCircle(108f, 30f, 1f, paint)
            canvas.drawCircle(99f, 52f, 1f, paint)
            canvas.drawCircle(131f, 60f, 1.3f, paint)
            canvas.drawCircle(36f, 72f, 1f, paint)
            canvas.drawCircle(58f, 84f, 1f, paint)
            canvas.drawCircle(30f, 79f, 0.9f, paint)
            canvas.restore()
        }
        paint.alpha = 255
        paint.shader = shade
        canvas.drawPaint(paint)
        canvas.translate(x, 50f)
        paint.shader = halo
        canvas.drawCircle(2f, 4f, 46f, paint)
        paint.shader = sun
        canvas.drawCircle(0f, 0f, 40f, paint)
        if (t > 0f) {
            paint.shader = moon
            paint.alpha = (255 * t).toInt()
            canvas.drawCircle(0f, 0f, 40f, paint)
            paint.shader = null
            canvas.rotate((t - 1f) * 145f)
            crater(canvas, -12f, 5f, 13f)
            crater(canvas, 0f, -21f, 7.5f)
            crater(canvas, 20f, 13f, 8f)
        }
        paint.shader = null
        paint.color = 0x77FFFFFF
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.2f
        canvas.drawArc(-39.5f, -39.5f, 39.5f, 39.5f, 145f, 146f, false, paint)
        paint.style = Paint.Style.FILL
        canvas.restore()
    }

    private fun crater(canvas: Canvas, x: Float, y: Float, radius: Float) {
        paint.color = 0xFF808DA5.toInt()
        paint.alpha = (220 * nightFraction).toInt()
        canvas.drawCircle(x, y, radius, paint)
        paint.color = 0xFFA2AEC2.toInt()
        paint.alpha = (205 * nightFraction).toInt()
        canvas.drawCircle(x, y + 1.3f, radius - 0.5f, paint)
    }
}
