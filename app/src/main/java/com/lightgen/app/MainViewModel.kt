package com.lightgen.app

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lightgen.app.data.BoosterSettings
import com.lightgen.app.data.BridgeStatus
import com.lightgen.app.data.CrosshairSettings
import com.lightgen.app.data.EngineSettings
import com.lightgen.app.data.GameProfile
import com.lightgen.app.data.InstalledAppInfo
import com.lightgen.app.data.LightGenStore
import com.lightgen.app.data.MainTab
import com.lightgen.app.data.MetricsSettings
import com.lightgen.app.data.PermissionSummary
import com.lightgen.app.data.ProbeInfo
import com.lightgen.app.data.SessionReport
import com.lightgen.app.data.TelemetrySnapshot
import com.lightgen.app.data.UpdateCheckResult
import com.lightgen.app.engine.DeviceReportBuilder
import com.lightgen.app.engine.NativeEngineBridge
import com.lightgen.app.engine.TelemetryCollector
import com.lightgen.app.engine.UpdateChecker
import com.lightgen.app.overlay.LightGenOverlayService
import com.lightgen.app.overlay.OverlayStateBus
import com.lightgen.app.shell.BoosterManager
import com.lightgen.app.shell.ShizukuBridge
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val ctx = application.applicationContext
    private val store = LightGenStore(ctx)
    private val telemetryCollector = TelemetryCollector(ctx)

    private val _selectedTab = MutableStateFlow(MainTab.ENGINE)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _engineSettings = MutableStateFlow(store.loadEngineSettings())
    val engineSettings: StateFlow<EngineSettings> = _engineSettings.asStateFlow()

    private val _boosterSettings = MutableStateFlow(store.loadBoosterSettings())
    val boosterSettings: StateFlow<BoosterSettings> = _boosterSettings.asStateFlow()

    private val _metricsSettings = MutableStateFlow(store.loadMetricsSettings())
    val metricsSettings: StateFlow<MetricsSettings> = _metricsSettings.asStateFlow()

    private val _crosshairSettings = MutableStateFlow(store.loadCrosshairSettings())
    val crosshairSettings: StateFlow<CrosshairSettings> = _crosshairSettings.asStateFlow()

    private val _gameProfiles = MutableStateFlow(store.loadGameProfiles())
    val gameProfiles: StateFlow<List<GameProfile>> = _gameProfiles.asStateFlow()

    private val _sessions = MutableStateFlow(store.loadSessions())
    val sessions: StateFlow<List<SessionReport>> = _sessions.asStateFlow()

    private val _probeInfo = MutableStateFlow(ProbeInfo())
    val probeInfo: StateFlow<ProbeInfo> = _probeInfo.asStateFlow()

    private val _telemetry = MutableStateFlow(TelemetrySnapshot())
    val telemetry: StateFlow<TelemetrySnapshot> = _telemetry.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _isBoosting = MutableStateFlow(false)
    val isBoosting: StateFlow<Boolean> = _isBoosting.asStateFlow()

    private val _supportedRefreshRates = MutableStateFlow(telemetryCollector.supportedRefreshRatesHz())
    val supportedRefreshRates: StateFlow<List<Int>> = _supportedRefreshRates.asStateFlow()

    private val _permissions = MutableStateFlow(PermissionSummary())
    val permissions: StateFlow<PermissionSummary> = _permissions.asStateFlow()

    private val _updateStatus = MutableStateFlow(UpdateCheckResult())
    val updateStatus: StateFlow<UpdateCheckResult> = _updateStatus.asStateFlow()

    private val _showCompatibilityModal = MutableStateFlow(false)
    val showCompatibilityModal: StateFlow<Boolean> = _showCompatibilityModal.asStateFlow()

    private val _showFieldGuideModal = MutableStateFlow(false)
    val showFieldGuideModal: StateFlow<Boolean> = _showFieldGuideModal.asStateFlow()

    private val _showPermissionsWizard = MutableStateFlow(!store.isFirstLaunchWizardDone())
    val showPermissionsWizard: StateFlow<Boolean> = _showPermissionsWizard.asStateFlow()

    init {
        OverlayStateBus.publishEngine(_engineSettings.value)
        OverlayStateBus.publishMetrics(_metricsSettings.value)
        OverlayStateBus.publishCrosshair(_crosshairSettings.value)
        OverlayStateBus.publishBooster(_boosterSettings.value)

        viewModelScope.launch {
            _probeInfo.value = NativeEngineBridge.runHardwareProbe()
            loadInstalledApps()
        }
        refreshPermissions()
        startUiTelemetryLoop()
        syncFromOverlayBus()
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun openSettings(open: Boolean) {
        _showSettings.value = open
    }

    fun setCompatibilityModal(open: Boolean) {
        _showCompatibilityModal.value = open
    }

    fun setFieldGuideModal(open: Boolean) {
        _showFieldGuideModal.value = open
    }

    fun setPermissionsWizard(open: Boolean) {
        _showPermissionsWizard.value = open
        if (!open) store.setFirstLaunchWizardDone(true)
    }

    fun bridgeStatus(): BridgeStatus {
        val p = _permissions.value
        return when {
            p.shizukuGranted || (_engineSettings.value.engineArmed && p.overlayGranted) -> BridgeStatus.ACTIVE
            p.overlayGranted -> BridgeStatus.STANDBY
            else -> BridgeStatus.SETUP_REQUIRED
        }
    }

    fun refreshPermissions() {
        ShizukuBridge.refreshStatus()
        val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else true
        val pm = ctx.getSystemService(PowerManager::class.java)
        val batteryOk = pm?.isIgnoringBatteryOptimizations(BuildConfig.APPLICATION_ID) ?: true
        val overlayOk = Settings.canDrawOverlays(ctx)
        _permissions.value = PermissionSummary(
            notificationsGranted = notifOk,
            batteryUnrestricted = batteryOk,
            overlayGranted = overlayOk,
            shizukuRunning = ShizukuBridge.isRunning.value,
            shizukuGranted = ShizukuBridge.isGranted.value
        )
    }

    fun updateEngineSettings(next: EngineSettings) {
        _engineSettings.value = next
        store.saveEngineSettings(next)
        OverlayStateBus.publishEngine(next)
        if (next.engineArmed) {
            ShizukuBridge.setRefreshRateLock(next.refreshRateLockHz)
        }
    }

    fun toggleArmEngine() {
        refreshPermissions()
        if (!_permissions.value.overlayGranted) {
            _showPermissionsWizard.value = true
            return
        }
        val nextArmed = !_engineSettings.value.engineArmed
        val next = _engineSettings.value.copy(engineArmed = nextArmed)
        updateEngineSettings(next)
        if (nextArmed) {
            LightGenOverlayService.start(ctx)
            applyFocusShieldIfEnabled(next, active = true)
        } else {
            LightGenOverlayService.stop(ctx)
            applyFocusShieldIfEnabled(next, active = false)
            ShizukuBridge.setRefreshRateLock(0)
        }
    }

    fun updateBoosterSettings(next: BoosterSettings) {
        _boosterSettings.value = next
        store.saveBoosterSettings(next)
        OverlayStateBus.publishBooster(next)
    }

    fun boostNow(excludePackage: String? = null) {
        if (_isBoosting.value) return
        _isBoosting.value = true
        viewModelScope.launch {
            val outcome = BoosterManager.runDeepBoost(
                ctx,
                _boosterSettings.value.targetPackages,
                excludePackage
            )
            val next = _boosterSettings.value.copy(
                lastBoostStoppedApps = outcome.stoppedApps,
                lastBoostFreedMb = outcome.freedMb,
                lastBoostCacheMb = outcome.cacheMb,
                lastBoostDurationSec = outcome.durationSec
            )
            updateBoosterSettings(next)
            _telemetry.value = telemetryCollector.collectSnapshot(
                multiplier = _engineSettings.value.effectiveMultiplier,
                engineArmed = _engineSettings.value.engineArmed
            )
            _isBoosting.value = false
        }
    }

    fun updateMetricsSettings(next: MetricsSettings) {
        _metricsSettings.value = next
        store.saveMetricsSettings(next)
        OverlayStateBus.publishMetrics(next)
    }

    fun addGameProfile(app: InstalledAppInfo) {
        val current = _gameProfiles.value
        if (current.any { it.packageName == app.packageName }) return
        val created = GameProfile(
            packageName = app.packageName,
            appName = app.label,
            multiplierMode = _engineSettings.value.multiplierMode,
            customMultiplier = _engineSettings.value.customMultiplier,
            flowScale = _engineSettings.value.flowScale,
            sharpnessPct = _engineSettings.value.sharpnessPct,
            hdrVibrancePct = _engineSettings.value.hdrVibrancePct,
            refreshRateLockHz = _engineSettings.value.refreshRateLockHz,
            autoBoost = _boosterSettings.value.autoBoostOnLaunch,
            crosshairEnabled = _crosshairSettings.value.enabled
        )
        val updated = current + created
        _gameProfiles.value = updated
        store.saveGameProfiles(updated)
    }

    fun updateGameProfile(updatedProfile: GameProfile) {
        val list = _gameProfiles.value.map {
            if (it.packageName == updatedProfile.packageName) updatedProfile else it
        }
        _gameProfiles.value = list
        store.saveGameProfiles(list)
        ShizukuBridge.setAppHiddenInVault(updatedProfile.packageName, updatedProfile.hiddenInVault)
    }

    fun removeGameProfile(packageName: String) {
        ShizukuBridge.setAppHiddenInVault(packageName, false)
        val list = _gameProfiles.value.filterNot { it.packageName == packageName }
        _gameProfiles.value = list
        store.saveGameProfiles(list)
    }

    fun restoreAllVaultGames() {
        val list = _gameProfiles.value.map {
            if (it.hiddenInVault) {
                ShizukuBridge.setAppHiddenInVault(it.packageName, false)
                it.copy(hiddenInVault = false)
            } else it
        }
        _gameProfiles.value = list
        store.saveGameProfiles(list)
    }

    fun launchGameWithProfile(profile: GameProfile) {
        viewModelScope.launch {
            if (profile.hiddenInVault) {
                ShizukuBridge.setAppHiddenInVault(profile.packageName, false)
            }
            if (profile.autoBoost && _boosterSettings.value.autoBoostOnLaunch) {
                val outcome = BoosterManager.runDeepBoost(
                    ctx,
                    _boosterSettings.value.targetPackages,
                    excludePackage = profile.packageName
                )
                updateBoosterSettings(
                    _boosterSettings.value.copy(
                        lastBoostStoppedApps = outcome.stoppedApps,
                        lastBoostFreedMb = outcome.freedMb,
                        lastBoostCacheMb = outcome.cacheMb,
                        lastBoostDurationSec = outcome.durationSec
                    )
                )
            }
            val nextEngine = _engineSettings.value.copy(
                multiplierMode = profile.multiplierMode,
                customMultiplier = profile.customMultiplier,
                flowScale = profile.flowScale,
                sharpnessPct = profile.sharpnessPct,
                hdrVibrancePct = profile.hdrVibrancePct,
                refreshRateLockHz = profile.refreshRateLockHz,
                engineArmed = true
            )
            updateEngineSettings(nextEngine)

            val nextCrosshair = _crosshairSettings.value.copy(enabled = profile.crosshairEnabled)
            _crosshairSettings.value = nextCrosshair
            store.saveCrosshairSettings(nextCrosshair)
            OverlayStateBus.publishCrosshair(nextCrosshair)
            OverlayStateBus.publishActiveGame(profile.appName)

            if (Settings.canDrawOverlays(ctx)) {
                LightGenOverlayService.start(ctx)
            }

            val launchIntent = ctx.packageManager.getLaunchIntentForPackage(profile.packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launchIntent != null) {
                ctx.startActivity(launchIntent)
            }
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            _updateStatus.value = UpdateChecker.checkForUpdates()
        }
    }

    fun buildDeviceReport(): String {
        return DeviceReportBuilder.build(_probeInfo.value, _telemetry.value, _permissions.value)
    }

    private suspend fun loadInstalledApps() {
        val apps = BoosterManager.loadLaunchableApps(ctx)
        _installedApps.value = apps
        if (!_boosterSettings.value.initializedTargets && apps.isNotEmpty()) {
            val defaultSelected = apps.filterNot { it.isSystem }.map { it.packageName }.toSet()
            updateBoosterSettings(
                _boosterSettings.value.copy(
                    targetPackages = defaultSelected,
                    initializedTargets = true
                )
            )
        }
    }

    private fun startUiTelemetryLoop() {
        viewModelScope.launch {
            while (isActive) {
                _telemetry.value = telemetryCollector.collectSnapshot(
                    multiplier = _engineSettings.value.effectiveMultiplier,
                    engineArmed = _engineSettings.value.engineArmed
                )
                delay(1000L)
            }
        }
    }

    private fun syncFromOverlayBus() {
        viewModelScope.launch {
            OverlayStateBus.engineSettings.collect {
                if (_engineSettings.value != it) _engineSettings.value = it
            }
        }
        viewModelScope.launch {
            OverlayStateBus.metricsSettings.collect {
                if (_metricsSettings.value != it) _metricsSettings.value = it
            }
        }
        viewModelScope.launch {
            OverlayStateBus.crosshairSettings.collect {
                if (_crosshairSettings.value != it) _crosshairSettings.value = it
            }
        }
        viewModelScope.launch {
            OverlayStateBus.boosterSettings.collect {
                if (_boosterSettings.value != it) _boosterSettings.value = it
            }
        }
    }

    private fun applyFocusShieldIfEnabled(settings: EngineSettings, active: Boolean) {
        if (!settings.focusDnd) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (nm.isNotificationPolicyAccessGranted) {
            nm.setInterruptionFilter(
                if (active) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                else NotificationManager.INTERRUPTION_FILTER_ALL
            )
        }
    }
}
