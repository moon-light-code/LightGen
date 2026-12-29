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
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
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
import com.lightgen.app.data.HardwareTier
import com.lightgen.app.data.MultiplierMode
import com.lightgen.app.data.ProbeInfo
import com.lightgen.app.data.RecorderAudioSource
import com.lightgen.app.data.RecorderCodec
import com.lightgen.app.data.RecorderFps
import com.lightgen.app.data.RecorderFpsSource
import com.lightgen.app.data.RecorderResolution
import com.lightgen.app.data.RecorderSettings
import com.lightgen.app.data.TelemetrySnapshot
import com.lightgen.app.data.VisualFilter
import com.lightgen.app.ui.components.ApertureHeroDisc
import com.lightgen.app.ui.components.HairlineDivider
import com.lightgen.app.ui.components.ObsidianToggle
import com.lightgen.app.ui.components.PearlButton
import com.lightgen.app.ui.components.SectionEyebrow
import com.lightgen.app.ui.theme.LightGenColors

@Composable
fun EngineScreen(
    settings: EngineSettings,
    recorderSettings: RecorderSettings,
    probe: ProbeInfo,
    telemetry: TelemetrySnapshot,
    supportedRefreshRates: List<Int>,
    fairPlayActive: Boolean,
    onUpdateSettings: (EngineSettings) -> Unit,
    onUpdateRecorderSettings: (RecorderSettings) -> Unit,
    onToggleArmEngine: () -> Unit,
    onOpenCompatibilityModal: () -> Unit
) {
    val effective = settings.effectivePolicyApplied(probe, fairPlayActive)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 110.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ApertureHeroDisc(
            armed = effective.engineArmed,
            multiplierFactor = effective.effectiveMultiplier
        )

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (effective.engineArmed) "OPTICAL SYNTHESIS \u00B7 ARMED" else "OPTICAL SYNTHESIS \u00B7 READY",
            color = Color(0xFF7D818B),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.8.sp
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = effective.multiplierDisplay,
            color = LightGenColors.PearlWhite,
            fontSize = 52.sp,
            fontWeight = FontWeight.Light
        )

        val fpsPart = if (effective.engineArmed && telemetry.fps > 0) "${telemetry.fps} FPS" else "- - FPS"
        Text(
            text = "$fpsPart \u00B7 ${probe.gpuRenderer}",
            color = LightGenColors.MutedText,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(22.dp))
        PearlButton(
            text = if (effective.engineArmed) "Disarm Engine" else "Arm Engine",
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = probe.gpuRenderer,
                    color = LightGenColors.PearlWhite,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val latencyStr = if (probe.probeLatencyMs >= 0.0) {
                    String.format(" \u00B7 %.1f ms", probe.probeLatencyMs)
                } else ""
                Text(
                    text = "${probe.vulkanLabel}$latencyStr",
                    color = LightGenColors.MutedText,
                    fontSize = 12.sp
                )
            }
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

        val fgRightLabel = when {
            probe.isFrameGenBlocked -> "Blocked"
            probe.isLowEndCapped2x || probe.tier == HardwareTier.ECONOMY -> "${effective.multiplierDisplay} (2\u00D7 cap)"
            else -> effective.multiplierDisplay
        }
        SectionEyebrow("FRAME GENERATION", fgRightLabel)
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MultiplierMode.entries.forEach { mode ->
                val blockedChip = probe.isFrameGenBlocked && mode != MultiplierMode.OFF
                val cappedLowEnd = (probe.isLowEndCapped2x || probe.tier == HardwareTier.ECONOMY) && mode == MultiplierMode.X3
                val locked = blockedChip || cappedLowEnd
                val selected = effective.multiplierMode == mode && !locked
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(21.dp))
                        .background(if (selected) LightGenColors.PearlWhite else Color.Transparent)
                        .clickable(enabled = !locked) {
                            onUpdateSettings(settings.copy(multiplierMode = mode))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = mode.label,
                            color = when {
                                selected -> LightGenColors.DarkInk
                                locked -> Color(0xFF454952)
                                else -> LightGenColors.MutedText
                            },
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                        )
                        if (locked) {
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = Color(0xFF565A64), modifier = Modifier.size(11.dp))
                        }
                    }
                }
            }
        }

        if (probe.isFrameGenBlocked) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Frame-Gen Blocker: ${probe.frameGenBlockedReason}",
                color = LightGenColors.MutedText,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier.fillMaxWidth()
            )
        } else if (effective.multiplierMode == MultiplierMode.CUSTOM) {
            Spacer(modifier = Modifier.height(8.dp))
            val maxMult = if (probe.isLowEndCapped2x || probe.tier == HardwareTier.ECONOMY) 2.0f else 3.0f
            Slider(
                value = effective.customMultiplier.coerceAtMost(maxMult),
                onValueChange = { raw ->
                    val snapped = ((raw * 10f).toInt() / 10f).coerceIn(1.0f, maxMult)
                    onUpdateSettings(settings.copy(customMultiplier = snapped))
                },
                valueRange = 1.0f..maxMult,
                colors = SliderDefaults.colors(
                    thumbColor = LightGenColors.PearlWhite,
                    activeTrackColor = LightGenColors.PearlWhite,
                    inactiveTrackColor = Color(0xFF282A32)
                )
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Competitive Low Latency",
                    color = LightGenColors.PearlWhite,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Trims SurfaceFlinger queue \u00B7 best with 2\u00D7 from 60 FPS for gyro/FPS",
                    color = LightGenColors.DimText,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            ObsidianToggle(
                checked = effective.lowLatencyEnabled,
                onCheckedChange = { onUpdateSettings(settings.copy(lowLatencyEnabled = it)) }
            )
        }

        if (!effective.thermalBannerDismissed && effective.multiplierMode != MultiplierMode.OFF) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${effective.multiplierDisplay} increases heat & battery draw. Pair with a phone cooler and keep OEM overlays OFF.",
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

        SectionEyebrow("FLOW SCALE", effective.flowScale.label)
        Spacer(modifier = Modifier.height(14.dp))

        FlowScaleOption.entries.chunked(4).forEach { rowOpts ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                rowOpts.forEach { opt ->
                    UnderlinedChipItem(
                        label = opt.label,
                        selected = effective.flowScale == opt,
                        locked = false,
                        modifier = Modifier.weight(1f),
                        onClick = { onUpdateSettings(settings.copy(flowScale = opt)) }
                    )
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
            title = "Spatial sharpness",
            valueLabel = "${effective.sharpnessPct}%",
            value = effective.sharpnessPct.toFloat(),
            range = 0f..100f
        ) { onUpdateSettings(settings.copy(sharpnessPct = it.toInt())) }

        Spacer(modifier = Modifier.height(8.dp))
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "HDR vibrance",
                    color = if (effective.hdrVibranceEnabled) LightGenColors.PearlWhite else Color(0xFF6B6F79),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                ObsidianToggle(
                    checked = effective.hdrVibranceEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(hdrVibranceEnabled = it)) }
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "${effective.hdrVibrancePct}%",
                    color = LightGenColors.PearlWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Slider(
                value = effective.hdrVibrancePct.toFloat(),
                enabled = effective.hdrVibranceEnabled,
                onValueChange = { onUpdateSettings(settings.copy(hdrVibrancePct = it.toInt())) },
                valueRange = 0f..100f,
                colors = SliderDefaults.colors(
                    thumbColor = LightGenColors.PearlWhite,
                    activeTrackColor = LightGenColors.PearlWhite,
                    inactiveTrackColor = Color(0xFF282A32),
                    disabledThumbColor = Color(0xFF4D515B),
                    disabledActiveTrackColor = Color(0xFF353842),
                    disabledInactiveTrackColor = Color(0xFF1F2128)
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        SectionEyebrow(
            "VISUAL FILTER",
            if (fairPlayActive && effective.visualFilter == VisualFilter.OFF) "Off \u00B7 Fair-Play" else effective.visualFilter.displayName
        )
        Spacer(modifier = Modifier.height(12.dp))

        VisualFilter.entries.chunked(4).forEach { rowFilters ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                rowFilters.forEach { vf ->
                    val lockedByFp = fairPlayActive && vf.isTactical
                    UnderlinedChipItem(
                        label = vf.shortLabel,
                        selected = effective.visualFilter == vf && !lockedByFp,
                        locked = lockedByFp,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (!lockedByFp) {
                                onUpdateSettings(settings.copy(visualFilter = vf))
                            }
                        }
                    )
                }
            }
        }

        HairlineDivider()

        SectionEyebrow("SCREEN RECORDER DEFAULTS")
        Spacer(modifier = Modifier.height(12.dp))

        // Row 1: 480P, 720P, 1080P, NATIVE
        Row(modifier = Modifier.fillMaxWidth()) {
            RecorderResolution.entries.forEach { res ->
                UnderlinedChipItem(
                    label = res.label,
                    selected = recorderSettings.resolution == res,
                    locked = false,
                    modifier = Modifier.weight(1f),
                    onClick = { onUpdateRecorderSettings(recorderSettings.copy(resolution = res)) }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        // Row 2: 30, 60, 90, 120, H.264, H.265
        Row(modifier = Modifier.fillMaxWidth()) {
            RecorderFps.entries.forEach { fps ->
                UnderlinedChipItem(
                    label = fps.label,
                    selected = recorderSettings.fps == fps,
                    locked = false,
                    modifier = Modifier.weight(1f),
                    onClick = { onUpdateRecorderSettings(recorderSettings.copy(fps = fps)) }
                )
            }
            RecorderCodec.entries.forEach { codec ->
                UnderlinedChipItem(
                    label = codec.label,
                    selected = recorderSettings.codec == codec,
                    locked = false,
                    modifier = Modifier.weight(1.25f),
                    onClick = { onUpdateRecorderSettings(recorderSettings.copy(codec = codec)) }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        // Row 3: LG-FG FPS / ORIGINAL
        Row(modifier = Modifier.fillMaxWidth()) {
            RecorderFpsSource.entries.forEach { src ->
                UnderlinedChipItem(
                    label = src.label,
                    selected = recorderSettings.fpsSource == src,
                    locked = false,
                    modifier = Modifier.weight(1f),
                    onClick = { onUpdateRecorderSettings(recorderSettings.copy(fpsSource = src)) }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        // Row 4: GAME / MIC / BOTH / MUTE
        Row(modifier = Modifier.fillMaxWidth()) {
            RecorderAudioSource.entries.forEach { audio ->
                UnderlinedChipItem(
                    label = audio.label,
                    selected = recorderSettings.audioSource == audio,
                    locked = false,
                    modifier = Modifier.weight(1f),
                    onClick = { onUpdateRecorderSettings(recorderSettings.copy(audioSource = audio)) }
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Clean gameplay (hide HUD in recording)",
                color = LightGenColors.PearlWhite,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            ObsidianToggle(
                checked = recorderSettings.cleanGameplayHideHud,
                onCheckedChange = {
                    onUpdateRecorderSettings(recorderSettings.copy(cleanGameplayHideHud = it))
                }
            )
        }

        HairlineDivider()

        SectionEyebrow(
            "REFRESH-RATE LOCK",
            if (effective.refreshRateLockHz == 0) "AUTO" else "${effective.refreshRateLockHz} Hz"
        )
        Spacer(modifier = Modifier.height(10.dp))

        val refreshChoices = listOf(0) + supportedRefreshRates.filter { it >= 60 }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            refreshChoices.take(5).forEach { hz ->
                val selected = effective.refreshRateLockHz == hz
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
        ToggleRow("Gaming Do Not Disturb", "Silence alerts while a game is active", effective.focusDnd) {
            onUpdateSettings(settings.copy(focusDnd = it))
        }
        Spacer(modifier = Modifier.height(12.dp))
        ToggleRow("Auto-Brightness Lock", "Prevent sudden screen dimming mid-match", effective.focusBrightnessLock) {
            onUpdateSettings(settings.copy(focusBrightnessLock = it))
        }
        Spacer(modifier = Modifier.height(12.dp))
        ToggleRow(
            "Mistouch Guard",
            if (fairPlayActive) "Locked off in Fair-Play Mode" else "Keep edge triggers clear of game touch zones",
            effective.mistouchGuard
        ) {
            if (!fairPlayActive) onUpdateSettings(settings.copy(mistouchGuard = it))
        }
    }
}

@Composable
private fun UnderlinedChipItem(
    label: String,
    selected: Boolean,
    locked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = !locked, onClick = onClick)
            .padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                color = when {
                    selected -> LightGenColors.PearlWhite
                    locked -> Color(0xFF474A54)
                    else -> LightGenColors.MutedText
                },
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1
            )
            if (locked) {
                Spacer(modifier = Modifier.width(3.dp))
                Icon(Icons.Outlined.Lock, contentDescription = null, tint = Color(0xFF565A64), modifier = Modifier.size(10.dp))
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 26.dp else 0.dp)
                .height(2.dp)
                .background(LightGenColors.PearlWhite)
        )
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
