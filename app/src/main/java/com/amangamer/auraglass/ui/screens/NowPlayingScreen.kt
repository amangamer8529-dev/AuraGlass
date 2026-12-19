package com.amangamer.auraglass.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.amangamer.auraglass.player.PlayerUiState
import com.amangamer.auraglass.ui.components.GlassCard
import com.amangamer.auraglass.ui.components.GlassIconCircle
import com.amangamer.auraglass.ui.components.QualityPlate
import com.amangamer.auraglass.ui.theme.LocalGlassConfig

@Composable
fun NowPlayingScreen(
    state: PlayerUiState,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleEq: (Boolean) -> Unit,
    onSetEqBand: (Int, Short) -> Unit,
    onSetBassBoost: (Short) -> Unit
) {
    val cfg = LocalGlassConfig.current
    val track = state.currentTrack ?: return
    var showQualityInfo by remember { mutableStateOf(false) }
    var showEqDialog by remember { mutableStateOf(false) }

    val coverScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.90f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "coverScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(cfg.accent.copy(alpha = 0.38f), cfg.secondaryAccent.copy(alpha = 0.22f), if (cfg.amoled) Color.Black else Color(0xFF060A14))))
            .padding(horizontal = 24.dp, vertical = 48.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                GlassIconCircle(onClick = onDismiss) { Icon(Icons.Rounded.KeyboardArrowDown, "Close", tint = Color.White, modifier = Modifier.align(Alignment.Center)) }
                Text("NOW PLAYING", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.6.sp)
                GlassIconCircle(onClick = { showEqDialog = true }) { Icon(Icons.Rounded.Tune, "Equalizer", tint = if (state.eqEnabled) cfg.accent else Color.White, modifier = Modifier.size(20.dp).align(Alignment.Center)) }
            }
            Spacer(Modifier.height(28.dp))
            GlassCard(modifier = Modifier.fillMaxWidth().aspectRatio(1f).scale(coverScale), shape = RoundedCornerShape(30.dp), elevation = 20.dp) {
                if (track.artworkUri != null) AsyncImage(model = track.artworkUri, contentDescription = track.album, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(30.dp)))
                else Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(96.dp)) }
            }
            Spacer(Modifier.height(28.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(track.title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                Text("${track.artist} — ${track.album}", color = Color.White.copy(alpha = 0.7f), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(14.dp))
            QualityPlate("${track.qualityBadge} • ${track.formatLabel}", track.isHiRes, track.isLossless, onClick = { showQualityInfo = true })
            Spacer(Modifier.height(16.dp))
            val duration = state.durationMs.coerceAtLeast(1L)
            val progress = (state.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            Slider(value = progress, onValueChange = { onSeek((it * duration).toLong()) }, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = cfg.accent, inactiveTrackColor = Color.White.copy(alpha = 0.22f)))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatMs(state.positionMs), color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                Text(formatMs(state.durationMs), color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
            }
            Spacer(Modifier.height(18.dp))
            GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(50), elevation = 12.dp) {
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    GlassIconCircle(onClick = onToggleShuffle, size = 40.dp) { Icon(Icons.Rounded.Shuffle, "Shuffle", tint = if (state.shuffleEnabled) cfg.accent else Color.White.copy(alpha = 0.7f), modifier = Modifier.size(20.dp).align(Alignment.Center)) }
                    GlassIconCircle(onClick = onPrevious, size = 48.dp) { Icon(Icons.Rounded.SkipPrevious, "Previous", tint = Color.White, modifier = Modifier.size(28.dp).align(Alignment.Center)) }
                    GlassCard(modifier = Modifier.size(68.dp), shape = CircleShape, onClick = onTogglePlayPause) {
                        Box(modifier = Modifier.fillMaxSize().background(cfg.accent.copy(alpha = 0.9f)), contentAlignment = Alignment.Center) {
                            Icon(if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Play/Pause", tint = Color(0xFF00141F), modifier = Modifier.size(36.dp))
                        }
                    }
                    GlassIconCircle(onClick = onNext, size = 48.dp) { Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(28.dp).align(Alignment.Center)) }
                    GlassIconCircle(onClick = onCycleRepeat, size = 40.dp) {
                        Icon(if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, "Repeat", tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) cfg.accent else Color.White.copy(alpha = 0.7f), modifier = Modifier.size(20.dp).align(Alignment.Center))
                    }
                }
            }
        }
    }

    if (showQualityInfo) {
        AlertDialog(
            onDismissRequest = { showQualityInfo = false },
            containerColor = Color(0xFF101726),
            title = { Text("Audio Quality Details", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(track.qualityDetail, color = cfg.accent, fontWeight = FontWeight.SemiBold)
                    Text("Tier: ${track.qualityBadge}", color = Color.White.copy(alpha = 0.85f))
                    Text("MIME: ${track.mimeType}", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                    Text("File size: ${String.format("%.2f MB", track.sizeBytes / (1024.0 * 1024.0))}", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                }
            },
            confirmButton = { TextButton(onClick = { showQualityInfo = false }) { Text("Close", color = cfg.accent) } }
        )
    }

    if (showEqDialog) {
        AlertDialog(
            onDismissRequest = { showEqDialog = false },
            containerColor = Color(0xFF101726),
            title = { Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("Equalizer & Bass", color = Color.White); Switch(checked = state.eqEnabled, onCheckedChange = onToggleEq) } },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val (minMb, maxMb) = state.eqBandRange
                    if (state.eqBands.isEmpty()) Text("Start playback to initialize device audio equalizer bands.", color = Color.White.copy(alpha = 0.7f))
                    else state.eqBands.forEachIndexed { idx, (label, level) ->
                        Text("$label (${level / 100} dB)", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                        Slider(value = level.toFloat(), valueRange = minMb.toFloat()..maxMb.toFloat(), onValueChange = { onSetEqBand(idx, it.toInt().toShort()) }, enabled = state.eqEnabled)
                    }
                    Text("Bass Boost (${state.bassBoostStrength / 10}%)", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                    Slider(value = state.bassBoostStrength.toFloat(), valueRange = 0f..1000f, onValueChange = { onSetBassBoost(it.toInt().toShort()) }, enabled = state.eqEnabled)
                }
            },
            confirmButton = { TextButton(onClick = { showEqDialog = false }) { Text("Done", color = cfg.accent) } }
        )
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return String.format("%d:%02d", totalSec / 60L, totalSec % 60L)
}
