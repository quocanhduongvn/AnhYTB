package com.ytbmod.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object VancedColors {
    val Black = Color(0xFF000000)
    val Surface = Color(0xFF0F0F0F)
    val Card = Color(0xFF181818)
    val Elevated = Color(0xFF242424)
    val Divider = Color(0xFF282828)
    val Red = Color(0xFFFF0000)
    val RedSoft = Color(0xFFCC0000)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFAAAAAA)
    val TextMuted = Color(0xFF777777)
    val ChipSelected = Color(0xFFFFFFFF)
    val ChipUnselected = Color(0xFF222222)
    val LiveRed = Color(0xFFE52D27)
}

private val VancedDarkColorScheme = darkColorScheme(
    primary = VancedColors.Red,
    onPrimary = Color.White,
    secondary = Color.White,
    onSecondary = Color.Black,
    background = VancedColors.Black,
    onBackground = VancedColors.TextPrimary,
    surface = VancedColors.Surface,
    onSurface = VancedColors.TextPrimary,
    surfaceVariant = VancedColors.Card,
    onSurfaceVariant = VancedColors.TextSecondary,
    outline = VancedColors.Divider
)

@Composable
fun YtbModTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VancedDarkColorScheme,
        content = content
    )
}
