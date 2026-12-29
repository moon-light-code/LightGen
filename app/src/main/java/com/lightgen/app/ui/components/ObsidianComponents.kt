package com.lightgen.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightgen.app.R
import com.lightgen.app.data.BridgeStatus
import com.lightgen.app.data.HudLayout
import com.lightgen.app.data.MainTab
import com.lightgen.app.data.MetricsSettings
import com.lightgen.app.data.TelemetrySnapshot
import com.lightgen.app.ui.theme.LightGenColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LightGenTopBar(
    bridgeStatus: BridgeStatus,
    onOpenGuide: () -> Unit,
    onOpenSettings: () -> Unit,
    onClickStatus: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = R.drawable.lightgen_mark),
            contentDescription = "LightGen",
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(7.dp))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "LightGen",
            color = LightGenColors.PearlWhite,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.weight(1f))
        IconButton(onClick = onOpenGuide, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.Outlined.HelpOutline,
                contentDescription = "How LightGen Works",
                tint = LightGenColors.PearlWhite,
                modifier = Modifier.size(20.dp)
            )
        }
        IconButton(onClick = onOpenSettings, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.Outlined.Tune,
                contentDescription = "Settings",
                tint = LightGenColors.PearlWhite,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClickStatus)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val dotColor = when (bridgeStatus) {
                BridgeStatus.ACTIVE -> LightGenColors.PearlWhite
                BridgeStatus.STANDBY -> LightGenColors.SkyIce
                BridgeStatus.SETUP_REQUIRED -> Color(0xFF9CA3AF)
            }
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = bridgeStatus.label,
                color = LightGenColors.MutedText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun LightGenBottomDock(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(Color(0xEB131418))
            .border(1.dp, Color(0xFF2B2D36), RoundedCornerShape(32.dp))
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MainTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val tint = if (selected) LightGenColors.PearlWhite else Color(0xFF6B6F79)
            val icon = when (tab) {
                MainTab.ENGINE -> Icons.Outlined.Bolt
                MainTab.BOOSTER -> Icons.Outlined.Speed
                MainTab.METRICS -> Icons.Outlined.MonitorHeart
                MainTab.GAMES -> Icons.Outlined.GridView
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onSelectTab(tab) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = tab.label,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = tab.label,
                    color = tint,
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                )
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .width(if (selected) 16.dp else 0.dp)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(LightGenColors.PearlWhite)
                )
            }
        }
    }
}

@Composable
fun PearlButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(LightGenColors.PearlWhite)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = LightGenColors.DarkInk,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun ObsidianToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .width(46.dp)
            .height(26.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(if (checked) LightGenColors.PearlWhite else Color(0xFF42454E))
            .clickable { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(if (checked) LightGenColors.DarkInk else Color(0xFFB5B8C0))
        )
    }
}

@Composable
fun SectionEyebrow(text: String, rightText: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            color = Color(0xFF818590),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.5.sp
        )
        if (rightText != null) {
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = rightText,
                color = LightGenColors.PearlWhite,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun HairlineDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 16.dp),
        thickness = 1.dp,
        color = Color(0xFF1B1C22)
    )
}

@Composable
fun ApertureHeroDisc(
    armed: Boolean,
    multiplierFactor: Float,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "aperture")
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (armed) (4200 / multiplierFactor.coerceAtLeast(1f)).toInt() else 14000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit"
    )

    Canvas(modifier = modifier.size(width = 230.dp, height = 104.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f + 6.dp.toPx()
        val rx = 82.dp.toPx()
        val ry = 28.dp.toPx()

        drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFD2D5DC), Color(0xFF474A54), Color(0xFF18191F))
            ),
            topLeft = Offset(cx - rx, cy - ry + 6.dp.toPx()),
            size = Size(rx * 2f, ry * 2f)
        )
        drawOval(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF23252C), Color(0xFF0A0B0E), Color(0xFF1B1D23))
            ),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f)
        )
        drawOval(
            color = Color(0x66FFFFFF),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = 1.4.dp.toPx())
        )
        listOf(0.76f, 0.52f, 0.28f).forEach { f ->
            drawOval(
                color = Color(0x30FFFFFF),
                topLeft = Offset(cx - rx * f, cy - ry * f),
                size = Size(rx * 2f * f, ry * 2f * f),
                style = Stroke(width = 0.9.dp.toPx())
            )
        }
        val orbitRx = rx * 1.12f
        val orbitRy = ry * 1.38f
        drawOval(
            color = Color(if (armed) 0x557DD3FC else 0x33FFFFFF),
            topLeft = Offset(cx - orbitRx, cy - orbitRy - 2.dp.toPx()),
            size = Size(orbitRx * 2f, orbitRy * 2f),
            style = Stroke(width = 1.dp.toPx())
        )
        val rad1 = (orbitAngle * PI / 180.0)
        val rad2 = ((orbitAngle + 150f) * PI / 180.0)
        val p1 = Offset(
            (cx + orbitRx * cos(rad1)).toFloat(),
            (cy - 2.dp.toPx() + orbitRy * sin(rad1)).toFloat()
        )
        val p2 = Offset(
            (cx + orbitRx * cos(rad2)).toFloat(),
            (cy - 2.dp.toPx() + orbitRy * sin(rad2)).toFloat()
        )
        drawCircle(color = if (armed) LightGenColors.SkyIce else LightGenColors.PearlWhite, radius = 3.2.dp.toPx(), center = p1)
        drawCircle(color = LightGenColors.PearlWhite, radius = 2.6.dp.toPx(), center = p2)
    }
}

@Composable
fun BoosterReactorDial(
    freeGb: Float,
    usedPct: Int,
    activeApps: Int,
    isBoosting: Boolean
) {
    val transition = rememberInfiniteTransition(label = "boostDial")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isBoosting) 900 else 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dialSpin"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(224.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(214.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = size.minDimension / 2f - 6.dp.toPx()

            val ticks = 60
            for (i in 0 until ticks) {
                val angle = (i * 6f) * PI / 180.0
                val inner = if (i % 5 == 0) outerR - 8.dp.toPx() else outerR - 4.dp.toPx()
                drawLine(
                    color = if (i % 5 == 0) Color(0xFF42454E) else Color(0xFF23252C),
                    start = Offset((cx + inner * cos(angle)).toFloat(), (cy + inner * sin(angle)).toFloat()),
                    end = Offset((cx + outerR * cos(angle)).toFloat(), (cy + outerR * sin(angle)).toFloat()),
                    strokeWidth = 1.1.dp.toPx()
                )
            }

            val trackR = outerR - 18.dp.toPx()
            drawCircle(
                color = Color(0xFF1F2128),
                radius = trackR,
                center = Offset(cx, cy),
                style = Stroke(width = 3.dp.toPx())
            )

            val sweep = ((100 - usedPct).coerceIn(12, 95) / 100f) * 300f
            val startAngle = if (isBoosting) spin else 125f
            drawArc(
                color = LightGenColors.PearlWhite,
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(cx - trackR, cy - trackR),
                size = Size(trackR * 2f, trackR * 2f),
                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
            )

            val endRad = ((startAngle + sweep) * PI / 180.0)
            drawCircle(
                color = LightGenColors.PearlWhite,
                radius = 4.5.dp.toPx(),
                center = Offset((cx + trackR * cos(endRad)).toFloat(), (cy + trackR * sin(endRad)).toFloat())
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = String.format("%.1f", freeGb),
                    color = LightGenColors.PearlWhite,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "GB free",
                    color = LightGenColors.MutedText,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            Text(
                text = "$usedPct% used \u00B7 $activeApps apps active",
                color = LightGenColors.DimText,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun LiveMetricsPreviewBox(
    settings: MetricsSettings,
    telemetry: TelemetrySnapshot
) {
    val accent = Color(settings.accent.colorHex)
    val displayAccent = if (settings.accent.name == "OBSIDIAN") LightGenColors.PearlWhite else accent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(144.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0A0B0E))
            .border(1.dp, Color(0xFF1F2129), RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val step = 24.dp.toPx()
            var x = step
            while (x < size.width) {
                drawLine(Color(0x0DFFFFFF), Offset(x, 0f), Offset(x, size.height), 1f)
                x += step
            }
            var y = step
            while (y < size.height) {
                drawLine(Color(0x0DFFFFFF), Offset(0f, y), Offset(size.width, y), 1f)
                y += step
            }
        }

        val items = buildList {
            if (settings.showFps) add("FPS" to if (telemetry.fps > 0) "${telemetry.fps}" else "120")
            if (settings.showAvg) add("AVG" to if (telemetry.avgFps > 0) "${telemetry.avgFps}" else "118")
            if (settings.showOnePercentLow) add("1%L" to if (telemetry.onePercentLow > 0) "${telemetry.onePercentLow}" else "96")
            if (settings.showCpu) add("CPU" to "${telemetry.cpuPct}%")
            if (settings.showRam) add("RAM" to String.format("%.1f/%.0fG", telemetry.ramUsedGb, telemetry.ramTotalGb))
            if (settings.showGpu) add("GPU" to if (telemetry.gpuPct > 0) "${telemetry.gpuPct}%" else "--")
            if (settings.showTemp) add("TMP" to "${telemetry.tempC}\u00B0")
            if (settings.showPower) add("PWR" to String.format("%.1fW", telemetry.powerW))
            if (settings.showPing) add("PNG" to if (telemetry.pingMs > 0) "${telemetry.pingMs}ms" else "--")
        }

        val hazeAlpha = (0.28f + settings.backdropHazePct / 160f).coerceIn(0.28f, 0.92f)
        Column(
            modifier = Modifier
                .padding(horizontal = 14.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF14151B).copy(alpha = hazeAlpha))
                .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (settings.layout == HudLayout.PILL) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.take(6).forEach { (k, v) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(k, color = LightGenColors.MutedText, fontSize = 10.sp)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(v, color = displayAccent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            row.forEach { (k, v) ->
                                Row {
                                    Text(k, color = LightGenColors.MutedText, fontSize = 10.sp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(v, color = displayAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            if (settings.showGraph) {
                Spacer(modifier = Modifier.height(8.dp))
                Canvas(
                    modifier = Modifier
                        .width(150.dp)
                        .height(14.dp)
                ) {
                    val pts = telemetry.frameTimesMs
                    if (pts.size >= 2) {
                        val minV = (pts.minOrNull() ?: 4f) - 2f
                        val maxV = ((pts.maxOrNull() ?: 16f) + 2f).coerceAtLeast(minV + 4f)
                        val p = Path()
                        val dx = size.width / (pts.size - 1)
                        pts.forEachIndexed { i, v ->
                            val x = i * dx
                            val norm = ((v - minV) / (maxV - minV)).coerceIn(0f, 1f)
                            val y = size.height - norm * size.height
                            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                        }
                        drawPath(p, color = displayAccent, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
            }
        }
    }
}

@Composable
fun SeasonalSnowOverlay() {
    val transition = rememberInfiniteTransition(label = "snow")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "snowDrift"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        // Subtle frost top rim
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0x16FFFFFF), Color.Transparent),
                startY = 0f,
                endY = 90.dp.toPx()
            ),
            size = Size(size.width, 90.dp.toPx())
        )
        // Subtle drifting snow dust particles
        val count = 18
        for (i in 0 until count) {
            val seedX = ((i * 197 + 43) % 100) / 100f
            val speedY = ((i % 4) + 1) * 0.25f + 0.5f
            val yFrac = (phase * speedY + (i * 0.13f)) % 1f
            val x = seedX * size.width + (sin(yFrac * PI * 4.0 + i).toFloat() * 14.dp.toPx())
            val y = yFrac * size.height
            val radius = (1.2f + (i % 3) * 0.65f).dp.toPx()
            drawCircle(
                color = Color(0x38F5F5F7),
                radius = radius,
                center = Offset(x.coerceIn(0f, size.width), y)
            )
        }
    }
}

@Composable
fun BootSplashOverlay(onSkip: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LightGenColors.ObsidianBg)
            .clickable(onClick = onSkip),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(id = R.drawable.lightgen_mark),
                contentDescription = "LightGen",
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(18.dp))
            )
            Spacer(modifier = Modifier.height(18.dp))
            ApertureHeroDisc(armed = true, multiplierFactor = 2.5f)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "LightGen",
                color = LightGenColors.PearlWhite,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "v1.0.0 \u00B7 OPTICAL SYNTHESIS",
                color = LightGenColors.MutedText,
                fontSize = 11.sp,
                letterSpacing = 2.sp
            )
        }
    }
}
