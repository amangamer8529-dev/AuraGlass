package com.amangamer.auraglass.player

import android.net.Uri

data class MusicTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val contentUri: Uri,
    val artworkUri: Uri? = null,
    val durationMs: Long = 0L,
    val mimeType: String = "audio/*",
    val formatLabel: String = "AUDIO",
    val sampleRateHz: Int = 0,
    val bitrateKbps: Int = 0,
    val bitDepth: Int = 0,
    val isLossless: Boolean = false,
    val isHiRes: Boolean = false,
    val sizeBytes: Long = 0L
) {
    val qualityBadge: String
        get() = when {
            isHiRes -> "Hi-Res Lossless"
            isLossless -> "Lossless"
            bitrateKbps >= 256 -> "High Quality"
            else -> formatLabel
        }

    val qualityDetail: String
        get() = buildString {
            append(formatLabel)
            if (bitDepth > 0) append(" • ${bitDepth}-bit")
            if (sampleRateHz > 0) {
                val khz = sampleRateHz / 1000.0
                val formatted = if (khz % 1.0 == 0.0) khz.toInt().toString() else String.format("%.1f", khz)
                append(" / $formatted kHz")
            }
            if (bitrateKbps > 0) append(" • $bitrateKbps kbps")
        }
}

data class LyricLine(val timeMs: Long, val text: String)

object LrcParser {
    private val lineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?](.*)""")
    fun parse(raw: String): List<LyricLine> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence().mapNotNull { line ->
            val match = lineRegex.matchEntire(line.trim()) ?: return@mapNotNull null
            val mins = match.groupValues[1].toLongOrNull() ?: 0L
            val secs = match.groupValues[2].toLongOrNull() ?: 0L
            val fracStr = match.groupValues[3]
            val millis = when (fracStr.length) {
                1 -> fracStr.toLong() * 100
                2 -> fracStr.toLong() * 10
                3 -> fracStr.toLong()
                else -> 0L
            }
            val text = match.groupValues[4].trim()
            if (text.isEmpty()) null else LyricLine((mins * 60 + secs) * 1000 + millis, text)
        }.sortedBy { it.timeMs }.toList()
    }
}
