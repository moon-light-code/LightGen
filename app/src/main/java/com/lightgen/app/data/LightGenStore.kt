package com.lightgen.app.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class LightGenStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("lightgen_prefs_v1", Context.MODE_PRIVATE)

    fun loadEngineSettings(): EngineSettings {
        val raw = prefs.getString(KEY_ENGINE, null) ?: return EngineSettings()
        return runCatching {
            val j = JSONObject(raw)
            EngineSettings(
                multiplierMode = enumOrDefault(j.optString("multiplierMode"), MultiplierMode.X2),
                customMultiplier = j.optDouble("customMultiplier", 2.0).toFloat().coerceIn(1.0f, 3.0f),
                lowLatencyEnabled = j.optBoolean("lowLatencyEnabled", false),
                flowScale = enumOrDefault(j.optString("flowScale"), FlowScaleOption.AUTO),
                sharpnessPct = j.optInt("sharpnessPct", 50).coerceIn(0, 100),
                hdrVibranceEnabled = j.optBoolean("hdrVibranceEnabled", false),
                hdrVibrancePct = j.optInt("hdrVibrancePct", 50).coerceIn(0, 100),
                visualFilter = enumOrDefault(j.optString("visualFilter"), VisualFilter.OFF),
                refreshRateLockHz = j.optInt("refreshRateLockHz", 0),
                focusDnd = j.optBoolean("focusDnd", false),
                focusBrightnessLock = j.optBoolean("focusBrightnessLock", false),
                mistouchGuard = j.optBoolean("mistouchGuard", true),
                engineArmed = j.optBoolean("engineArmed", false),
                thermalBannerDismissed = j.optBoolean("thermalBannerDismissed", false)
            )
        }.getOrDefault(EngineSettings())
    }

    fun saveEngineSettings(settings: EngineSettings) {
        val j = JSONObject().apply {
            put("multiplierMode", settings.multiplierMode.name)
            put("customMultiplier", settings.customMultiplier.toDouble())
            put("lowLatencyEnabled", settings.lowLatencyEnabled)
            put("flowScale", settings.flowScale.name)
            put("sharpnessPct", settings.sharpnessPct)
            put("hdrVibranceEnabled", settings.hdrVibranceEnabled)
            put("hdrVibrancePct", settings.hdrVibrancePct)
            put("visualFilter", settings.visualFilter.name)
            put("refreshRateLockHz", settings.refreshRateLockHz)
            put("focusDnd", settings.focusDnd)
            put("focusBrightnessLock", settings.focusBrightnessLock)
            put("mistouchGuard", settings.mistouchGuard)
            put("engineArmed", settings.engineArmed)
            put("thermalBannerDismissed", settings.thermalBannerDismissed)
        }
        prefs.edit().putString(KEY_ENGINE, j.toString()).apply()
    }

    fun loadRecorderSettings(): RecorderSettings {
        val raw = prefs.getString(KEY_RECORDER, null) ?: return RecorderSettings()
        return runCatching {
            val j = JSONObject(raw)
            RecorderSettings(
                resolution = enumOrDefault(j.optString("resolution"), RecorderResolution.P1080),
                fps = enumOrDefault(j.optString("fps"), RecorderFps.FPS60),
                codec = enumOrDefault(j.optString("codec"), RecorderCodec.H265),
                fpsSource = enumOrDefault(j.optString("fpsSource"), RecorderFpsSource.LGFG_FPS),
                audioSource = enumOrDefault(j.optString("audioSource"), RecorderAudioSource.GAME),
                cleanGameplayHideHud = j.optBoolean("cleanGameplayHideHud", false)
            )
        }.getOrDefault(RecorderSettings())
    }

    fun saveRecorderSettings(settings: RecorderSettings) {
        val j = JSONObject().apply {
            put("resolution", settings.resolution.name)
            put("fps", settings.fps.name)
            put("codec", settings.codec.name)
            put("fpsSource", settings.fpsSource.name)
            put("audioSource", settings.audioSource.name)
            put("cleanGameplayHideHud", settings.cleanGameplayHideHud)
        }
        prefs.edit().putString(KEY_RECORDER, j.toString()).apply()
    }

    fun loadSafetySettings(): SafetySettings {
        val raw = prefs.getString(KEY_SAFETY, null) ?: return SafetySettings()
        return runCatching {
            val j = JSONObject(raw)
            SafetySettings(
                fairPlayPureMode = j.optBoolean("fairPlayPureMode", false),
                autoFairPlayCompetitive = j.optBoolean("autoFairPlayCompetitive", false),
                seasonalSnow = j.optBoolean("seasonalSnow", false)
            )
        }.getOrDefault(SafetySettings())
    }

    fun saveSafetySettings(settings: SafetySettings) {
        val j = JSONObject().apply {
            put("fairPlayPureMode", settings.fairPlayPureMode)
            put("autoFairPlayCompetitive", settings.autoFairPlayCompetitive)
            put("seasonalSnow", settings.seasonalSnow)
        }
        prefs.edit().putString(KEY_SAFETY, j.toString()).apply()
    }

    fun loadBoosterSettings(): BoosterSettings {
        val raw = prefs.getString(KEY_BOOSTER, null) ?: return BoosterSettings()
        return runCatching {
            val j = JSONObject(raw)
            val arr = j.optJSONArray("targetPackages") ?: JSONArray()
            val pkgs = buildSet {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
            BoosterSettings(
                autoBoostOnLaunch = j.optBoolean("autoBoostOnLaunch", true),
                targetPackages = pkgs,
                initializedTargets = j.optBoolean("initializedTargets", false),
                lastBoostStoppedApps = j.optInt("lastBoostStoppedApps", 0),
                lastBoostFreedMb = j.optInt("lastBoostFreedMb", 0),
                lastBoostCacheMb = j.optInt("lastBoostCacheMb", 0),
                lastBoostDurationSec = j.optDouble("lastBoostDurationSec", 0.0).toFloat()
            )
        }.getOrDefault(BoosterSettings())
    }

    fun saveBoosterSettings(settings: BoosterSettings) {
        val arr = JSONArray()
        settings.targetPackages.forEach { arr.put(it) }
        val j = JSONObject().apply {
            put("autoBoostOnLaunch", settings.autoBoostOnLaunch)
            put("targetPackages", arr)
            put("initializedTargets", settings.initializedTargets)
            put("lastBoostStoppedApps", settings.lastBoostStoppedApps)
            put("lastBoostFreedMb", settings.lastBoostFreedMb)
            put("lastBoostCacheMb", settings.lastBoostCacheMb)
            put("lastBoostDurationSec", settings.lastBoostDurationSec.toDouble())
        }
        prefs.edit().putString(KEY_BOOSTER, j.toString()).apply()
    }

    fun loadMetricsSettings(): MetricsSettings {
        val raw = prefs.getString(KEY_METRICS, null) ?: return MetricsSettings()
        return runCatching {
            val j = JSONObject(raw)
            MetricsSettings(
                hudEnabled = j.optBoolean("hudEnabled", true),
                lockDrag = j.optBoolean("lockDrag", false),
                showFps = j.optBoolean("showFps", true),
                showAvg = j.optBoolean("showAvg", true),
                showOnePercentLow = j.optBoolean("showOnePercentLow", true),
                showCpu = j.optBoolean("showCpu", true),
                showRam = j.optBoolean("showRam", true),
                showGpu = j.optBoolean("showGpu", true),
                showTemp = j.optBoolean("showTemp", false),
                showPower = j.optBoolean("showPower", false),
                showGraph = j.optBoolean("showGraph", true),
                showPing = j.optBoolean("showPing", false),
                accent = enumOrDefault(j.optString("accent"), HudAccent.PEARL_WHITE),
                backdropHazePct = j.optInt("backdropHazePct", 0).coerceIn(0, 100),
                layout = enumOrDefault(j.optString("layout"), HudLayout.PILL),
                scale = enumOrDefault(j.optString("scale"), HudScale.M)
            )
        }.getOrDefault(MetricsSettings())
    }

    fun saveMetricsSettings(settings: MetricsSettings) {
        val j = JSONObject().apply {
            put("hudEnabled", settings.hudEnabled)
            put("lockDrag", settings.lockDrag)
            put("showFps", settings.showFps)
            put("showAvg", settings.showAvg)
            put("showOnePercentLow", settings.showOnePercentLow)
            put("showCpu", settings.showCpu)
            put("showRam", settings.showRam)
            put("showGpu", settings.showGpu)
            put("showTemp", settings.showTemp)
            put("showPower", settings.showPower)
            put("showGraph", settings.showGraph)
            put("showPing", settings.showPing)
            put("accent", settings.accent.name)
            put("backdropHazePct", settings.backdropHazePct)
            put("layout", settings.layout.name)
            put("scale", settings.scale.name)
        }
        prefs.edit().putString(KEY_METRICS, j.toString()).apply()
    }

    fun loadCrosshairSettings(): CrosshairSettings {
        val raw = prefs.getString(KEY_CROSSHAIR, null) ?: return CrosshairSettings()
        return runCatching {
            val j = JSONObject(raw)
            CrosshairSettings(
                enabled = j.optBoolean("enabled", false),
                shape = enumOrDefault(j.optString("shape"), CrosshairShape.CROSS),
                color = enumOrDefault(j.optString("color"), CrosshairColor.PEARL_WHITE),
                sizeDp = j.optInt("sizeDp", 16).coerceIn(6, 42),
                gapDp = j.optInt("gapDp", 4).coerceIn(0, 20),
                thicknessDp = j.optInt("thicknessDp", 2).coerceIn(1, 6),
                opacityPct = j.optInt("opacityPct", 90).coerceIn(20, 100),
                outlineEnabled = j.optBoolean("outlineEnabled", true),
                offsetXDp = j.optInt("offsetXDp", 0),
                offsetYDp = j.optInt("offsetYDp", 0)
            )
        }.getOrDefault(CrosshairSettings())
    }

    fun saveCrosshairSettings(settings: CrosshairSettings) {
        val j = JSONObject().apply {
            put("enabled", settings.enabled)
            put("shape", settings.shape.name)
            put("color", settings.color.name)
            put("sizeDp", settings.sizeDp)
            put("gapDp", settings.gapDp)
            put("thicknessDp", settings.thicknessDp)
            put("opacityPct", settings.opacityPct)
            put("outlineEnabled", settings.outlineEnabled)
            put("offsetXDp", settings.offsetXDp)
            put("offsetYDp", settings.offsetYDp)
        }
        prefs.edit().putString(KEY_CROSSHAIR, j.toString()).apply()
    }

    fun loadGameProfiles(): List<GameProfile> {
        val raw = prefs.getString(KEY_GAMES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val j = arr.getJSONObject(i)
                    add(
                        GameProfile(
                            packageName = j.getString("packageName"),
                            appName = j.getString("appName"),
                            hiddenInVault = j.optBoolean("hiddenInVault", false),
                            multiplierMode = enumOrDefault(j.optString("multiplierMode"), MultiplierMode.X2),
                            customMultiplier = j.optDouble("customMultiplier", 2.0).toFloat(),
                            flowScale = enumOrDefault(j.optString("flowScale"), FlowScaleOption.AUTO),
                            sharpnessPct = j.optInt("sharpnessPct", 50),
                            hdrVibrancePct = j.optInt("hdrVibrancePct", 0),
                            refreshRateLockHz = j.optInt("refreshRateLockHz", 0),
                            autoBoost = j.optBoolean("autoBoost", true),
                            crosshairEnabled = j.optBoolean("crosshairEnabled", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveGameProfiles(profiles: List<GameProfile>) {
        val arr = JSONArray()
        profiles.forEach { p ->
            arr.put(JSONObject().apply {
                put("packageName", p.packageName)
                put("appName", p.appName)
                put("hiddenInVault", p.hiddenInVault)
                put("multiplierMode", p.multiplierMode.name)
                put("customMultiplier", p.customMultiplier.toDouble())
                put("flowScale", p.flowScale.name)
                put("sharpnessPct", p.sharpnessPct)
                put("hdrVibrancePct", p.hdrVibrancePct)
                put("refreshRateLockHz", p.refreshRateLockHz)
                put("autoBoost", p.autoBoost)
                put("crosshairEnabled", p.crosshairEnabled)
            })
        }
        prefs.edit().putString(KEY_GAMES, arr.toString()).apply()
    }

    fun loadSessions(): List<SessionReport> {
        val raw = prefs.getString(KEY_SESSIONS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val j = arr.getJSONObject(i)
                    add(
                        SessionReport(
                            id = j.getString("id"),
                            gameName = j.getString("gameName"),
                            packageName = j.getString("packageName"),
                            avgFps = j.optDouble("avgFps", 60.0).toFloat(),
                            onePercentLow = j.optDouble("onePercentLow", 52.0).toFloat(),
                            peakTempC = j.optDouble("peakTempC", 40.0).toFloat(),
                            avgPowerW = j.optDouble("avgPowerW", 2.5).toFloat(),
                            durationSec = j.optInt("durationSec", 60),
                            timestampMs = j.optLong("timestampMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun appendSession(report: SessionReport) {
        val existing = loadSessions().toMutableList()
        existing.add(0, report)
        val trimmed = existing.take(40)
        val arr = JSONArray()
        trimmed.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("gameName", s.gameName)
                put("packageName", s.packageName)
                put("avgFps", s.avgFps.toDouble())
                put("onePercentLow", s.onePercentLow.toDouble())
                put("peakTempC", s.peakTempC.toDouble())
                put("avgPowerW", s.avgPowerW.toDouble())
                put("durationSec", s.durationSec)
                put("timestampMs", s.timestampMs)
            })
        }
        prefs.edit().putString(KEY_SESSIONS, arr.toString()).apply()
    }

    fun isFirstLaunchWizardDone(): Boolean = prefs.getBoolean(KEY_WIZARD_DONE, false)
    fun setFirstLaunchWizardDone(done: Boolean) {
        prefs.edit().putBoolean(KEY_WIZARD_DONE, done).apply()
    }

    fun getLastSeenVersionCode(): Int = prefs.getInt(KEY_LAST_SEEN_VERSION, 0)
    fun setLastSeenVersionCode(code: Int) {
        prefs.edit().putInt(KEY_LAST_SEEN_VERSION, code).apply()
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, fallback: T): T {
        return runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)
    }

    companion object {
        private const val KEY_ENGINE = "engine_settings"
        private const val KEY_RECORDER = "recorder_settings"
        private const val KEY_SAFETY = "safety_settings"
        private const val KEY_BOOSTER = "booster_settings"
        private const val KEY_METRICS = "metrics_settings"
        private const val KEY_CROSSHAIR = "crosshair_settings"
        private const val KEY_GAMES = "game_profiles"
        private const val KEY_SESSIONS = "session_reports"
        private const val KEY_WIZARD_DONE = "wizard_done"
        private const val KEY_LAST_SEEN_VERSION = "last_seen_version_code"
    }
}
