package com.amangamer.auraglass.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class GlassConfig(
    val clarity: Float = 0.55f,
    val amoled: Boolean = true,
    val accent: Color = Color(0xFF38BDF8),
    val secondaryAccent: Color = Color(0xFF818CF8)
)

@Immutable
data class GlassAccentPreset(val name: String, val accent: Color, val secondary: Color)

object GlassThemeController {
    val presets = listOf(
        GlassAccentPreset("Ice Cyan", Color(0xFF38BDF8), Color(0xFF818CF8)),
        GlassAccentPreset("Nebula Violet", Color(0xFFA78BFA), Color(0xFFF472B6)),
        GlassAccentPreset("Crimson Rose", Color(0xFFFB7185), Color(0xFFF97316)),
        GlassAccentPreset("Neon Emerald", Color(0xFF34D399), Color(0xFF22D3EE)),
        GlassAccentPreset("Sunset Gold", Color(0xFFFBBF24), Color(0xFFFB7185))
    )
    var selectedIndex by mutableIntStateOf(0)
}

val LocalGlassConfig = staticCompositionLocalOf { GlassConfig() }

@Composable
fun AuraGlassTheme(glassConfig: GlassConfig, content: @Composable () -> Unit) {
    val preset = GlassThemeController.presets[GlassThemeController.selectedIndex.coerceIn(0, GlassThemeController.presets.lastIndex)]
    val effective = glassConfig.copy(accent = preset.accent, secondaryAccent = preset.secondary)
    val bg = if (effective.amoled) Color(0xFF000000) else Color(0xFF070B14)
    val colorScheme = darkColorScheme(
        primary = effective.accent,
        secondary = effective.secondaryAccent,
        background = bg,
        surface = Color(0xFF0F172A),
        onPrimary = Color(0xFF00141F),
        onBackground = Color.White,
        onSurface = Color.White
    )
    CompositionLocalProvider(LocalGlassConfig provides effective) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
