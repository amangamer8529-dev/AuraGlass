package com.amangamer.auraglass.player

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

object LocalLibraryScanner {
    private val losslessExtensions = setOf("flac", "alac", "wav", "aiff", "aif", "ape", "wv", "dsf", "dff")

    suspend fun scanTracks(context: Context): List<MusicTrack> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<MusicTrack>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.SIZE
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection, selection, null, sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
            val albumArtBase = Uri.parse("content://media/external/audio/albumart")

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val duration = cursor.getLong(durCol)
                if (duration < 5_000L) continue
                val displayName = cursor.getString(nameCol) ?: ""
                val ext = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
                val mime = cursor.getString(mimeCol) ?: "audio/*"
                val sizeBytes = cursor.getLong(sizeCol)
                val formatLabel = when {
                    ext.isNotEmpty() -> ext.uppercase(Locale.ROOT)
                    mime.contains("flac", true) -> "FLAC"
                    mime.contains("alac", true) -> "ALAC"
                    mime.contains("wav", true) -> "WAV"
                    mime.contains("opus", true) -> "OPUS"
                    mime.contains("ogg", true) -> "OGG"
                    mime.contains("mp4", true) || mime.contains("aac", true) -> "AAC"
                    else -> "MP3"
                }
                val isLossless = ext in losslessExtensions || mime.contains("flac", true) || mime.contains("wav", true) || mime.contains("alac", true)
                val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                val albumArtUri = ContentUris.withAppendedId(albumArtBase, cursor.getLong(albumIdCol))
                val estBitrateKbps = if (duration > 0L && sizeBytes > 0L) ((sizeBytes * 8L) / duration).toInt() else 0
                val sampleRate = readSampleRate(context, contentUri)
                val isHiRes = isLossless && (sampleRate > 48_000 || estBitrateKbps > 1_200)
                val bitDepth = when { isHiRes -> 24; isLossless -> 16; else -> 0 }

                tracks += MusicTrack(
                    id = id.toString(),
                    title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: displayName,
                    artist = cursor.getString(artistCol)?.takeIf { it != "<unknown>" } ?: "Unknown Artist",
                    album = cursor.getString(albumCol)?.takeIf { it != "<unknown>" } ?: "Unknown Album",
                    contentUri = contentUri,
                    artworkUri = albumArtUri,
                    durationMs = duration,
                    mimeType = mime,
                    formatLabel = formatLabel,
                    sampleRateHz = sampleRate,
                    bitrateKbps = estBitrateKbps,
                    bitDepth = bitDepth,
                    isLossless = isLossless,
                    isHiRes = isHiRes,
                    sizeBytes = sizeBytes
                )
            }
        }
        tracks
    }

    private fun readSampleRate(context: Context, uri: Uri): Int {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull() ?: 0
        } catch (_: Exception) { 0 } finally { try { retriever.release() } catch (_: Exception) {} }
    }
}
