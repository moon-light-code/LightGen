package com.lightgen.app.engine

import com.lightgen.app.data.CompatibilityVerdict
import com.lightgen.app.data.HardwareTier
import com.lightgen.app.data.LightGenConstants
import com.lightgen.app.data.ProbeInfo
import com.lightgen.app.data.VisualFilter
import org.json.JSONObject

object NativeEngineBridge {

    private var libraryLoaded = false

    init {
        libraryLoaded = runCatching {
            System.loadLibrary("lightgen_native")
            true
        }.getOrDefault(false)
    }

    fun isLibraryLoaded(): Boolean = libraryLoaded

    fun runHardwareProbe(): ProbeInfo {
        if (!libraryLoaded) {
            return ProbeInfo(
                hasVulkan = false,
                gpuRenderer = "Software / JVM Preview",
                tier = HardwareTier.ECONOMY,
                verdict = CompatibilityVerdict.BETA,
                recommendedAutoFlowCap = 35,
                isLowEndCapped2x = true,
                notes = "Native graphics library unavailable in current host environment.",
                schemaVersion = LightGenConstants.PROBE_SCHEMA_VERSION
            )
        }
        return runCatching {
            val raw = nativeRunHardwareProbe()
            val j = JSONObject(raw)
            val tierIdx = j.optInt("tier", 2).coerceIn(0, HardwareTier.entries.lastIndex)
            val verdictIdx = j.optInt("verdict", 1).coerceIn(0, CompatibilityVerdict.entries.lastIndex)
            ProbeInfo(
                hasVulkan = j.optBoolean("hasVulkan", false),
                vulkanMajor = j.optInt("vulkanMajor", 1),
                vulkanMinor = j.optInt("vulkanMinor", 1),
                vulkanPatch = j.optInt("vulkanPatch", 0),
                gpuRenderer = j.optString("gpuRenderer", "Hardware GPU"),
                gpuVendor = j.optString("gpuVendor", ""),
                glesVersion = j.optString("glesVersion", ""),
                probeLatencyMs = j.optDouble("probeLatencyMs", -1.0),
                tier = HardwareTier.entries[tierIdx],
                verdict = CompatibilityVerdict.entries[verdictIdx],
                recommendedAutoFlowCap = j.optInt("recommendedAutoFlowCap", 35),
                isLowEndCapped2x = j.optBoolean("isLowEndCapped2x", false),
                frameGenBlockedReason = j.optString("frameGenBlockedReason", ""),
                notes = j.optString("notes", ""),
                schemaVersion = LightGenConstants.PROBE_SCHEMA_VERSION
            )
        }.getOrElse {
            ProbeInfo(
                tier = HardwareTier.ECONOMY,
                verdict = CompatibilityVerdict.BETA,
                isLowEndCapped2x = true,
                notes = "Hardware probe fallback active.",
                schemaVersion = LightGenConstants.PROBE_SCHEMA_VERSION
            )
        }
    }

    fun initEngine(): Boolean = if (libraryLoaded) nativeInitEngine() else false

    fun updateConfig(
        multiplier: Float,
        flowScalePct: Int,
        effectiveFlowCap: Int,
        sharpnessPct: Int,
        hdrVibrancePct: Int,
        visualFilter: VisualFilter = VisualFilter.OFF,
        lowLatencyMode: Boolean = false,
        paused: Boolean = false
    ) {
        if (libraryLoaded) {
            nativeUpdateConfig(
                multiplier,
                flowScalePct,
                effectiveFlowCap,
                sharpnessPct,
                hdrVibrancePct,
                visualFilter.ordinal,
                lowLatencyMode,
                paused
            )
        }
    }

    fun onFramePresented(timestampNs: Long) {
        if (libraryLoaded) nativeOnFramePresented(timestampNs)
    }

    fun getOutputFps(): Float = if (libraryLoaded) nativeGetOutputFps() else 0f

    fun getOnePercentLow(): Float = if (libraryLoaded) nativeGetOnePercentLow() else 0f

    fun resetStats() {
        if (libraryLoaded) nativeResetStats()
    }

    private external fun nativeRunHardwareProbe(): String
    private external fun nativeInitEngine(): Boolean
    private external fun nativeUpdateConfig(
        multiplier: Float,
        flowScalePct: Int,
        effectiveFlowCap: Int,
        sharpnessPct: Int,
        hdrVibrancePct: Int,
        visualFilterMode: Int,
        lowLatencyMode: Boolean,
        paused: Boolean
    )

    private external fun nativeOnFramePresented(timestampNs: Long)
    private external fun nativeGetOutputFps(): Float
    private external fun nativeGetOnePercentLow(): Float
    private external fun nativeResetStats()
}
