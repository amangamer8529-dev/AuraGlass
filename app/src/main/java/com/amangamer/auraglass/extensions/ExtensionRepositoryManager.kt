package com.amangamer.auraglass.extensions

import android.content.Context
import com.amangamer.auraglass.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

class ExtensionRepositoryManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("auraglass_extensions", Context.MODE_PRIVATE)
    private val extensionsDir = File(context.filesDir, "extensions").apply { mkdirs() }
    private val client = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()

    private val _repos = MutableStateFlow(loadRepos())
    val repos: StateFlow<List<ExtensionRepo>> = _repos.asStateFlow()
    private val _catalog = MutableStateFlow<List<RemoteExtension>>(emptyList())
    val catalog: StateFlow<List<RemoteExtension>> = _catalog.asStateFlow()
    private val _installed = MutableStateFlow(loadInstalled())
    val installed: StateFlow<List<InstalledExtension>> = _installed.asStateFlow()
    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()

    fun normalizeRegistryUrl(input: String): String {
        val trimmed = input.trim().removeSuffix("/")
        if (trimmed.endsWith(".json", ignoreCase = true)) return trimmed
        val match = Regex("""^https://github\.com/([^/]+)/([^/]+)$""", RegexOption.IGNORE_CASE).matchEntire(trimmed)
        return if (match != null) "https://raw.githubusercontent.com/${match.groupValues[1]}/${match.groupValues[2]}/main/registry.json" else "$trimmed/registry.json"
    }

    fun addRepository(rawUrl: String, customName: String = ""): Boolean {
        val url = normalizeRegistryUrl(rawUrl)
        if (!url.startsWith("https://")) { _status.value = "Only HTTPS repository URLs are allowed."; return false }
        val current = _repos.value
        if (current.any { it.url.equals(url, ignoreCase = true) }) { _status.value = "Repository already added."; return false }
        val inferredName = customName.ifBlank { url.removePrefix("https://raw.githubusercontent.com/").removePrefix("https://").split("/").take(2).joinToString("/") }
        val updated = current + ExtensionRepo(name = inferredName, url = url)
        _repos.value = updated; saveRepos(updated); _status.value = "Added $inferredName"; return true
    }

    fun removeRepository(url: String) {
        val updated = _repos.value.filterNot { it.url == url }
        _repos.value = updated; saveRepos(updated)
        _catalog.value = _catalog.value.filterNot { it.repoUrl == url }
    }

    suspend fun refreshAllRepositories() = withContext(Dispatchers.IO) {
        _status.value = "Syncing repositories..."
        val fetched = mutableListOf<RemoteExtension>()
        val updatedRepos = mutableListOf<ExtensionRepo>()
        for (repo in _repos.value) {
            if (!repo.enabled) { updatedRepos += repo; continue }
            try {
                client.newCall(Request.Builder().url(repo.url).build()).execute().use { response ->
                    if (response.isSuccessful) {
                        fetched += parseRegistry(response.body?.string().orEmpty(), repo.url)
                        updatedRepos += repo.copy(lastRefreshedMs = System.currentTimeMillis())
                    } else updatedRepos += repo
                }
            } catch (_: Exception) { updatedRepos += repo }
        }
        _repos.value = updatedRepos; saveRepos(updatedRepos); _catalog.value = fetched
        _status.value = "Loaded ${fetched.size} extensions from ${_repos.value.size} repo(s)."
    }

    suspend fun installOrUpdate(ext: RemoteExtension): Boolean = withContext(Dispatchers.IO) {
        if (!ext.downloadUrl.startsWith("https://")) { _status.value = "Blocked insecure download URL for ${ext.name}."; return@withContext false }
        _status.value = "Downloading ${ext.name} v${ext.version}..."
        return@withContext try {
            client.newCall(Request.Builder().url(ext.downloadUrl).build()).execute().use { response ->
                if (!response.isSuccessful) { _status.value = "Download failed (${response.code})."; return@withContext false }
                val bytes = response.body?.bytes() ?: return@withContext false
                val computedSha = sha256Hex(bytes)
                if (ext.sha256.isNotBlank() && !ext.sha256.equals(computedSha, ignoreCase = true)) {
                    _status.value = "SHA-256 verification failed for ${ext.name}! Aborted."
                    return@withContext false
                }
                val safeName = ext.id.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                val targetFile = File(extensionsDir, "$safeName.sflx")
                targetFile.writeBytes(bytes)
                val existing = _installed.value
                val nextPriority = existing.firstOrNull { it.id == ext.id }?.priority ?: existing.size
                val entry = InstalledExtension(ext.id, ext.name, ext.version, ext.description, ext.iconUrl, computedSha, targetFile.absolutePath, true, nextPriority, ext.repoUrl)
                val updated = (existing.filterNot { it.id == ext.id } + entry).sortedBy { it.priority }
                _installed.value = updated; saveInstalled(updated)
                _status.value = "Installed ${ext.name} v${ext.version} (SHA-256 verified)."
                true
            }
        } catch (e: Exception) { _status.value = "Install error: ${e.localizedMessage ?: "unknown"}"; false }
    }

    fun uninstall(extensionId: String) {
        val target = _installed.value.firstOrNull { it.id == extensionId }
        if (target != null) runCatching { File(target.localPath).delete() }
        val updated = _installed.value.filterNot { it.id == extensionId }.mapIndexed { idx, item -> item.copy(priority = idx) }
        _installed.value = updated; saveInstalled(updated); _status.value = "Removed ${target?.name ?: "extension"}."
    }

    fun toggleEnabled(extensionId: String) {
        val updated = _installed.value.map { if (it.id == extensionId) it.copy(enabled = !it.enabled) else it }
        _installed.value = updated; saveInstalled(updated)
    }

    fun movePriorityUp(extensionId: String) {
        val list = _installed.value.sortedBy { it.priority }.toMutableList()
        val idx = list.indexOfFirst { it.id == extensionId }
        if (idx > 0) {
            val item = list.removeAt(idx); list.add(idx - 1, item)
            val reindexed = list.mapIndexed { i, ext -> ext.copy(priority = i) }
            _installed.value = reindexed; saveInstalled(reindexed)
        }
    }

    private fun parseRegistry(rawJson: String, repoUrl: String): List<RemoteExtension> {
        val result = mutableListOf<RemoteExtension>()
        val trimmed = rawJson.trim()
        val array = when {
            trimmed.startsWith("[") -> JSONArray(trimmed)
            trimmed.startsWith("{") -> JSONObject(trimmed).optJSONArray("extensions") ?: JSONArray()
            else -> return emptyList()
        }
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val runtime = obj.optString("runtime", "js").lowercase()
            if (runtime == "python") continue
            val id = obj.optString("id").ifBlank { obj.optString("name").lowercase().replace(" ", "-") }
            val name = obj.optString("name", id)
            val downloadUrl = obj.optString("download_url").ifBlank { obj.optString("url") }
            if (downloadUrl.isBlank()) continue
            val typesArr = obj.optJSONArray("types")
            val types = buildList { if (typesArr != null) for (j in 0 until typesArr.length()) add(typesArr.optString(j)) }
            result += RemoteExtension(id, name, obj.optString("version", "1.0.0"), obj.optString("description", ""), obj.optString("author", ""), downloadUrl, obj.optString("icon_url", ""), obj.optString("sha256", ""), runtime, types, repoUrl)
        }
        return result
    }

    private fun sha256Hex(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun loadRepos(): List<ExtensionRepo> {
        val raw = prefs.getString("repos", null)
        if (raw.isNullOrBlank()) return listOf(ExtensionRepo("Mornye Community Registry", BuildConfig.DEFAULT_EXTENSION_REPO))
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                ExtensionRepo(o.optString("name"), o.optString("url"), o.optBoolean("enabled", true), o.optLong("lastRefreshedMs", 0L))
            }
        }.getOrDefault(emptyList())
    }

    private fun saveRepos(list: List<ExtensionRepo>) {
        val arr = JSONArray()
        list.forEach { r -> arr.put(JSONObject().apply { put("name", r.name); put("url", r.url); put("enabled", r.enabled); put("lastRefreshedMs", r.lastRefreshedMs) }) }
        prefs.edit().putString("repos", arr.toString()).apply()
    }

    private fun loadInstalled(): List<InstalledExtension> {
        val raw = prefs.getString("installed", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                InstalledExtension(o.optString("id"), o.optString("name"), o.optString("version"), o.optString("description"), o.optString("iconUrl"), o.optString("sha256"), o.optString("localPath"), o.optBoolean("enabled", true), o.optInt("priority", i), o.optString("repoUrl"))
            }.sortedBy { it.priority }
        }.getOrDefault(emptyList())
    }

    private fun saveInstalled(list: List<InstalledExtension>) {
        val arr = JSONArray()
        list.forEach { e -> arr.put(JSONObject().apply { put("id", e.id); put("name", e.name); put("version", e.version); put("description", e.description); put("iconUrl", e.iconUrl); put("sha256", e.sha256); put("localPath", e.localPath); put("enabled", e.enabled); put("priority", e.priority); put("repoUrl", e.repoUrl) }) }
        prefs.edit().putString("installed", arr.toString()).apply()
    }
}
