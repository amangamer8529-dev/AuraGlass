package com.amangamer.auraglass.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amangamer.auraglass.BuildConfig
import com.amangamer.auraglass.data.AuraSettings
import com.amangamer.auraglass.data.NetworkServer
import com.amangamer.auraglass.data.UserProfile
import com.amangamer.auraglass.ui.components.GlassCard
import com.amangamer.auraglass.ui.theme.GlassThemeController
import com.amangamer.auraglass.ui.theme.LocalGlassConfig
import com.amangamer.auraglass.updater.AppUpdateInfo

@Composable
fun SettingsScreen(
    settings: AuraSettings,
    user: UserProfile?,
    servers: List<NetworkServer>,
    backupSummary: String,
    availableUpdate: AppUpdateInfo?,
    updateStatus: String,
    downloadProgress: Int?,
    onUpdateSettings: ((AuraSettings) -> AuraSettings) -> Unit,
    onSignIn: (displayName: String, method: String, identifier: String, password: String) -> Unit,
    onSignOut: () -> Unit,
    onAddServer: (name: String, protocol: String, hostUrl: String, username: String) -> Unit,
    onRemoveServer: (String) -> Unit,
    onCheckUpdates: () -> Unit,
    onInstallUpdate: (AppUpdateInfo) -> Unit
) {
    val cfg = LocalGlassConfig.current
    var search by remember { mutableStateOf("") }
    var showLoginDialog by remember { mutableStateOf(false) }
    var showServerDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }

    fun matches(vararg keywords: String): Boolean {
        val q = search.trim()
        return q.isEmpty() || keywords.any { it.contains(q, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 52.dp, bottom = 190.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text("All Liquid Glass, Hi-Res audio, lyrics, downloads & account controls", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
        }

        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search settings (EQ, FLAC, lyrics, SMB, glass...)", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = cfg.accent) },
                singleLine = true,
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White.copy(alpha = 0.08f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
                    focusedBorderColor = cfg.accent.copy(alpha = 0.7f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 1. Account & Cloud Profile Sync
        if (matches("account", "login", "google", "mobile", "phone", "password", "profile", "sync")) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader("Account & Profile Sync")
                        if (user != null) {
                            Text("${user.displayName} (${user.loginMethod.uppercase()}: ${user.identifier})", color = cfg.accent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Your playlists, favorites, and vibe profile are saved under this account.", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = { showLoginDialog = true }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = cfg.accent)) {
                                    Text("Switch Account", color = Color(0xFF00141F), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(onClick = onSignOut, shape = RoundedCornerShape(50)) {
                                    Text("Sign Out", color = Color.White, fontSize = 12.sp)
                                }
                            }
                        } else {
                            Text("Sign in with Google Email, Mobile Number, or Username & Password so your playlists and liked songs stay saved.", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                            Button(onClick = { showLoginDialog = true }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = cfg.accent), modifier = Modifier.fillMaxWidth()) {
                                Text("Sign In / Create Account", color = Color(0xFF00141F), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 2. Appearance & Apple Liquid Glass
        if (matches("appearance", "liquid", "glass", "clear", "frosted", "amoled", "theme", "color", "tint", "cover", "startup")) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader("Appearance & Liquid Glass")
                        ToggleRow("Full Liquid Glass", "Apple HIG specular glass on bars, capsules & controls", settings.fullLiquidGlass) { v -> onUpdateSettings { it.copy(fullLiquidGlass = v) } }
                        CycleOptionRow("Theme Style", settings.themeStyle, listOf("Liquid Glass", "Material 3 Expressive")) { v -> onUpdateSettings { it.copy(themeStyle = v) } }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Clear Glass", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                            Text("Frosted Glass", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                        }
                        Slider(
                            value = settings.glassClarity,
                            onValueChange = { v -> onUpdateSettings { it.copy(glassClarity = v) } },
                            colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = cfg.accent)
                        )
                        Text("Glass Tint (${GlassThemeController.presets[settings.accentPresetIndex.coerceIn(0, GlassThemeController.presets.lastIndex)].name})", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            GlassThemeController.presets.forEachIndexed { idx, preset ->
                                val selected = settings.accentPresetIndex == idx
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(preset.accent, preset.secondary)))
                                        .border(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.25f), CircleShape)
                                        .clickable {
                                            GlassThemeController.selectedIndex = idx
                                            onUpdateSettings { it.copy(accentPresetIndex = idx) }
                                        }
                                )
                            }
                        }
                        ToggleRow("Dynamic Cover-Art Glow", "Let album cover colors drift behind Now Playing", settings.dynamicCoverGlow) { v -> onUpdateSettings { it.copy(dynamicCoverGlow = v) } }
                        ToggleRow("AMOLED Pure Black", "True #000000 backdrop for OLED displays", settings.amoledBlack) { v -> onUpdateSettings { it.copy(amoledBlack = v) } }
                        Text("Player Cover Size (${(settings.coverArtScale * 100).toInt()}%)", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                        Slider(value = settings.coverArtScale, valueRange = 0.80f..1.0f, onValueChange = { v -> onUpdateSettings { it.copy(coverArtScale = v) } })
                        CycleOptionRow("Startup Tab", settings.startupTab, listOf("Home", "Library", "Repo", "Settings")) { v -> onUpdateSettings { it.copy(startupTab = v) } }
                    }
                }
            }
        }

        // 3. Playback & Hi-Res Audio
        if (matches("playback", "audio", "hires", "usb", "dac", "bit-perfect", "automix", "crossfade", "replaygain", "spatial", "haptics", "headphone", "sleep", "eq")) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader("Playback & Hi-Res Output")
                        CycleOptionRow("Audio Output Mode", settings.audioOutputMode, listOf("Standard", "Hi-Res Exclusive", "USB DAC Bit-Perfect")) { v -> onUpdateSettings { it.copy(audioOutputMode = v) } }
                        ToggleRow("AutoMix Beat Blending", "Smoothly blend tracks with beat-matched transitions", settings.autoMixEnabled) { v -> onUpdateSettings { it.copy(autoMixEnabled = v) } }
                        Text("Crossfade Duration (${settings.crossfadeSeconds}s)", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                        Slider(value = settings.crossfadeSeconds.toFloat(), valueRange = 0f..12f, onValueChange = { v -> onUpdateSettings { it.copy(crossfadeSeconds = v.toInt()) } })
                        ToggleRow("ReplayGain & Normalization", "EBU R128 loudness normalization across tracks", settings.replayGainEnabled) { v -> onUpdateSettings { it.copy(replayGainEnabled = v) } }
                        ToggleRow("Spatial Audio", "Platform spatializer for supported headphones", settings.spatialAudioEnabled) { v -> onUpdateSettings { it.copy(spatialAudioEnabled = v) } }
                        ToggleRow("Music Haptics", "Feel the beat through your phone vibration motor", settings.musicHapticsEnabled) { v -> onUpdateSettings { it.copy(musicHapticsEnabled = v) } }
                        CycleOptionRow("Headphone Resume", settings.headphoneResumeMode, listOf("Off", "Wired & Bluetooth", "Always")) { v -> onUpdateSettings { it.copy(headphoneResumeMode = v) } }
                        CycleOptionRow("Sleep Timer", if (settings.sleepTimerMinutes == 0) "Off" else "${settings.sleepTimerMinutes} min", listOf("Off", "15 min", "30 min", "45 min", "60 min")) { v ->
                            val mins = v.removeSuffix(" min").toIntOrNull() ?: 0
                            onUpdateSettings { it.copy(sleepTimerMinutes = mins) }
                        }
                    }
                }
            }
        }

        // 4. Lyrics Settings
        if (matches("lyrics", "lrc", "lrclib", "word", "translation", "romanization", "provider")) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader("Lyrics & Synced Providers")
                        ToggleRow("Synced Lyrics (LRCLIB)", "Automatically fetch time-synced .lrc lyrics", settings.syncedLyricsEnabled) { v -> onUpdateSettings { it.copy(syncedLyricsEnabled = v) } }
                        ToggleRow("Word-by-Word Highlight", "Animate active lyric lines in Now Playing", settings.wordByWordLyrics) { v -> onUpdateSettings { it.copy(wordByWordLyrics = v) } }
                        ToggleRow("Show Translation Line", "Display translated lyrics when available", settings.lyricsTranslation) { v -> onUpdateSettings { it.copy(lyricsTranslation = v) } }
                        ToggleRow("Show Romanization", "Display romanized lyrics for Japanese/Korean/Hindi", settings.lyricsRomanization) { v -> onUpdateSettings { it.copy(lyricsRomanization = v) } }
                        Text("Priority Chain: ${settings.lyricsProviders.joinToString(" → ")}", color = cfg.accent, fontSize = 11.sp)
                    }
                }
            }
        }

        // 5. Downloads & Files
        if (matches("download", "flac", "alac", "quality", "folder", "template", "embed", "artwork")) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader("Downloads & Files")
                        CycleOptionRow("Preferred Format", settings.downloadFormat, listOf("FLAC", "ALAC", "AAC 320k", "Opus", "MP3 320k")) { v -> onUpdateSettings { it.copy(downloadFormat = v) } }
                        CycleOptionRow("Download Quality", settings.downloadQuality, listOf("Hi-Res 24-bit", "Lossless 16-bit", "High 320 kbps", "Standard")) { v -> onUpdateSettings { it.copy(downloadQuality = v) } }
                        Text("Folder: ${settings.downloadFolder} • Pattern: ${settings.folderTemplate}", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                        ToggleRow("Embed Cover Art & Synced Lyrics", "Write metadata tags directly into downloaded files", settings.embedArtworkAndLyrics) { v -> onUpdateSettings { it.copy(embedArtworkAndLyrics = v) } }
                        Text("Concurrent Downloads: ${settings.concurrentDownloads}", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                        Slider(value = settings.concurrentDownloads.toFloat(), valueRange = 1f..5f, onValueChange = { v -> onUpdateSettings { it.copy(concurrentDownloads = v.toInt()) } })
                    }
                }
            }
        }

        // 6. Local Library, Extensions, Radio & Network Storage
        if (matches("library", "cue", "network", "smb", "webdav", "subsonic", "country", "extension", "radio", "podcast")) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader("Library, Extensions & Network Storage")
                        ToggleRow("Auto-Scan Local Music", "Keep local folders synced in Library", settings.autoScanLibrary) { v -> onUpdateSettings { it.copy(autoScanLibrary = v) } }
                        ToggleRow("Direct CUE Sheet Playback", "Play single-file FLAC albums track by track", settings.cueSheetSupport) { v -> onUpdateSettings { it.copy(cueSheetSupport = v) } }
                        CycleOptionRow("Home Feed Country", settings.homeFeedCountry, listOf("India", "United States", "United Kingdom", "Japan", "South Korea")) { v -> onUpdateSettings { it.copy(homeFeedCountry = v) } }
                        ToggleRow("Live Radio & Podcasts", "Show Radio & Podcasts sections on Home", settings.radioAndPodcastsEnabled) { v -> onUpdateSettings { it.copy(radioAndPodcastsEnabled = v) } }
                        Spacer(Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("NAS / Network Servers (${servers.size})", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            TextButton(onClick = { showServerDialog = true }) { Text("+ Add Server", color = cfg.accent, fontSize = 12.sp) }
                        }
                        servers.forEach { srv ->
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${srv.name} (${srv.protocol})", color = Color.White, fontSize = 13.sp)
                                    Text(srv.hostUrl, color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                                }
                                IconButton(onClick = { onRemoveServer(srv.id) }) { Icon(Icons.Rounded.Delete, "Remove", tint = Color(0xFFF87171)) }
                            }
                        }
                    }
                }
            }
        }

        // 7. Backup & GitHub Auto-Updates
        if (matches("backup", "restore", "update", "version", "github", "about")) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader("Backup & App Updates")
                        Text("Version: v${BuildConfig.VERSION_NAME} • github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}", color = cfg.accent, fontSize = 12.sp)
                        Text(updateStatus, color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
                        if (downloadProgress != null) LinearProgressIndicator(progress = { downloadProgress / 100f }, modifier = Modifier.fillMaxWidth(), color = cfg.accent)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = onCheckUpdates, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = cfg.accent)) {
                                Text("Check Updates", color = Color(0xFF00141F), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            if (availableUpdate != null) {
                                Button(onClick = { onInstallUpdate(availableUpdate) }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24))) {
                                    Text("Install v${availableUpdate.latestVersion}", color = Color(0xFF00141F), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                            OutlinedButton(onClick = { showBackupDialog = true }, shape = RoundedCornerShape(50)) {
                                Text("Backup Info", color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    // Account Login Modal (Google Email, Mobile Number, or Username + Password)
    if (showLoginDialog) {
        var method by remember { mutableStateOf("google") }
        var displayName by remember { mutableStateOf(user?.displayName ?: "") }
        var identifier by remember { mutableStateOf(user?.identifier ?: "") }
        var password by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showLoginDialog = false },
            containerColor = Color(0xFF101726),
            title = { Text("Sign In to AuraGlass", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("google" to "Google", "phone" to "Mobile", "username" to "Username").forEach { (key, label) ->
                            val sel = method == key
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (sel) cfg.accent.copy(alpha = 0.3f) else Color.White.copy(alpha = 0.08f))
                                    .clickable { method = key }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(label, color = if (sel) cfg.accent else Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text("Display Name") }, singleLine = true)
                    OutlinedTextField(
                        value = identifier,
                        onValueChange = { identifier = it },
                        label = {
                            Text(
                                when (method) {
                                    "google" -> "Google Email"
                                    "phone" -> "Mobile Number (+91...)"
                                    else -> "Username"
                                }
                            )
                        },
                        singleLine = true
                    )
                    if (method == "username") {
                        OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, singleLine = true)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (identifier.isNotBlank()) {
                        onSignIn(displayName, method, identifier, password)
                        showLoginDialog = false
                    }
                }) { Text("Continue", color = cfg.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showLoginDialog = false }) { Text("Cancel", color = Color.White.copy(alpha = 0.65f)) } }
        )
    }

    // Add Network Server Modal (SMB / WebDAV / HTTP / Subsonic)
    if (showServerDialog) {
        var name by remember { mutableStateOf("") }
        var protocol by remember { mutableStateOf("Subsonic") }
        var host by remember { mutableStateOf("") }
        var uname by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showServerDialog = false },
            containerColor = Color(0xFF101726),
            title = { Text("Add Network Storage", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CycleOptionRow("Protocol", protocol, listOf("Subsonic", "SMB", "WebDAV", "HTTP/HTTPS")) { protocol = it }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Server Name") }, singleLine = true)
                    OutlinedTextField(value = host, onValueChange = { host = it }, label = { Text("Server URL / IP") }, singleLine = true)
                    OutlinedTextField(value = uname, onValueChange = { uname = it }, label = { Text("Username (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (host.isNotBlank()) {
                        onAddServer(name, protocol, host, uname)
                        showServerDialog = false
                    }
                }) { Text("Save", color = cfg.accent, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showServerDialog = false }) { Text("Cancel", color = Color.White.copy(alpha = 0.65f)) } }
        )
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            containerColor = Color(0xFF101726),
            title = { Text("Profile Backup Status", color = Color.White) },
            text = { Text(backupSummary, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp) },
            confirmButton = { TextButton(onClick = { showBackupDialog = false }) { Text("Done", color = cfg.accent) } }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = Color.White.copy(alpha = 0.56f), fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun CycleOptionRow(title: String, current: String, options: List<String>, onSelect: (String) -> Unit) {
    val cfg = LocalGlassConfig.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .clickable {
                val nextIdx = (options.indexOf(current) + 1) % options.size
                onSelect(options[nextIdx])
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Color.White, fontSize = 13.sp)
        Text(current, color = cfg.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
