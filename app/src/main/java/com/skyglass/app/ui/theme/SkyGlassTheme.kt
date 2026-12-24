package com.skyglass.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val SkyBluePrimary = Color(0xFF38BDF8)
val SkyMidnightBg = Color(0xFF0B132B)
val OledBlackBg = Color(0xFF000000)

private val SkyDarkColors = darkColorScheme(
    primary = SkyBluePrimary,
    background = SkyMidnightBg,
    surface = Color(0x331E293B),
    onPrimary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White
)

@Composable
fun SkyGlassTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SkyDarkColors,
        content = content
    )
}
