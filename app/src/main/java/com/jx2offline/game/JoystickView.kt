package com.jx2offline.game

import com.jx2offline.R

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import kotlin.math.hypot

/** Touch-only movement controller. Its appearance is fully defined by XML drawables and child views. */
class JoystickView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {
    private var knob: View? = null
    private var knobX = 0f
    private var knobY = 0f
    var onMove: ((Float, Float) -> Unit)? = null

    override fun onFinishInflate() {
        super.onFinishInflate()
        knob = findViewById(R.id.joystickKnob)
    }

    private fun updateKnob() {
        val radius = minOf(width, height) * MOVEMENT_RADIUS_FACTOR
        knob?.translationX = knobX * radius
        knob?.translationY = knobY * radius
    }

    private fun reset() {
        knobX = 0f
        knobY = 0f
        updateKnob()
        onMove?.invoke(0f, 0f)
        invalidate()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val radius = minOf(width, height) * TOUCH_RADIUS_FACTOR
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                var dx = (event.x - width / 2f) / radius
                var dy = (event.y - height / 2f) / radius
                val length = hypot(dx, dy)
                if (length > 1f) {
                    dx /= length
                    dy /= length
                }
                knobX = dx
                knobY = dy
                updateKnob()
                onMove?.invoke(dx, dy)
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                reset()
                return true
            }
        }
        return true
    }

    private companion object {
        const val MOVEMENT_RADIUS_FACTOR = 0.27f
        const val TOUCH_RADIUS_FACTOR = 0.46f
    }
}
