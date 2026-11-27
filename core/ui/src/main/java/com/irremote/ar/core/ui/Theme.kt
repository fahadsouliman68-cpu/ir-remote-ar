package com.irremote.ar.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

val AppBackground = Color(0xFF0B0E14)
val AppBackgroundAlt = Color(0xFF101521)
val AppSurface = Color(0xFF141A28)
val AppSurfaceHigh = Color(0xFF1C2333)
val AppPrimary = Color(0xFF6C8CFF)
val AppSecondary = Color(0xFF23C6E8)
val AppAccent = Color(0xFFFFB020)
val AppText = Color(0xFFE9EDF7)
val AppTextMuted = Color(0xFF9AA5BC)

private val DarkScheme = darkColorScheme(
    primary = AppPrimary,
    onPrimary = Color(0xFF0A1020),
    primaryContainer = Color(0xFF24345F),
    onPrimaryContainer = AppText,
    secondary = AppSecondary,
    onSecondary = Color(0xFF04212B),
    tertiary = AppAccent,
    background = AppBackground,
    onBackground = AppText,
    surface = AppSurface,
    onSurface = AppText,
    surfaceVariant = AppSurfaceHigh,
    onSurfaceVariant = AppTextMuted,
    outline = Color(0xFF2C3548),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF2A0505),
)

@Composable
fun IrRemoteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        typography = Typography(),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(AppBackgroundAlt, AppBackground, Color(0xFF080A10)),
                        )
                    )
            ) {
                content()
            }
        }
    }
}
