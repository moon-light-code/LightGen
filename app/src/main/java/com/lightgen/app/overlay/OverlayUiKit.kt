package com.lightgen.app.overlay

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView

internal object OverlayUiKit {

    fun dp(ctx: Context, v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()
    fun dpF(ctx: Context, v: Float): Float = v * ctx.resources.displayMetrics.density

    fun roundedRect(fill: Int, radiusDp: Float, strokeColor: Int? = null, strokeDp: Float = 1f, ctx: Context): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpF(ctx, radiusDp)
            setColor(fill)
            if (strokeColor != null) {
                setStroke(dpF(ctx, strokeDp).toInt().coerceAtLeast(1), strokeColor)
            }
        }
    }

    fun sectionHeader(ctx: Context, title: String): TextView {
        return TextView(ctx).apply {
            text = title
            textSize = 10f
            letterSpacing = 0.14f
            setTextColor(Color.parseColor("#8A8E97"))
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    fun createMonoToggle(ctx: Context, initial: Boolean, onToggle: (Boolean) -> Unit): View {
        var checked = initial
        val w = dp(ctx, 42)
        val h = dp(ctx, 24)
        val thumbSize = dp(ctx, 18)
        val pad = dp(ctx, 3)

        val container = LinearLayout(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(w, h)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(pad, pad, pad, pad)
        }
        val thumb = View(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(thumbSize, thumbSize)
        }
        container.addView(thumb)

        fun applyVisual() {
            container.background = roundedRect(
                fill = if (checked) Color.parseColor("#F5F5F7") else Color.parseColor("#444750"),
                radiusDp = 12f,
                ctx = ctx
            )
            thumb.background = roundedRect(
                fill = if (checked) Color.parseColor("#0A0A0C") else Color.parseColor("#B0B4BD"),
                radiusDp = 9f,
                ctx = ctx
            )
            val lp = thumb.layoutParams as LinearLayout.LayoutParams
            lp.marginStart = if (checked) w - thumbSize - pad * 2 else 0
            thumb.layoutParams = lp
        }

        applyVisual()
        container.setOnClickListener {
            checked = !checked
            applyVisual()
            onToggle(checked)
        }
        return container
    }
}
