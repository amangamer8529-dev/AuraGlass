package com.amangamer.auraglass.updater

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.amangamer.auraglass.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(val latestVersion: String, val changelog: String, val apkDownloadUrl: String, val sha256Url: String? = null, val releasePageUrl: String)

object AppUpdater {
    private val client = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(60, TimeUnit.SECONDS).build()

    suspend fun checkForUpdates(): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val apiUrl = "https://api.github.com/repos/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/latest"
            val req = Request.Builder().url(apiUrl).header("Accept", "application/vnd.github+json").build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val json = JSONObject(resp.body?.string().orEmpty())
                val tag = json.optString("tag_name").removePrefix("v").removePrefix("V").trim()
                if (tag.isBlank() || !isNewerVersion(tag, BuildConfig.VERSION_NAME)) return@runCatching null
                val assets = json.optJSONArray("assets") ?: return@runCatching null
                var apkUrl = ""
                var shaUrl: String? = null
                for (i in 0 until assets.length()) {
                    val a = assets.optJSONObject(i) ?: continue
                    val name = a.optString("name")
                    val url = a.optString("browser_download_url")
                    when {
                        name.endsWith(".apk", true) && apkUrl.isBlank() -> apkUrl = url
                        name.equals("SHA256SUMS.txt", true) -> shaUrl = url
                    }
                }
                if (apkUrl.isBlank()) return@runCatching null
                AppUpdateInfo(tag, json.optString("body", "Bug fixes and improvements."), apkUrl, shaUrl, json.optString("html_url", ""))
            }
        }
    }

    suspend fun downloadAndLaunchInstaller(context: Context, update: AppUpdateInfo, onProgress: (Int) -> Unit): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val apkFile = File(File(context.cacheDir, "updates").apply { mkdirs() }, "AuraGlass-${update.latestVersion}.apk")
            client.newCall(Request.Builder().url(update.apkDownloadUrl).build()).execute().use { resp ->
                if (!resp.isSuccessful) error("Download failed: HTTP ${resp.code}")
                val body = resp.body ?: error("Empty download body")
                val total = body.contentLength()
                var downloaded = 0L
                body.byteStream().use { input ->
                    apkFile.outputStream().use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buf); if (read == -1) break
                            output.write(buf, 0, read); downloaded += read
                            if (total > 0L) onProgress(((downloaded * 100) / total).toInt().coerceIn(0, 100))
                        }
                    }
                }
            }
            if (!update.sha256Url.isNullOrBlank()) {
                val expected = fetchExpectedSha256(update.sha256Url)
                if (!expected.isNullOrBlank() && !expected.equals(fileSha256(apkFile), true)) {
                    apkFile.delete(); error("APK SHA-256 checksum mismatch! Update cancelled.")
                }
            }
            withContext(Dispatchers.Main) {
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
                context.startActivity(Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                })
            }
        }
    }

    private fun fetchExpectedSha256(url: String): String? = runCatching {
        client.newCall(Request.Builder().url(url).build()).execute().use { r ->
            if (!r.isSuccessful) return@use null
            r.body?.string().orEmpty().lineSequence().firstOrNull { it.contains(".apk", true) }?.trim()?.split(Regex("\\s+"))?.firstOrNull()?.takeIf { it.length == 64 }
        }
    }.getOrNull()

    private fun fileSha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { inp -> val b = ByteArray(16 * 1024); while (true) { val n = inp.read(b); if (n == -1) break; md.update(b, 0, n) } }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun isNewerVersion(remote: String, local: String): Boolean {
        val r = remote.split(".").map { it.toIntOrNull() ?: 0 }
        val l = local.split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(r.size, l.size)) {
            val rv = r.getOrElse(i) { 0 }; val lv = l.getOrElse(i) { 0 }
            if (rv != lv) return rv > lv
        }
        return false
    }
}
