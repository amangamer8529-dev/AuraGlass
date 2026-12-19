package com.amangamer.auraglass.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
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
import com.amangamer.auraglass.data.UserPlaylist
import com.amangamer.auraglass.player.MusicTrack
import com.amangamer.auraglass.ui.components.GlassCard
import com.amangamer.auraglass.ui.components.GlassIconCircle
import com.amangamer.auraglass.ui.components.QualityPlate
import com.amangamer.auraglass.ui.theme.LocalGlassConfig

private enum class LibrarySegment(val label: String) {
    SONGS("Songs"),
    DOWNLOADS("Downloads"),
    FAVORITES("Favorites"),
    PLAYLISTS("Playlists")
}

@Composable
fun LibraryHomeScreen(
    title: String,
    localTracks: List<MusicTrack>,
    downloadedTracks: List<MusicTrack>,
    favoriteIds: Set<String>,
    playlists: List<UserPlaylist>,
    currentTrackId: String?,
    hasAudioPermission: Boolean,
    permissionAlreadyAsked: Boolean,
    onRequestPermissionOnce: () -> Unit,
    onRescan: () -> Unit,
    onPlayTrack: (List<MusicTrack>, Int) -> Unit,
    onShuffleAll: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit
) {
    val cfg = LocalGlassConfig.current
    var query by remember { mutableStateOf("") }
    var segment by remember { mutableStateOf(LibrarySegment.SONGS) }
    var onlyLossless by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    val allMerged = remember(localTracks, downloadedTracks) {
        (downloadedTracks + localTracks).distinctBy { it.id }
    }

    val activeList = remember(segment, allMerged, downloadedTracks, favoriteIds, query, onlyLossless) {
        val base = when (segment) {
            LibrarySegment.SONGS -> allMerged
            LibrarySegment.DOWNLOADS -> downloadedTracks
            LibrarySegment.FAVORITES -> allMerged.filter { it.id in favoriteIds }
            LibrarySegment.PLAYLISTS -> emptyList()
        }
        base.filter { t ->
            val okLossless = !onlyLossless || t.isLossless
            val q = query.trim()
            val okQ = q.isEmpty() || t.title.contains(q, true) || t.artist.contains(q, true) || t.album.contains(q, true)
            okLossless && okQ
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 52.dp, bottom = 190.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(title, color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text("${allMerged.size} songs • ${allMerged.count { it.isLossless }} lossless • ${downloadedTracks.size} downloads", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassIconCircle(onClick = onShuffleAll) { Icon(Icons.Rounded.Shuffle, "Shuffle", tint = cfg.accent, modifier = Modifier.size(20.dp).align(Alignment.Center)) }
                    GlassIconCircle(onClick = onRescan) { Icon(Icons.Rounded.Refresh, "Rescan", tint = Color.White, modifier = Modifier.size(20.dp).align(Alignment.Center)) }
                }
            }
        }

        // Apple Segmented Glass Pills
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LibrarySegment.entries.forEach { seg ->
                    FilterGlassPill(seg.label, seg == segment) { segment = seg }
                }
            }
        }

        if (segment != LibrarySegment.PLAYLISTS) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter library songs, artists, albums", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp) },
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
                    FilterGlassPill("All", !onlyLossless) { onlyLossless = false }
                    FilterGlassPill("Lossless / Hi-Res", onlyLossless) { onlyLossless = true }
                }
            }
        }

        // Only show optional permission card if not granted AND not dismissed/asked yet
        if (!hasAudioPermission && !permissionAlreadyAsked && segment == LibrarySegment.SONGS) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onRequestPermissionOnce) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Scan Local Music (Asked Once)", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Spacer(Modifier.height(4.dp))
                        Text("Tap once to include local FLAC/ALAC/WAV/MP3 files from your phone. Online streaming & downloads work even without this.", color = Color.White.copy(alpha = 0.68f), fontSize = 12.sp)
                    }
                }
            }
        }

        if (segment == LibrarySegment.PLAYLISTS) {
            item {
                Button(
                    onClick = { showCreatePlaylist = true },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = cfg.accent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, null, tint = Color(0xFF00141F))
                    Spacer(Modifier.width(6.dp))
                    Text("Create New Playlist", color = Color(0xFF00141F), fontWeight = FontWeight.Bold)
                }
            }
            items(playlists, key = { it.id }) { pl ->
                GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.QueueMusic, null, tint = cfg.accent, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pl.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text("${pl.trackIds.size} saved tracks", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                        }
                        IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                            Icon(Icons.Rounded.Delete, "Delete", tint = Color.White.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        } else if (activeList.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(28.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.MusicNote, null, tint = cfg.accent, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("Nothing here yet", color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text("Play or download songs from Home, or scan local music.", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                    }
                }
            }
        } else {
            itemsIndexed(activeList, key = { _, t -> "${segment.name}_${t.id}" }) { index, track ->
                TrackGlassRow(track = track, isActive = track.id == currentTrackId, onClick = { onPlayTrack(activeList, index) })
            }
        }
    }

    if (showCreatePlaylist) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            containerColor = Color(0xFF101726),
            title = { Text("New Playlist", color = Color.White) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text("e.g. Night Drive FLAC") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newPlaylistName.isNotBlank()) {
                        onCreatePlaylist(newPlaylistName)
                        newPlaylistName = ""
                        showCreatePlaylist = false
                    }
                }) { Text("Create", color = cfg.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel", color = Color.White.copy(alpha = 0.7f)) } }
        )
    }
}

@Composable
private fun FilterGlassPill(text: String, selected: Boolean, onClick: () -> Unit) {
    val cfg = LocalGlassConfig.current
    GlassCard(shape = RoundedCornerShape(50), elevation = 0.dp, onClick = onClick) {
        Box(modifier = Modifier.background(if (selected) cfg.accent.copy(alpha = 0.26f) else Color.Transparent).padding(horizontal = 12.dp, vertical = 7.dp)) {
            Text(text, color = if (selected) cfg.accent else Color.White.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
        }
    }
}

@Composable
fun TrackGlassRow(track: MusicTrack, isActive: Boolean, onClick: () -> Unit) {
    val cfg = LocalGlassConfig.current
    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), elevation = 2.dp, onClick = onClick) {
        Row(modifier = Modifier.fillMaxWidth().background(if (isActive) cfg.accent.copy(alpha = 0.15f) else Color.Transparent).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(50.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
                if (track.artworkUri != null) AsyncImage(model = track.artworkUri, contentDescription = track.album, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.6f))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, color = if (isActive) cfg.accent else Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${track.artist} • ${track.album}", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            QualityPlate(track.formatLabel, track.isHiRes, track.isLossless)
        }
    }
}
