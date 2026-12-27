package com.lightgen.app.data

enum class MainTab(val label: String) {
    ENGINE("Engine"),
    BOOSTER("Booster"),
    METRICS("Metrics"),
    GAMES("Games")
}

enum class DockTab(val label: String) {
    FRAME_GEN("LG-FG"),
    METRICS("METRICS"),
    BOOST("BOOST"),
    AIM("AIM")
}

enum class MultiplierMode(val label: String, val factor: Float) {
    OFF("OFF", 1.0f),
    X2("2\u00D7", 2.0f),
    X3("3\u00D7", 3.0f),
    CUSTOM("CUSTOM", 2.5f)
}

enum class FlowScaleOption(val label: String, val percent: Int) {
    AUTO("AUTO", 0),
    P20("20%", 20),
    P25("25%", 25),
    P35("35%", 35),
    P50("50%", 50),
    P65("65%", 65),
    P75("75%", 75),
    P100("100%", 100)
}

enum class HudAccent(val label: String, val colorHex: Long) {
    PEARL_WHITE("PEARL WHITE", 0xFFF5F5F7),
    SKY_ICE("SKY ICE", 0xFF7DD3FC),
    OBSIDIAN("OBSIDIAN", 0xFF1A1C22),
    SILVER("SILVER", 0xFFC7CBD4),
    CYAN_BLUE("AZURE", 0xFF38BDF8)
}

enum class HudLayout(val label: String) {
    PILL("PILL"),
    STACKED("STACKED")
}

enum class HudScale(val label: String, val factor: Float) {
    S("S", 0.86f),
    M("M", 1.0f),
    L("L", 1.18f)
}

enum class CrosshairShape(val label: String) {
    DOT("DOT"),
    CROSS("CROSS"),
    OPEN("OPEN"),
    CHEVRON("CHEVRON")
}

enum class CrosshairColor(val label: String, val colorHex: Long) {
    PEARL_WHITE("PEARL WHITE", 0xFFF5F5F7),
    SKY_ICE("SKY ICE", 0xFF7DD3FC),
    OBSIDIAN("OBSIDIAN", 0xFF14151A),
    SILVER("SILVER", 0xFFD1D5DB),
    NEON_GREEN("EMERALD", 0xFF22C55E),
    CRIMSON_RED("CRIMSON", 0xFFEF4444),
    SOLAR_YELLOW("AMBER", 0xFFFACC15)
}

enum class HardwareTier {
    FLAGSHIP,
    UPPER_MID,
    ECONOMY,
    LIGHTWEIGHT
}

enum class CompatibilityVerdict(val title: String, val badge: String) {
    GUARANTEED("Guaranteed \u00B7 Verified Working", "GUARANTEED"),
    BETA("May Not Work \u00B7 Beta", "BETA"),
    LIGHTWEIGHT("Lightweight Mode \u00B7 Perf Only", "LIGHTWEIGHT")
}

enum class BridgeStatus(val label: String) {
    ACTIVE("Active"),
    STANDBY("Standby"),
    SETUP_REQUIRED("Setup")
}

data class ProbeInfo(
    val hasVulkan: Boolean = false,
    val vulkanMajor: Int = 1,
    val vulkanMinor: Int = 1,
    val vulkanPatch: Int = 0,
    val gpuRenderer: String = "Hardware GPU",
    val gpuVendor: String = "",
    val glesVersion: String = "",
    val probeLatencyMs: Double = -1.0,
    val tier: HardwareTier = HardwareTier.ECONOMY,
    val verdict: CompatibilityVerdict = CompatibilityVerdict.GUARANTEED,
    val recommendedAutoFlowCap: Int = 35,
    val notes: String = ""
) {
    val vulkanLabel: String
        get() = if (hasVulkan) "Vulkan $vulkanMajor.$vulkanMinor" else "GLES 3.x"
}

data class EngineSettings(
    val multiplierMode: MultiplierMode = MultiplierMode.X3,
    val customMultiplier: Float = 2.5f,
    val flowScale: FlowScaleOption = FlowScaleOption.AUTO,
    val sharpnessPct: Int = 0,
    val hdrVibrancePct: Int = 0,
    val refreshRateLockHz: Int = 0, // 0 = AUTO
    val focusDnd: Boolean = false,
    val focusBrightnessLock: Boolean = false,
    val mistouchGuard: Boolean = true,
    val engineArmed: Boolean = false,
    val thermalBannerDismissed: Boolean = false
) {
    val effectiveMultiplier: Float
        get() = when (multiplierMode) {
            MultiplierMode.OFF -> 1.0f
            MultiplierMode.X2 -> 2.0f
            MultiplierMode.X3 -> 3.0f
            MultiplierMode.CUSTOM -> customMultiplier
        }

    val multiplierDisplay: String
        get() = when (multiplierMode) {
            MultiplierMode.OFF -> "OFF"
            MultiplierMode.X2 -> "2.0\u00D7"
            MultiplierMode.X3 -> "3.0\u00D7"
            MultiplierMode.CUSTOM -> String.format("%.1f\u00D7", customMultiplier)
        }
}

data class BoosterSettings(
    val autoBoostOnLaunch: Boolean = true,
    val targetPackages: Set<String> = emptySet(),
    val initializedTargets: Boolean = false,
    val lastBoostStoppedApps: Int = 0,
    val lastBoostFreedMb: Int = 0,
    val lastBoostCacheMb: Int = 0,
    val lastBoostDurationSec: Float = 0f
)

data class MetricsSettings(
    val hudEnabled: Boolean = true,
    val lockDrag: Boolean = false,
    val showFps: Boolean = true,
    val showAvg: Boolean = true,
    val showOnePercentLow: Boolean = true,
    val showCpu: Boolean = true,
    val showRam: Boolean = true,
    val showGpu: Boolean = true,
    val showTemp: Boolean = false,
    val showPower: Boolean = false,
    val showGraph: Boolean = true,
    val accent: HudAccent = HudAccent.PEARL_WHITE,
    val backdropHazePct: Int = 0,
    val layout: HudLayout = HudLayout.PILL,
    val scale: HudScale = HudScale.M
)

data class CrosshairSettings(
    val enabled: Boolean = false,
    val shape: CrosshairShape = CrosshairShape.CROSS,
    val color: CrosshairColor = CrosshairColor.PEARL_WHITE,
    val sizeDp: Int = 16,
    val gapDp: Int = 4,
    val thicknessDp: Int = 2,
    val opacityPct: Int = 90,
    val outlineEnabled: Boolean = true,
    val offsetXDp: Int = 0,
    val offsetYDp: Int = 0
)

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isSystem: Boolean = false
)

data class GameProfile(
    val packageName: String,
    val appName: String,
    val hiddenInVault: Boolean = false,
    val multiplierMode: MultiplierMode = MultiplierMode.X3,
    val customMultiplier: Float = 2.5f,
    val flowScale: FlowScaleOption = FlowScaleOption.AUTO,
    val sharpnessPct: Int = 0,
    val hdrVibrancePct: Int = 0,
    val refreshRateLockHz: Int = 0,
    val autoBoost: Boolean = true,
    val crosshairEnabled: Boolean = false
)

data class SessionReport(
    val id: String,
    val gameName: String,
    val packageName: String,
    val avgFps: Float,
    val onePercentLow: Float,
    val peakTempC: Float,
    val avgPowerW: Float,
    val durationSec: Int,
    val timestampMs: Long
)

data class TelemetrySnapshot(
    val fps: Int = 0,
    val avgFps: Int = 0,
    val onePercentLow: Int = 0,
    val frameTimesMs: List<Float> = listOf(8.3f, 8.4f, 8.2f, 8.5f, 8.1f, 8.3f, 8.4f, 8.2f),
    val cpuPct: Int = 0,
    val gpuPct: Int = 0,
    val ramUsedGb: Float = 0f,
    val ramTotalGb: Float = 0f,
    val ramFreeGb: Float = 0f,
    val ramUsedPct: Int = 0,
    val activeBgApps: Int = 0,
    val tempC: Int = 0,
    val powerW: Float = 0f,
    val refreshHz: Int = 60,
    val activeForegroundApp: String = ""
)

data class UpdateCheckResult(
    val checked: Boolean = false,
    val updateAvailable: Boolean = false,
    val latestVersionName: String = "",
    val latestVersionCode: Int = 0,
    val releaseUrl: String = LightGenConstants.GITHUB_RELEASES_URL,
    val error: String? = null
)

data class PermissionSummary(
    val notificationsGranted: Boolean = false,
    val batteryUnrestricted: Boolean = false,
    val overlayGranted: Boolean = false,
    val shizukuRunning: Boolean = false,
    val shizukuGranted: Boolean = false
) {
    val grantedCount: Int
        get() = listOf(notificationsGranted, batteryUnrestricted, overlayGranted).count { it }
}
