package com.tendondiario.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable

fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

/** Círculo pintado mitad de un color (izquierda) y mitad de otro (derecha). */
class DuoCircleDrawable(
    private val left: Int,
    private val right: Int,
    private val strokeColor: Int = 0,
    private val strokeWidth: Float = 0f
) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        val b = bounds
        val cx = b.exactCenterX()
        val cy = b.exactCenterY()
        val r = minOf(b.width(), b.height()) / 2f - strokeWidth / 2f
        val rect = RectF(cx - r, cy - r, cx + r, cy + r)
        paint.style = Paint.Style.FILL
        paint.color = left
        canvas.drawArc(rect, 90f, 180f, true, paint)
        paint.color = right
        canvas.drawArc(rect, 270f, 180f, true, paint)
        if (strokeWidth > 0f) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = strokeWidth
            paint.color = strokeColor
            canvas.drawCircle(cx, cy, r, paint)
        }
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
