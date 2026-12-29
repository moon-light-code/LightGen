package com.lightgen.app.overlay

import com.lightgen.app.data.BoosterSettings
import com.lightgen.app.data.CrosshairSettings
import com.lightgen.app.data.EngineSettings
import com.lightgen.app.data.MetricsSettings
import com.lightgen.app.data.ProbeInfo
import com.lightgen.app.data.RecorderSettings
import com.lightgen.app.data.RecorderStatus
import com.lightgen.app.data.SafetySettings
import com.lightgen.app.data.TelemetrySnapshot
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

object OverlayStateBus {

    private val _engineSettings = MutableStateFlow(EngineSettings())
    val engineSettings: StateFlow<EngineSettings> = _engineSettings.asStateFlow()

    private val _metricsSettings = MutableStateFlow(MetricsSettings())
    val metricsSettings: StateFlow<MetricsSettings> = _metricsSettings.asStateFlow()

    private val _crosshairSettings = MutableStateFlow(CrosshairSettings())
    val crosshairSettings: StateFlow<CrosshairSettings> = _crosshairSettings.asStateFlow()

    private val _boosterSettings = MutableStateFlow(BoosterSettings())
    val boosterSettings: StateFlow<BoosterSettings> = _boosterSettings.asStateFlow()

    private val _recorderSettings = MutableStateFlow(RecorderSettings())
    val recorderSettings: StateFlow<RecorderSettings> = _recorderSettings.asStateFlow()

    private val _recorderStatus = MutableStateFlow(RecorderStatus())
    val recorderStatus: StateFlow<RecorderStatus> = _recorderStatus.asStateFlow()

    private val _safetySettings = MutableStateFlow(SafetySettings())
    val safetySettings: StateFlow<SafetySettings> = _safetySettings.asStateFlow()

    private val _probeInfo = MutableStateFlow(ProbeInfo())
    val probeInfo: StateFlow<ProbeInfo> = _probeInfo.asStateFlow()

    private val _fairPlayActive = MutableStateFlow(false)
    val fairPlayActive: StateFlow<Boolean> = _fairPlayActive.asStateFlow()

    private val _cleanGameplayMask = MutableStateFlow(false)
    val cleanGameplayMask: StateFlow<Boolean> = _cleanGameplayMask.asStateFlow()

    private val _screenshotMask = MutableStateFlow(false)
    val screenshotMask: StateFlow<Boolean> = _screenshotMask.asStateFlow()

    private val _telemetry = MutableStateFlow(TelemetrySnapshot())
    val telemetry: StateFlow<TelemetrySnapshot> = _telemetry.asStateFlow()

    private val _activeGameLabel = MutableStateFlow("STANDBY")
    val activeGameLabel: StateFlow<String> = _activeGameLabel.asStateFlow()

    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    private val _boostRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val boostRequests: SharedFlow<Unit> = _boostRequests.asSharedFlow()

    fun publishEngine(settings: EngineSettings) {
        _engineSettings.value = settings
    }

    fun publishMetrics(settings: MetricsSettings) {
        _metricsSettings.value = settings
    }

    fun publishCrosshair(settings: CrosshairSettings) {
        _crosshairSettings.value = settings
    }

    fun publishBooster(settings: BoosterSettings) {
        _boosterSettings.value = settings
    }

    fun publishRecorderSettings(settings: RecorderSettings) {
        _recorderSettings.value = settings
    }

    fun publishRecorderStatus(status: RecorderStatus) {
        _recorderStatus.value = status
    }

    fun publishSafetySettings(settings: SafetySettings) {
        _safetySettings.value = settings
    }

    fun publishProbeInfo(probe: ProbeInfo) {
        _probeInfo.value = probe
    }

    fun publishFairPlayActive(active: Boolean) {
        _fairPlayActive.value = active
    }

    fun publishCleanGameplayMask(hide: Boolean) {
        _cleanGameplayMask.value = hide
    }

    fun publishScreenshotMask(hide: Boolean) {
        _screenshotMask.value = hide
    }

    fun publishTelemetry(snapshot: TelemetrySnapshot) {
        _telemetry.value = snapshot
    }

    fun publishActiveGame(label: String) {
        _activeGameLabel.value = label
    }

    fun publishPaused(paused: Boolean) {
        _isPaused.value = paused
    }

    fun requestBoostFromOverlay() {
        _boostRequests.tryEmit(Unit)
    }
}
