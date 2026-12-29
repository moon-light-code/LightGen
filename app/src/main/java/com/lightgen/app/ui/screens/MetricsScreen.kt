package com.lightgen.app.ui.screens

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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightgen.app.data.HudAccent
import com.lightgen.app.data.HudLayout
import com.lightgen.app.data.HudScale
import com.lightgen.app.data.MetricsSettings
import com.lightgen.app.data.TelemetrySnapshot
import com.lightgen.app.ui.components.HairlineDivider
import com.lightgen.app.ui.components.LiveMetricsPreviewBox
import com.lightgen.app.ui.components.ObsidianToggle
import com.lightgen.app.ui.components.SectionEyebrow
import com.lightgen.app.ui.theme.LightGenColors

@Composable
fun MetricsScreen(
    settings: MetricsSettings,
    telemetry: TelemetrySnapshot,
    onUpdateSettings: (MetricsSettings) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 110.dp)
    ) {
        SectionEyebrow("METRICS")
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "HUD & Overlay",
            color = LightGenColors.PearlWhite,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold
        )

        Spacer(modifier = Modifier.height(14.dp))
        SectionEyebrow(
            "LIVE PREVIEW",
            "${settings.accent.label} \u00B7 ${settings.layout.label} \u00B7 ${settings.scale.label}"
        )
        Spacer(modifier = Modifier.height(10.dp))
        LiveMetricsPreviewBox(settings = settings, telemetry = telemetry)

        HairlineDivider()

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionEyebrow("METRIC TOGGLES")
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = if (settings.hudEnabled) "HUD on" else "HUD off",
                color = LightGenColors.MutedText,
                fontSize = 12.5.sp
            )
            Spacer(modifier = Modifier.width(10.dp))
            ObsidianToggle(
                checked = settings.hudEnabled,
                onCheckedChange = { onUpdateSettings(settings.copy(hudEnabled = it)) }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        val toggles: List<Triple<String, Boolean, (Boolean) -> MetricsSettings>> = listOf(
            Triple("FPS", settings.showFps) { settings.copy(showFps = it) },
            Triple("AVG", settings.showAvg) { settings.copy(showAvg = it) },
            Triple("1% LOW", settings.showOnePercentLow) { settings.copy(showOnePercentLow = it) },
            Triple("CPU", settings.showCpu) { settings.copy(showCpu = it) },
            Triple("RAM", settings.showRam) { settings.copy(showRam = it) },
            Triple("GPU", settings.showGpu) { settings.copy(showGpu = it) },
            Triple("TEMP", settings.showTemp) { settings.copy(showTemp = it) },
            Triple("POWER", settings.showPower) { settings.copy(showPower = it) },
            Triple("GRAPH", settings.showGraph) { settings.copy(showGraph = it) },
            Triple("PING", settings.showPing) { settings.copy(showPing = it) }
        )

        toggles.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (colIdx in 0 until 3) {
                    val item = rowItems.getOrNull(colIdx)
                    if (item == null) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        val (label, active, updater) = item
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onUpdateSettings(updater(!active)) }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(if (active) LightGenColors.PearlWhite else Color(0xFF434750))
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    color = if (active) LightGenColors.PearlWhite else Color(0xFF5D616B),
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (active) 24.dp else 0.dp)
                                    .height(2.dp)
                                    .background(LightGenColors.PearlWhite)
                            )
                        }
                    }
                }
            }
        }

        HairlineDivider()

        SectionEyebrow("STYLE")
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Accent color", color = LightGenColors.PearlWhite, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.weight(1f))
            Text(settings.accent.label, color = LightGenColors.MutedText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            HudAccent.entries.forEach { acc ->
                val selected = settings.accent == acc
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) LightGenColors.PearlWhite else Color(0xFF343742),
                            shape = CircleShape
                        )
                        .padding(if (selected) 4.dp else 0.dp)
                        .clip(CircleShape)
                        .background(Color(acc.colorHex))
                        .clickable { onUpdateSettings(settings.copy(accent = acc)) }
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Backdrop haze", color = LightGenColors.PearlWhite, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.weight(1f))
            Text("${settings.backdropHazePct}%", color = LightGenColors.PearlWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = settings.backdropHazePct.toFloat(),
            onValueChange = { onUpdateSettings(settings.copy(backdropHazePct = it.toInt())) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = LightGenColors.PearlWhite,
                activeTrackColor = LightGenColors.PearlWhite,
                inactiveTrackColor = Color(0xFF282A32)
            )
        )

        Spacer(modifier = Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(modifier = Modifier.weight(1.2f)) {
                SectionEyebrow("LAYOUT")
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HudLayout.entries.forEach { layout ->
                        val active = settings.layout == layout
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onUpdateSettings(settings.copy(layout = layout)) }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = layout.label,
                                color = if (active) LightGenColors.PearlWhite else LightGenColors.DimText,
                                fontSize = 12.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (active) 24.dp else 0.dp)
                                    .height(2.dp)
                                    .background(LightGenColors.PearlWhite)
                            )
                        }
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                SectionEyebrow("SCALE")
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    HudScale.entries.forEach { sc ->
                        val active = settings.scale == sc
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onUpdateSettings(settings.copy(scale = sc)) }
                                .padding(vertical = 4.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = sc.label,
                                color = if (active) LightGenColors.PearlWhite else LightGenColors.DimText,
                                fontSize = 12.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (active) 14.dp else 0.dp)
                                    .height(2.dp)
                                    .background(LightGenColors.PearlWhite)
                            )
                        }
                    }
                }
            }
        }
    }
}
