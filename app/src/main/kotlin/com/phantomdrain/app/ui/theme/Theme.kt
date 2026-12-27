package com.phantomdrain.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val SlateBg = Color(0xFF0B1018)
val SlateSurface = Color(0xFF141C27)
val SlateSurfaceVariant = Color(0xFF1E293B)
val CyanAccent = Color(0xFF22D3EE)
val EmeraldOk = Color(0xFF34D399)
val AmberWarn = Color(0xFFFBBF24)
val CrimsonAlert = Color(0xFFF87171)
val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)

private val PhantomDarkColorScheme = darkColorScheme(
    primary = CyanAccent,
    onPrimary = Color(0xFF042F2E),
    secondary = EmeraldOk,
    background = SlateBg,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    error = CrimsonAlert,
    onError = Color(0xFF450A0A)
)

@Composable
fun PhantomDrainTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PhantomDarkColorScheme,
        content = content
    )
}
