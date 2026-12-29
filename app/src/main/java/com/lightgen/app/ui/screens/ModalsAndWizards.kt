package com.lightgen.app.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightgen.app.BuildConfig
import com.lightgen.app.data.CompatibilityVerdict
import com.lightgen.app.data.EngineSettings
import com.lightgen.app.data.PermissionSummary
import com.lightgen.app.data.ProbeInfo
import com.lightgen.app.data.SafetySettings
import com.lightgen.app.data.SelfTestReport
import com.lightgen.app.shell.ShizukuBridge
import com.lightgen.app.shell.WirelessAdbPairingHelper
import com.lightgen.app.ui.components.PearlButton
import com.lightgen.app.ui.components.SectionEyebrow
import com.lightgen.app.ui.theme.LightGenColors

@Composable
fun CompatibilityDialog(
    probe: ProbeInfo,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LightGenColors.ObsidianSurface,
        title = {
            Column {
                SectionEyebrow("COMPATIBILITY VERDICT")
                Spacer(modifier = Modifier.height(4.dp))
                Text(probe.verdict.title, color = LightGenColors.PearlWhite, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VerdictRow(
                    title = "Guaranteed \u00B7 Verified Working",
                    desc = "Adreno 7xx/8xx, Dimensity 8000/9000, Exynos Xclipse (incl. Galaxy A56 / Xclipse 540), and Economy mid-range Vulkan 1.1+ GPUs.",
                    active = probe.verdict == CompatibilityVerdict.GUARANTEED
                )
                VerdictRow(
                    title = "Driver Check",
                    desc = "Variable driver path; starts safely capped at 2\u00D7 with AUTO or 20%-35% Flow Scale.",
                    active = probe.verdict == CompatibilityVerdict.BETA
                )
                VerdictRow(
                    title = "Not Working \u00B7 Unsupported",
                    desc = "32-bit-only, PowerVR, software Vulkan, or < Vulkan 1.1. Frame Gen strictly blocked; unlocks Booster, Filters, HUD, Crosshair & Vault.",
                    active = probe.verdict == CompatibilityVerdict.LIGHTWEIGHT
                )
                Spacer(modifier = Modifier.height(4.dp))
                val capLine = if (probe.isLowEndCapped2x) "Sealed Cap: 2\u00D7 Max\n" else ""
                Text(
                    text = "GPU: ${probe.gpuRenderer} (${probe.vulkanLabel})\n${capLine}Auto Flow Cap: ${probe.recommendedAutoFlowCap}%\n${probe.notes}",
                    color = LightGenColors.MutedText,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = LightGenColors.PearlWhite)
            }
        }
    )
}

@Composable
private fun VerdictRow(title: String, desc: String, active: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) Color(0xFF1A1D24) else Color(0xFF0C0D10))
            .border(1.dp, if (active) LightGenColors.PearlWhite else Color(0xFF23252C), RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Text(title, color = LightGenColors.PearlWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(2.dp))
        Text(desc, color = LightGenColors.MutedText, fontSize = 11.5.sp, lineHeight = 16.sp)
    }
}

@Composable
fun FieldGuideDialog(onDismiss: () -> Unit) {
    val scenes = listOf(
        "1. Zero-Root Engine" to "LightGen runs as an external Liquid Glass overlay powered by a native Vulkan/GLES3 pipeline. Activate via Wireless Debugging, Shizuku, PC ADB (Android 10), or Direct Root — zero root required and zero game-file patches.",
        "2. Synthesis, Filters & Recorder" to "Choose 2\u00D7, 3\u00D7, or Custom (1.0\u00D7-3.0\u00D7) multipliers with Competitive Low Latency, 7 live Vulkan Visual Filters, and the Ultra-Light H.265 Screen Recorder + 1-tap Clean Screenshot.",
        "3. In-Game Command Dock" to "Arm the engine to show the Edge Beacon. Tap it mid-match to open LG-FG, Metrics (including PING), Boost, and Crosshair tabs, or toggle H.265 recording and Clean Screenshot.",
        "4. Cooler, Overlays & Fair-Play" to "Turn OFF built-in OEM overlays (Game Turbo, Game Booster, Games Toolkit, XArena) before playing. Use a phone cooler for extended sessions and enable Fair-Play Mode in Settings for competitive titles."
    )
    var index by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LightGenColors.ObsidianSurface,
        title = {
            Column {
                SectionEyebrow("FIELD GUIDE")
                Spacer(modifier = Modifier.height(4.dp))
                Text("How LightGen Works", color = LightGenColors.PearlWhite, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    scenes.indices.forEach { idx ->
                        val active = idx == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) LightGenColors.PearlWhite else LightGenColors.ObsidianElevated)
                                .clickable { index = idx }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${idx + 1}", color = if (active) LightGenColors.DarkInk else LightGenColors.MutedText, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Text(scenes[index].first, color = LightGenColors.PearlWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(scenes[index].second, color = LightGenColors.MutedText, fontSize = 13.sp, lineHeight = 19.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = LightGenColors.PearlWhite)
            }
        }
    )
}

@Composable
fun AntiCheatAuditDialog(
    safety: SafetySettings,
    engine: EngineSettings,
    onEnableFairPlay: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LightGenColors.ObsidianSurface,
        title = {
            Column {
                SectionEyebrow("TRANSPARENT ENVIRONMENT AUDIT")
                Spacer(modifier = Modifier.height(4.dp))
                Text("Account & Anti-Cheat Safety", color = LightGenColors.PearlWhite, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AuditLine("Game File / Memory Patches", "None — strict external overlay only", true)
                AuditLine("Fair-Play Pure Display", if (safety.fairPlayPureMode) "Active (strict tournament profile)" else "Off (elevated assist overlays allowed)", safety.fairPlayPureMode)
                AuditLine("Auto Fair-Play Detection", if (safety.autoFairPlayCompetitive) "Enabled for competitive titles" else "Manual control", safety.autoFairPlayCompetitive)
                AuditLine("Tactical Filters (${engine.visualFilter.shortLabel})", if (engine.visualFilter.isTactical) "Tactical shader active" else "Clean", !engine.visualFilter.isTactical)
            }
        },
        confirmButton = {
            if (!safety.fairPlayPureMode) {
                TextButton(onClick = {
                    onEnableFairPlay()
                    onDismiss()
                }) {
                    Text("Enable Fair-Play", color = LightGenColors.PearlWhite, fontWeight = FontWeight.Bold)
                }
            }
            TextButton(onClick = onDismiss) {
                Text("Close", color = LightGenColors.MutedText)
            }
        }
    )
}

@Composable
private fun AuditLine(label: String, status: String, safe: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF0C0D10))
            .border(1.dp, Color(0xFF22242C), RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(if (safe) LightGenColors.PearlWhite else Color(0xFF7D818B))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(label, color = LightGenColors.PearlWhite, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Text(status, color = LightGenColors.MutedText, fontSize = 11.5.sp)
        }
    }
}

@Composable
fun LiveSelfTestDialog(
    report: SelfTestReport,
    onRerun: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LightGenColors.ObsidianSurface,
        title = {
            Column {
                SectionEyebrow("LIVE DIAGNOSTICS")
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Self-Test: ${report.passedCount} / ${report.totalCount} Passed",
                    color = LightGenColors.PearlWhite,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                report.items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0C0D10))
                            .border(1.dp, Color(0xFF22242C), RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (item.passed) "PASS" else "WARN",
                            color = if (item.passed) LightGenColors.SkyIce else Color(0xFF9CA3AF),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(item.name, color = LightGenColors.PearlWhite, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            Text(item.detail, color = LightGenColors.MutedText, fontSize = 11.5.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onRerun) {
                Text("Re-run", color = LightGenColors.PearlWhite, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = LightGenColors.MutedText)
            }
        }
    )
}

@Composable
fun WhatsNewDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LightGenColors.ObsidianSurface,
        title = {
            Column {
                SectionEyebrow("OFFICIAL GLOBAL RELEASE")
                Spacer(modifier = Modifier.height(4.dp))
                Text("What's New in LightGen v${BuildConfig.VERSION_NAME}", color = LightGenColors.PearlWhite, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("\u2022 Official v1.0.0 release polish: graduated Obsidian & Pearl Liquid Glass interface + synced Boot Splash.", color = LightGenColors.MutedText, fontSize = 12.5.sp, lineHeight = 17.sp)
                Text("\u2022 7 live Vulkan Visual Filters: Night, Edge, OLED, Anime, Cyber, Thermal, and Warm.", color = LightGenColors.MutedText, fontSize = 12.5.sp, lineHeight = 17.sp)
                Text("\u2022 Ultra-Light H.265 Screen Recorder + 1-tap Clean Screenshot with Clean Gameplay toggle.", color = LightGenColors.MutedText, fontSize = 12.5.sp, lineHeight = 17.sp)
                Text("\u2022 Fair-Play Pure Display Mode, Auto Fair-Play, Anti-Cheat Audit & Live Self-Test.", color = LightGenColors.MutedText, fontSize = 12.5.sp, lineHeight = 17.sp)
                Text("\u2022 Samsung Galaxy A56 (Exynos 1580 / Xclipse 540) tuning, sealed 2\u00D7 low-end cap & PING metric.", color = LightGenColors.MutedText, fontSize = 12.5.sp, lineHeight = 17.sp)
            }
        },
        confirmButton = {
            PearlButton(text = "Continue", onClick = onDismiss)
        }
    )
}

@Composable
fun PermissionsSetupDialog(
    permissions: PermissionSummary,
    onRefreshPermissions: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        onRefreshPermissions()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LightGenColors.ObsidianSurface,
        title = {
            Column {
                SectionEyebrow("ZERO-ROOT SETUP")
                Spacer(modifier = Modifier.height(4.dp))
                Text("Permissions & Engine Bridge", color = LightGenColors.PearlWhite, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PermissionRow(
                    title = "1. Notifications",
                    subtitle = "Keeps the foreground engine notification & pairing prompt alive",
                    granted = permissions.notificationsGranted,
                    actionText = if (permissions.notificationsGranted) "GRANTED" else "GRANT",
                    onAction = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                )
                PermissionRow(
                    title = "2. Unrestricted Battery",
                    subtitle = "Prevents Android from killing frame synthesis mid-match",
                    granted = permissions.batteryUnrestricted,
                    actionText = if (permissions.batteryUnrestricted) "GRANTED" else "ALLOW",
                    onAction = {
                        val pm = context.getSystemService(PowerManager::class.java)
                        if (pm != null && !pm.isIgnoringBatteryOptimizations(BuildConfig.APPLICATION_ID)) {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                        Uri.parse("package:${BuildConfig.APPLICATION_ID}")
                                    )
                                )
                            }
                        }
                    }
                )
                PermissionRow(
                    title = "3. Display over other apps",
                    subtitle = "Required for Floating Dock, HUD & Crosshair (no Accessibility needed)",
                    granted = permissions.overlayGranted,
                    actionText = if (permissions.overlayGranted) "GRANTED" else "OPEN",
                    onAction = {
                        if (permissions.shizukuGranted && ShizukuBridge.grantRestrictedOverlayIfPossible(BuildConfig.APPLICATION_ID)) {
                            onRefreshPermissions()
                        } else {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${BuildConfig.APPLICATION_ID}")
                                    )
                                )
                            }
                        }
                    }
                )

                Spacer(modifier = Modifier.height(4.dp))
                SectionEyebrow(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) "ANDROID 11+ WIRELESS BRIDGE"
                    else "ANDROID 10 ACTIVATION PATH"
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(LightGenColors.ObsidianElevated)
                                .border(1.dp, LightGenColors.ObsidianBorder, RoundedCornerShape(12.dp))
                                .clickable { WirelessAdbPairingHelper.startPairingFlow(context) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Start Pairing", color = LightGenColors.PearlWhite, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(LightGenColors.ObsidianElevated)
                                .border(1.dp, LightGenColors.ObsidianBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    if (!ShizukuBridge.requestPermissionOrOpenManager(context)) {
                                        Toast.makeText(context, "Install Shizuku or use Wireless Debugging", Toast.LENGTH_SHORT).show()
                                    }
                                    onRefreshPermissions()
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (permissions.shizukuGranted) "Bridge Active" else "Connect Shizuku",
                                color = LightGenColors.PearlWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Android 10 detected: use Shizuku or copy this 1-line PC USB ADB command:",
                        color = LightGenColors.MutedText,
                        fontSize = 12.sp
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0A0B0E))
                            .border(1.dp, LightGenColors.ObsidianBorder, RoundedCornerShape(10.dp))
                            .clickable {
                                clipboard.setText(AnnotatedString(WirelessAdbPairingHelper.android10AdbCommand()))
                                Toast.makeText(context, "ADB command copied", Toast.LENGTH_SHORT).show()
                            }
                            .padding(10.dp)
                    ) {
                        Text(
                            text = WirelessAdbPairingHelper.android10AdbCommand(),
                            color = LightGenColors.PearlWhite,
                            fontSize = 10.5.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            PearlButton(text = "Continue", onClick = {
                onRefreshPermissions()
                onDismiss()
            })
        }
    )
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    actionText: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0C0D10))
            .border(1.dp, Color(0xFF22242C), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = LightGenColors.PearlWhite, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = LightGenColors.DimText, fontSize = 11.sp, lineHeight = 15.sp)
        }
        Text(
            text = actionText,
            color = if (granted) LightGenColors.SkyIce else LightGenColors.PearlWhite,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onAction)
                .padding(horizontal = 8.dp, vertical = 6.dp)
        )
    }
}
