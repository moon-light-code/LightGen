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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightgen.app.data.EngineSettings
import com.lightgen.app.data.FlowScaleOption
import com.lightgen.app.data.MultiplierMode
import com.lightgen.app.data.ProbeInfo
import com.lightgen.app.data.TelemetrySnapshot
import com.lightgen.app.ui.components.ApertureHeroDisc
import com.lightgen.app.ui.components.HairlineDivider
import com.lightgen.app.ui.components.ObsidianToggle
import com.lightgen.app.ui.components.PearlButton
import com.lightgen.app.ui.components.SectionEyebrow
import com.lightgen.app.ui.theme.LightGenColors

@Composable
fun EngineScreen(
    settings: EngineSettings,
    probe: ProbeInfo,
    telemetry: TelemetrySnapshot,
    supportedRefreshRates: List<Int>,
    onUpdateSettings: (EngineSettings) -> Unit,
    onToggleArmEngine: () -> Unit,
    onOpenCompatibilityModal: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 110.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ApertureHeroDisc(
            armed = settings.engineArmed,
            multiplierFactor = settings.effectiveMultiplier
        )

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (settings.engineArmed) "OPTICAL SYNTHESIS \u00B7 ARMED" else "OPTICAL SYNTHESIS \u00B7 READY",
            color = Color(0xFF7D818B),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.8.sp
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = settings.multiplierDisplay,
            color = LightGenColors.PearlWhite,
            fontSize = 52.sp,
            fontWeight = FontWeight.Light
        )

        val fpsPart = if (settings.engineArmed && telemetry.fps > 0) "${telemetry.fps} FPS" else "-- FPS"
        Text(
            text = "$fpsPart \u00B7 ${probe.gpuRenderer}",
            color = LightGenColors.MutedText,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(22.dp))
        PearlButton(
            text = if (settings.engineArmed) "Disarm Engine" else "Arm Engine",
            onClick = onToggleArmEngine
        )

        Spacer(modifier = Modifier.height(18.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenCompatibilityModal)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(LightGenColors.PearlWhite)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${probe.gpuRenderer} \u00B7 ${probe.vulkanLabel}",
                color = LightGenColors.MutedText,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = probe.verdict.title,
                color = LightGenColors.PearlWhite,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            )
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = LightGenColors.MutedText,
                modifier = Modifier.size(16.dp)
            )
        }

        HairlineDivider()

        SectionEyebrow("FRAME GENERATION", settings.multiplierDisplay)
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MultiplierMode.entries.forEach { mode ->
                val selected = settings.multiplierMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(21.dp))
                        .background(if (selected) LightGenColors.PearlWhite else Color.Transparent)
                        .clickable { onUpdateSettings(settings.copy(multiplierMode = mode)) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.label,
                        color = if (selected) LightGenColors.DarkInk else LightGenColors.MutedText,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        if (settings.multiplierMode == MultiplierMode.CUSTOM) {
            Spacer(modifier = Modifier.height(8.dp))
            Slider(
                value = settings.customMultiplier,
                onValueChange = { raw ->
                    val snapped = ((raw * 10f).toInt() / 10f).coerceIn(1.0f, 3.0f)
                    onUpdateSettings(settings.copy(customMultiplier = snapped))
                },
                valueRange = 1.0f..3.0f,
                colors = SliderDefaults.colors(
                    thumbColor = LightGenColors.PearlWhite,
                    activeTrackColor = LightGenColors.PearlWhite,
                    inactiveTrackColor = Color(0xFF282A32)
                )
            )
        }

        if (!settings.thermalBannerDismissed && settings.multiplierMode != MultiplierMode.OFF) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${settings.multiplierDisplay} increases heat, battery use, and adds ~1 frame of input latency. Use a phone cooler.",
                    color = LightGenColors.MutedText,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Dismiss",
                    color = LightGenColors.PearlWhite,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onUpdateSettings(settings.copy(thermalBannerDismissed = true)) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }

        HairlineDivider()

        SectionEyebrow("FLOW SCALE", settings.flowScale.label)
        Spacer(modifier = Modifier.height(14.dp))

        FlowScaleOption.entries.chunked(4).forEach { rowOpts ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                rowOpts.forEach { opt ->
                    val selected = settings.flowScale == opt
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onUpdateSettings(settings.copy(flowScale = opt)) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = opt.label,
                            color = if (selected) LightGenColors.PearlWhite else LightGenColors.MutedText,
                            fontSize = 13.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .width(if (selected) 24.dp else 0.dp)
                                .height(2.dp)
                                .background(LightGenColors.PearlWhite)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Lower values reduce GPU load and heat on mid-range chips.",
            color = LightGenColors.DimText,
            fontSize = 12.sp,
            modifier = Modifier.fillMaxWidth()
        )

        HairlineDivider()

        SectionEyebrow("VISUAL ENHANCEMENT")
        Spacer(modifier = Modifier.height(14.dp))

        SliderSettingRow(
            title = "Spatial Sharpness",
            valueLabel = "${settings.sharpnessPct}%",
            value = settings.sharpnessPct.toFloat(),
            range = 0f..100f
        ) { onUpdateSettings(settings.copy(sharpnessPct = it.toInt())) }

        Spacer(modifier = Modifier.height(8.dp))
        SliderSettingRow(
            title = "HDR Color Vibrance",
            valueLabel = "${settings.hdrVibrancePct}%",
            value = settings.hdrVibrancePct.toFloat(),
            range = 0f..100f
        ) { onUpdateSettings(settings.copy(hdrVibrancePct = it.toInt())) }

        Spacer(modifier = Modifier.height(14.dp))
        SectionEyebrow(
            "REFRESH-RATE LOCK",
            if (settings.refreshRateLockHz == 0) "AUTO" else "${settings.refreshRateLockHz} Hz"
        )
        Spacer(modifier = Modifier.height(10.dp))

        val refreshChoices = listOf(0) + supportedRefreshRates.filter { it >= 60 }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            refreshChoices.take(5).forEach { hz ->
                val selected = settings.refreshRateLockHz == hz
                val label = if (hz == 0) "AUTO" else "$hz"
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) LightGenColors.PearlWhite else Color(0xFF131419))
                        .border(1.dp, Color(0xFF23252D), RoundedCornerShape(10.dp))
                        .clickable { onUpdateSettings(settings.copy(refreshRateLockHz = hz)) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (selected) LightGenColors.DarkInk else LightGenColors.MutedText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        HairlineDivider()

        SectionEyebrow("FOCUS SHIELD")
        Spacer(modifier = Modifier.height(12.dp))
        ToggleRow("Gaming Do Not Disturb", "Silence alerts while a game is active", settings.focusDnd) {
            onUpdateSettings(settings.copy(focusDnd = it))
        }
        Spacer(modifier = Modifier.height(12.dp))
        ToggleRow("Auto-Brightness Lock", "Prevent sudden screen dimming mid-match", settings.focusBrightnessLock) {
            onUpdateSettings(settings.copy(focusBrightnessLock = it))
        }
        Spacer(modifier = Modifier.height(12.dp))
        ToggleRow("Mistouch Guard", "Keep edge triggers clear of game touch zones", settings.mistouchGuard) {
            onUpdateSettings(settings.copy(mistouchGuard = it))
        }
    }
}

@Composable
private fun SliderSettingRow(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = LightGenColors.PearlWhite, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.weight(1f))
            Text(valueLabel, color = LightGenColors.MutedText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = LightGenColors.PearlWhite,
                activeTrackColor = LightGenColors.PearlWhite,
                inactiveTrackColor = Color(0xFF282A32)
            )
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = LightGenColors.PearlWhite, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = LightGenColors.DimText, fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        ObsidianToggle(checked = checked, onCheckedChange = onCheckedChange)
    }
}
