package com.lightgen.app

import com.lightgen.app.data.EngineSettings
import com.lightgen.app.data.HardwareTier
import com.lightgen.app.data.LightGenConstants
import com.lightgen.app.data.MultiplierMode
import com.lightgen.app.data.PermissionSummary
import com.lightgen.app.data.ProbeInfo
import com.lightgen.app.data.RecorderCodec
import com.lightgen.app.data.RecorderFps
import com.lightgen.app.data.RecorderResolution
import com.lightgen.app.data.RecorderSettings
import com.lightgen.app.data.VisualFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LightGenModelTest {

    @Test
    fun constantsPointOnlyToLightGenRepo() {
        assertEquals("LightGen", LightGenConstants.APP_NAME)
        assertEquals("moon-light-code/LightGen", LightGenConstants.REPO_SLUG)
        assertEquals(2, LightGenConstants.PROBE_SCHEMA_VERSION)
        assertTrue(LightGenConstants.GITHUB_REPO_URL.startsWith("https://github.com/moon-light-code/LightGen"))
        assertTrue(LightGenConstants.GITHUB_RELEASES_URL.startsWith("https://github.com/moon-light-code/LightGen"))
        assertTrue(LightGenConstants.GITHUB_ISSUES_URL.startsWith("https://github.com/moon-light-code/LightGen"))
    }

    @Test
    fun engineMultiplierCalculationMatchesModes() {
        assertEquals(1.0f, EngineSettings(multiplierMode = MultiplierMode.OFF).effectiveMultiplier, 0.001f)
        assertEquals(2.0f, EngineSettings(multiplierMode = MultiplierMode.X2).effectiveMultiplier, 0.001f)
        assertEquals(3.0f, EngineSettings(multiplierMode = MultiplierMode.X3).effectiveMultiplier, 0.001f)
        assertEquals(1.5f, EngineSettings(multiplierMode = MultiplierMode.CUSTOM, customMultiplier = 1.5f).effectiveMultiplier, 0.001f)
    }

    @Test
    fun permissionSummaryCountsThreeStandardPermissions() {
        val summary = PermissionSummary(
            notificationsGranted = true,
            batteryUnrestricted = true,
            overlayGranted = false
        )
        assertEquals(2, summary.grantedCount)
    }

    @Test
    fun lowEndCapAndBlockedHardwareAreEnforced() {
        val economyProbe = ProbeInfo(hasVulkan = true, tier = HardwareTier.ECONOMY, isLowEndCapped2x = true)
        val requested3x = EngineSettings(multiplierMode = MultiplierMode.X3, customMultiplier = 2.8f)
        val capped = requested3x.effectivePolicyApplied(economyProbe, fairPlayActive = false)
        assertEquals(MultiplierMode.X2, capped.multiplierMode)
        assertEquals(2.0f, capped.customMultiplier, 0.001f)

        val blockedProbe = ProbeInfo(
            hasVulkan = false,
            tier = HardwareTier.LIGHTWEIGHT,
            frameGenBlockedReason = "Unsupported GPU"
        )
        val blocked = requested3x.effectivePolicyApplied(blockedProbe, fairPlayActive = false)
        assertEquals(MultiplierMode.OFF, blocked.multiplierMode)
    }

    @Test
    fun fairPlayLocksTacticalFiltersAndMistouchOff() {
        val probe = ProbeInfo(hasVulkan = true, tier = HardwareTier.FLAGSHIP)
        val eng = EngineSettings(visualFilter = VisualFilter.THERMAL, mistouchGuard = true)
        val enforced = eng.effectivePolicyApplied(probe, fairPlayActive = true)
        assertEquals(VisualFilter.OFF, enforced.visualFilter)
        assertFalse(enforced.mistouchGuard)

        val nonTactical = EngineSettings(visualFilter = VisualFilter.OLED)
        assertEquals(VisualFilter.OLED, nonTactical.effectivePolicyApplied(probe, fairPlayActive = true).visualFilter)
    }

    @Test
    fun recorderDefaultsUseUltraLightH2651080p60() {
        val rec = RecorderSettings()
        assertEquals(RecorderResolution.P1080, rec.resolution)
        assertEquals(RecorderFps.FPS60, rec.fps)
        assertEquals(RecorderCodec.H265, rec.codec)
        assertFalse(rec.cleanGameplayHideHud)
    }
}
