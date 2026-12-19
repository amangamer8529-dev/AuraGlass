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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amangamer.auraglass.ui.theme.LocalGlassConfig

/**
 * Apple HIG / Mornye-inspired Liquid Glass surface:
 * - Multi-stop translucent body controlled by Clear <-> Frosted clarity
 * - Specular top-left rim highlight & subtle tinted bottom refraction
 * - Soft top sheen overlay to give real liquid depth
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    elevation: Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val cfg = LocalGlassConfig.current
    val fillAlpha = 0.035f + (cfg.clarity * 0.16f)
    val rimTopAlpha = 0.34f + (cfg.clarity * 0.22f)
    val rimMidAlpha = 0.14f + (cfg.clarity * 0.08f)
    val rimBottomAlpha = 0.08f + (cfg.clarity * 0.06f)

    val fillBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = fillAlpha + 0.08f),
            Color.White.copy(alpha = fillAlpha * 0.52f),
            cfg.accent.copy(alpha = 0.045f + cfg.clarity * 0.03f)
        ),
        start = Offset(0f, 0f),
        end = Offset(900f, 900f)
    )
    val specularRim = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = rimTopAlpha),
            cfg.accent.copy(alpha = rimMidAlpha),
            Color.White.copy(alpha = rimBottomAlpha),
            cfg.secondaryAccent.copy(alpha = rimMidAlpha * 0.8f)
        ),
        start = Offset(0f, 0f),
        end = Offset(1000f, 1000f)
    )

    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Box(
        modifier = modifier
            .shadow(elevation = elevation, shape = shape, clip = false, ambientColor = cfg.accent.copy(alpha = 0.25f), spotColor = cfg.accent.copy(alpha = 0.25f))
            .clip(shape)
            .background(fillBrush)
            .border(width = 1.15.dp, brush = specularRim, shape = shape)
            .then(clickMod),
        content = content
    )
}

@Composable
fun QualityPlate(
    label: String,
    isHiRes: Boolean,
    isLossless: Boolean,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val cfg = LocalGlassConfig.current
    val tint = when {
        isHiRes -> Color(0xFFFBBF24)
        isLossless -> cfg.accent
        else -> Color.White.copy(alpha = 0.78f)
    }

    GlassCard(modifier = modifier, shape = RoundedCornerShape(50), elevation = 0.dp, onClick = onClick) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (isLossless) Icons.Rounded.GraphicEq else Icons.Rounded.HighQuality,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(label, color = tint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
fun GlassAmbientBackdrop(
    accent: Color,
    secondaryAccent: Color,
    amoled: Boolean
) {
    val base = if (amoled) Color(0xFF000000) else Color(0xFF050814)
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.34f),
                            secondaryAccent.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(240f, 160f),
                        radius = 820f
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .fillMaxWidth()
                .height(360.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            secondaryAccent.copy(alpha = 0.22f),
                            accent.copy(alpha = 0.08f),
                            base.copy(alpha = 0f)
                        ),
                        center = Offset(820f, 700f),
                        radius = 760f
                    )
                )
        )
    }
}

@Composable
fun GlassIconCircle(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    content: @Composable BoxScope.() -> Unit
) {
    GlassCard(modifier = modifier.size(size), shape = CircleShape, elevation = 6.dp, onClick = onClick, content = content)
}
