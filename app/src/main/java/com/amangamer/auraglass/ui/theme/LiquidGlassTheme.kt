package com.amangamer.auraglass.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class GlassConfig(val clarity: Float = 0.55f, val amoled: Boolean = true, val accent: Color = Color(0xFF38BDF8), val secondaryAccent: Color = Color(0xFF818CF8))

val LocalGlassConfig = staticCompositionLocalOf { GlassConfig() }

@Composable
fun AuraGlassTheme(glassConfig: GlassConfig, content: @Composable () -> Unit) {
    val bg = if (glassConfig.amoled) Color(0xFF000000) else Color(0xFF070B14)
    val colorScheme = darkColorScheme(primary = glassConfig.accent, secondary = glassConfig.secondaryAccent, background = bg, surface = Color(0xFF0F172A), onPrimary = Color(0xFF00141F), onBackground = Color.White, onSurface = Color.White)
    CompositionLocalProvider(LocalGlassConfig provides glassConfig) {
        MaterialTheme(colorScheme = colorScheme, content = content)
    }
}
