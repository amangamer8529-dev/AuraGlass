package com.amangamer.auraglass.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.amangamer.auraglass.player.MusicTrack
import com.amangamer.auraglass.ui.components.GlassCard
import com.amangamer.auraglass.ui.components.GlassIconCircle
import com.amangamer.auraglass.ui.components.QualityPlate
import com.amangamer.auraglass.ui.theme.LocalGlassConfig

@Composable
fun LibraryHomeScreen(
    title: String,
    tracks: List<MusicTrack>,
    currentTrackId: String?,
    hasAudioPermission: Boolean,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onPlayTrack: (List<MusicTrack>, Int) -> Unit,
    onShuffleAll: () -> Unit
) {
    val cfg = LocalGlassConfig.current
    var query by remember { mutableStateOf("") }
    var onlyLossless by remember { mutableStateOf(false) }

    val filtered = remember(tracks, query, onlyLossless) {
        tracks.filter { t ->
            val matchesLossless = !onlyLossless || t.isLossless
            val q = query.trim()
            val matchesQuery = q.isEmpty() || t.title.contains(q, true) || t.artist.contains(q, true) || t.album.contains(q, true)
            matchesLossless && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 52.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(title, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text("${tracks.size} tracks • ${tracks.count { it.isLossless }} lossless", color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassIconCircle(onClick = onShuffleAll) { Icon(Icons.Rounded.Shuffle, "Shuffle", tint = cfg.accent, modifier = Modifier.size(20.dp).align(Alignment.Center)) }
                    GlassIconCircle(onClick = onRescan) { Icon(Icons.Rounded.Refresh, "Rescan", tint = Color.White, modifier = Modifier.size(20.dp).align(Alignment.Center)) }
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search songs, artists, albums", color = Color.White.copy(alpha = 0.5f)) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = cfg.accent) },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White.copy(alpha = 0.08f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                    focusedBorderColor = cfg.accent.copy(alpha = 0.6f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterGlassPill("All (${tracks.size})", !onlyLossless) { onlyLossless = false }
                FilterGlassPill("Lossless / Hi-Res (${tracks.count { it.isLossless }})", onlyLossless) { onlyLossless = true }
            }
        }
        if (!hasAudioPermission) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onRequestPermission) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Grant Audio Library Access", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Spacer(Modifier.height(6.dp))
                        Text("Tap here to let AuraGlass scan your FLAC, ALAC, WAV, Opus, AAC, and MP3 files.", color = Color.White.copy(alpha = 0.72f), fontSize = 13.sp)
                    }
                }
            }
        } else if (filtered.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(28.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.MusicNote, null, tint = cfg.accent, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("No matching music found", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Add audio files to your phone's Music folder and tap refresh.", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                    }
                }
            }
        } else {
            itemsIndexed(filtered, key = { _, t -> t.id }) { index, track ->
                TrackGlassRow(track = track, isActive = track.id == currentTrackId, onClick = { onPlayTrack(filtered, index) })
            }
        }
    }
}

@Composable
private fun FilterGlassPill(text: String, selected: Boolean, onClick: () -> Unit) {
    val cfg = LocalGlassConfig.current
    GlassCard(shape = RoundedCornerShape(50), elevation = 0.dp, onClick = onClick) {
        Box(modifier = Modifier.background(if (selected) cfg.accent.copy(alpha = 0.25f) else Color.Transparent).padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text(text, color = if (selected) cfg.accent else Color.White.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}

@Composable
fun TrackGlassRow(track: MusicTrack, isActive: Boolean, onClick: () -> Unit) {
    val cfg = LocalGlassConfig.current
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), elevation = 2.dp, onClick = onClick) {
        Row(modifier = Modifier.fillMaxWidth().background(if (isActive) cfg.accent.copy(alpha = 0.14f) else Color.Transparent).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
                if (track.artworkUri != null) AsyncImage(model = track.artworkUri, contentDescription = track.album, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.6f))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, color = if (isActive) cfg.accent else Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${track.artist} • ${track.album}", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            QualityPlate(track.formatLabel, track.isHiRes, track.isLossless)
        }
    }
}
