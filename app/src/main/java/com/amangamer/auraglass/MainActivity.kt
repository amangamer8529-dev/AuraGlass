package com.amangamer.auraglass

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.amangamer.auraglass.extensions.ExtensionRepositoryManager
import com.amangamer.auraglass.player.AudioPlayerManager
import com.amangamer.auraglass.player.LocalLibraryScanner
import com.amangamer.auraglass.player.MusicTrack
import com.amangamer.auraglass.ui.components.GlassAmbientBackdrop
import com.amangamer.auraglass.ui.components.GlassCard
import com.amangamer.auraglass.ui.screens.LibraryHomeScreen
import com.amangamer.auraglass.ui.screens.NowPlayingScreen
import com.amangamer.auraglass.ui.screens.RepoScreen
import com.amangamer.auraglass.ui.screens.SettingsScreen
import com.amangamer.auraglass.ui.theme.AuraGlassTheme
import com.amangamer.auraglass.ui.theme.GlassConfig
import com.amangamer.auraglass.updater.AppUpdateInfo
import com.amangamer.auraglass.updater.AppUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class AppTab(val label: String, val icon: ImageVector) {
    LIBRARY("Library", Icons.Rounded.LibraryMusic),
    REPO("Repo", Icons.Rounded.Extension),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AuraGlassApp()
        }
    }
}

@Composable
private fun AuraGlassApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val playerManager = remember { AudioPlayerManager(context) }
    val repoManager = remember { ExtensionRepositoryManager(context) }

    DisposableEffect(Unit) {
        onDispose { playerManager.release() }
    }

    val playerState by playerManager.uiState.collectAsState()
    val repos by repoManager.repos.collectAsState()
    val catalog by repoManager.catalog.collectAsState()
    val installed by repoManager.installed.collectAsState()
    val repoStatus by repoManager.status.collectAsState()

    var glassConfig by remember { mutableStateOf(GlassConfig()) }
    var currentTab by remember { mutableStateOf(AppTab.LIBRARY) }
    var showNowPlaying by remember { mutableStateOf(false) }

    var tracks by remember { mutableStateOf<List<MusicTrack>>(emptyList()) }
    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var updateStatus by remember { mutableStateOf("Tap Check for Updates to query GitHub Releases.") }
    var downloadProgress by remember { mutableStateOf<Int?>(null) }
    var scanTrigger by remember { mutableIntStateOf(0) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        if (granted) scanTrigger++
    }

    LaunchedEffect(playerState.isPlaying) {
        while (playerState.isPlaying) {
            playerManager.syncPosition()
            delay(400L)
        }
    }

    LaunchedEffect(hasPermission, scanTrigger) {
        if (hasPermission) {
            tracks = LocalLibraryScanner.scanTracks(context)
        }
    }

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

    AuraGlassTheme(glassConfig = glassConfig) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (glassConfig.amoled) Color.Black else Color(0xFF050811))
        ) {
            GlassAmbientBackdrop(
                accent = glassConfig.accent,
                secondaryAccent = glassConfig.secondaryAccent,
                amoled = glassConfig.amoled
            )

            when (currentTab) {
                AppTab.LIBRARY -> LibraryHomeScreen(
                    title = "AuraGlass",
                    tracks = tracks,
                    currentTrackId = playerState.currentTrack?.id,
                    hasAudioPermission = hasPermission,
                    onRequestPermission = { permissionLauncher.launch(audioPermission) },
                    onRescan = { scanTrigger++ },
                    onPlayTrack = { list, index -> playerManager.playQueue(list, index) },
                    onShuffleAll = {
                        if (tracks.isNotEmpty()) {
                            val shuffled = tracks.shuffled()
                            playerManager.playQueue(shuffled, 0)
                        }
                    }
                )

                AppTab.REPO -> RepoScreen(
                    repos = repos,
                    catalog = catalog,
                    installed = installed,
                    statusMessage = repoStatus,
                    onAddRepo = { url ->
                        if (repoManager.addRepository(url)) {
                            scope.launch { repoManager.refreshAllRepositories() }
                        }
                    },
                    onRemoveRepo = { repoManager.removeRepository(it) },
                    onRefreshRepos = { scope.launch { repoManager.refreshAllRepositories() } },
                    onInstallOrUpdate = { ext -> scope.launch { repoManager.installOrUpdate(ext) } },
                    onUninstall = { repoManager.uninstall(it) },
                    onToggleEnabled = { repoManager.toggleEnabled(it) },
                    onMovePriorityUp = { repoManager.movePriorityUp(it) }
                )

                AppTab.SETTINGS -> SettingsScreen(
                    glassConfig = glassConfig,
                    onUpdateClarity = { glassConfig = glassConfig.copy(clarity = it) },
                    onToggleAmoled = { glassConfig = glassConfig.copy(amoled = it) },
                    availableUpdate = availableUpdate,
                    updateStatus = updateStatus,
                    downloadProgress = downloadProgress,
                    onCheckUpdates = {
                        updateStatus = "Checking GitHub Releases..."
                        scope.launch {
                            AppUpdater.checkForUpdates().onSuccess { update ->
                                availableUpdate = update
                                updateStatus = if (update != null) {
                                    showUpdateDialog = true
                                    "Update v${update.latestVersion} is ready to install!"
                                } else {
                                    "You're on the latest version (v${BuildConfig.VERSION_NAME})."
                                }
                            }.onFailure {
                                updateStatus = "Update check failed: ${it.localizedMessage ?: "offline"}"
                            }
                        }
                    },
                    onInstallUpdate = { update ->
                        downloadProgress = 0
                        updateStatus = "Downloading v${update.latestVersion}..."
                        scope.launch {
                            AppUpdater.downloadAndLaunchInstaller(context, update) { pct ->
                                downloadProgress = pct
                            }.onSuccess {
                                downloadProgress = null
                                updateStatus = "Installer opened."
                            }.onFailure {
                                downloadProgress = null
                                updateStatus = it.localizedMessage ?: "Install failed."
                            }
                        }
                    }
                )
            }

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
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(50),
                        elevation = 14.dp,
                        onClick = { showNowPlaying = true }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (activeTrack.artworkUri != null) {
                                    AsyncImage(
                                        model = activeTrack.artworkUri,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White)
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeTrack.title,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${activeTrack.artist} • ${activeTrack.formatLabel}",
                                    color = glassConfig.accent,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { playerManager.togglePlayPause() }) {
                                Icon(
                                    imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = Color.White
                                )
                            }
                            IconButton(onClick = { playerManager.skipNext() }) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = Color.White)
                            }
                        }
                    }
                }

                GlassCard(
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    shape = RoundedCornerShape(50),
                    elevation = 16.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { currentTab = tab }
                                    .padding(horizontal = 20.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = if (selected) glassConfig.accent else Color.White.copy(alpha = 0.65f),
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = tab.label,
                                    color = if (selected) glassConfig.accent else Color.White.copy(alpha = 0.65f),
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showNowPlaying && playerState.currentTrack != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                NowPlayingScreen(
                    state = playerState,
                    onDismiss = { showNowPlaying = false },
                    onTogglePlayPause = { playerManager.togglePlayPause() },
                    onNext = { playerManager.skipNext() },
                    onPrevious = { playerManager.skipPrevious() },
                    onSeek = { playerManager.seekTo(it) },
                    onToggleShuffle = { playerManager.toggleShuffle() },
                    onCycleRepeat = { playerManager.cycleRepeatMode() },
                    onToggleEq = { playerManager.setEqEnabled(it) },
                    onSetEqBand = { idx, level -> playerManager.setEqBandLevel(idx, level) },
                    onSetBassBoost = { playerManager.setBassBoost(it) }
                )
            }

            if (showUpdateDialog && availableUpdate != null) {
                val u = availableUpdate!!
                AlertDialog(
                    onDismissRequest = { showUpdateDialog = false },
                    containerColor = Color(0xFF101726),
                    title = { Text("Update Available: v${u.latestVersion}", color = Color.White) },
                    text = {
                        Text(
                            text = u.changelog.take(400),
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 13.sp
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            showUpdateDialog = false
                            currentTab = AppTab.SETTINGS
                            downloadProgress = 0
                            scope.launch {
                                AppUpdater.downloadAndLaunchInstaller(context, u) { pct ->
                                    downloadProgress = pct
                                }.onSuccess {
                                    downloadProgress = null
                                }.onFailure {
                                    downloadProgress = null
                                    updateStatus = it.localizedMessage ?: "Update failed."
                                }
                            }
                        }) {
                            Text("Update Now", color = glassConfig.accent, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showUpdateDialog = false }) {
                            Text("Later", color = Color.White.copy(alpha = 0.65f))
                        }
                    }
                )
            }
        }
    }
}
