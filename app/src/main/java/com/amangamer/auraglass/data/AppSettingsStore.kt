package com.amangamer.auraglass.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class UserProfile(
    val id: String,
    val displayName: String,
    val loginMethod: String, // "username", "phone", "google"
    val identifier: String,
    val passwordHash: String = ""
)

data class UserPlaylist(
    val id: String,
    val name: String,
    val trackIds: List<String> = emptyList()
)

data class NetworkServer(
    val id: String,
    val name: String,
    val protocol: String, // SMB, WebDAV, HTTP/HTTPS, Subsonic
    val hostUrl: String,
    val username: String = ""
)

data class AuraSettings(
    // Appearance & Apple Liquid Glass
    val fullLiquidGlass: Boolean = true,
    val themeStyle: String = "Liquid Glass", // "Liquid Glass" or "Material 3 Expressive"
    val glassClarity: Float = 0.42f,
    val accentPresetIndex: Int = 0,
    val dynamicCoverGlow: Boolean = true,
    val amoledBlack: Boolean = true,
    val coverArtScale: Float = 0.94f,
    val startupTab: String = "Home",

    // Playback & Hi-Res Audio
    val audioOutputMode: String = "Hi-Res Exclusive", // Standard, Hi-Res Exclusive, USB DAC Bit-Perfect
    val autoMixEnabled: Boolean = true,
    val crossfadeSeconds: Int = 4,
    val replayGainEnabled: Boolean = true,
    val normalizationPreAmpDb: Float = 0f,
    val spatialAudioEnabled: Boolean = false,
    val musicHapticsEnabled: Boolean = true,
    val headphoneResumeMode: String = "Wired & Bluetooth",
    val sleepTimerMinutes: Int = 0,
    val eqPreset: String = "Flat",

    // Lyrics
    val syncedLyricsEnabled: Boolean = true,
    val wordByWordLyrics: Boolean = true,
    val lyricsTranslation: Boolean = false,
    val lyricsRomanization: Boolean = false,
    val lyricsProviders: List<String> = listOf("LRCLIB", "Apple Music (Paxsenix)", "Zarz-LRC", "LyricsPlus", "lrc.red"),

    // Downloads
    val downloadFormat: String = "FLAC",
    val downloadQuality: String = "Hi-Res 24-bit",
    val downloadFolder: String = "Music/AuraGlass",
    val folderTemplate: String = "{Artist}/{Album}/{Track} - {Title}",
    val embedArtworkAndLyrics: Boolean = true,
    val concurrentDownloads: Int = 3,

    // Local Library
    val autoScanLibrary: Boolean = true,
    val cueSheetSupport: Boolean = true,
    val minDurationSec: Int = 10,

    // Extensions & Feed
    val homeFeedCountry: String = "India",
    val autoUpdateExtensions: Boolean = true,

    // Radio & Podcasts
    val radioAndPodcastsEnabled: Boolean = true,

    // Permission tracking (ask strictly once)
    val audioPermissionAsked: Boolean = false
)

class AppSettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("auraglass_v2_store", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AuraSettings> = _settings.asStateFlow()

    private val _currentUser = MutableStateFlow(loadCurrentUser())
    val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    private val _favorites = MutableStateFlow(loadStringSet(userKey("favorites")))
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    private val _playlists = MutableStateFlow(loadPlaylists(userKey("playlists")))
    val playlists: StateFlow<List<UserPlaylist>> = _playlists.asStateFlow()

    private val _recentlyPlayed = MutableStateFlow(loadStringList(userKey("recent")))
    val recentlyPlayed: StateFlow<List<String>> = _recentlyPlayed.asStateFlow()

    private val _vibeScores = MutableStateFlow(loadVibeScores(userKey("vibes")))
    val vibeScores: StateFlow<Map<String, Int>> = _vibeScores.asStateFlow()

    private val _servers = MutableStateFlow(loadServers())
    val servers: StateFlow<List<NetworkServer>> = _servers.asStateFlow()

    private fun userKey(base: String): String {
        val uid = _currentUser.value?.id ?: "guest"
        return "${uid}_$base"
    }

    fun updateSettings(transform: (AuraSettings) -> AuraSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        saveSettings(next)
    }

    fun markAudioPermissionAsked() {
        updateSettings { it.copy(audioPermissionAsked = true) }
    }

    fun signIn(displayName: String, loginMethod: String, identifier: String, password: String = ""): UserProfile {
        val cleanId = identifier.trim().lowercase().replace(Regex("[^a-z0-9@._+-]"), "_")
        val profile = UserProfile(
            id = "${loginMethod}_$cleanId",
            displayName = displayName.trim().ifBlank { identifier.substringBefore("@").ifBlank { "Listener" } },
            loginMethod = loginMethod,
            identifier = identifier.trim(),
            passwordHash = password.hashCode().toString()
        )
        _currentUser.value = profile
        prefs.edit().putString("current_user", JSONObject().apply {
            put("id", profile.id)
            put("displayName", profile.displayName)
            put("loginMethod", profile.loginMethod)
            put("identifier", profile.identifier)
            put("passwordHash", profile.passwordHash)
        }.toString()).apply()
        reloadUserData()
        return profile
    }

    fun signOut() {
        _currentUser.value = null
        prefs.edit().remove("current_user").apply()
        reloadUserData()
    }

    private fun reloadUserData() {
        _favorites.value = loadStringSet(userKey("favorites"))
        _playlists.value = loadPlaylists(userKey("playlists"))
        _recentlyPlayed.value = loadStringList(userKey("recent"))
        _vibeScores.value = loadVibeScores(userKey("vibes"))
    }

    fun toggleFavorite(trackId: String, vibeTag: String = "") {
        val current = _favorites.value.toMutableSet()
        if (trackId in current) current.remove(trackId) else {
            current.add(trackId)
            if (vibeTag.isNotBlank()) boostVibe(vibeTag, 3)
        }
        _favorites.value = current
        prefs.edit().putStringSet(userKey("favorites"), current).apply()
    }

    fun recordPlay(trackId: String, vibeTag: String) {
        val updated = (listOf(trackId) + _recentlyPlayed.value.filterNot { it == trackId }).take(40)
        _recentlyPlayed.value = updated
        prefs.edit().putString(userKey("recent"), JSONArray(updated).toString()).apply()
        if (vibeTag.isNotBlank()) boostVibe(vibeTag, 2)
    }

    private fun boostVibe(vibe: String, points: Int) {
        val map = _vibeScores.value.toMutableMap()
        map[vibe] = (map[vibe] ?: 0) + points
        _vibeScores.value = map
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(userKey("vibes"), obj.toString()).apply()
    }

    fun topUserVibe(): String = _vibeScores.value.maxByOrNull { it.value }?.key ?: "Late Night Chill"

    fun createPlaylist(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val next = _playlists.value + UserPlaylist(id = "pl_${System.currentTimeMillis()}", name = clean)
        _playlists.value = next
        savePlaylists(userKey("playlists"), next)
    }

    fun addTrackToPlaylist(playlistId: String, trackId: String) {
        val next = _playlists.value.map { pl ->
            if (pl.id == playlistId && trackId !in pl.trackIds) pl.copy(trackIds = pl.trackIds + trackId) else pl
        }
        _playlists.value = next
        savePlaylists(userKey("playlists"), next)
    }

    fun deletePlaylist(playlistId: String) {
        val next = _playlists.value.filterNot { it.id == playlistId }
        _playlists.value = next
        savePlaylists(userKey("playlists"), next)
    }

    fun addServer(name: String, protocol: String, hostUrl: String, username: String) {
        val next = _servers.value + NetworkServer("srv_${System.currentTimeMillis()}", name.ifBlank { protocol }, protocol, hostUrl.trim(), username.trim())
        _servers.value = next
        saveServers(next)
    }

    fun removeServer(id: String) {
        val next = _servers.value.filterNot { it.id == id }
        _servers.value = next
        saveServers(next)
    }

    fun exportBackupSummary(): String {
        val user = _currentUser.value?.displayName ?: "Guest"
        return "Backup ready for $user: ${_favorites.value.size} favorites, ${_playlists.value.size} playlists, ${_recentlyPlayed.value.size} recent plays."
    }

    private fun loadCurrentUser(): UserProfile? {
        val raw = prefs.getString("current_user", null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            UserProfile(o.optString("id"), o.optString("displayName"), o.optString("loginMethod"), o.optString("identifier"), o.optString("passwordHash"))
        }.getOrNull()
    }

    private fun loadStringSet(key: String): Set<String> = prefs.getStringSet(key, emptySet())?.toSet() ?: emptySet()

    private fun loadStringList(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    private fun loadVibeScores(key: String): Map<String, Int> {
        val raw = prefs.getString(key, null) ?: return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            buildMap { o.keys().forEach { k -> put(k, o.optInt(k, 0)) } }
        }.getOrDefault(emptyMap())
    }

    private fun loadPlaylists(key: String): List<UserPlaylist> {
        val raw = prefs.getString(key, null) ?: return listOf(UserPlaylist("pl_default", "Late Night Favorites"))
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val idsArr = o.optJSONArray("trackIds") ?: JSONArray()
                val ids = (0 until idsArr.length()).map { idsArr.optString(it) }
                UserPlaylist(o.optString("id"), o.optString("name"), ids)
            }
        }.getOrDefault(emptyList())
    }

    private fun savePlaylists(key: String, list: List<UserPlaylist>) {
        val arr = JSONArray()
        list.forEach { pl ->
            arr.put(JSONObject().apply {
                put("id", pl.id); put("name", pl.name); put("trackIds", JSONArray(pl.trackIds))
            })
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private fun loadServers(): List<NetworkServer> {
        val raw = prefs.getString("network_servers", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                NetworkServer(o.optString("id"), o.optString("name"), o.optString("protocol"), o.optString("hostUrl"), o.optString("username"))
            }
        }.getOrDefault(emptyList())
    }

    private fun saveServers(list: List<NetworkServer>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id); put("name", s.name); put("protocol", s.protocol); put("hostUrl", s.hostUrl); put("username", s.username)
            })
        }
        prefs.edit().putString("network_servers", arr.toString()).apply()
    }

    private fun loadSettings(): AuraSettings {
        val raw = prefs.getString("aura_settings", null) ?: return AuraSettings()
        return runCatching {
            val o = JSONObject(raw)
            AuraSettings(
                fullLiquidGlass = o.optBoolean("fullLiquidGlass", true),
                themeStyle = o.optString("themeStyle", "Liquid Glass"),
                glassClarity = o.optDouble("glassClarity", 0.42).toFloat(),
                accentPresetIndex = o.optInt("accentPresetIndex", 0),
                dynamicCoverGlow = o.optBoolean("dynamicCoverGlow", true),
                amoledBlack = o.optBoolean("amoledBlack", true),
                coverArtScale = o.optDouble("coverArtScale", 0.94).toFloat(),
                startupTab = o.optString("startupTab", "Home"),
                audioOutputMode = o.optString("audioOutputMode", "Hi-Res Exclusive"),
                autoMixEnabled = o.optBoolean("autoMixEnabled", true),
                crossfadeSeconds = o.optInt("crossfadeSeconds", 4),
                replayGainEnabled = o.optBoolean("replayGainEnabled", true),
                normalizationPreAmpDb = o.optDouble("normalizationPreAmpDb", 0.0).toFloat(),
                spatialAudioEnabled = o.optBoolean("spatialAudioEnabled", false),
                musicHapticsEnabled = o.optBoolean("musicHapticsEnabled", true),
                headphoneResumeMode = o.optString("headphoneResumeMode", "Wired & Bluetooth"),
                sleepTimerMinutes = o.optInt("sleepTimerMinutes", 0),
                eqPreset = o.optString("eqPreset", "Flat"),
                syncedLyricsEnabled = o.optBoolean("syncedLyricsEnabled", true),
                wordByWordLyrics = o.optBoolean("wordByWordLyrics", true),
                lyricsTranslation = o.optBoolean("lyricsTranslation", false),
                lyricsRomanization = o.optBoolean("lyricsRomanization", false),
                downloadFormat = o.optString("downloadFormat", "FLAC"),
                downloadQuality = o.optString("downloadQuality", "Hi-Res 24-bit"),
                downloadFolder = o.optString("downloadFolder", "Music/AuraGlass"),
                folderTemplate = o.optString("folderTemplate", "{Artist}/{Album}/{Track} - {Title}"),
                embedArtworkAndLyrics = o.optBoolean("embedArtworkAndLyrics", true),
                concurrentDownloads = o.optInt("concurrentDownloads", 3),
                autoScanLibrary = o.optBoolean("autoScanLibrary", true),
                cueSheetSupport = o.optBoolean("cueSheetSupport", true),
                minDurationSec = o.optInt("minDurationSec", 10),
                homeFeedCountry = o.optString("homeFeedCountry", "India"),
                autoUpdateExtensions = o.optBoolean("autoUpdateExtensions", true),
                radioAndPodcastsEnabled = o.optBoolean("radioAndPodcastsEnabled", true),
                audioPermissionAsked = o.optBoolean("audioPermissionAsked", false)
            )
        }.getOrDefault(AuraSettings())
    }

    private fun saveSettings(s: AuraSettings) {
        val o = JSONObject().apply {
            put("fullLiquidGlass", s.fullLiquidGlass)
            put("themeStyle", s.themeStyle)
            put("glassClarity", s.glassClarity.toDouble())
            put("accentPresetIndex", s.accentPresetIndex)
            put("dynamicCoverGlow", s.dynamicCoverGlow)
            put("amoledBlack", s.amoledBlack)
            put("coverArtScale", s.coverArtScale.toDouble())
            put("startupTab", s.startupTab)
            put("audioOutputMode", s.audioOutputMode)
            put("autoMixEnabled", s.autoMixEnabled)
            put("crossfadeSeconds", s.crossfadeSeconds)
            put("replayGainEnabled", s.replayGainEnabled)
            put("normalizationPreAmpDb", s.normalizationPreAmpDb.toDouble())
            put("spatialAudioEnabled", s.spatialAudioEnabled)
            put("musicHapticsEnabled", s.musicHapticsEnabled)
            put("headphoneResumeMode", s.headphoneResumeMode)
            put("sleepTimerMinutes", s.sleepTimerMinutes)
            put("eqPreset", s.eqPreset)
            put("syncedLyricsEnabled", s.syncedLyricsEnabled)
            put("wordByWordLyrics", s.wordByWordLyrics)
            put("lyricsTranslation", s.lyricsTranslation)
            put("lyricsRomanization", s.lyricsRomanization)
            put("downloadFormat", s.downloadFormat)
            put("downloadQuality", s.downloadQuality)
            put("downloadFolder", s.downloadFolder)
            put("folderTemplate", s.folderTemplate)
            put("embedArtworkAndLyrics", s.embedArtworkAndLyrics)
            put("concurrentDownloads", s.concurrentDownloads)
            put("autoScanLibrary", s.autoScanLibrary)
            put("cueSheetSupport", s.cueSheetSupport)
            put("minDurationSec", s.minDurationSec)
            put("homeFeedCountry", s.homeFeedCountry)
            put("autoUpdateExtensions", s.autoUpdateExtensions)
            put("radioAndPodcastsEnabled", s.radioAndPodcastsEnabled)
            put("audioPermissionAsked", s.audioPermissionAsked)
        }
        prefs.edit().putString("aura_settings", o.toString()).apply()
    }
}
