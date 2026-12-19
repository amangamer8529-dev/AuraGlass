package com.amangamer.auraglass.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.amangamer.auraglass.data.MusicDiscoveryService
import com.amangamer.auraglass.data.UserProfile
import com.amangamer.auraglass.data.VibeCategory
import com.amangamer.auraglass.player.MusicTrack
import com.amangamer.auraglass.ui.components.GlassCard
import com.amangamer.auraglass.ui.components.GlassIconCircle
import com.amangamer.auraglass.ui.theme.LocalGlassConfig

@Composable
fun HomeScreen(
    user: UserProfile?,
    topVibe: String,
    selectedVibe: VibeCategory,
    recommendedTracks: List<MusicTrack>,
    searchResults: List<MusicTrack>,
    isLoading: Boolean,
    currentTrackId: String?,
    favoriteIds: Set<String>,
    onSelectVibe: (VibeCategory) -> Unit,
    onSearchOnline: (String) -> Unit,
    onPlayTrack: (List<MusicTrack>, Int, String) -> Unit,
    onToggleFavorite: (MusicTrack, String) -> Unit,
    onDownloadTrack: (MusicTrack) -> Unit,
    onOpenAccount: () -> Unit
) {
    val cfg = LocalGlassConfig.current
    var searchQuery by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 52.dp, bottom = 190.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header + Profile Login Pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (user != null) "Hey, ${user.displayName}" else "Discover",
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Matched to your $topVibe vibe",
                        color = cfg.accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                GlassCard(
                    shape = RoundedCornerShape(50),
                    elevation = 6.dp,
                    onClick = onOpenAccount
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (user != null) Icons.Rounded.VerifiedUser else Icons.Rounded.AccountCircle,
                            contentDescription = "Account",
                            tint = cfg.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = user?.displayName?.take(10) ?: "Sign In",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Live Online Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search any song, artist, or anime OST...", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = cfg.accent) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { onSearchOnline(searchQuery) }) {
                            Icon(Icons.Rounded.ArrowForward, "Search", tint = cfg.accent)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White.copy(alpha = 0.09f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                    focusedBorderColor = cfg.accent.copy(alpha = 0.7f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Spotify-Style Vibe Mood Selector Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(MusicDiscoveryService.vibes) { vibe ->
                    val active = vibe.title == selectedVibe.title
                    GlassCard(
                        shape = RoundedCornerShape(50),
                        elevation = if (active) 8.dp else 0.dp,
                        onClick = { onSelectVibe(vibe) }
                    ) {
                        Box(
                            modifier = Modifier
                                .background(if (active) cfg.accent.copy(alpha = 0.28f) else Color.Transparent)
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = vibe.title,
                                color = if (active) cfg.accent else Color.White.copy(alpha = 0.85f),
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Live Search Results (if user searched)
        if (searchResults.isNotEmpty()) {
            item {
                Text("Search Results", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            itemsIndexed(searchResults.take(10), key = { _, t -> "sr_${t.id}" }) { idx, track ->
                DiscoverTrackRow(
                    track = track,
                    isActive = track.id == currentTrackId,
                    isFavorite = track.id in favoriteIds,
                    onPlay = { onPlayTrack(searchResults, idx, selectedVibe.title) },
                    onToggleFav = { onToggleFavorite(track, selectedVibe.title) },
                    onDownload = { onDownloadTrack(track) }
                )
            }
        }

        // Top Picks Liquid Glass Hero Carousel
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Top Picks • ${selectedVibe.title}", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(selectedVibe.subtitle, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                }
            }
        }

        if (isLoading && recommendedTracks.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = cfg.accent)
                    }
                }
            }
        } else if (recommendedTracks.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    itemsIndexed(recommendedTracks.take(6), key = { _, t -> "hero_${t.id}" }) { idx, track ->
                        GlassCard(
                            modifier = Modifier.width(176.dp),
                            shape = RoundedCornerShape(24.dp),
                            elevation = 14.dp,
                            onClick = { onPlayTrack(recommendedTracks, idx, selectedVibe.title) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(152.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Brush.linearGradient(listOf(cfg.accent.copy(alpha = 0.35f), cfg.secondaryAccent.copy(alpha = 0.35f)))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (track.artworkUri != null) {
                                        AsyncImage(
                                            model = track.artworkUri,
                                            contentDescription = track.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(Icons.Rounded.MusicNote, null, tint = Color.White, modifier = Modifier.size(48.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp)
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(cfg.accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, "Play", tint = Color(0xFF00141F), modifier = Modifier.size(20.dp))
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(track.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(track.artist, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            item {
                Text("Ready to Play • Vibe Radio", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }

            itemsIndexed(recommendedTracks, key = { _, t -> "vibe_${t.id}" }) { idx, track ->
                DiscoverTrackRow(
                    track = track,
                    isActive = track.id == currentTrackId,
                    isFavorite = track.id in favoriteIds,
                    onPlay = { onPlayTrack(recommendedTracks, idx, selectedVibe.title) },
                    onToggleFav = { onToggleFavorite(track, selectedVibe.title) },
                    onDownload = { onDownloadTrack(track) }
                )
            }
        }
    }
}

@Composable
private fun DiscoverTrackRow(
    track: MusicTrack,
    isActive: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onToggleFav: () -> Unit,
    onDownload: () -> Unit
) {
    val cfg = LocalGlassConfig.current
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = 4.dp,
        onClick = onPlay
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isActive) cfg.accent.copy(alpha = 0.16f) else Color.Transparent)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                if (track.artworkUri != null) {
                    AsyncImage(model = track.artworkUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.6f))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, color = if (isActive) cfg.accent else Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${track.artist} • ${track.album}", color = Color.White.copy(alpha = 0.62f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onToggleFav) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorite) Color(0xFFFB7185) else Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onDownload) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "Download",
                    tint = cfg.accent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
