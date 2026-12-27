package com.lightgen.app.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs

@SuppressLint("ViewConstructor")
class EdgeBeaconView(
    context: Context,
    private val onTap: () -> Unit,
    private val onDragMove: (dx: Int, dy: Int) -> Unit,
    private val onDragRelease: () -> Unit
) : View(context) {

    private val density = context.resources.displayMetrics.density
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(225, 16, 17, 22)
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(95, 245, 245, 247)
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * density
    }
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#F5F5F7")
        style = Paint.Style.FILL
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#7DD3FC")
        style = Paint.Style.FILL
    }
    private val rect = RectF()
    private val pillRect = RectF()

    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var moved = false
    private var armed = false

    fun setArmed(isArmed: Boolean) {
        armed = isArmed
        dotPaint.color = if (isArmed) Color.parseColor("#7DD3FC") else Color.parseColor("#7A7E87")
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = (26 * density).toInt()
        val h = (76 * density).toInt()
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val pad = 2f * density
        rect.set(pad, pad, width - pad, height - pad)
        val r = width / 2f
        canvas.drawRoundRect(rect, r, r, bgPaint)
        canvas.drawRoundRect(rect, r, r, borderPaint)

        // Subtle pearl center handle bar + ice-blue active beacon dot
        val barW = 3.2f * density
        val barH = 22f * density
        val cx = width / 2f
        val cy = height / 2f + 4f * density
        pillRect.set(cx - barW / 2f, cy - barH / 2f, cx + barW / 2f, cy + barH / 2f)
        canvas.drawRoundRect(pillRect, barW / 2f, barW / 2f, barPaint)

        canvas.drawCircle(cx, 15f * density, 3.2f * density, dotPaint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = event.rawX
                downRawY = event.rawY
                lastRawX = event.rawX
                lastRawY = event.rawY
                moved = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = (event.rawX - lastRawX).toInt()
                val dy = (event.rawY - lastRawY).toInt()
                if (abs(event.rawX - downRawX) > 6 * density || abs(event.rawY - downRawY) > 6 * density) {
                    moved = true
                }
                if (moved) {
                    onDragMove(dx, dy)
                }
                lastRawX = event.rawX
                lastRawY = event.rawY
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!moved) {
                    onTap()
                } else {
                    onDragRelease()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
