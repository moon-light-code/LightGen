package com.lightgen.app.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.view.Choreographer
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.lightgen.app.MainActivity
import com.lightgen.app.R
import com.lightgen.app.data.LightGenConstants
import com.lightgen.app.data.LightGenStore
import com.lightgen.app.engine.NativeEngineBridge
import com.lightgen.app.engine.TelemetryCollector
import com.lightgen.app.recorder.LightGenRecorderService
import com.lightgen.app.recorder.ProjectionConsentActivity
import com.lightgen.app.shell.BoosterManager
import com.lightgen.app.shell.ShizukuBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class LightGenOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private lateinit var store: LightGenStore
    private lateinit var telemetryCollector: TelemetryCollector
    private lateinit var powerManager: PowerManager

    private var beaconView: EdgeBeaconView? = null
    private var beaconParams: WindowManager.LayoutParams? = null

    private var dockView: CommandDockView? = null
    private var dockParams: WindowManager.LayoutParams? = null
    private var dockVisible = false

    private var hudView: MetricsHudView? = null
    private var hudParams: WindowManager.LayoutParams? = null

    private var crosshairView: CrosshairView? = null
    private var crosshairParams: WindowManager.LayoutParams? = null

    private var pollJob: Job? = null
    private var choreographerActive = false
    private val mainHandler = Handler(Looper.getMainLooper())

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!choreographerActive) return
            NativeEngineBridge.onFramePresented(frameTimeNanos)
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        store = LightGenStore(this)
        telemetryCollector = TelemetryCollector(this)
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager

        startForeground(NOTIFICATION_ID, buildNotification("Engine Armed · Edge Beacon Active"))
        NativeEngineBridge.initEngine()

        attachEdgeBeacon()
        attachMetricsHud()
        attachCrosshair()
        startChoreographerLoop()
        startTelemetryAndAutoPauseLoop()
        observeStateFlows()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> stopSelf()
            ACTION_TOGGLE_DOCK -> toggleCommandDock()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        choreographerActive = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        pollJob?.cancel()
        scope.cancel()
        removeAllWindows()
        NativeEngineBridge.resetStats()
        if (OverlayStateBus.engineSettings.value.refreshRateLockHz > 0) {
            ShizukuBridge.setRefreshRateLock(0)
        }
        super.onDestroy()
    }

    private fun startChoreographerLoop() {
        choreographerActive = true
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    private fun observeStateFlows() {
        scope.launch {
            OverlayStateBus.engineSettings.collect { rawEng ->
                val eng = rawEng.effectivePolicyApplied(
                    OverlayStateBus.probeInfo.value,
                    OverlayStateBus.fairPlayActive.value
                )
                beaconView?.setArmed(eng.engineArmed)
                NativeEngineBridge.updateConfig(
                    multiplier = eng.effectiveMultiplier,
                    flowScalePct = eng.flowScale.percent,
                    effectiveFlowCap = OverlayStateBus.probeInfo.value.recommendedAutoFlowCap,
                    sharpnessPct = eng.sharpnessPct,
                    hdrVibrancePct = if (eng.hdrVibranceEnabled) eng.hdrVibrancePct else 0,
                    visualFilter = eng.visualFilter,
                    lowLatencyMode = eng.lowLatencyEnabled,
                    paused = OverlayStateBus.isPaused.value
                )
                refreshOverlayViews()
            }
        }
        scope.launch {
            OverlayStateBus.metricsSettings.collect {
                syncHudVisibility()
                refreshOverlayViews()
            }
        }
        scope.launch {
            OverlayStateBus.crosshairSettings.collect {
                syncCrosshairLayout()
                refreshOverlayViews()
            }
        }
        scope.launch {
            OverlayStateBus.recorderStatus.collect {
                refreshOverlayViews()
            }
        }
        scope.launch {
            OverlayStateBus.cleanGameplayMask.collect {
                syncHudVisibility()
                syncCrosshairLayout()
                syncDockAndBeaconVisibility()
            }
        }
        scope.launch {
            OverlayStateBus.screenshotMask.collect {
                syncHudVisibility()
                syncCrosshairLayout()
                syncDockAndBeaconVisibility()
            }
        }
        scope.launch {
            OverlayStateBus.fairPlayActive.collect {
                syncCrosshairLayout()
                refreshOverlayViews()
            }
        }
    }

    private fun startTelemetryAndAutoPauseLoop() {
        pollJob = scope.launch {
            while (isActive) {
                val interactive = powerManager.isInteractive
                val fgPkg = detectForegroundPackage()
                val isLauncherOrHome = fgPkg != null && (fgPkg.contains("launcher") || fgPkg == "com.android.systemui")
                val paused = !interactive || isLauncherOrHome
                OverlayStateBus.publishPaused(paused)

                val safety = OverlayStateBus.safetySettings.value
                val competitiveFg = fgPkg != null && fgPkg in LightGenConstants.COMPETITIVE_GAME_PACKAGES
                val fairPlayNow = safety.fairPlayPureMode || (safety.autoFairPlayCompetitive && competitiveFg)
                if (OverlayStateBus.fairPlayActive.value != fairPlayNow) {
                    OverlayStateBus.publishFairPlayActive(fairPlayNow)
                }

                val eng = OverlayStateBus.engineSettings.value.effectivePolicyApplied(
                    OverlayStateBus.probeInfo.value,
                    fairPlayNow
                )
                if (!paused) {
                    val label = if (!fgPkg.isNullOrBlank()) {
                        BoosterManager.resolveAppLabel(this@LightGenOverlayService, fgPkg)
                    } else {
                        OverlayStateBus.activeGameLabel.value
                    }
                    if (!fgPkg.isNullOrBlank()) {
                        OverlayStateBus.publishActiveGame(label)
                    }
                    val snap = telemetryCollector.collectSnapshot(
                        multiplier = eng.effectiveMultiplier,
                        engineArmed = eng.engineArmed,
                        activeAppLabel = label,
                        measurePing = OverlayStateBus.metricsSettings.value.showPing
                    )
                    OverlayStateBus.publishTelemetry(snap)
                    refreshOverlayViews()
                }
                syncHudVisibility()
                delay(if (dockVisible || OverlayStateBus.metricsSettings.value.hudEnabled) 450L else 950L)
            }
        }
    }

    private fun attachEdgeBeacon() {
        val dm = resources.displayMetrics
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dm.widthPixels - dp(30)
            y = dm.heightPixels / 3
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alpha = 0.99f
            }
        }
        val view = EdgeBeaconView(
            context = this,
            onTap = { toggleCommandDock() },
            onDragMove = { dx, dy ->
                params.x = (params.x + dx).coerceIn(0, dm.widthPixels - dp(28))
                params.y = (params.y + dy).coerceIn(dp(40), dm.heightPixels - dp(120))
                runCatching { windowManager.updateViewLayout(beaconView, params) }
            },
            onDragRelease = {
                val snapRight = params.x > dm.widthPixels / 2
                params.x = if (snapRight) dm.widthPixels - dp(26) else 0
                runCatching { windowManager.updateViewLayout(beaconView, params) }
            }
        )
        view.setArmed(OverlayStateBus.engineSettings.value.engineArmed)
        beaconParams = params
        beaconView = view
        runCatching { windowManager.addView(view, params) }
    }

    private fun toggleCommandDock() {
        if (dockVisible) {
            hideCommandDock()
        } else {
            showCommandDock()
        }
    }

    private fun showCommandDock() {
        if (dockVisible) return
        val dm = resources.displayMetrics
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            x = dp(18)
            y = 0
            if (dm.widthPixels < dm.heightPixels) {
                gravity = Gravity.CENTER
                x = 0
            }
        }
        val dock = CommandDockView(
            context = this,
            onClose = { hideCommandDock() },
            onUpdateEngine = { next ->
                store.saveEngineSettings(next)
                OverlayStateBus.publishEngine(next)
                if (next.refreshRateLockHz != OverlayStateBus.engineSettings.value.refreshRateLockHz) {
                    ShizukuBridge.setRefreshRateLock(next.refreshRateLockHz)
                }
            },
            onUpdateMetrics = { next ->
                store.saveMetricsSettings(next)
                OverlayStateBus.publishMetrics(next)
            },
            onUpdateCrosshair = { next ->
                store.saveCrosshairSettings(next)
                OverlayStateBus.publishCrosshair(next)
            },
            onBoostNow = {
                OverlayStateBus.requestBoostFromOverlay()
                scope.launch {
                    val outcome = BoosterManager.runDeepBoost(
                        this@LightGenOverlayService,
                        OverlayStateBus.boosterSettings.value.targetPackages
                    )
                    val updated = OverlayStateBus.boosterSettings.value.copy(
                        lastBoostStoppedApps = outcome.stoppedApps,
                        lastBoostFreedMb = outcome.freedMb,
                        lastBoostCacheMb = outcome.cacheMb,
                        lastBoostDurationSec = outcome.durationSec
                    )
                    store.saveBoosterSettings(updated)
                    OverlayStateBus.publishBooster(updated)
                    refreshOverlayViews()
                }
            },
            onToggleRecord = {
                if (OverlayStateBus.recorderStatus.value.isRecording) {
                    LightGenRecorderService.stopRecording(this)
                } else {
                    ProjectionConsentActivity.launch(this, ProjectionConsentActivity.MODE_RECORD)
                }
            },
            onCleanScreenshot = {
                hideCommandDock()
                ProjectionConsentActivity.launch(this, ProjectionConsentActivity.MODE_SCREENSHOT)
            }
        )
        dockParams = params
        dockView = dock
        dockVisible = true
        runCatching { windowManager.addView(dock, params) }
        refreshOverlayViews()
    }

    private fun hideCommandDock() {
        dockVisible = false
        dockView?.let { v -> runCatching { windowManager.removeView(v) } }
        dockView = null
        dockParams = null
    }

    private fun attachMetricsHud() {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(18)
            y = dp(42)
        }
        val hud = MetricsHudView(this) { dx, dy ->
            params.x += dx
            params.y += dy
            runCatching { windowManager.updateViewLayout(hudView, params) }
        }
        hudParams = params
        hudView = hud
        runCatching { windowManager.addView(hud, params) }
        syncHudVisibility()
    }

    private fun attachCrosshair() {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            x = 0
            y = 0
        }
        val ch = CrosshairView(this)
        crosshairParams = params
        crosshairView = ch
        runCatching { windowManager.addView(ch, params) }
        syncCrosshairLayout()
    }

    private fun syncHudVisibility() {
        mainHandler.post {
            val masked = OverlayStateBus.screenshotMask.value || OverlayStateBus.cleanGameplayMask.value
            val show = OverlayStateBus.metricsSettings.value.hudEnabled && !OverlayStateBus.isPaused.value && !masked
            hudView?.visibility = if (show) android.view.View.VISIBLE else android.view.View.GONE
        }
    }

    private fun syncDockAndBeaconVisibility() {
        mainHandler.post {
            val masked = OverlayStateBus.screenshotMask.value || OverlayStateBus.cleanGameplayMask.value
            beaconView?.visibility = if (masked) android.view.View.GONE else android.view.View.VISIBLE
            dockView?.visibility = if (OverlayStateBus.screenshotMask.value) android.view.View.GONE else android.view.View.VISIBLE
        }
    }

    private fun syncCrosshairLayout() {
        mainHandler.post {
            val cfg = OverlayStateBus.crosshairSettings.value
            val masked = OverlayStateBus.screenshotMask.value || OverlayStateBus.cleanGameplayMask.value
            val show = cfg.enabled && !OverlayStateBus.isPaused.value && !OverlayStateBus.fairPlayActive.value && !masked
            crosshairView?.visibility = if (show) android.view.View.VISIBLE else android.view.View.GONE
            crosshairView?.updateSettings(cfg)
            crosshairParams?.let { p ->
                p.x = dp(cfg.offsetXDp)
                p.y = dp(cfg.offsetYDp)
                crosshairView?.let { v -> runCatching { windowManager.updateViewLayout(v, p) } }
            }
        }
    }

    private fun refreshOverlayViews() {
        mainHandler.post {
            val fairPlay = OverlayStateBus.fairPlayActive.value
            val eng = OverlayStateBus.engineSettings.value.effectivePolicyApplied(
                OverlayStateBus.probeInfo.value,
                fairPlay
            )
            val met = OverlayStateBus.metricsSettings.value
            val ch = OverlayStateBus.crosshairSettings.value
            val bst = OverlayStateBus.boosterSettings.value
            val rec = OverlayStateBus.recorderStatus.value
            val probe = OverlayStateBus.probeInfo.value
            val snap = OverlayStateBus.telemetry.value
            val game = OverlayStateBus.activeGameLabel.value
            hudView?.updateState(met, snap)
            dockView?.updateState(eng, met, ch, bst, rec, probe, fairPlay, snap, game)
        }
    }

    private fun removeAllWindows() {
        listOf(beaconView, dockView, hudView, crosshairView).forEach { v ->
            v?.let { runCatching { windowManager.removeView(it) } }
        }
        beaconView = null
        dockView = null
        hudView = null
        crosshairView = null
    }

    private fun detectForegroundPackage(): String? {
        return runCatching {
            val usm = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
            val now = System.currentTimeMillis()
            val events = usm.queryEvents(now - 5000L, now)
            val event = UsageEvents.Event()
            var lastPkg: String? = null
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                    lastPkg = event.packageName
                }
            }
            lastPkg
        }.getOrNull()
    }

    private fun buildNotification(text: String): Notification {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.overlay_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        nm.createNotificationChannel(channel)

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, LightGenOverlayService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("LightGen Frame Engine")
            .setContentText(text)
            .setContentIntent(openAppIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Disarm", stopIntent)
            .setOngoing(true)
            .build()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    companion object {
        const val ACTION_STOP = "com.lightgen.app.ACTION_STOP_OVERLAY"
        const val ACTION_TOGGLE_DOCK = "com.lightgen.app.ACTION_TOGGLE_DOCK"
        private const val CHANNEL_ID = "lightgen_engine_overlay"
        private const val NOTIFICATION_ID = 4410

        fun start(context: Context) {
            val intent = Intent(context, LightGenOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LightGenOverlayService::class.java))
        }
    }
}
