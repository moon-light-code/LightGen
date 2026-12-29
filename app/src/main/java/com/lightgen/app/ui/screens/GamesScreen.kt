package com.lightgen.app.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightgen.app.data.FlowScaleOption
import com.lightgen.app.data.GameProfile
import com.lightgen.app.data.InstalledAppInfo
import com.lightgen.app.data.LightGenConstants
import com.lightgen.app.data.MultiplierMode
import com.lightgen.app.data.SafetySettings
import com.lightgen.app.data.SessionReport
import com.lightgen.app.ui.components.HairlineDivider
import com.lightgen.app.ui.components.ObsidianToggle
import com.lightgen.app.ui.components.SectionEyebrow
import com.lightgen.app.ui.theme.LightGenColors

private enum class GamesSubTab(val label: String) {
    LIBRARY("Library"),
    VAULT("Private Vault"),
    SESSIONS("Sessions")
}

@Composable
fun GamesScreen(
    profiles: List<GameProfile>,
    sessions: List<SessionReport>,
    installedApps: List<InstalledAppInfo>,
    safetySettings: SafetySettings,
    onAddGame: (InstalledAppInfo) -> Unit,
    onUpdateProfile: (GameProfile) -> Unit,
    onRemoveProfile: (String) -> Unit,
    onLaunchGame: (GameProfile) -> Unit,
    onRestoreAllVault: () -> Unit
) {
    var subTab by remember { mutableStateOf(GamesSubTab.LIBRARY) }
    var showAddPicker by remember { mutableStateOf(false) }
    var editingProfile by remember { mutableStateOf<GameProfile?>(null) }

    val libraryGames = profiles.filter { !it.hiddenInVault }
    val vaultGames = profiles.filter { it.hiddenInVault }
    val fairPlayLocked = safetySettings.fairPlayPureMode

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(bottom = 110.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    SectionEyebrow("GAMES")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Library",
                        color = LightGenColors.PearlWhite,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(LightGenColors.PearlWhite)
                        .clickable { showAddPicker = true }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = LightGenColors.DarkInk, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", color = LightGenColors.DarkInk, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            SectionEyebrow("TITLES", "${libraryGames.size} in library")
            HairlineDivider()

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LightGenColors.ObsidianSurface)
                    .border(1.dp, LightGenColors.ObsidianBorder, RoundedCornerShape(16.dp))
                    .padding(4.dp)
            ) {
                GamesSubTab.entries.forEach { tab ->
                    val selected = subTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) LightGenColors.PearlWhite else Color.Transparent)
                            .clickable { subTab = tab }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            color = if (selected) LightGenColors.DarkInk else LightGenColors.MutedText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        when (subTab) {
            GamesSubTab.LIBRARY -> {
                if (libraryGames.isEmpty()) {
                    item {
                        EmptyGamesCard(
                            title = "No games in your library yet",
                            subtitle = "Tap + Add to attach per-game frame multipliers, flow scale, sharpness, and refresh locks."
                        )
                    }
                } else {
                    items(libraryGames, key = { it.packageName }) { profile ->
                        val isCompetitive = profile.packageName in LightGenConstants.COMPETITIVE_GAME_PACKAGES
                        GameProfileCard(
                            profile = profile,
                            fairPlayBadge = fairPlayLocked || (safetySettings.autoFairPlayCompetitive && isCompetitive),
                            onPlay = { onLaunchGame(profile) },
                            onEdit = { editingProfile = profile },
                            onToggleVault = {
                                if (!fairPlayLocked) onUpdateProfile(profile.copy(hiddenInVault = true))
                            },
                            vaultDisabled = fairPlayLocked
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
            GamesSubTab.VAULT -> {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (fairPlayLocked) {
                                "Vault hiding is locked off while Fair-Play Pure Display Mode is active."
                            } else {
                                "Private LightGen Vault hides app icons from your home screen while keeping saves intact."
                            },
                            color = LightGenColors.MutedText,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (vaultGames.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Restore All",
                                color = LightGenColors.PearlWhite,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, LightGenColors.ObsidianBorder, RoundedCornerShape(10.dp))
                                    .clickable(onClick = onRestoreAllVault)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                if (vaultGames.isEmpty()) {
                    item {
                        EmptyGamesCard(
                            title = "Private Vault is empty",
                            subtitle = "Use the profile editor lock toggle on any game profile to move it into your private LightGen Vault."
                        )
                    }
                } else {
                    items(vaultGames, key = { it.packageName }) { profile ->
                        GameProfileCard(
                            profile = profile,
                            fairPlayBadge = fairPlayLocked,
                            onPlay = { onLaunchGame(profile) },
                            onEdit = { editingProfile = profile },
                            onToggleVault = { onUpdateProfile(profile.copy(hiddenInVault = false)) },
                            vaultDisabled = false
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
            GamesSubTab.SESSIONS -> {
                if (sessions.isEmpty()) {
                    item {
                        EmptyGamesCard(
                            title = "No session reports recorded yet",
                            subtitle = "Launch a game from LightGen with the engine armed to capture average FPS, 1% low, peak temp, and power."
                        )
                    }
                } else {
                    items(sessions, key = { it.id }) { report ->
                        SessionReportCard(report)
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }
            }
        }
    }

    if (showAddPicker) {
        val existingPkgs = profiles.map { it.packageName }.toSet()
        val choices = installedApps.filter { it.packageName !in existingPkgs }
        AlertDialog(
            onDismissRequest = { showAddPicker = false },
            containerColor = LightGenColors.ObsidianSurface,
            title = { Text("Add Game or App", color = LightGenColors.PearlWhite) },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(choices, key = { it.packageName }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onAddGame(app)
                                    showAddPicker = false
                                }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, color = LightGenColors.PearlWhite, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(app.packageName, color = LightGenColors.DimText, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Outlined.Add, contentDescription = null, tint = LightGenColors.PearlWhite)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddPicker = false }) {
                    Text("Close", color = LightGenColors.PearlWhite)
                }
            }
        )
    }

    editingProfile?.let { current ->
        ProfileEditorDialog(
            profile = current,
            vaultDisabled = fairPlayLocked,
            onDismiss = { editingProfile = null },
            onSave = { updated ->
                onUpdateProfile(updated)
                editingProfile = null
            },
            onDelete = {
                onRemoveProfile(current.packageName)
                editingProfile = null
            }
        )
    }
}

@Composable
private fun GameProfileCard(
    profile: GameProfile,
    fairPlayBadge: Boolean,
    vaultDisabled: Boolean,
    onPlay: () -> Unit,
    onEdit: () -> Unit,
    onToggleVault: () -> Unit
) {
    val context = LocalContext.current
    val iconBitmap = remember(profile.packageName) {
        runCatching {
            val d = context.packageManager.getApplicationIcon(profile.packageName)
            drawableToBitmap(d, 72).asImageBitmap()
        }.getOrNull()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = profile.appName,
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF1D1F26)),
                contentAlignment = Alignment.Center
            ) {
                Text(profile.appName.take(1).uppercase(), color = LightGenColors.PearlWhite, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = profile.appName,
                color = LightGenColors.PearlWhite,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            val fpTag = if (fairPlayBadge) " \u00B7 FAIR-PLAY" else ""
            Text(
                text = "${profile.multiplierMode.label}$fpTag",
                color = LightGenColors.MutedText,
                fontSize = 12.sp
            )
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF14151A))
                .clickable(onClick = onEdit),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Tune,
                contentDescription = "Edit Profile",
                tint = LightGenColors.MutedText,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(LightGenColors.PearlWhite)
                .clickable(onClick = onPlay)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("LAUNCH", color = LightGenColors.DarkInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
        }
    }
}

@Composable
private fun EmptyGamesCard(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(LightGenColors.ObsidianSurface)
            .border(1.dp, LightGenColors.ObsidianBorder, RoundedCornerShape(20.dp))
            .padding(20.dp)
    ) {
        Text(title, color = LightGenColors.PearlWhite, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(6.dp))
        Text(subtitle, color = LightGenColors.MutedText, fontSize = 12.5.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun SessionReportCard(report: SessionReport) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(LightGenColors.ObsidianSurface)
            .border(1.dp, LightGenColors.ObsidianBorder, RoundedCornerShape(20.dp))
            .padding(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(report.gameName, color = LightGenColors.PearlWhite, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.weight(1f))
            Text("${report.durationSec / 60}m ${report.durationSec % 60}s", color = LightGenColors.MutedText, fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("AVG ${report.avgFps.toInt()} FPS", color = LightGenColors.PearlWhite, fontSize = 12.5.sp)
            Text("1% LOW ${report.onePercentLow.toInt()}", color = LightGenColors.MutedText, fontSize = 12.5.sp)
            Text("PEAK ${report.peakTempC.toInt()}\u00B0C", color = LightGenColors.MutedText, fontSize = 12.5.sp)
            Text(String.format("%.1f W", report.avgPowerW), color = LightGenColors.MutedText, fontSize = 12.5.sp)
        }
    }
}

@Composable
private fun ProfileEditorDialog(
    profile: GameProfile,
    vaultDisabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (GameProfile) -> Unit,
    onDelete: () -> Unit
) {
    var draft by remember { mutableStateOf(profile) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LightGenColors.ObsidianSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(draft.appName, color = LightGenColors.PearlWhite, modifier = Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = LightGenColors.MutedText)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionEyebrow("MULTIPLIER")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MultiplierMode.entries.forEach { m ->
                        val active = draft.multiplierMode == m
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) LightGenColors.PearlWhite else LightGenColors.ObsidianElevated)
                                .clickable { draft = draft.copy(multiplierMode = m) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(m.label, color = if (active) LightGenColors.DarkInk else LightGenColors.MutedText, fontSize = 12.sp)
                        }
                    }
                }

                SectionEyebrow("FLOW SCALE")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(FlowScaleOption.AUTO, FlowScaleOption.P25, FlowScaleOption.P50, FlowScaleOption.P75).forEach { f ->
                        val active = draft.flowScale == f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) LightGenColors.PearlWhite else LightGenColors.ObsidianElevated)
                                .clickable { draft = draft.copy(flowScale = f) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(f.label, color = if (active) LightGenColors.DarkInk else LightGenColors.MutedText, fontSize = 11.5.sp)
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Auto-boost on launch", color = LightGenColors.PearlWhite, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                    ObsidianToggle(draft.autoBoost) { draft = draft.copy(autoBoost = it) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Enable Crosshair", color = LightGenColors.PearlWhite, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                    ObsidianToggle(draft.crosshairEnabled) { draft = draft.copy(crosshairEnabled = it) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (vaultDisabled) "Hide in Vault (Locked by Fair-Play)" else "Hide in Private Vault",
                        color = LightGenColors.PearlWhite,
                        fontSize = 13.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    ObsidianToggle(draft.hiddenInVault && !vaultDisabled) {
                        if (!vaultDisabled) draft = draft.copy(hiddenInVault = it)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(draft) }) {
                Text("Save", color = LightGenColors.PearlWhite, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = LightGenColors.MutedText)
            }
        }
    )
}

private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}
