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
import com.lightgen.app.data.PermissionSummary
import com.lightgen.app.data.ProbeInfo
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
                    desc = "Adreno 7xx/8xx, Dimensity 8000/9000, Exynos Xclipse, and Economy mid-range Vulkan 1.1+ GPUs.",
                    active = probe.verdict == CompatibilityVerdict.GUARANTEED
                )
                VerdictRow(
                    title = "May Not Work \u00B7 Beta",
                    desc = "Emerging or variable graphics drivers. Start at 2\u00D7 with AUTO or 20%-35% Flow Scale.",
                    active = probe.verdict == CompatibilityVerdict.BETA
                )
                VerdictRow(
                    title = "Lightweight Mode \u00B7 Perf Only",
                    desc = "Unlocks Deep Booster, Sharpness, HDR Vibrance, Refresh Lock, Metrics HUD, Crosshair & Vault.",
                    active = probe.verdict == CompatibilityVerdict.LIGHTWEIGHT
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "GPU: ${probe.gpuRenderer} (${probe.vulkanLabel})\nAuto Flow Cap: ${probe.recommendedAutoFlowCap}%\n${probe.notes}",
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
        "1. Zero-Root Engine" to "LightGen runs as an external Liquid Glass overlay powered by a native GLES/Vulkan pipeline. On Android 11+, activate via built-in Wireless Debugging or Shizuku. On Android 10, use Shizuku or a 1-line PC USB ADB command. No root and no game-file patches.",
        "2. Synthesis & Flow Scale" to "Choose 2\u00D7, 3\u00D7, or Custom (1.0\u00D7-3.0\u00D7) multipliers. Keep Flow Scale on AUTO so LightGen balances clarity with thermals, or pick 20%-35% Economy Mode for mid-range devices.",
        "3. In-Game Command Dock" to "Arm the engine to show the movable Edge Beacon. Tap it mid-match to open the Floating Command Dock with LG-FG, Metrics, Boost, and Tactical Crosshair tabs. LightGen pauses automatically on Home, Recents, or Notification Shade.",
        "4. Cooler & Overlay Tips" to "Turn OFF built-in phone overlays (Game Turbo, Game Booster, Games Toolkit, Ultra Game Mode, Game Genie, XArena) before playing so they do not conflict with frame pacing. Use a phone cooler during extended 2\u00D7/3\u00D7 sessions."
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
