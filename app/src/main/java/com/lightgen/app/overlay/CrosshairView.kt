package com.lightgen.app.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import com.lightgen.app.data.CrosshairSettings
import com.lightgen.app.data.CrosshairShape

class CrosshairView(context: Context) : View(context) {

    private val density = context.resources.displayMetrics.density
    private var settings = CrosshairSettings()

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.argb(190, 0, 0, 0)
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    fun updateSettings(cfg: CrosshairSettings) {
        this.settings = cfg
        requestLayout()
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val box = ((settings.sizeDp * 2 + 24) * density).toInt()
        setMeasuredDimension(box, box)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val alpha = ((settings.opacityPct / 100f) * 255).toInt().coerceIn(40, 255)
        val baseColor = settings.color.colorHex.toInt()
        val finalColor = Color.argb(alpha, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))

        val thickness = settings.thicknessDp * density
        val size = settings.sizeDp * density
        val gap = settings.gapDp * density

        strokePaint.color = finalColor
        strokePaint.strokeWidth = thickness
        outlinePaint.strokeWidth = thickness + 2f * density
        fillPaint.color = finalColor

        when (settings.shape) {
            CrosshairShape.DOT -> {
                if (settings.outlineEnabled) {
                    outlinePaint.style = Paint.Style.FILL
                    canvas.drawCircle(cx, cy, (thickness * 1.4f) + density, outlinePaint)
                    outlinePaint.style = Paint.Style.STROKE
                }
                canvas.drawCircle(cx, cy, thickness * 1.3f, fillPaint)
            }
            CrosshairShape.CROSS -> {
                drawCrossArm(canvas, cx - gap - size / 2f, cy, cx - gap, cy)
                drawCrossArm(canvas, cx + gap, cy, cx + gap + size / 2f, cy)
                drawCrossArm(canvas, cx, cy - gap - size / 2f, cx, cy - gap)
                drawCrossArm(canvas, cx, cy + gap, cx, cy + gap + size / 2f)
                canvas.drawCircle(cx, cy, (thickness * 0.65f).coerceAtLeast(1.2f * density), fillPaint)
            }
            CrosshairShape.OPEN -> {
                drawCrossArm(canvas, cx - gap - size / 2f, cy, cx - gap, cy)
                drawCrossArm(canvas, cx + gap, cy, cx + gap + size / 2f, cy)
                drawCrossArm(canvas, cx, cy - gap - size / 2f, cx, cy - gap)
                drawCrossArm(canvas, cx, cy + gap, cx, cy + gap + size / 2f)
            }
            CrosshairShape.CHEVRON -> {
                val span = size * 0.55f
                drawCrossArm(canvas, cx - span, cy + span * 0.7f, cx, cy)
                drawCrossArm(canvas, cx, cy, cx + span, cy + span * 0.7f)
                canvas.drawCircle(cx, cy - gap * 0.5f, thickness * 0.8f, fillPaint)
            }
        }
    }

    private fun drawCrossArm(canvas: Canvas, x1: Float, y1: Float, x2: Float, y2: Float) {
        if (settings.outlineEnabled) {
            canvas.drawLine(x1, y1, x2, y2, outlinePaint)
        }
        canvas.drawLine(x1, y1, x2, y2, strokePaint)
    }
}
