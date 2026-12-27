package com.lightgen.app

import com.lightgen.app.data.EngineSettings
import com.lightgen.app.data.LightGenConstants
import com.lightgen.app.data.MultiplierMode
import com.lightgen.app.data.PermissionSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LightGenModelTest {

    @Test
    fun constantsPointOnlyToLightGenRepo() {
        assertEquals("LightGen", LightGenConstants.APP_NAME)
        assertEquals("moon-light-code/LightGen", LightGenConstants.REPO_SLUG)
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
}
