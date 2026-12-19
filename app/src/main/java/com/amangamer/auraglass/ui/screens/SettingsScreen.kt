package com.amangamer.auraglass.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amangamer.auraglass.BuildConfig
import com.amangamer.auraglass.ui.components.GlassCard
import com.amangamer.auraglass.ui.theme.GlassConfig
import com.amangamer.auraglass.ui.theme.GlassThemeController
import com.amangamer.auraglass.ui.theme.LocalGlassConfig
import com.amangamer.auraglass.updater.AppUpdateInfo

@Composable
fun SettingsScreen(
    glassConfig: GlassConfig,
    onUpdateClarity: (Float) -> Unit,
    onToggleAmoled: (Boolean) -> Unit,
    availableUpdate: AppUpdateInfo?,
    updateStatus: String,
    downloadProgress: Int?,
    onCheckUpdates: () -> Unit,
    onInstallUpdate: (AppUpdateInfo) -> Unit
) {
    val cfg = LocalGlassConfig.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 52.dp, bottom = 180.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Text("Customize Liquid Glass, audio, and GitHub updates", color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Liquid Glass Look", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Clear Glass", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                        Text("Frosted Glass", color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
                    }
                    Slider(value = glassConfig.clarity, onValueChange = onUpdateClarity, colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = cfg.accent, inactiveTrackColor = Color.White.copy(alpha = 0.2f)))
                    Text("Glass Tint (${GlassThemeController.presets[GlassThemeController.selectedIndex].name})", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlassThemeController.presets.forEachIndexed { idx, preset ->
                            val selected = GlassThemeController.selectedIndex == idx
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(preset.accent, preset.secondary)))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    )
                                    .clickable { GlassThemeController.selectedIndex = idx }
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("AMOLED Pure Black", color = Color.White, fontSize = 14.sp)
                            Text("True black backdrop for OLED screens", color = Color.White.copy(alpha = 0.55f), fontSize = 11.sp)
                        }
                        Switch(checked = glassConfig.amoled, onCheckedChange = onToggleAmoled)
                    }
                }
            }
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("App Updates", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Text("Current version: v${BuildConfig.VERSION_NAME}", color = Color.White.copy(alpha = 0.72f), fontSize = 13.sp)
                    Text("Source: github.com/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}", color = cfg.accent, fontSize = 12.sp)
                    Text(updateStatus, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    if (downloadProgress != null) LinearProgressIndicator(progress = { downloadProgress / 100f }, modifier = Modifier.fillMaxWidth(), color = cfg.accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = onCheckUpdates, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = cfg.accent)) {
                            Text("Check for Updates", color = Color(0xFF00141F), fontWeight = FontWeight.SemiBold)
                        }
                        if (availableUpdate != null) {
                            Button(onClick = { onInstallUpdate(availableUpdate) }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFBBF24))) {
                                Text("Install v${availableUpdate.latestVersion}", color = Color(0xFF00141F), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("About AuraGlass", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Text("Original open-source music player supporting FLAC, ALAC, WAV, AIFF, Opus, OGG, AAC, and MP3 with SHA-256 verified extension repos and GitHub Releases auto-updates.", color = Color.White.copy(alpha = 0.68f), fontSize = 12.sp)
                    Text("Release APKs are R8-minified and signed via GitHub Actions.", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                }
            }
        }
    }
}
