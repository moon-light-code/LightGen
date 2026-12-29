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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightgen.app.data.BoosterSettings
import com.lightgen.app.data.InstalledAppInfo
import com.lightgen.app.data.TelemetrySnapshot
import com.lightgen.app.ui.components.BoosterReactorDial
import com.lightgen.app.ui.components.HairlineDivider
import com.lightgen.app.ui.components.ObsidianToggle
import com.lightgen.app.ui.components.PearlButton
import com.lightgen.app.ui.components.SectionEyebrow
import com.lightgen.app.ui.theme.LightGenColors

@Composable
fun BoosterScreen(
    settings: BoosterSettings,
    telemetry: TelemetrySnapshot,
    installedApps: List<InstalledAppInfo>,
    isBoosting: Boolean,
    fairPlayActive: Boolean,
    onBoostNow: () -> Unit,
    onUpdateSettings: (BoosterSettings) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredApps = remember(installedApps, searchQuery) {
        if (searchQuery.isBlank()) installedApps
        else installedApps.filter {
            it.label.contains(searchQuery, ignoreCase = true) ||
                it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 110.dp)
    ) {
        item {
            SectionEyebrow("BOOSTER")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Memory & background apps",
                color = LightGenColors.PearlWhite,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(10.dp))
            BoosterReactorDial(
                freeGb = telemetry.ramFreeGb,
                usedPct = telemetry.ramUsedPct,
                activeApps = telemetry.activeBgApps,
                isBoosting = isBoosting
            )

            Spacer(modifier = Modifier.height(12.dp))
            PearlButton(
                text = if (isBoosting) "Boosting..." else "Boost Now",
                onClick = { if (!isBoosting) onBoostNow() }
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(LightGenColors.PearlWhite)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Last boost",
                    color = LightGenColors.MutedText,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            val freedStr = if (settings.lastBoostFreedMb >= 1024) {
                String.format("+%.2f GB RAM", settings.lastBoostFreedMb / 1024f)
            } else {
                "+${settings.lastBoostFreedMb} MB RAM"
            }
            Text(
                text = if (settings.lastBoostStoppedApps > 0) {
                    "Stopped ${settings.lastBoostStoppedApps} apps \u00B7 $freedStr \u00B7 ${settings.lastBoostCacheMb} MB cache \u00B7 ${settings.lastBoostDurationSec} s"
                } else {
                    "Ready \u00B7 select target background apps below"
                },
                color = LightGenColors.PearlWhite,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            HairlineDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-boost on launch",
                        color = LightGenColors.PearlWhite,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (fairPlayActive) {
                            "Locked off while Fair-Play Mode is active"
                        } else {
                            "Runs before a game starts, skipping that game"
                        },
                        color = LightGenColors.DimText,
                        fontSize = 12.sp
                    )
                }
                ObsidianToggle(
                    checked = !fairPlayActive && settings.autoBoostOnLaunch,
                    onCheckedChange = {
                        if (!fairPlayActive) {
                            onUpdateSettings(settings.copy(autoBoostOnLaunch = it))
                        }
                    }
                )
            }

            HairlineDivider()

            SectionEyebrow(
                "TARGET APPS",
                "${settings.targetPackages.size} of ${installedApps.size} selected"
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF101116))
                        .border(1.dp, Color(0xFF1E2028), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text("Search apps", color = LightGenColors.DimText, fontSize = 13.5.sp)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        cursorBrush = SolidColor(LightGenColors.PearlWhite),
                        textStyle = TextStyle(color = LightGenColors.PearlWhite, fontSize = 13.5.sp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = "All",
                    color = LightGenColors.PearlWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            onUpdateSettings(
                                settings.copy(
                                    targetPackages = installedApps.map { it.packageName }.toSet(),
                                    initializedTargets = true
                                )
                            )
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                )
                Text(
                    text = "None",
                    color = LightGenColors.PearlWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            onUpdateSettings(
                                settings.copy(targetPackages = emptySet(), initializedTargets = true)
                            )
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        items(filteredApps, key = { it.packageName }) { app ->
            val selected = app.packageName in settings.targetPackages
            TargetAppRow(
                app = app,
                selected = selected,
                onToggle = { next ->
                    val updatedSet = if (next) settings.targetPackages + app.packageName else settings.targetPackages - app.packageName
                    onUpdateSettings(settings.copy(targetPackages = updatedSet, initializedTargets = true))
                }
            )
        }
    }
}

@Composable
private fun TargetAppRow(
    app: InstalledAppInfo,
    selected: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val iconBitmap = remember(app.packageName) {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(app.packageName)
            drawableToBitmap(drawable, 72).asImageBitmap()
        }.getOrNull()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = app.label,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1D1F26)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = app.label.take(1).uppercase(),
                    color = LightGenColors.PearlWhite,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                color = LightGenColors.PearlWhite,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = app.packageName,
                color = LightGenColors.DimText,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        ObsidianToggle(checked = selected, onCheckedChange = onToggle)
    }
}

private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
}
