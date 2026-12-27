package com.lightgen.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object LightGenColors {
    val ObsidianBg = Color(0xFF050507)
    val ObsidianSurface = Color(0xFF101114)
    val ObsidianElevated = Color(0xFF17181E)
    val ObsidianBorder = Color(0xFF23252D)
    val PearlWhite = Color(0xFFF5F5F7)
    val DarkInk = Color(0xFF0A0A0C)
    val MutedText = Color(0xFF8E929B)
    val DimText = Color(0xFF5D616B)
    val SkyIce = Color(0xFF7DD3FC)
}

private val LightGenDarkScheme = darkColorScheme(
    primary = LightGenColors.PearlWhite,
    onPrimary = LightGenColors.DarkInk,
    background = LightGenColors.ObsidianBg,
    onBackground = LightGenColors.PearlWhite,
    surface = LightGenColors.ObsidianSurface,
    onSurface = LightGenColors.PearlWhite,
    surfaceVariant = LightGenColors.ObsidianElevated,
    onSurfaceVariant = LightGenColors.MutedText,
    outline = LightGenColors.ObsidianBorder
)

@Composable
fun LightGenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightGenDarkScheme,
        content = content
    )
}
