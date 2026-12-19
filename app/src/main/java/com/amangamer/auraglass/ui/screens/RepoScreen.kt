package com.amangamer.auraglass.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.amangamer.auraglass.extensions.ExtensionRepo
import com.amangamer.auraglass.extensions.InstalledExtension
import com.amangamer.auraglass.extensions.RemoteExtension
import com.amangamer.auraglass.ui.components.GlassCard
import com.amangamer.auraglass.ui.components.GlassIconCircle
import com.amangamer.auraglass.ui.theme.LocalGlassConfig

@Composable
fun RepoScreen(
    repos: List<ExtensionRepo>,
    catalog: List<RemoteExtension>,
    installed: List<InstalledExtension>,
    statusMessage: String?,
    onAddRepo: (String) -> Unit,
    onRemoveRepo: (String) -> Unit,
    onRefreshRepos: () -> Unit,
    onInstallOrUpdate: (RemoteExtension) -> Unit,
    onUninstall: (String) -> Unit,
    onToggleEnabled: (String) -> Unit,
    onMovePriorityUp: (String) -> Unit
) {
    val cfg = LocalGlassConfig.current
    var repoUrlInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 52.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Repositories", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text("Add GitHub repos with registry.json to install & update extensions", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                }
                GlassIconCircle(onClick = onRefreshRepos) { Icon(Icons.Rounded.Refresh, "Refresh", tint = cfg.accent, modifier = Modifier.size(20.dp).align(Alignment.Center)) }
            }
        }
        if (!statusMessage.isNullOrBlank()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Text(statusMessage, color = cfg.accent, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
                }
            }
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = repoUrlInput, onValueChange = { repoUrlInput = it },
                        placeholder = { Text("https://github.com/user/repo or registry.json URL", color = Color.White.copy(alpha = 0.45f), fontSize = 12.sp) },
                        singleLine = true, shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = cfg.accent, unfocusedBorderColor = Color.White.copy(alpha = 0.2f), focusedTextColor = Color.White, unfocusedTextColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { if (repoUrlInput.isNotBlank()) { onAddRepo(repoUrlInput); repoUrlInput = "" } },
                        colors = ButtonDefaults.buttonColors(containerColor = cfg.accent), shape = RoundedCornerShape(50), modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = Color(0xFF00141F))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Extension Repository", color = Color(0xFF00141F), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        item { Text("Connected Sources (${repos.size})", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp) }
        items(repos, key = { it.url }) { repo ->
            GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(repo.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(repo.url, color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onRemoveRepo(repo.url) }) { Icon(Icons.Rounded.Delete, "Remove repo", tint = Color.White.copy(alpha = 0.65f)) }
                }
            }
        }
        if (installed.isNotEmpty()) {
            item { Text("Installed & Priority (${installed.size})", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp) }
            items(installed, key = { it.id }) { ext ->
                GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        ExtensionIcon(ext.iconUrl)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${ext.name} v${ext.version}", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text("Priority #${ext.priority + 1}", color = cfg.accent, fontSize = 11.sp)
                        }
                        IconButton(onClick = { onMovePriorityUp(ext.id) }) { Icon(Icons.Rounded.ArrowUpward, "Move Up", tint = Color.White) }
                        Switch(checked = ext.enabled, onCheckedChange = { onToggleEnabled(ext.id) })
                        IconButton(onClick = { onUninstall(ext.id) }) { Icon(Icons.Rounded.Delete, "Uninstall", tint = Color(0xFFF87171)) }
                    }
                }
            }
        }
        item { Text("Available Extensions (${catalog.size})", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp) }
        items(catalog, key = { "${it.repoUrl}:${it.id}" }) { ext ->
            val inst = installed.firstOrNull { it.id == ext.id }
            val actionLabel = when { inst == null -> "Install"; inst.version != ext.version -> "Update"; else -> "Installed" }
            GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ExtensionIcon(ext.iconUrl)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(ext.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("v${ext.version} • ${ext.description}", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onInstallOrUpdate(ext) }, enabled = actionLabel != "Installed", shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = if (actionLabel == "Update") Color(0xFFFBBF24) else cfg.accent)
                    ) { Text(actionLabel, color = Color(0xFF00141F), fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun ExtensionIcon(url: String) {
    Box(modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.08f)), contentAlignment = Alignment.Center) {
        if (url.isNotBlank()) AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Icon(Icons.Rounded.Extension, null, tint = Color.White.copy(alpha = 0.7f))
    }
}
