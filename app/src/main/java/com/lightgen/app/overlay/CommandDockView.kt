package com.lightgen.app.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import com.lightgen.app.data.BoosterSettings
import com.lightgen.app.data.CrosshairColor
import com.lightgen.app.data.CrosshairSettings
import com.lightgen.app.data.CrosshairShape
import com.lightgen.app.data.DockTab
import com.lightgen.app.data.EngineSettings
import com.lightgen.app.data.FlowScaleOption
import com.lightgen.app.data.HardwareTier
import com.lightgen.app.data.HudAccent
import com.lightgen.app.data.MetricsSettings
import com.lightgen.app.data.MultiplierMode
import com.lightgen.app.data.ProbeInfo
import com.lightgen.app.data.RecorderStatus
import com.lightgen.app.data.TelemetrySnapshot
import com.lightgen.app.data.VisualFilter

@SuppressLint("ViewConstructor")
class CommandDockView(
    context: Context,
    private val onClose: () -> Unit,
    private val onUpdateEngine: (EngineSettings) -> Unit,
    private val onUpdateMetrics: (MetricsSettings) -> Unit,
    private val onUpdateCrosshair: (CrosshairSettings) -> Unit,
    private val onBoostNow: () -> Unit,
    private val onToggleRecord: () -> Unit,
    private val onCleanScreenshot: () -> Unit
) : FrameLayout(context) {

    private var activeTab = DockTab.FRAME_GEN
    private var engine = OverlayStateBus.engineSettings.value
    private var metrics = OverlayStateBus.metricsSettings.value
    private var crosshair = OverlayStateBus.crosshairSettings.value
    private var booster = OverlayStateBus.boosterSettings.value
    private var recorderStatus = OverlayStateBus.recorderStatus.value
    private var probe = OverlayStateBus.probeInfo.value
    private var fairPlayActive = OverlayStateBus.fairPlayActive.value
    private var telemetry = OverlayStateBus.telemetry.value
    private var gameLabel = OverlayStateBus.activeGameLabel.value

    private val fpsRingView: FpsRingHeaderView
    private val bodyContainer: LinearLayout
    private val tabButtons = mutableMapOf<DockTab, TextView>()

    init {
        val w = OverlayUiKit.dp(context, 330)
        layoutParams = LayoutParams(w, LayoutParams.WRAP_CONTENT)
        background = OverlayUiKit.roundedRect(
            fill = Color.argb(242, 16, 17, 21),
            radiusDp = 24f,
            strokeColor = Color.argb(54, 255, 255, 255),
            strokeDp = 1f,
            ctx = context
        )
        val p = OverlayUiKit.dp(context, 16)
        setPadding(p, p, p, p)

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        val headerWrap = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                OverlayUiKit.dp(context, 78)
            )
        }
        fpsRingView = FpsRingHeaderView(context)
        headerWrap.addView(fpsRingView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))

        val closeBtn = TextView(context).apply {
            text = "\u00D7"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#E5E7EB"))
            background = OverlayUiKit.roundedRect(
                fill = Color.argb(180, 38, 40, 48),
                radiusDp = 14f,
                strokeColor = Color.argb(40, 255, 255, 255),
                ctx = context
            )
            val sz = OverlayUiKit.dp(context, 28)
            layoutParams = LayoutParams(sz, sz).apply {
                gravity = Gravity.TOP or Gravity.END
            }
            setOnClickListener { onClose() }
        }
        headerWrap.addView(closeBtn)
        root.addView(headerWrap)

        val tabBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                OverlayUiKit.dp(context, 38)
            )
            gravity = Gravity.CENTER_VERTICAL
        }
        DockTab.entries.forEach { tab ->
            val tv = TextView(context).apply {
                text = tab.label
                textSize = 10.5f
                letterSpacing = 0.06f
                gravity = Gravity.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
                setOnClickListener {
                    activeTab = tab
                    refreshTabButtons()
                    rebuildBody()
                }
            }
            tabButtons[tab] = tv
            tabBar.addView(tv)
        }
        root.addView(tabBar)

        val divider = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, OverlayUiKit.dp(context, 1))
            setBackgroundColor(Color.argb(30, 255, 255, 255))
        }
        root.addView(divider)

        val scroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT,
                OverlayUiKit.dp(context, 246)
            )
            isVerticalScrollBarEnabled = false
        }
        bodyContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            setPadding(0, OverlayUiKit.dp(context, 12), 0, OverlayUiKit.dp(context, 4))
        }
        scroll.addView(bodyContainer)
        root.addView(scroll)
        addView(root)

        refreshTabButtons()
        rebuildBody()
    }

    fun updateState(
        engineSettings: EngineSettings,
        metricsSettings: MetricsSettings,
        crosshairSettings: CrosshairSettings,
        boosterSettings: BoosterSettings,
        recorderStatus: RecorderStatus,
        probeInfo: ProbeInfo,
        fairPlay: Boolean,
        snapshot: TelemetrySnapshot,
        activeGame: String
    ) {
        val tabStructureChanged =
            this.engine.multiplierMode != engineSettings.multiplierMode ||
                this.engine.flowScale != engineSettings.flowScale ||
                this.engine.visualFilter != engineSettings.visualFilter ||
                this.engine.lowLatencyEnabled != engineSettings.lowLatencyEnabled ||
                this.metrics != metricsSettings ||
                this.crosshair.shape != crosshairSettings.shape ||
                this.crosshair.color != crosshairSettings.color ||
                this.crosshair.enabled != crosshairSettings.enabled ||
                this.booster.lastBoostStoppedApps != boosterSettings.lastBoostStoppedApps ||
                this.recorderStatus.isRecording != recorderStatus.isRecording ||
                this.recorderStatus.elapsedSec != recorderStatus.elapsedSec ||
                this.fairPlayActive != fairPlay

        this.engine = engineSettings
        this.metrics = metricsSettings
        this.crosshair = crosshairSettings
        this.booster = boosterSettings
        this.recorderStatus = recorderStatus
        this.probe = probeInfo
        this.fairPlayActive = fairPlay
        this.telemetry = snapshot
        this.gameLabel = activeGame

        fpsRingView.update(snapshot, engineSettings, activeGame)
        if (tabStructureChanged) {
            rebuildBody()
        }
    }

    private fun refreshTabButtons() {
        tabButtons.forEach { (tab, tv) ->
            val selected = tab == activeTab
            tv.setTextColor(if (selected) Color.parseColor("#F5F5F7") else Color.parseColor("#7A7E87"))
            tv.background = if (selected) {
                OverlayUiKit.roundedRect(fill = Color.argb(26, 255, 255, 255), radiusDp = 8f, ctx = context)
            } else null
        }
    }

    private fun rebuildBody() {
        bodyContainer.removeAllViews()
        when (activeTab) {
            DockTab.FRAME_GEN -> buildFrameGenTab()
            DockTab.METRICS -> buildMetricsTab()
            DockTab.BOOST -> buildBoostTab()
            DockTab.AIM -> buildAimTab()
        }
    }

    private fun buildFrameGenTab() {
        val ctx = context
        // Capture & Clean Screenshot bar (v1.0.0)
        val captureRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, OverlayUiKit.dp(ctx, 36)).apply {
                bottomMargin = OverlayUiKit.dp(ctx, 10)
            }
        }
        val recText = if (recorderStatus.isRecording) {
            val mins = recorderStatus.elapsedSec / 60
            val secs = recorderStatus.elapsedSec % 60
            String.format("\u25A0 STOP %02d:%02d", mins, secs)
        } else {
            "\u25CF REC H.265"
        }
        val recBtn = TextView(ctx).apply {
            text = recText
            textSize = 11f
            gravity = Gravity.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setTextColor(if (recorderStatus.isRecording) Color.parseColor("#0A0A0C") else Color.parseColor("#F5F5F7"))
            background = OverlayUiKit.roundedRect(
                fill = if (recorderStatus.isRecording) Color.parseColor("#F5F5F7") else Color.argb(45, 255, 255, 255),
                radiusDp = 12f,
                strokeColor = Color.argb(55, 255, 255, 255),
                ctx = ctx
            )
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f).apply {
                marginEnd = OverlayUiKit.dp(ctx, 6)
            }
            setOnClickListener { onToggleRecord() }
        }
        val shotBtn = TextView(ctx).apply {
            text = "CLEAN SHOT"
            textSize = 11f
            gravity = Gravity.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setTextColor(Color.parseColor("#F5F5F7"))
            background = OverlayUiKit.roundedRect(
                fill = Color.argb(32, 255, 255, 255),
                radiusDp = 12f,
                strokeColor = Color.argb(45, 255, 255, 255),
                ctx = ctx
            )
            layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
            setOnClickListener { onCleanScreenshot() }
        }
        captureRow.addView(recBtn)
        captureRow.addView(shotBtn)
        bodyContainer.addView(captureRow)

        val capSuffix = when {
            probe.isFrameGenBlocked -> "BLOCKED"
            probe.isLowEndCapped2x || probe.tier == HardwareTier.ECONOMY -> "${engine.multiplierDisplay} (2\u00D7 CAP)"
            else -> engine.multiplierDisplay
        }
        bodyContainer.addView(rowHeader(ctx, "FRAME GENERATION", capSuffix))

        val pillRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, OverlayUiKit.dp(ctx, 36)).apply {
                topMargin = OverlayUiKit.dp(ctx, 6)
            }
        }
        MultiplierMode.entries.forEach { mode ->
            val cappedBlocked = probe.isFrameGenBlocked && mode != MultiplierMode.OFF
            val lowEndBlocked = (probe.isLowEndCapped2x || probe.tier == HardwareTier.ECONOMY) && mode == MultiplierMode.X3
            val locked = cappedBlocked || lowEndBlocked
            val selected = engine.multiplierMode == mode && !locked
            val btn = TextView(ctx).apply {
                text = if (locked) "${mode.label} \uD83D\uDD12" else mode.label
                textSize = 11f
                gravity = Gravity.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                setTextColor(
                    when {
                        selected -> Color.parseColor("#0A0A0C")
                        locked -> Color.parseColor("#545862")
                        else -> Color.parseColor("#9DA1AA")
                    }
                )
                background = if (selected) {
                    OverlayUiKit.roundedRect(Color.parseColor("#F5F5F7"), 18f, ctx = ctx)
                } else null
                layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
                setOnClickListener {
                    if (locked) {
                        val reason = probe.frameGenBlockedReason.ifBlank { "Sealed 2\u00D7 cap on this GPU tier" }
                        Toast.makeText(ctx, reason, Toast.LENGTH_SHORT).show()
                    } else {
                        onUpdateEngine(engine.copy(multiplierMode = mode))
                    }
                }
            }
            pillRow.addView(btn)
        }
        bodyContainer.addView(pillRow)

        val lowLatencyRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = OverlayUiKit.dp(ctx, 8)
                bottomMargin = OverlayUiKit.dp(ctx, 6)
            }
        }
        lowLatencyRow.addView(OverlayUiKit.sectionHeader(ctx, "COMPETITIVE LOW LATENCY"))
        lowLatencyRow.addView(View(ctx).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
        lowLatencyRow.addView(OverlayUiKit.createMonoToggle(ctx, engine.lowLatencyEnabled) { checked ->
            onUpdateEngine(engine.copy(lowLatencyEnabled = checked))
        })
        bodyContainer.addView(lowLatencyRow)

        bodyContainer.addView(rowHeader(ctx, "FLOW SCALE", engine.flowScale.label))
        FlowScaleOption.entries.chunked(4).forEach { chunk ->
            val r = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, OverlayUiKit.dp(ctx, 30))
            }
            chunk.forEach { opt ->
                val active = engine.flowScale == opt
                val cell = TextView(ctx).apply {
                    text = opt.label
                    textSize = 10.5f
                    gravity = Gravity.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, if (active) Typeface.BOLD else Typeface.NORMAL)
                    setTextColor(if (active) Color.parseColor("#F5F5F7") else Color.parseColor("#8A8E97"))
                    background = if (active) {
                        OverlayUiKit.roundedRect(Color.argb(30, 255, 255, 255), 8f, ctx = ctx)
                    } else null
                    layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
                    setOnClickListener {
                        onUpdateEngine(engine.copy(flowScale = opt))
                    }
                }
                r.addView(cell)
            }
            bodyContainer.addView(r)
        }

        bodyContainer.addView(rowHeader(ctx, "VISUAL FILTER", if (fairPlayActive) "${engine.visualFilter.displayName} (FP)" else engine.visualFilter.displayName).apply {
            setPadding(0, OverlayUiKit.dp(ctx, 8), 0, OverlayUiKit.dp(ctx, 4))
        })
        VisualFilter.entries.chunked(4).forEach { chunk ->
            val r = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, OverlayUiKit.dp(ctx, 30))
            }
            chunk.forEach { vf ->
                val lockedByFairPlay = fairPlayActive && vf.isTactical
                val active = engine.visualFilter == vf && !lockedByFairPlay
                val cell = TextView(ctx).apply {
                    text = if (lockedByFairPlay) "${vf.shortLabel} \uD83D\uDD12" else vf.shortLabel
                    textSize = 9.5f
                    gravity = Gravity.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, if (active) Typeface.BOLD else Typeface.NORMAL)
                    setTextColor(
                        when {
                            active -> Color.parseColor("#F5F5F7")
                            lockedByFairPlay -> Color.parseColor("#545862")
                            else -> Color.parseColor("#8A8E97")
                        }
                    )
                    background = if (active) {
                        OverlayUiKit.roundedRect(Color.argb(30, 255, 255, 255), 8f, ctx = ctx)
                    } else null
                    layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
                    setOnClickListener {
                        if (lockedByFairPlay) {
                            Toast.makeText(ctx, "Locked by Fair-Play Pure Display Mode", Toast.LENGTH_SHORT).show()
                        } else {
                            onUpdateEngine(engine.copy(visualFilter = vf))
                        }
                    }
                }
                r.addView(cell)
            }
            bodyContainer.addView(r)
        }

        bodyContainer.addView(sliderRow(ctx, "SHARPNESS", "${engine.sharpnessPct}%", engine.sharpnessPct, 100) { v ->
            onUpdateEngine(engine.copy(sharpnessPct = v))
        })
        bodyContainer.addView(sliderRow(ctx, "HDR VIBRANCE", "${engine.hdrVibrancePct}%", engine.hdrVibrancePct, 100) { v ->
            onUpdateEngine(engine.copy(hdrVibranceEnabled = v > 0, hdrVibrancePct = v))
        })
    }

    private fun buildMetricsTab() {
        val ctx = context
        val topToggles = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        topToggles.addView(OverlayUiKit.sectionHeader(ctx, "METRICS HUD"))
        topToggles.addView(OverlayUiKit.createMonoToggle(ctx, metrics.hudEnabled) { checked ->
            onUpdateMetrics(metrics.copy(hudEnabled = checked))
        }.apply {
            (layoutParams as LinearLayout.LayoutParams).marginStart = OverlayUiKit.dp(ctx, 8)
        })
        val spacer = View(ctx).apply {
            layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
        }
        topToggles.addView(spacer)
        topToggles.addView(OverlayUiKit.sectionHeader(ctx, "LOCK DRAG"))
        topToggles.addView(OverlayUiKit.createMonoToggle(ctx, metrics.lockDrag) { checked ->
            onUpdateMetrics(metrics.copy(lockDrag = checked))
        }.apply {
            (layoutParams as LinearLayout.LayoutParams).marginStart = OverlayUiKit.dp(ctx, 8)
        })
        bodyContainer.addView(topToggles)

        val toggles: List<Triple<String, Boolean, (Boolean) -> MetricsSettings>> = listOf(
            Triple("FPS", metrics.showFps) { metrics.copy(showFps = it) },
            Triple("AVG", metrics.showAvg) { metrics.copy(showAvg = it) },
            Triple("1% LOW", metrics.showOnePercentLow) { metrics.copy(showOnePercentLow = it) },
            Triple("CPU", metrics.showCpu) { metrics.copy(showCpu = it) },
            Triple("RAM", metrics.showRam) { metrics.copy(showRam = it) },
            Triple("GPU", metrics.showGpu) { metrics.copy(showGpu = it) },
            Triple("TEMP", metrics.showTemp) { metrics.copy(showTemp = it) },
            Triple("POWER", metrics.showPower) { metrics.copy(showPower = it) },
            Triple("GRAPH", metrics.showGraph) { metrics.copy(showGraph = it) },
            Triple("PING", metrics.showPing) { metrics.copy(showPing = it) }
        )

        toggles.chunked(3).forEach { rowItems ->
            val r = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, OverlayUiKit.dp(ctx, 34)).apply {
                    topMargin = OverlayUiKit.dp(ctx, 4)
                }
            }
            rowItems.forEach { (label, active, updater) ->
                val chip = TextView(ctx).apply {
                    text = "\u2022 $label"
                    textSize = 10.5f
                    gravity = Gravity.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, if (active) Typeface.BOLD else Typeface.NORMAL)
                    setTextColor(if (active) Color.parseColor("#F5F5F7") else Color.parseColor("#666A73"))
                    background = if (active) {
                        OverlayUiKit.roundedRect(Color.argb(24, 255, 255, 255), 8f, ctx = ctx)
                    } else null
                    layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
                    setOnClickListener { onUpdateMetrics(updater(!active)) }
                }
                r.addView(chip)
            }
            bodyContainer.addView(r)
        }

        bodyContainer.addView(rowHeader(ctx, "ACCENT COLOR", metrics.accent.label).apply {
            setPadding(0, OverlayUiKit.dp(ctx, 10), 0, OverlayUiKit.dp(ctx, 8))
        })
        val swatchRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        HudAccent.entries.forEach { acc ->
            val selected = metrics.accent == acc
            val sz = OverlayUiKit.dp(ctx, 26)
            val sw = View(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(sz, sz).apply {
                    marginEnd = OverlayUiKit.dp(ctx, 12)
                }
                background = OverlayUiKit.roundedRect(
                    fill = acc.colorHex.toInt(),
                    radiusDp = 13f,
                    strokeColor = if (selected) Color.WHITE else Color.argb(70, 255, 255, 255),
                    strokeDp = if (selected) 2.2f else 1f,
                    ctx = ctx
                )
                setOnClickListener { onUpdateMetrics(metrics.copy(accent = acc)) }
            }
            swatchRow.addView(sw)
        }
        bodyContainer.addView(swatchRow)
    }

    private fun buildBoostTab() {
        val ctx = context
        val ramCard = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            background = OverlayUiKit.roundedRect(Color.argb(140, 28, 30, 36), 16f, ctx = ctx)
            val p = OverlayUiKit.dp(ctx, 14)
            setPadding(p, p, p, p)
        }
        ramCard.addView(TextView(ctx).apply {
            text = String.format("%.1f GB free", telemetry.ramFreeGb)
            textSize = 22f
            setTextColor(Color.parseColor("#F5F5F7"))
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        })
        ramCard.addView(TextView(ctx).apply {
            text = "${telemetry.ramUsedPct}% used \u00B7 ${telemetry.activeBgApps} apps active"
            textSize = 11.5f
            setTextColor(Color.parseColor("#8E929B"))
            setPadding(0, OverlayUiKit.dp(ctx, 2), 0, OverlayUiKit.dp(ctx, 10))
        })
        val boostBtn = TextView(ctx).apply {
            text = "Boost Now"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#0A0A0C"))
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            background = OverlayUiKit.roundedRect(Color.parseColor("#F5F5F7"), 20f, ctx = ctx)
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, OverlayUiKit.dp(ctx, 40))
            setOnClickListener { onBoostNow() }
        }
        ramCard.addView(boostBtn)
        val freedLabel = if (booster.lastBoostFreedMb >= 1024) {
            String.format("+%.2f GB RAM", booster.lastBoostFreedMb / 1024f)
        } else {
            "+${booster.lastBoostFreedMb} MB RAM"
        }
        ramCard.addView(TextView(ctx).apply {
            text = if (booster.lastBoostStoppedApps > 0) {
                "Last: stopped ${booster.lastBoostStoppedApps} apps \u00B7 $freedLabel"
            } else {
                "Stops selected background apps & trims cache"
            }
            textSize = 10.5f
            setTextColor(Color.parseColor("#9DA1AA"))
            setPadding(0, OverlayUiKit.dp(ctx, 8), 0, 0)
        })
        bodyContainer.addView(ramCard)
    }

    private fun buildAimTab() {
        val ctx = context
        if (fairPlayActive) {
            val lockedCard = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                background = OverlayUiKit.roundedRect(Color.argb(140, 28, 30, 36), 16f, ctx = ctx)
                val p = OverlayUiKit.dp(ctx, 14)
                setPadding(p, p, p, p)
            }
            lockedCard.addView(TextView(ctx).apply {
                text = "LOCKED BY FAIR-PLAY MODE"
                textSize = 12f
                setTextColor(Color.parseColor("#F5F5F7"))
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            })
            lockedCard.addView(TextView(ctx).apply {
                text = "Tactical Crosshair is locked off in Pure Display / Auto Fair-Play competitive mode."
                textSize = 11f
                setTextColor(Color.parseColor("#9DA1AA"))
                setPadding(0, OverlayUiKit.dp(ctx, 6), 0, 0)
            })
            bodyContainer.addView(lockedCard)
            return
        }

        val topRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        topRow.addView(OverlayUiKit.sectionHeader(ctx, "TACTICAL CROSSHAIR"))
        topRow.addView(View(ctx).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
        topRow.addView(OverlayUiKit.createMonoToggle(ctx, crosshair.enabled) { checked ->
            onUpdateCrosshair(crosshair.copy(enabled = checked))
        })
        bodyContainer.addView(topRow)

        val shapeRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, OverlayUiKit.dp(ctx, 36)).apply {
                topMargin = OverlayUiKit.dp(ctx, 8)
            }
        }
        CrosshairShape.entries.forEach { shape ->
            val active = crosshair.shape == shape
            val tv = TextView(ctx).apply {
                text = shape.label
                textSize = 10.5f
                gravity = Gravity.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, if (active) Typeface.BOLD else Typeface.NORMAL)
                setTextColor(if (active) Color.parseColor("#F5F5F7") else Color.parseColor("#8A8E97"))
                background = if (active) OverlayUiKit.roundedRect(Color.argb(28, 255, 255, 255), 8f, ctx = ctx) else null
                layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
                setOnClickListener { onUpdateCrosshair(crosshair.copy(shape = shape)) }
            }
            shapeRow.addView(tv)
        }
        bodyContainer.addView(shapeRow)

        bodyContainer.addView(rowHeader(ctx, "RETICLE COLOR", crosshair.color.label).apply {
            setPadding(0, OverlayUiKit.dp(ctx, 8), 0, OverlayUiKit.dp(ctx, 8))
        })
        val colorRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        CrosshairColor.entries.forEach { c ->
            val selected = crosshair.color == c
            val sz = OverlayUiKit.dp(ctx, 24)
            val sw = View(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(sz, sz).apply {
                    marginEnd = OverlayUiKit.dp(ctx, 9)
                }
                background = OverlayUiKit.roundedRect(
                    fill = c.colorHex.toInt(),
                    radiusDp = 12f,
                    strokeColor = if (selected) Color.WHITE else Color.argb(65, 255, 255, 255),
                    strokeDp = if (selected) 2f else 1f,
                    ctx = ctx
                )
                setOnClickListener { onUpdateCrosshair(crosshair.copy(color = c)) }
            }
            colorRow.addView(sw)
        }
        bodyContainer.addView(colorRow)

        bodyContainer.addView(sliderRow(ctx, "SIZE", "${crosshair.sizeDp} DP", crosshair.sizeDp - 6, 36) { v ->
            onUpdateCrosshair(crosshair.copy(sizeDp = v + 6))
        })
        bodyContainer.addView(sliderRow(ctx, "CENTER GAP", "${crosshair.gapDp} DP", crosshair.gapDp, 20) { v ->
            onUpdateCrosshair(crosshair.copy(gapDp = v))
        })
    }

    private fun rowHeader(ctx: Context, left: String, right: String): LinearLayout {
        return LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            addView(OverlayUiKit.sectionHeader(ctx, left))
            addView(View(ctx).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
            addView(TextView(ctx).apply {
                text = right
                textSize = 10.5f
                setTextColor(Color.parseColor("#E5E7EB"))
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            })
        }
    }

    private fun sliderRow(
        ctx: Context,
        title: String,
        valueText: String,
        progress: Int,
        max: Int,
        onChanged: (Int) -> Unit
    ): LinearLayout {
        val wrap = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                topMargin = OverlayUiKit.dp(ctx, 8)
            }
        }
        val valView = TextView(ctx).apply {
            text = valueText
            textSize = 10.5f
            setTextColor(Color.parseColor("#E5E7EB"))
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val hdr = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(OverlayUiKit.sectionHeader(ctx, title))
            addView(View(ctx).apply { layoutParams = LinearLayout.LayoutParams(0, 1, 1f) })
            addView(valView)
        }
        wrap.addView(hdr)
        val seek = SeekBar(ctx).apply {
            this.max = max
            this.progress = progress.coerceIn(0, max)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, p: Int, fromUser: Boolean) {
                    if (fromUser) onChanged(p)
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        wrap.addView(seek)
        return wrap
    }

    private class FpsRingHeaderView(context: Context) : View(context) {
        private val d = context.resources.displayMetrics.density
        private var snap = TelemetrySnapshot()
        private var eng = EngineSettings()
        private var game = "STANDBY"

        private val ringBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f * d
            color = Color.argb(45, 255, 255, 255)
        }
        private val ringFg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f * d
            strokeCap = Paint.Cap.ROUND
            color = Color.parseColor("#F5F5F7")
        }
        private val fpsNum = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 18f * d
            textAlign = Paint.Align.CENTER
            color = Color.parseColor("#F5F5F7")
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        private val smallMuted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 8.5f * d
            color = Color.parseColor("#9DA1AA")
        }
        private val titleText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 11.5f * d
            color = Color.parseColor("#F5F5F7")
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 2f * d
            strokeCap = Paint.Cap.ROUND
        }
        private val arcRect = RectF()

        fun update(s: TelemetrySnapshot, e: EngineSettings, g: String) {
            snap = s
            eng = e
            game = g
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = 24f * d
            val cy = 26f * d
            val r = 21f * d
            arcRect.set(cx - r, cy - r, cx + r, cy + r)
            canvas.drawArc(arcRect, 0f, 360f, false, ringBg)
            val sweep = ((snap.fps.toFloat() / snap.refreshHz.coerceAtLeast(60)) * 360f).coerceIn(15f, 360f)
            canvas.drawArc(arcRect, -90f, sweep, false, ringFg)

            val fpsStr = if (snap.fps > 0) "${snap.fps}" else "--"
            canvas.drawText(fpsStr, cx, cy + 4f * d, fpsNum)
            smallMuted.textAlign = Paint.Align.CENTER
            canvas.drawText("FPS", cx, cy + 14f * d, smallMuted)
            smallMuted.textAlign = Paint.Align.LEFT

            val rightX = 58f * d
            val lowLatTag = if (eng.lowLatencyEnabled) " \u00B7 LL" else ""
            canvas.drawText("${eng.multiplierDisplay} GEN$lowLatTag", rightX, 13f * d, titleText)

            val bars = snap.frameTimesMs.takeLast(18)
            val startX = rightX
            val baseLineY = 34f * d
            bars.forEachIndexed { idx, ft ->
                val bx = startX + idx * 9.5f * d
                val norm = (ft / 24f).coerceIn(0.18f, 1.0f)
                barPaint.color = if (idx % 2 == 0) Color.parseColor("#E5E7EB") else Color.parseColor("#6E727B")
                canvas.drawLine(bx, baseLineY, bx, baseLineY - norm * 14f * d, barPaint)
            }

            val metricTextY = 47f * d
            canvas.drawText("GPU ${snap.gpuPct}%", rightX, metricTextY, smallMuted)
            canvas.drawText("CPU ${snap.cpuPct}%", rightX + 58f * d, metricTextY, smallMuted)
            canvas.drawText("TMP ${snap.tempC}\u00B0", rightX + 116f * d, metricTextY, smallMuted)

            val bottomY = 67f * d
            canvas.drawText(
                String.format("PWR %.1f W \u00B7 %d Hz", snap.powerW, snap.refreshHz),
                2f * d,
                bottomY,
                smallMuted
            )
            smallMuted.textAlign = Paint.Align.RIGHT
            canvas.drawText("CUSTOM: ${game.uppercase().take(18)}", width - 2f * d, bottomY, smallMuted)
            smallMuted.textAlign = Paint.Align.LEFT
        }
    }
}
