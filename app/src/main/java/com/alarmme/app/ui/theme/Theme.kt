package com.alarmme.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AmoledBlack = Color(0xFF000000)
val DarkCharcoal = Color(0xFF111815)
val CardBorderEmerald = Color(0xFF1F3B32)
val EmeraldPrimary = Color(0xFF10B981)
val EmeraldGlow = Color(0xFF34D399)
val SoftCoralRed = Color(0xFFFF6B4A)
val TextPrimary = Color(0xFFF3FAF7)
val TextMuted = Color(0xFF8CA69C)

private val AlarmMeColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF002116),
    secondary = EmeraldGlow,
    background = AmoledBlack,
    surface = DarkCharcoal,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    error = SoftCoralRed
)

@Composable
fun AlarmMeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AlarmMeColorScheme,
        content = content
    )
}
