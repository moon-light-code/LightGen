package com.lightgen.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.lightgen.app.data.LightGenConstants
import com.lightgen.app.data.PermissionSummary
import com.lightgen.app.data.ProbeInfo
import com.lightgen.app.data.UpdateCheckResult
import com.lightgen.app.ui.components.SectionEyebrow
import com.lightgen.app.ui.theme.LightGenColors

@Composable
fun SettingsScreen(
    probe: ProbeInfo,
    permissions: PermissionSummary,
    updateStatus: UpdateCheckResult,
    deviceReportText: String,
    onBack: () -> Unit,
    onOpenCompatibility: () -> Unit,
    onOpenFieldGuide: () -> Unit,
    onOpenPermissionsWizard: () -> Unit,
    onCheckUpdates: () -> Unit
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

        Spacer(modifier = Modifier.height(18.dp))

        SettingsActionCard(
            title = "Device Compatibility",
            subtitle = "${probe.verdict.title} \u00B7 ${probe.gpuRenderer}",
            actionLabel = probe.verdict.badge,
            onClick = onOpenCompatibility
        )
        Spacer(modifier = Modifier.height(12.dp))

        SettingsActionCard(
            title = "How LightGen Works",
            subtitle = "Engine activation, LightGen frame modes and in-game controls",
            actionLabel = "OPEN",
            onClick = onOpenFieldGuide
        )
        Spacer(modifier = Modifier.height(12.dp))

        SettingsActionCard(
            title = "Permissions Setup",
            subtitle = "${permissions.grantedCount} of 3 granted",
            actionLabel = "REVIEW",
            onClick = onOpenPermissionsWizard
        )

        Spacer(modifier = Modifier.height(22.dp))
        SectionEyebrow("GITHUB & BUG REPORTS")
        Spacer(modifier = Modifier.height(12.dp))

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
        SectionEyebrow("UPDATES")
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(LightGenColors.ObsidianSurface)
                .border(1.dp, LightGenColors.ObsidianBorder, RoundedCornerShape(20.dp))
                .clickable {
                    if (updateStatus.updateAvailable) {
                        openUrl(updateStatus.releaseUrl)
                    } else {
                        onCheckUpdates()
                    }
                }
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
                Icon(Icons.Outlined.SystemUpdate, contentDescription = null, tint = LightGenColors.PearlWhite, modifier = Modifier.size(19.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (updateStatus.updateAvailable) {
                        "Update available: v${updateStatus.latestVersionName}"
                    } else {
                        "Check for Releases"
                    },
                    color = LightGenColors.PearlWhite,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                val desc = when {
                    updateStatus.updateAvailable -> "Tap to download from GitHub Releases"
                    updateStatus.error != null -> "Check failed: ${updateStatus.error}"
                    updateStatus.checked -> "LightGen is up to date"
                    else -> "Checks ${LightGenConstants.REPO_SLUG} releases"
                }
                Text(desc, color = LightGenColors.MutedText, fontSize = 12.sp)
            }
            Text(
                text = if (updateStatus.updateAvailable) "GET" else "CHECK",
                color = LightGenColors.PearlWhite,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
private fun SettingsActionCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(LightGenColors.ObsidianSurface)
            .border(1.dp, LightGenColors.ObsidianBorder, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = LightGenColors.PearlWhite,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                color = LightGenColors.MutedText,
                fontSize = 12.5.sp,
                lineHeight = 17.sp
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = actionLabel,
            color = LightGenColors.PearlWhite,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp
        )
    }
}
