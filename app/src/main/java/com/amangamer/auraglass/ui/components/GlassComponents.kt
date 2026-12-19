package com.amangamer.auraglass.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amangamer.auraglass.ui.theme.LocalGlassConfig

@Composable
fun GlassCard(modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(24.dp), elevation: Dp = 10.dp, onClick: (() -> Unit)? = null, content: @Composable BoxScope.() -> Unit) {
    val cfg = LocalGlassConfig.current
    val fillAlpha = 0.04f + (cfg.clarity * 0.14f)
    val fillBrush = Brush.verticalGradient(listOf(Color.White.copy(alpha = fillAlpha + 0.05f), Color.White.copy(alpha = fillAlpha * 0.65f)))
    val borderBrush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.24f + (cfg.clarity * 0.18f)), cfg.accent.copy(alpha = 0.14f), Color.White.copy(alpha = 0.06f + (cfg.clarity * 0.08f))))
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Box(modifier = modifier.shadow(elevation, shape, clip = false).clip(shape).background(fillBrush).border(1.dp, borderBrush, shape).then(clickMod), content = content)
}

@Composable
fun QualityPlate(label: String, isHiRes: Boolean, isLossless: Boolean, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val cfg = LocalGlassConfig.current
    val tint = when { isHiRes -> Color(0xFFFBBF24); isLossless -> cfg.accent; else -> Color.White.copy(alpha = 0.75f) }
    GlassCard(modifier = modifier, shape = RoundedCornerShape(50), elevation = 0.dp, onClick = onClick) {
        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(if (isLossless) Icons.Rounded.GraphicEq else Icons.Rounded.HighQuality, null, tint = tint, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
fun GlassAmbientBackdrop(accent: Color, secondaryAccent: Color, amoled: Boolean) {
    val base = if (amoled) Color(0xFF000000) else Color(0xFF050811)
    Box(modifier = Modifier.fillMaxWidth().height(540.dp).background(Brush.radialGradient(listOf(accent.copy(alpha = 0.28f), secondaryAccent.copy(alpha = 0.14f), base), radius = 900f)))
}

@Composable
fun GlassIconCircle(onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 44.dp, content: @Composable BoxScope.() -> Unit) {
    GlassCard(modifier = modifier.size(size), shape = CircleShape, elevation = 4.dp, onClick = onClick, content = content)
}
