package com.example.skedaddle

import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

// ---------- Text size ----------
enum class TextSizeOption(val label: String, val scale: Float) {
    Small("Small", 0.88f),
    Normal("Normal", 1f),
    Large("Large", 1.18f)
}

// ---------- The two display settings (dark mode + text size) ----------
object AppSettings {
    var textSize by mutableStateOf(TextSizeOption.Normal)
    var darkMode by mutableStateOf(false)
}

// ---------- Colors for light and dark ----------
data class SkedColors(
    val backgroundTop: Color,
    val backgroundMid: Color,
    val backgroundBottom: Color,
    val card: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val divider: Color,
    val field: Color,
    val track: Color,
    val bottomBar: Color,
    val accentSoft: Color,
    val accentText: Color,
    val amberSoft: Color,
    val amberText: Color
)

val LightSkedColors = SkedColors(
    backgroundTop = Color(0xFFE6EEFF),
    backgroundMid = Color(0xFFF1F5FD),
    backgroundBottom = Color(0xFFF5F9FA),
    card = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF5B6472),
    border = Color(0xFFDCE5F3),
    divider = Color(0xFFE8EEF7),
    field = Color(0xFFF6F9FE),
    track = Color(0xFFE6EDF6),
    bottomBar = Color(0xFFFFFFFF),
    accentSoft = Color(0xFFE3ECFF),
    accentText = Color(0xFF1D4ED8),
    amberSoft = Color(0xFFFEF3C7),
    amberText = Color(0xFF92400E)
)

val DarkSkedColors = SkedColors(
    backgroundTop = Color(0xFF0B1220),
    backgroundMid = Color(0xFF0F172A),
    backgroundBottom = Color(0xFF111827),
    card = Color(0xFF1E293B),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    border = Color(0xFF334155),
    divider = Color(0xFF2B3A52),
    field = Color(0xFF182235),
    track = Color(0xFF0F1A2E),
    bottomBar = Color(0xFF111C2E),
    accentSoft = Color(0xFF1C2F55),
    accentText = Color(0xFF8FB2FF),
    amberSoft = Color(0xFF3A2F14),
    amberText = Color(0xFFFCD34D)
)

val LocalSkedColors = staticCompositionLocalOf { LightSkedColors }

object SkedTheme {
    val colors: SkedColors
        @Composable get() = LocalSkedColors.current
}

// ---------- Wrap the whole app in this so every screen follows the settings ----------
@Composable
fun AppSettingsProvider(content: @Composable () -> Unit) {
    val base = LocalDensity.current
    val scaled = Density(base.density, base.fontScale * AppSettings.textSize.scale)
    val colors = if (AppSettings.darkMode) DarkSkedColors else LightSkedColors

    CompositionLocalProvider(
        LocalDensity provides scaled,
        LocalSkedColors provides colors,
        LocalContentColor provides colors.textPrimary
    ) {
        content()
    }
}