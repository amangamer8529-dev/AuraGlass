package com.amangamer.auraglass.data

import android.content.Context
import android.net.Uri
import android.os.Environment
import com.amangamer.auraglass.player.LrcParser
import com.amangamer.auraglass.player.LyricLine
import com.amangamer.auraglass.player.MusicTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class VibeCategory(
    val title: String,
    val subtitle: String,
    val searchQuery: String
)

object MusicDiscoveryService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    val vibes = listOf(
        VibeCategory("Late Night Chill", "Smooth synths & midnight vibes", "The Weeknd"),
        VibeCategory("Bollywood & Desi", "Top Hindi & Punjabi hits", "Arijit Singh"),
        VibeCategory("High Energy", "Workout & hype anthems", "Travis Scott"),
        VibeCategory("Anime OST", "Epic anime openings & themes", "Jujutsu Kaisen"),
        VibeCategory("Focus & Study", "Lo-fi beats & ambient instrumentals", "Lofi Girl"),
        VibeCategory("Phonk & Bass", "Heavy 808s & drift phonk", "Kordhell"),
        VibeCategory("Audiophile Hi-Res", "Crisp mastering & acoustic classics", "Daft Punk")
    )

    suspend fun searchOnlineTracks(query: String, country: String = "India", limit: Int = 20): List<MusicTrack> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val cc = when (country) {
                "United States" -> "US"
                "United Kingdom" -> "GB"
                "Japan" -> "JP"
                "South Korea" -> "KR"
                else -> "IN"
            }
            val url = "https://itunes.apple.com/search?term=$encoded&entity=song&country=$cc&limit=$limit"
            client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val json = JSONObject(resp.body?.string().orEmpty())
                val arr = json.optJSONArray("results") ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val streamUrl = o.optString("previewUrl")
                        if (streamUrl.isBlank()) continue
                        val art = o.optString("artworkUrl100").replace("100x100bb", "600x600bb")
                        add(
                            MusicTrack(
                                id = "online_${o.optLong("trackId", i.toLong())}",
                                title = o.optString("trackName", "Unknown"),
                                artist = o.optString("artistName", "Unknown Artist"),
                                album = o.optString("collectionName", "Single"),
                                contentUri = Uri.parse(streamUrl),
                                artworkUri = if (art.isNotBlank()) Uri.parse(art) else null,
                                durationMs = o.optLong("trackTimeMillis", 30_000L),
                                mimeType = "audio/mp4",
                                formatLabel = "AAC",
                                sampleRateHz = 44100,
                                bitrateKbps = 256,
                                bitDepth = 16,
                                isLossless = false,
                                isHiRes = false,
                                sizeBytes = 0L
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchSyncedLyrics(title: String, artist: String): List<LyricLine> = withContext(Dispatchers.IO) {
        runCatching {
            val q = URLEncoder.encode("$title $artist", "UTF-8")
            val url = "https://lrclib.net/api/search?q=$q"
            client.newCall(Request.Builder().url(url).header("User-Agent", "AuraGlass/2.0").build()).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                val arr = JSONArray(resp.body?.string().orEmpty())
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    val synced = item.optString("syncedLyrics")
                    if (synced.isNotBlank()) {
                        val parsed = LrcParser.parse(synced)
                        if (parsed.isNotEmpty()) return@runCatching parsed
                    }
                }
                val first = arr.optJSONObject(0)
                val plain = first?.optString("plainLyrics").orEmpty()
                if (plain.isNotBlank()) {
                    plain.lines().filter { it.isNotBlank() }.mapIndexed { idx, line ->
                        LyricLine(idx * 3_500L, line.trim())
                    }
                } else emptyList()
            }
        }.getOrDefault(emptyList())
    }

    suspend fun downloadTrack(context: Context, track: MusicTrack): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val url = track.contentUri.toString()
            if (!url.startsWith("http")) error("Track is already saved locally.")
            val safeTitle = "${track.artist} - ${track.title}".replace(Regex("[^a-zA-Z0-9 ._-]"), "").take(80)
            val musicDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "AuraGlass").apply { mkdirs() }
            val outFile = File(musicDir, "$safeTitle.m4a")
            client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
                if (!resp.isSuccessful) error("Download failed (HTTP ${resp.code})")
                val bytes = resp.body?.bytes() ?: error("Empty audio response")
                outFile.writeBytes(bytes)
            }
            outFile
        }
    }

    fun listDownloadedTracks(context: Context): List<MusicTrack> {
        val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_MUSIC), "AuraGlass")
        if (!dir.exists()) return emptyList()
        return dir.listFiles()
            ?.filter { it.isFile && it.length() > 1024 }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                val base = file.nameWithoutExtension
                val parts = base.split(" - ", limit = 2)
                val artist = if (parts.size == 2) parts[0] else "Downloaded"
                val title = if (parts.size == 2) parts[1] else base
                val ext = file.extension.uppercase().ifBlank { "M4A" }
                MusicTrack(
                    id = "dl_${file.name.hashCode()}",
                    title = title,
                    artist = artist,
                    album = "AuraGlass Downloads",
                    contentUri = Uri.fromFile(file),
                    artworkUri = null,
                    durationMs = 30_000L,
                    mimeType = "audio/mp4",
                    formatLabel = ext,
                    sampleRateHz = 44100,
                    bitrateKbps = 256,
                    bitDepth = 16,
                    isLossless = ext in setOf("FLAC", "ALAC", "WAV"),
                    isHiRes = false,
                    sizeBytes = file.length()
                )
            } ?: emptyList()
    }
}
