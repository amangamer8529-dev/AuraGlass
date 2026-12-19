package com.amangamer.auraglass.extensions

data class ExtensionRepo(val name: String, val url: String, val enabled: Boolean = true, val lastRefreshedMs: Long = 0L)

data class RemoteExtension(
    val id: String, val name: String, val version: String, val description: String,
    val author: String = "", val downloadUrl: String, val iconUrl: String = "",
    val sha256: String = "", val runtime: String = "js",
    val types: List<String> = emptyList(), val repoUrl: String = ""
)

data class InstalledExtension(
    val id: String, val name: String, val version: String, val description: String,
    val iconUrl: String = "", val sha256: String = "", val localPath: String,
    val enabled: Boolean = true, val priority: Int = 0, val repoUrl: String = ""
)
