package com.lightgen.app.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.MotionEvent
import android.view.View
import com.lightgen.app.data.HudLayout
import com.lightgen.app.data.MetricsSettings
import com.lightgen.app.data.TelemetrySnapshot
import kotlin.math.abs

@SuppressLint("ViewConstructor")
class MetricsHudView(
    context: Context,
    private val onDragMove: (dx: Int, dy: Int) -> Unit
) : View(context) {

    private val density = context.resources.displayMetrics.density
    private var settings = MetricsSettings()
    private var telemetry = TelemetrySnapshot()

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f * density
        color = Color.argb(46, 255, 255, 255)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 10f * density
        color = Color.parseColor("#8E929B")
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 11.5f * density
        color = Color.parseColor("#F5F5F7")
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val sparkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.parseColor("#F5F5F7")
    }

    private val bgRect = RectF()
    private val sparkPath = Path()
    private var lastX = 0f
    private var lastY = 0f

    fun updateState(metricsSettings: MetricsSettings, snapshot: TelemetrySnapshot) {
        this.settings = metricsSettings
        this.telemetry = snapshot
        requestLayout()
        invalidate()
    }

    private fun buildItems(): List<Pair<String, String>> {
        val items = mutableListOf<Pair<String, String>>()
        if (settings.showFps) items += "FPS" to if (telemetry.fps > 0) "${telemetry.fps}" else "--"
        if (settings.showAvg) items += "AVG" to if (telemetry.avgFps > 0) "${telemetry.avgFps}" else "--"
        if (settings.showOnePercentLow) items += "1%L" to if (telemetry.onePercentLow > 0) "${telemetry.onePercentLow}" else "--"
        if (settings.showCpu) items += "CPU" to "${telemetry.cpuPct}%"
        if (settings.showRam) items += "RAM" to String.format("%.1f/%.0fG", telemetry.ramUsedGb, telemetry.ramTotalGb)
        if (settings.showGpu) items += "GPU" to if (telemetry.gpuPct > 0) "${telemetry.gpuPct}%" else "--"
        if (settings.showTemp) items += "TMP" to "${telemetry.tempC}\u00B0"
        if (settings.showPower) items += "PWR" to String.format("%.1fW", telemetry.powerW)
        if (settings.showPing) items += "PNG" to if (telemetry.pingMs > 0) "${telemetry.pingMs}ms" else "--"
        return items
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val scale = settings.scale.factor
        val items = buildItems()
        val hasGraph = settings.showGraph
        if (settings.layout == HudLayout.PILL) {
            val contentW = (items.size * 58f + 22f).coerceAtLeast(110f)
            val w = (contentW * density * scale).toInt()
            val h = ((if (hasGraph) 44f else 28f) * density * scale).toInt()
            setMeasuredDimension(w, h)
        } else {
            val rows = ((items.size + 1) / 2).coerceAtLeast(1)
            val w = (168f * density * scale).toInt()
            val h = ((rows * 18f + (if (hasGraph) 22f else 12f)) * density * scale).toInt()
            setMeasuredDimension(w, h)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val scale = settings.scale.factor
        val accentColor = settings.accent.colorHex.toInt()
        val hazeAlpha = (70 + (settings.backdropHazePct * 1.65f)).toInt().coerceIn(70, 238)
        bgPaint.color = Color.argb(hazeAlpha, 12, 13, 17)
        valuePaint.color = if (settings.accent.name == "OBSIDIAN") Color.WHITE else accentColor
        sparkPaint.color = valuePaint.color

        val pad = 1f * density
        bgRect.set(pad, pad, width - pad, height - pad)
        val corner = (if (settings.layout == HudLayout.PILL) 14f else 12f) * density * scale
        canvas.drawRoundRect(bgRect, corner, corner, bgPaint)
        canvas.drawRoundRect(bgRect, corner, corner, borderPaint)

        labelPaint.textSize = 9.5f * density * scale
        valuePaint.textSize = 11f * density * scale

        val items = buildItems()
        if (settings.layout == HudLayout.PILL) {
            var x = 11f * density * scale
            val textY = 17f * density * scale
            for ((k, v) in items) {
                canvas.drawText(k, x, textY, labelPaint)
                x += labelPaint.measureText(k) + 4f * density * scale
                canvas.drawText(v, x, textY, valuePaint)
                x += valuePaint.measureText(v) + 10f * density * scale
            }
            if (settings.showGraph) {
                drawSparkline(
                    canvas,
                    left = 12f * density * scale,
                    top = 24f * density * scale,
                    right = width - 12f * density * scale,
                    bottom = height - 7f * density * scale
                )
            }
        } else {
            val colW = (width - 20f * density * scale) / 2f
            var rowY = 18f * density * scale
            items.chunked(2).forEach { pair ->
                pair.forEachIndexed { idx, (k, v) ->
                    val x = 10f * density * scale + idx * colW
                    canvas.drawText(k, x, rowY, labelPaint)
                    canvas.drawText(v, x + 28f * density * scale, rowY, valuePaint)
                }
                rowY += 17f * density * scale
            }
            if (settings.showGraph) {
                drawSparkline(
                    canvas,
                    left = 10f * density * scale,
                    top = height - 20f * density * scale,
                    right = width - 10f * density * scale,
                    bottom = height - 6f * density * scale
                )
            }
        }
    }

    private fun drawSparkline(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float) {
        val pts = telemetry.frameTimesMs
        if (pts.size < 2 || right <= left || bottom <= top) return
        val minV = (pts.minOrNull() ?: 4f) - 2f
        val maxV = ((pts.maxOrNull() ?: 16f) + 2f).coerceAtLeast(minV + 4f)
        sparkPath.reset()
        val dx = (right - left) / (pts.size - 1)
        pts.forEachIndexed { idx, ft ->
            val x = left + idx * dx
            val norm = ((ft - minV) / (maxV - minV)).coerceIn(0f, 1f)
            val y = bottom - norm * (bottom - top)
            if (idx == 0) sparkPath.moveTo(x, y) else sparkPath.lineTo(x, y)
        }
        canvas.drawPath(sparkPath, sparkPaint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (settings.lockDrag) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.rawX
                lastY = event.rawY
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = (event.rawX - lastX).toInt()
                val dy = (event.rawY - lastY).toInt()
                if (abs(dx) > 0 || abs(dy) > 0) {
                    onDragMove(dx, dy)
                }
                lastX = event.rawX
                lastY = event.rawY
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
