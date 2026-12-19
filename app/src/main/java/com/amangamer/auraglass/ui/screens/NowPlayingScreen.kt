package com.amangamer.auraglass.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.amangamer.auraglass.player.LyricLine
import com.amangamer.auraglass.player.MusicTrack
import com.amangamer.auraglass.player.PlayerUiState
import com.amangamer.auraglass.ui.components.GlassCard
import com.amangamer.auraglass.ui.components.GlassIconCircle
import com.amangamer.auraglass.ui.components.QualityPlate
import com.amangamer.auraglass.ui.theme.LocalGlassConfig

@Composable
fun NowPlayingScreen(
    state: PlayerUiState,
    lyrics: List<LyricLine>,
    isFavorite: Boolean,
    coverScaleSetting: Float,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDownloadCurrent: () -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onToggleEq: (Boolean) -> Unit,
    onSetEqBand: (Int, Short) -> Unit,
    onSetBassBoost: (Short) -> Unit
) {
    val cfg = LocalGlassConfig.current
    val track = state.currentTrack ?: return
    var showQualityInfo by remember { mutableStateOf(false) }
    var showEqDialog by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }

    val coverScale by animateFloatAsState(
        targetValue = if (state.isPlaying) coverScaleSetting else (coverScaleSetting - 0.08f).coerceAtLeast(0.75f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "coverScale"
    )

    val activeLyricIndex = remember(lyrics, state.positionMs) {
        lyrics.indexOfLast { it.timeMs <= state.positionMs }.coerceAtLeast(0)
    }
    val lyricsListState = rememberLazyListState()
    LaunchedEffect(activeLyricIndex, showLyrics) {
        if (showLyrics && lyrics.isNotEmpty()) {
            runCatching { lyricsListState.animateScrollToItem((activeLyricIndex - 1).coerceAtLeast(0)) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        cfg.accent.copy(alpha = 0.44f),
                        cfg.secondaryAccent.copy(alpha = 0.24f),
                        if (cfg.amoled) Color.Black else Color(0xFF060A14)
                    )
                )
            )
            .padding(horizontal = 22.dp, vertical = 46.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassIconCircle(onClick = onDismiss) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Close", tint = Color.White, modifier = Modifier.align(Alignment.Center))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("NOW PLAYING", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                    Text(track.album, color = cfg.accent, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                GlassIconCircle(onClick = { showEqDialog = true }) {
                    Icon(Icons.Rounded.Tune, "Equalizer", tint = if (state.eqEnabled) cfg.accent else Color.White, modifier = Modifier.size(20.dp).align(Alignment.Center))
                }
            }

            Spacer(Modifier.height(20.dp))

            // Cover Art OR Synced Lyrics Card
            if (showLyrics) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    shape = RoundedCornerShape(28.dp),
                    elevation = 16.dp
                ) {
                    if (lyrics.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "Searching synced lyrics via LRCLIB...\nNo synced lines found for this track yet.",
                                color = Color.White.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center,
                                fontSize = 14.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            state = lyricsListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            itemsIndexed(lyrics) { idx, line ->
                                val isCurrent = idx == activeLyricIndex
                                Text(
                                    text = line.text,
                                    color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.42f),
                                    fontSize = if (isCurrent) 21.sp else 16.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSeek(line.timeMs) }
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f).scale(coverScale),
                        shape = RoundedCornerShape(30.dp),
                        elevation = 22.dp
                    ) {
                        if (track.artworkUri != null) {
                            AsyncImage(
                                model = track.artworkUri,
                                contentDescription = track.album,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(30.dp))
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(96.dp))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Track Info + Favorite + Download
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(track.artist, color = Color.White.copy(alpha = 0.72f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                GlassIconCircle(onClick = onToggleFavorite, size = 40.dp) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) Color(0xFFFB7185) else Color.White,
                        modifier = Modifier.size(20.dp).align(Alignment.Center)
                    )
                }
                Spacer(Modifier.width(8.dp))
                GlassIconCircle(onClick = onDownloadCurrent, size = 40.dp) {
                    Icon(Icons.Rounded.Download, "Download", tint = cfg.accent, modifier = Modifier.size(20.dp).align(Alignment.Center))
                }
            }

            Spacer(Modifier.height(10.dp))

            // Lossless / Hi-Res Quality Plate
            QualityPlate(
                label = "${track.qualityBadge} • ${track.formatLabel}",
                isHiRes = track.isHiRes,
                isLossless = track.isLossless,
                onClick = { showQualityInfo = true }
            )

            Spacer(Modifier.height(10.dp))

            val duration = state.durationMs.coerceAtLeast(1L)
            val progress = (state.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            Slider(
                value = progress,
                onValueChange = { onSeek((it * duration).toLong()) },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = cfg.accent,
                    inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                )
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatMs(state.positionMs), color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                Text(formatMs(state.durationMs), color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
            }

            Spacer(Modifier.height(12.dp))

            // Floating Liquid Glass Transport Capsule
            GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(50), elevation = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconCircle(onClick = onToggleShuffle, size = 40.dp) {
                        Icon(Icons.Rounded.Shuffle, "Shuffle", tint = if (state.shuffleEnabled) cfg.accent else Color.White.copy(alpha = 0.7f), modifier = Modifier.size(20.dp).align(Alignment.Center))
                    }
                    GlassIconCircle(onClick = onPrevious, size = 48.dp) {
                        Icon(Icons.Rounded.SkipPrevious, "Previous", tint = Color.White, modifier = Modifier.size(28.dp).align(Alignment.Center))
                    }
                    GlassCard(modifier = Modifier.size(64.dp), shape = CircleShape, onClick = onTogglePlayPause) {
                        Box(modifier = Modifier.fillMaxSize().background(cfg.accent.copy(alpha = 0.92f)), contentAlignment = Alignment.Center) {
                            Icon(if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Play/Pause", tint = Color(0xFF00141F), modifier = Modifier.size(34.dp))
                        }
                    }
                    GlassIconCircle(onClick = onNext, size = 48.dp) {
                        Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(28.dp).align(Alignment.Center))
                    }
                    GlassIconCircle(onClick = onCycleRepeat, size = 40.dp) {
                        Icon(if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, "Repeat", tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) cfg.accent else Color.White.copy(alpha = 0.7f), modifier = Modifier.size(20.dp).align(Alignment.Center))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Bottom Action Pills: Lyrics • Up Next Queue • Audio Specs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                GlassCard(shape = RoundedCornerShape(50), elevation = 0.dp, onClick = { showLyrics = !showLyrics }) {
                    Row(
                        modifier = Modifier
                            .background(if (showLyrics) cfg.accent.copy(alpha = 0.25f) else Color.Transparent)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Lyrics, null, tint = if (showLyrics) cfg.accent else Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Lyrics", color = if (showLyrics) cfg.accent else Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                GlassCard(shape = RoundedCornerShape(50), elevation = 0.dp, onClick = { showQueueDialog = true }) {
                    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.QueueMusic, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Up Next (${state.queue.size})", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
                    if (track.sizeBytes > 0L) {
                        Text("File size: ${String.format("%.2f MB", track.sizeBytes / (1024.0 * 1024.0))}", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showQualityInfo = false }) { Text("Close", color = cfg.accent) } }
        )
    }

    if (showQueueDialog) {
        AlertDialog(
            onDismissRequest = { showQueueDialog = false },
            containerColor = Color(0xFF101726),
            title = { Text("Up Next (${state.queue.size})", color = Color.White) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(state.queue) { idx, qTrack ->
                        val active = idx == state.currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) cfg.accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f))
                                .clickable {
                                    onJumpToQueueIndex(idx)
                                    showQueueDialog = false
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(qTrack.title, color = if (active) cfg.accent else Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(qTrack.artist, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showQueueDialog = false }) { Text("Close", color = cfg.accent) } }
        )
    }

    if (showEqDialog) {
        AlertDialog(
            onDismissRequest = { showEqDialog = false },
            containerColor = Color(0xFF101726),
            title = {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Equalizer & Bass", color = Color.White)
                    Switch(checked = state.eqEnabled, onCheckedChange = onToggleEq)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val (minMb, maxMb) = state.eqBandRange
                    if (state.eqBands.isEmpty()) {
                        Text("Start playback to initialize device audio equalizer bands.", color = Color.White.copy(alpha = 0.7f))
                    } else {
                        state.eqBands.forEachIndexed { idx, (label, level) ->
                            Text("$label (${level / 100} dB)", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                            Slider(value = level.toFloat(), valueRange = minMb.toFloat()..maxMb.toFloat(), onValueChange = { onSetEqBand(idx, it.toInt().toShort()) }, enabled = state.eqEnabled)
                        }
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
