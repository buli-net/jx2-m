package com.jx2offline.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot

/** Two-axis movement input; its placement and size are defined by activity_main.xml. */
class JoystickView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var knobX = 0f
    private var knobY = 0f
    var onMove: ((Float, Float) -> Unit)? = null
    private fun reset() { knobX = 0f; knobY = 0f; onMove?.invoke(0f, 0f); invalidate() }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f; val cy = height / 2f; val radius = minOf(width, height) * .46f
        paint.style = Paint.Style.FILL; paint.color = 0x55303030; canvas.drawCircle(cx, cy, radius, paint)
        paint.color = 0x997E8A8D.toInt(); canvas.drawCircle(cx + knobX * radius * .58f, cy + knobY * radius * .58f, radius * .39f, paint)
        paint.style = Paint.Style.STROKE; paint.strokeWidth = 2f; paint.color = 0x667FFFFFF; canvas.drawCircle(cx, cy, radius, paint)
        paint.style = Paint.Style.FILL
    }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val cx = width / 2f; val cy = height / 2f; val radius = minOf(width, height) * .46f
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                var dx = (event.x - cx) / (radius * .72f); var dy = (event.y - cy) / (radius * .72f)
                val length = hypot(dx, dy); if (length > 1f) { dx /= length; dy /= length }
                knobX = dx; knobY = dy; onMove?.invoke(dx, dy); invalidate(); return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { reset(); return true }
        }
        return true
    }
}
