package com.lightgen.app.engine

import android.os.Build
import com.lightgen.app.BuildConfig
import com.lightgen.app.data.LightGenConstants
import com.lightgen.app.data.PermissionSummary
import com.lightgen.app.data.ProbeInfo
import com.lightgen.app.data.SafetySettings
import com.lightgen.app.data.TelemetrySnapshot

object DeviceReportBuilder {

    fun build(
        probe: ProbeInfo,
        telemetry: TelemetrySnapshot,
        permissions: PermissionSummary,
        safety: SafetySettings = SafetySettings()
    ): String {
        return buildString {
            appendLine("=== ${LightGenConstants.APP_NAME} Device Report ===")
            appendLine("App Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Repository: ${LightGenConstants.GITHUB_REPO_URL}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
            appendLine("Hardware / Board: ${Build.HARDWARE} / ${Build.BOARD}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
            appendLine("GPU Renderer: ${probe.gpuRenderer}")
            appendLine("GPU Vendor: ${probe.gpuVendor}")
            appendLine("Graphics API: ${probe.vulkanLabel} (${probe.glesVersion})")
            appendLine("Probe Latency: ${String.format("%.2f ms", probe.probeLatencyMs)}")
            appendLine("Compatibility Tier: ${probe.tier.name} -> ${probe.verdict.title}")
            appendLine("Sealed 2x Cap: ${probe.isLowEndCapped2x} | Blocked: ${probe.frameGenBlockedReason.ifBlank { "No" }}")
            appendLine("Fair-Play Pure: ${safety.fairPlayPureMode} | Auto Fair-Play: ${safety.autoFairPlayCompetitive}")
            appendLine("Display Refresh: ${telemetry.refreshHz} Hz")
            appendLine("RAM: ${String.format("%.1f / %.1f GB", telemetry.ramUsedGb, telemetry.ramTotalGb)}")
            appendLine("Shizuku Bridge: running=${permissions.shizukuRunning}, granted=${permissions.shizukuGranted}, root=${permissions.rootGranted}")
            appendLine("Permissions: ${permissions.grantedCount}/3 (overlay=${permissions.overlayGranted}, battery=${permissions.batteryUnrestricted}, notify=${permissions.notificationsGranted})")
        }
    }
}
