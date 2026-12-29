package com.lightgen.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightgen.app.BuildConfig
import com.lightgen.app.data.LightGenConstants
import com.lightgen.app.data.PermissionSummary
import com.lightgen.app.data.ProbeInfo
import com.lightgen.app.data.SafetySettings
import com.lightgen.app.data.UpdateCheckResult
import com.lightgen.app.shell.ShizukuBridge
import com.lightgen.app.shell.WirelessAdbPairingHelper
import com.lightgen.app.ui.components.ObsidianToggle
import com.lightgen.app.ui.components.SectionEyebrow
import com.lightgen.app.ui.theme.LightGenColors

@Composable
fun SettingsScreen(
    probe: ProbeInfo,
    permissions: PermissionSummary,
    safety: SafetySettings,
    updateStatus: UpdateCheckResult,
    deviceReportText: String,
    onBack: () -> Unit,
    onTryDirectRoot: () -> Boolean,
    onUpdateSafety: (SafetySettings) -> Unit,
    onOpenCompatibility: () -> Unit,
    onOpenFieldGuide: () -> Unit,
    onOpenPermissionsWizard: () -> Unit,
    onOpenAntiCheatAudit: () -> Unit,
    onRunSelfTest: () -> Unit,
    onResetOverrides: () -> Unit,
    onOpenWhatsNew: () -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LightGenColors.ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = 36.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = LightGenColors.PearlWhite
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Settings",
                color = LightGenColors.PearlWhite,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "v${BuildConfig.VERSION_NAME}",
                color = LightGenColors.DimText,
                fontSize = 12.5.sp
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        SectionEyebrow("ACTIVATION")
        Spacer(modifier = Modifier.height(10.dp))

        GroupedSettingsCard {
            ActivationRow(
                icon = Icons.Outlined.Terminal,
                title = "Root Access (Direct)",
                subtitle = "Magisk \u00B7 KernelSU \u00B7 APatch \u00B7 1-tap UID 0",
                actionLabel = if (permissions.rootGranted) "ACTIVE" else "TRY SU",
                onClick = {
                    val granted = onTryDirectRoot()
                    Toast.makeText(
                        context,
                        if (granted) "Direct Root active (UID 0)" else "Root binary unavailable (use Wireless Debugging or Shizuku)",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
            GroupedDivider()
            ActivationRow(
                icon = Icons.Outlined.Terminal,
                title = "Activate via Shizuku",
                subtitle = when {
                    permissions.shizukuGranted -> "Shizuku bridge granted \u00B7 ready"
                    permissions.shizukuRunning -> "Shizuku running \u00B7 tap to authorize"
                    else -> "Shizuku app \u00B7 open Shizuku to start it first"
                },
                actionLabel = if (permissions.shizukuGranted) "ACTIVE" else "OPEN",
                onClick = {
                    if (!ShizukuBridge.requestPermissionOrOpenManager(context)) {
                        Toast.makeText(context, "Install Shizuku or use Wireless Debugging", Toast.LENGTH_SHORT).show()
                    }
                }
            )
            GroupedDivider()
            ActivationRow(
                icon = Icons.Outlined.Bolt,
                title = "Wireless Debugging",
                subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    if (permissions.shizukuGranted) "Connected \u00B7 Engine Bridge active"
                    else "Android 11+ pairing notification & ADB setup"
                } else {
                    "Android 10 \u00B7 Open setup for ADB / Shizuku"
                },
                actionLabel = if (permissions.shizukuGranted) "ACTIVE" else "PAIR",
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        WirelessAdbPairingHelper.startPairingFlow(context)
                    } else {
                        onOpenPermissionsWizard()
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(22.dp))
        SectionEyebrow("TUTORIALS & GUIDES")
        Spacer(modifier = Modifier.height(10.dp))

        GroupedSettingsCard {
            ActivationRow(
                icon = Icons.Outlined.MenuBook,
                title = "Tutorials & App Guides",
                subtitle = "Read setup guides, compatibility tiers & LightGen tips on GitHub",
                actionLabel = "OPEN \u2197",
                onClick = { openUrl("${LightGenConstants.GITHUB_REPO_URL}/blob/main/FAQ.md") }
            )
        }

        Spacer(modifier = Modifier.height(22.dp))
        SectionEyebrow("APPEARANCE")
        Spacer(modifier = Modifier.height(10.dp))

        GroupedSettingsCard {
            SettingsToggleRow(
                title = "Seasonal Snow",
                subtitle = "Subtle frost rim & snow dust in app and command dock",
                checked = safety.seasonalSnow,
                onCheckedChange = { onUpdateSafety(safety.copy(seasonalSnow = it)) }
            )
        }

        Spacer(modifier = Modifier.height(22.dp))
        SectionEyebrow("FAIR-PLAY & ANTI-CHEAT SAFETY")
        Spacer(modifier = Modifier.height(10.dp))

        GroupedSettingsCard {
            SettingsToggleRow(
                title = "Fair-Play Pure Display Mode",
                subtitle = "Locks Crosshair, Tactical Filters, Mistouch, Hyper Lock, Auto-Boost & Vault hide off",
                checked = safety.fairPlayPureMode,
                onCheckedChange = { onUpdateSafety(safety.copy(fairPlayPureMode = it)) }
            )
            GroupedDivider()
            SettingsToggleRow(
                title = "Auto Fair-Play (Competitive Games)",
                subtitle = "Automatically protects PUBG Mobile, BGMI, CODM, Free Fire, Wild Rift & more",
                checked = safety.autoFairPlayCompetitive,
                onCheckedChange = { onUpdateSafety(safety.copy(autoFairPlayCompetitive = it)) }
            )
            GroupedDivider()
            SettingsActionRow(
                title = "Account & Anti-Cheat Safety",
                subtitle = if (safety.fairPlayPureMode || safety.autoFairPlayCompetitive) {
                    "PROTECTED \u00B7 FAIR-PLAY ARMED \u00B7 tap to inspect audit"
                } else {
                    "ELEVATED \u00B7 ENABLE FAIR-PLAY \u00B7 tap to view honest audit"
                },
                actionLabel = "AUDIT",
                onClick = onOpenAntiCheatAudit
            )
        }

        Spacer(modifier = Modifier.height(22.dp))
        SectionEyebrow("SYSTEM & ISSUES")
        Spacer(modifier = Modifier.height(10.dp))

        GroupedSettingsCard {
            SettingsActionRow(
                title = "Device Compatibility",
                subtitle = "${probe.verdict.title} \u00B7 ${probe.gpuRenderer}",
                actionLabel = probe.verdict.badge,
                onClick = onOpenCompatibility
            )
            GroupedDivider()
            SettingsActionRow(
                title = "Permissions Setup",
                subtitle = "${permissions.grantedCount} of 3 granted",
                actionLabel = "REVIEW",
                onClick = onOpenPermissionsWizard
            )
            GroupedDivider()
            SettingsActionRow(
                title = "How LightGen Works",
                subtitle = "Engine overview & controls",
                actionLabel = "OPEN",
                onClick = onOpenFieldGuide
            )
            GroupedDivider()
            SettingsActionRow(
                title = "Run Live Self-Test",
                subtitle = "Verify daemon, exclusion, Vulkan compute & display Hz",
                actionLabel = "RUN",
                onClick = onRunSelfTest
            )
            GroupedDivider()
            SettingsActionRow(
                title = "Reset Display & System Overrides",
                subtitle = "Clear refresh-rate locks & restore stock display Hz",
                actionLabel = "RESET",
                onClick = {
                    onResetOverrides()
                    Toast.makeText(context, "Display overrides restored to stock AUTO", Toast.LENGTH_SHORT).show()
                }
            )
        }

        Spacer(modifier = Modifier.height(22.dp))
        SectionEyebrow("GITHUB & BUG REPORTS")
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(LightGenColors.ObsidianSurface)
                .border(1.dp, LightGenColors.ObsidianBorder, RoundedCornerShape(20.dp))
                .clickable { openUrl(LightGenConstants.GITHUB_REPO_URL) }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1A1B21)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Code, contentDescription = null, tint = LightGenColors.PearlWhite, modifier = Modifier.size(19.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "LightGen on GitHub",
                    color = LightGenColors.PearlWhite,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "github.com/${LightGenConstants.REPO_SLUG}",
                    color = LightGenColors.MutedText,
                    fontSize = 12.5.sp
                )
            }
            Text(
                text = "OPEN",
                color = LightGenColors.PearlWhite,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(LightGenColors.ObsidianSurface)
                .border(1.dp, LightGenColors.ObsidianBorder, RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A1B21)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.BugReport, contentDescription = null, tint = LightGenColors.PearlWhite, modifier = Modifier.size(19.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Report a Bug / Issue",
                        color = LightGenColors.PearlWhite,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Copy your device report, then open a GitHub issue",
                        color = LightGenColors.MutedText,
                        fontSize = 12.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF16171C))
                        .border(1.dp, Color(0xFF282A34), RoundedCornerShape(14.dp))
                        .clickable {
                            clipboard.setText(AnnotatedString(deviceReportText))
                            Toast.makeText(context, "Device report copied", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, tint = LightGenColors.PearlWhite, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Copy Device Report", color = LightGenColors.PearlWhite, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(LightGenColors.PearlWhite)
                        .clickable { openUrl(LightGenConstants.GITHUB_ISSUES_URL) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Report Issue \u2197", color = LightGenColors.DarkInk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))
        SectionEyebrow("UPDATES & RELEASE NOTES")
        Spacer(modifier = Modifier.height(10.dp))

        GroupedSettingsCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (updateStatus.updateAvailable && updateStatus.apkUrl.isNotBlank()) {
                            onDownloadAndInstallUpdate()
                        } else if (updateStatus.updateAvailable) {
                            openUrl(updateStatus.releaseUrl)
                        } else {
                            onCheckUpdates()
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A1B21)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.SystemUpdate, contentDescription = null, tint = LightGenColors.PearlWhite, modifier = Modifier.size(19.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            updateStatus.downloading -> "Downloading & Verifying SHA-256..."
                            updateStatus.updateAvailable -> "Update ready: v${updateStatus.latestVersionName}"
                            else -> "Smart Auto-Updater"
                        },
                        color = LightGenColors.PearlWhite,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val desc = when {
                        updateStatus.updateAvailable -> "Tap to download SHA-256 verified APK cleanly"
                        updateStatus.error != null -> "Check failed: ${updateStatus.error}"
                        updateStatus.checked -> "LightGen v${BuildConfig.VERSION_NAME} is up to date"
                        else -> "Checks ${LightGenConstants.REPO_SLUG} version.json"
                    }
                    Text(desc, color = LightGenColors.MutedText, fontSize = 12.sp)
                }
                Text(
                    text = when {
                        updateStatus.downloading -> "..."
                        updateStatus.updateAvailable -> "INSTALL"
                        else -> "CHECK"
                    },
                    color = LightGenColors.PearlWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp
                )
            }
            GroupedDivider()
            SettingsActionRow(
                title = "What's New in v${BuildConfig.VERSION_NAME}",
                subtitle = "7 Visual Filters, H.265 Screen Recorder, Fair-Play Mode & Self-Test",
                actionLabel = "VIEW",
                onClick = onOpenWhatsNew
            )
        }
    }
}

@Composable
private fun GroupedSettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(LightGenColors.ObsidianSurface)
            .border(1.dp, LightGenColors.ObsidianBorder, RoundedCornerShape(20.dp)),
        content = content
    )
}

@Composable
private fun GroupedDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = 1.dp,
        color = Color(0xFF1F2128)
    )
}

@Composable
private fun ActivationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color(0xFF181920)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = LightGenColors.PearlWhite, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = LightGenColors.PearlWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = LightGenColors.MutedText, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = actionLabel,
            color = LightGenColors.PearlWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = LightGenColors.PearlWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(3.dp))
            Text(subtitle, color = LightGenColors.MutedText, fontSize = 12.sp, lineHeight = 17.sp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        ObsidianToggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = LightGenColors.PearlWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(3.dp))
            Text(subtitle, color = LightGenColors.MutedText, fontSize = 12.sp, lineHeight = 17.sp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = actionLabel,
            color = LightGenColors.PearlWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )
    }
}
