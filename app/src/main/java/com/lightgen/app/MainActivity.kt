package com.lightgen.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.lightgen.app.data.MainTab
import com.lightgen.app.ui.components.BootSplashOverlay
import com.lightgen.app.ui.components.LightGenBottomDock
import com.lightgen.app.ui.components.LightGenTopBar
import com.lightgen.app.ui.components.SeasonalSnowOverlay
import com.lightgen.app.ui.screens.AntiCheatAuditDialog
import com.lightgen.app.ui.screens.BoosterScreen
import com.lightgen.app.ui.screens.CompatibilityDialog
import com.lightgen.app.ui.screens.EngineScreen
import com.lightgen.app.ui.screens.FieldGuideDialog
import com.lightgen.app.ui.screens.GamesScreen
import com.lightgen.app.ui.screens.LiveSelfTestDialog
import com.lightgen.app.ui.screens.MetricsScreen
import com.lightgen.app.ui.screens.PermissionsSetupDialog
import com.lightgen.app.ui.screens.SettingsScreen
import com.lightgen.app.ui.screens.WhatsNewDialog
import com.lightgen.app.ui.theme.LightGenColors
import com.lightgen.app.ui.theme.LightGenTheme

class MainActivity : ComponentActivity() {

    private val viewModel by viewModels<MainViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            LightGenTheme {
                val selectedTab by viewModel.selectedTab.collectAsState()
                val showSettings by viewModel.showSettings.collectAsState()
                val showSplash by viewModel.showSplash.collectAsState()
                val engineSettings by viewModel.engineSettings.collectAsState()
                val recorderSettings by viewModel.recorderSettings.collectAsState()
                val safetySettings by viewModel.safetySettings.collectAsState()
                val boosterSettings by viewModel.boosterSettings.collectAsState()
                val metricsSettings by viewModel.metricsSettings.collectAsState()
                val gameProfiles by viewModel.gameProfiles.collectAsState()
                val sessions by viewModel.sessions.collectAsState()
                val probe by viewModel.probeInfo.collectAsState()
                val telemetry by viewModel.telemetry.collectAsState()
                val installedApps by viewModel.installedApps.collectAsState()
                val isBoosting by viewModel.isBoosting.collectAsState()
                val refreshRates by viewModel.supportedRefreshRates.collectAsState()
                val permissions by viewModel.permissions.collectAsState()
                val updateStatus by viewModel.updateStatus.collectAsState()
                val showCompat by viewModel.showCompatibilityModal.collectAsState()
                val showGuide by viewModel.showFieldGuideModal.collectAsState()
                val showAudit by viewModel.showAntiCheatAudit.collectAsState()
                val selfTestReport by viewModel.selfTestReport.collectAsState()
                val showWhatsNew by viewModel.showWhatsNew.collectAsState()
                val showWizard by viewModel.showPermissionsWizard.collectAsState()

                BackHandler(enabled = showSettings) {
                    viewModel.openSettings(false)
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LightGenColors.ObsidianBg)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    if (showSettings) {
                        SettingsScreen(
                            probe = probe,
                            permissions = permissions,
                            safety = safetySettings,
                            updateStatus = updateStatus,
                            deviceReportText = viewModel.buildDeviceReport(),
                            onBack = { viewModel.openSettings(false) },
                            onTryDirectRoot = { viewModel.tryDirectRoot() },
                            onUpdateSafety = { viewModel.updateSafetySettings(it) },
                            onOpenCompatibility = { viewModel.setCompatibilityModal(true) },
                            onOpenFieldGuide = { viewModel.setFieldGuideModal(true) },
                            onOpenPermissionsWizard = { viewModel.setPermissionsWizard(true) },
                            onOpenAntiCheatAudit = { viewModel.setAntiCheatAudit(true) },
                            onRunSelfTest = { viewModel.runLiveSelfTest() },
                            onResetOverrides = { viewModel.resetDisplayAndSystemOverrides() },
                            onOpenWhatsNew = { viewModel.setWhatsNewModal(true) },
                            onCheckUpdates = { viewModel.checkForUpdates() },
                            onDownloadAndInstallUpdate = { viewModel.downloadAndInstallUpdate() }
                        )
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            LightGenTopBar(
                                bridgeStatus = viewModel.bridgeStatus(),
                                onOpenGuide = { viewModel.setFieldGuideModal(true) },
                                onOpenSettings = { viewModel.openSettings(true) },
                                onClickStatus = { viewModel.setPermissionsWizard(true) }
                            )

                            Box(modifier = Modifier.weight(1f)) {
                                when (selectedTab) {
                                    MainTab.ENGINE -> EngineScreen(
                                        settings = engineSettings,
                                        recorderSettings = recorderSettings,
                                        probe = probe,
                                        telemetry = telemetry,
                                        supportedRefreshRates = refreshRates,
                                        fairPlayActive = safetySettings.fairPlayPureMode,
                                        onUpdateSettings = { viewModel.updateEngineSettings(it) },
                                        onUpdateRecorderSettings = { viewModel.updateRecorderSettings(it) },
                                        onToggleArmEngine = { viewModel.toggleArmEngine() },
                                        onOpenCompatibilityModal = { viewModel.setCompatibilityModal(true) }
                                    )
                                    MainTab.BOOSTER -> BoosterScreen(
                                        settings = boosterSettings,
                                        telemetry = telemetry,
                                        installedApps = installedApps,
                                        isBoosting = isBoosting,
                                        fairPlayActive = safetySettings.fairPlayPureMode,
                                        onBoostNow = { viewModel.boostNow() },
                                        onUpdateSettings = { viewModel.updateBoosterSettings(it) }
                                    )
                                    MainTab.METRICS -> MetricsScreen(
                                        settings = metricsSettings,
                                        telemetry = telemetry,
                                        onUpdateSettings = { viewModel.updateMetricsSettings(it) }
                                    )
                                    MainTab.GAMES -> GamesScreen(
                                        profiles = gameProfiles,
                                        sessions = sessions,
                                        installedApps = installedApps,
                                        safetySettings = safetySettings,
                                        onAddGame = { viewModel.addGameProfile(it) },
                                        onUpdateProfile = { viewModel.updateGameProfile(it) },
                                        onRemoveProfile = { viewModel.removeGameProfile(it) },
                                        onLaunchGame = { viewModel.launchGameWithProfile(it) },
                                        onRestoreAllVault = { viewModel.restoreAllVaultGames() }
                                    )
                                }
                            }
                        }

                        LightGenBottomDock(
                            selectedTab = selectedTab,
                            onSelectTab = { viewModel.selectTab(it) },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }

                    if (safetySettings.seasonalSnow && !showSplash) {
                        SeasonalSnowOverlay()
                    }

                    if (showCompat) {
                        CompatibilityDialog(
                            probe = probe,
                            onDismiss = { viewModel.setCompatibilityModal(false) }
                        )
                    }
                    if (showGuide) {
                        FieldGuideDialog(onDismiss = { viewModel.setFieldGuideModal(false) })
                    }
                    if (showAudit) {
                        AntiCheatAuditDialog(
                            safety = safetySettings,
                            engine = engineSettings,
                            onEnableFairPlay = {
                                viewModel.updateSafetySettings(safetySettings.copy(fairPlayPureMode = true))
                            },
                            onDismiss = { viewModel.setAntiCheatAudit(false) }
                        )
                    }
                    selfTestReport?.let { rep ->
                        LiveSelfTestDialog(
                            report = rep,
                            onRerun = { viewModel.runLiveSelfTest() },
                            onDismiss = { viewModel.dismissSelfTest() }
                        )
                    }
                    if (showWhatsNew && !showSplash && !showWizard) {
                        WhatsNewDialog(onDismiss = { viewModel.setWhatsNewModal(false) })
                    }
                    if (showWizard && !showSplash) {
                        PermissionsSetupDialog(
                            permissions = permissions,
                            onRefreshPermissions = { viewModel.refreshPermissions() },
                            onDismiss = { viewModel.setPermissionsWizard(false) }
                        )
                    }
                    if (showSplash) {
                        BootSplashOverlay(onSkip = { viewModel.dismissSplash() })
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }
}
