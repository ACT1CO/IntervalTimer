package com.evstigneev.intervaltimer

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

class TimerRing(context: Context, attrs: AttributeSet) : View(context, attrs) {
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 12f * resources.displayMetrics.density
    }
    private var fraction = 1f
    private var color = context.getColor(R.color.work)

    fun show(fraction: Float, color: Int) {
        this.fraction = fraction
        this.color = color
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val x = width / 2f
        val y = height / 2f
        val r = minOf(x, y) - stroke.strokeWidth / 2
        stroke.color = context.getColor(R.color.track)
        canvas.drawCircle(x, y, r, stroke)
        stroke.color = color
        canvas.drawArc(x - r, y - r, x + r, y + r, -90f, 360f * fraction, false, stroke)
    }
}
