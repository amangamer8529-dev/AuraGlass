package com.amangamer.auraglass

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.amangamer.auraglass.data.AppSettingsStore
import com.amangamer.auraglass.data.MusicDiscoveryService
import com.amangamer.auraglass.extensions.ExtensionRepositoryManager
import com.amangamer.auraglass.player.AudioPlayerManager
import com.amangamer.auraglass.player.LocalLibraryScanner
import com.amangamer.auraglass.player.LyricLine
import com.amangamer.auraglass.player.MusicTrack
import com.amangamer.auraglass.ui.components.GlassAmbientBackdrop
import com.amangamer.auraglass.ui.components.GlassCard
import com.amangamer.auraglass.ui.screens.*
import com.amangamer.auraglass.ui.theme.AuraGlassTheme
import com.amangamer.auraglass.ui.theme.GlassConfig
import com.amangamer.auraglass.ui.theme.GlassThemeController
import com.amangamer.auraglass.updater.AppUpdateInfo
import com.amangamer.auraglass.updater.AppUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class AppTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    LIBRARY("Library", Icons.Rounded.LibraryMusic),
    REPO("Repo", Icons.Rounded.Extension),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AuraGlassApp() }
    }
}

@Composable
private fun AuraGlassApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val store = remember { AppSettingsStore(context) }
    val playerManager = remember { AudioPlayerManager(context) }
    val repoManager = remember { ExtensionRepositoryManager(context) }

    DisposableEffect(Unit) { onDispose { playerManager.release() } }

    val settings by store.settings.collectAsState()
    val currentUser by store.currentUser.collectAsState()
    val favorites by store.favorites.collectAsState()
    val playlists by store.playlists.collectAsState()
    val servers by store.servers.collectAsState()

    val playerState by playerManager.uiState.collectAsState()
    val repos by repoManager.repos.collectAsState()
    val catalog by repoManager.catalog.collectAsState()
    val installed by repoManager.installed.collectAsState()
    val repoStatus by repoManager.status.collectAsState()

    LaunchedEffect(settings.accentPresetIndex) {
        GlassThemeController.selectedIndex = settings.accentPresetIndex
    }

    var currentTab by remember {
        mutableStateOf(
            when (settings.startupTab) {
                "Library" -> AppTab.LIBRARY
                "Repo" -> AppTab.REPO
                "Settings" -> AppTab.SETTINGS
                else -> AppTab.HOME
            }
        )
    }
    var showNowPlaying by remember { mutableStateOf(false) }

    // Discovery & Vibe Recommendation state
    var selectedVibe by remember { mutableStateOf(MusicDiscoveryService.vibes.first()) }
    var recommendedTracks by remember { mutableStateOf<List<MusicTrack>>(emptyList()) }
    var searchResults by remember { mutableStateOf<List<MusicTrack>>(emptyList()) }
    var isLoadingDiscovery by remember { mutableStateOf(false) }

    // Local + Downloaded library
    var localTracks by remember { mutableStateOf<List<MusicTrack>>(emptyList()) }
    var downloadedTracks by remember { mutableStateOf(MusicDiscoveryService.listDownloadedTracks(context)) }
    var scanTrigger by remember { mutableIntStateOf(0) }

    // Live synced lyrics for active track
    var activeLyrics by remember { mutableStateOf<List<LyricLine>>(emptyList()) }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var hasPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED)
    }

    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf("Tap Check Updates to query GitHub Releases.") }
    var downloadProgress by remember { mutableStateOf<Int?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        store.markAudioPermissionAsked()
        hasPermission = granted
        if (granted) scanTrigger++
    }

    // Sync seekbar while playing
    LaunchedEffect(playerState.isPlaying) {
        while (playerState.isPlaying) {
            playerManager.syncPosition()
            delay(400L)
        }
    }

    // Auto-fetch synced lyrics when track changes
    LaunchedEffect(playerState.currentTrack?.id, settings.syncedLyricsEnabled) {
        val tr = playerState.currentTrack
        activeLyrics = if (tr != null && settings.syncedLyricsEnabled) {
            MusicDiscoveryService.fetchSyncedLyrics(tr.title, tr.artist)
        } else emptyList()
    }

    // Load Vibe recommendations on launch & vibe change
    LaunchedEffect(selectedVibe, settings.homeFeedCountry) {
        isLoadingDiscovery = true
        recommendedTracks = MusicDiscoveryService.searchOnlineTracks(selectedVibe.searchQuery, settings.homeFeedCountry)
        isLoadingDiscovery = false
    }

    // Scan local music if permitted
    LaunchedEffect(hasPermission, scanTrigger) {
        if (hasPermission) {
            localTracks = LocalLibraryScanner.scanTracks(context)
        }
        downloadedTracks = MusicDiscoveryService.listDownloadedTracks(context)
    }

    // Sync repos & check GitHub Releases update on startup
    LaunchedEffect(Unit) {
        scope.launch { repoManager.refreshAllRepositories() }
        scope.launch {
            AppUpdater.checkForUpdates().onSuccess { update ->
                if (update != null) {
                    availableUpdate = update
                    updateStatus = "Update v${update.latestVersion} is available!"
                    showUpdateDialog = true
                } else {
                    updateStatus = "You're up to date (v${BuildConfig.VERSION_NAME})."
                }
            }.onFailure {
                updateStatus = "Could not reach GitHub Releases right now."
            }
        }
    }

    val preset = GlassThemeController.presets[settings.accentPresetIndex.coerceIn(0, GlassThemeController.presets.lastIndex)]
    val glassConfig = GlassConfig(
        clarity = settings.glassClarity,
        amoled = settings.amoledBlack,
        accent = preset.accent,
        secondaryAccent = preset.secondary
    )

    AuraGlassTheme(glassConfig = glassConfig) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (glassConfig.amoled) Color.Black else Color(0xFF050814))
        ) {
            GlassAmbientBackdrop(glassConfig.accent, glassConfig.secondaryAccent, glassConfig.amoled)

            when (currentTab) {
                AppTab.HOME -> HomeScreen(
                    user = currentUser,
                    topVibe = store.topUserVibe(),
                    selectedVibe = selectedVibe,
                    recommendedTracks = recommendedTracks,
                    searchResults = searchResults,
                    isLoading = isLoadingDiscovery,
                    currentTrackId = playerState.currentTrack?.id,
                    favoriteIds = favorites,
                    onSelectVibe = { selectedVibe = it },
                    onSearchOnline = { q ->
                        scope.launch {
                            isLoadingDiscovery = true
                            searchResults = MusicDiscoveryService.searchOnlineTracks(q, settings.homeFeedCountry)
                            isLoadingDiscovery = false
                        }
                    },
                    onPlayTrack = { list, idx, vibeTag ->
                        val tr = list.getOrNull(idx)
                        if (tr != null) store.recordPlay(tr.id, vibeTag)
                        playerManager.playQueue(list, idx)
                    },
                    onToggleFavorite = { tr, vibeTag -> store.toggleFavorite(tr.id, vibeTag) },
                    onDownloadTrack = { tr ->
                        scope.launch {
                            Toast.makeText(context, "Downloading ${tr.title}...", Toast.LENGTH_SHORT).show()
                            MusicDiscoveryService.downloadTrack(context, tr).onSuccess {
                                downloadedTracks = MusicDiscoveryService.listDownloadedTracks(context)
                                Toast.makeText(context, "Saved to Downloads!", Toast.LENGTH_SHORT).show()
                            }.onFailure {
                                Toast.makeText(context, it.localizedMessage ?: "Download failed", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onOpenAccount = { currentTab = AppTab.SETTINGS }
                )

                AppTab.LIBRARY -> LibraryHomeScreen(
                    title = "Library",
                    localTracks = localTracks,
                    downloadedTracks = downloadedTracks,
                    favoriteIds = favorites,
                    playlists = playlists,
                    currentTrackId = playerState.currentTrack?.id,
                    hasAudioPermission = hasPermission,
                    permissionAlreadyAsked = settings.audioPermissionAsked,
                    onRequestPermissionOnce = {
                        store.markAudioPermissionAsked()
                        permissionLauncher.launch(audioPermission)
                    },
                    onRescan = { scanTrigger++ },
                    onPlayTrack = { list, idx ->
                        val tr = list.getOrNull(idx)
                        if (tr != null) store.recordPlay(tr.id, "Library")
                        playerManager.playQueue(list, idx)
                    },
                    onShuffleAll = {
                        val all = (downloadedTracks + localTracks).distinctBy { it.id }
                        if (all.isNotEmpty()) playerManager.playQueue(all.shuffled(), 0)
                    },
                    onCreatePlaylist = { store.createPlaylist(it) },
                    onDeletePlaylist = { store.deletePlaylist(it) }
                )

                AppTab.REPO -> RepoScreen(
                    repos = repos,
                    catalog = catalog,
                    installed = installed,
                    statusMessage = repoStatus,
                    onAddRepo = { url -> if (repoManager.addRepository(url)) scope.launch { repoManager.refreshAllRepositories() } },
                    onRemoveRepo = { repoManager.removeRepository(it) },
                    onRefreshRepos = { scope.launch { repoManager.refreshAllRepositories() } },
                    onInstallOrUpdate = { ext -> scope.launch { repoManager.installOrUpdate(ext) } },
                    onUninstall = { repoManager.uninstall(it) },
                    onToggleEnabled = { repoManager.toggleEnabled(it) },
                    onMovePriorityUp = { repoManager.movePriorityUp(it) }
                )

                AppTab.SETTINGS -> SettingsScreen(
                    settings = settings,
                    user = currentUser,
                    servers = servers,
                    backupSummary = store.exportBackupSummary(),
                    availableUpdate = availableUpdate,
                    updateStatus = updateStatus,
                    downloadProgress = downloadProgress,
                    onUpdateSettings = { store.updateSettings(it) },
                    onSignIn = { name, method, id, pw ->
                        store.signIn(name, method, id, pw)
                        Toast.makeText(context, "Signed in as ${name.ifBlank { id }}", Toast.LENGTH_SHORT).show()
                    },
                    onSignOut = { store.signOut() },
                    onAddServer = { n, p, h, u -> store.addServer(n, p, h, u) },
                    onRemoveServer = { store.removeServer(it) },
                    onCheckUpdates = {
                        updateStatus = "Checking GitHub Releases..."
                        scope.launch {
                            AppUpdater.checkForUpdates().onSuccess { update ->
                                availableUpdate = update
                                updateStatus = if (update != null) {
                                    showUpdateDialog = true
                                    "Update v${update.latestVersion} is ready!"
                                } else "You're on the latest version (v${BuildConfig.VERSION_NAME})."
                            }.onFailure { updateStatus = "Update check failed: ${it.localizedMessage ?: "offline"}" }
                        }
                    },
                    onInstallUpdate = { update ->
                        downloadProgress = 0
                        updateStatus = "Downloading v${update.latestVersion}..."
                        scope.launch {
                            AppUpdater.downloadAndLaunchInstaller(context, update) { pct -> downloadProgress = pct }
                                .onSuccess { downloadProgress = null; updateStatus = "Installer opened." }
                                .onFailure { downloadProgress = null; updateStatus = it.localizedMessage ?: "Install failed." }
                        }
                    }
                )
            }

            // Floating Mini-Player + 4-Section Apple Liquid Glass Bottom Tab Bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val activeTrack = playerState.currentTrack
                if (activeTrack != null) {
                    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(50), elevation = 14.dp, onClick = { showNowPlaying = true }) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
                                if (activeTrack.artworkUri != null) AsyncImage(model = activeTrack.artworkUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                else Icon(Icons.Rounded.MusicNote, null, tint = Color.White)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(activeTrack.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${activeTrack.artist} • ${activeTrack.formatLabel}", color = glassConfig.accent, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { playerManager.togglePlayPause() }) { Icon(if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Play/Pause", tint = Color.White) }
                            IconButton(onClick = { playerManager.skipNext() }) { Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White) }
                        }
                    }
                }

                GlassCard(modifier = Modifier.fillMaxWidth().height(64.dp), shape = RoundedCornerShape(50), elevation = 18.dp) {
                    Row(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) glassConfig.accent.copy(alpha = 0.16f) else Color.Transparent)
                                    .clickable { currentTab = tab }
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(tab.icon, tab.label, tint = if (selected) glassConfig.accent else Color.White.copy(alpha = 0.65f), modifier = Modifier.size(21.dp))
                                Text(tab.label, color = if (selected) glassConfig.accent else Color.White.copy(alpha = 0.65f), fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }
            }

            // Full-Screen Apple Liquid Glass Now Playing Overlay
            AnimatedVisibility(visible = showNowPlaying && playerState.currentTrack != null, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut()) {
                val active = playerState.currentTrack
                NowPlayingScreen(
                    state = playerState,
                    lyrics = activeLyrics,
                    isFavorite = active != null && active.id in favorites,
                    coverScaleSetting = settings.coverArtScale,
                    onDismiss = { showNowPlaying = false },
                    onTogglePlayPause = { playerManager.togglePlayPause() },
                    onNext = { playerManager.skipNext() },
                    onPrevious = { playerManager.skipPrevious() },
                    onSeek = { playerManager.seekTo(it) },
                    onToggleShuffle = { playerManager.toggleShuffle() },
                    onCycleRepeat = { playerManager.cycleRepeatMode() },
                    onToggleFavorite = { if (active != null) store.toggleFavorite(active.id, selectedVibe.title) },
                    onDownloadCurrent = {
                        if (active != null) {
                            scope.launch {
                                Toast.makeText(context, "Downloading ${active.title}...", Toast.LENGTH_SHORT).show()
                                MusicDiscoveryService.downloadTrack(context, active).onSuccess {
                                    downloadedTracks = MusicDiscoveryService.listDownloadedTracks(context)
                                    Toast.makeText(context, "Saved to Downloads!", Toast.LENGTH_SHORT).show()
                                }.onFailure {
                                    Toast.makeText(context, it.localizedMessage ?: "Download failed", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    },
                    onJumpToQueueIndex = { idx -> playerManager.playQueue(playerState.queue, idx) },
                    onToggleEq = { playerManager.setEqEnabled(it) },
                    onSetEqBand = { idx, level -> playerManager.setEqBandLevel(idx, level) },
                    onSetBassBoost = { playerManager.setBassBoost(it) }
                )
            }

            // Automatic In-App Update Prompt
            if (showUpdateDialog && availableUpdate != null) {
                val u = availableUpdate!!
                AlertDialog(
                    onDismissRequest = { showUpdateDialog = false },
                    containerColor = Color(0xFF101726),
                    title = { Text("Update Available: v${u.latestVersion}", color = Color.White) },
                    text = { Text(u.changelog.take(400), color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp) },
                    confirmButton = {
                        TextButton(onClick = {
                            showUpdateDialog = false
                            currentTab = AppTab.SETTINGS
                            downloadProgress = 0
                            scope.launch {
                                AppUpdater.downloadAndLaunchInstaller(context, u) { pct -> downloadProgress = pct }
                                    .onSuccess { downloadProgress = null }
                                    .onFailure { downloadProgress = null; updateStatus = it.localizedMessage ?: "Update failed." }
                            }
                        }) { Text("Update Now", color = glassConfig.accent, fontWeight = FontWeight.Bold) }
                    },
                    dismissButton = { TextButton(onClick = { showUpdateDialog = false }) { Text("Later", color = Color.White.copy(alpha = 0.65f)) } }
                )
            }
        }
    }
}
