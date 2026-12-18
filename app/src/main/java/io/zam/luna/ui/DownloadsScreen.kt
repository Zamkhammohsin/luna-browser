package io.zam.luna.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.zam.luna.browser.LunaDownloadManager
import io.zam.luna.data.db.DownloadDao
import io.zam.luna.data.db.DownloadEntity
import io.zam.luna.data.db.DownloadStatus
import io.zam.luna.data.settings.Settings
import kotlinx.coroutines.delay

@Composable
fun DownloadsScreen(
    dao: DownloadDao,
    downloadManager: LunaDownloadManager,
    settings: Settings,
    onBack: () -> Unit
) {
    val hazeState = rememberHazeState()
    val accent = rememberWallpaperAccent(settings, isPrivate = false)
    val items by dao.getAll().collectAsState(initial = emptyList())
    var snackMessage by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<DownloadEntity?>(null) }
    var deleteFromDisk by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        downloadManager.startPolling()
    }

    LaunchedEffect(snackMessage) {
        if (snackMessage != null) {
            delay(2400L)
            snackMessage = null
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(lunaRootBackgroundColor(settings.amoledMode))
    ) {
        ObsidianBackdrop(Modifier.fillMaxSize().hazeSource(hazeState), amoledMode = settings.amoledMode)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.widthIn(max = 760.dp).fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { LunaSoundManager.playTap(); onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Text(
                        "Downloads",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${items.size}",
                        color = accent.primary,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(accent.primary.copy(alpha = 0.16f))
                            .border(BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f)), RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                if (items.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Download,
                                contentDescription = null,
                                tint = accent.primary.copy(alpha = 0.65f),
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text("No downloads yet", color = Color.White, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Files you download in Luna appear here",
                                color = Color.White.copy(alpha = 0.56f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(items, key = { it.id }) { item ->
                            DownloadCard(
                                item = item,
                                settings = settings,
                                accent = accent.primary,
                                hazeState = hazeState,
                                onOpen = {
                                    LunaSoundManager.playTap()
                                    downloadManager.openDownload(item) { snackMessage = it }
                                },
                                onShare = {
                                    LunaSoundManager.playTap()
                                    downloadManager.shareDownload(item) { snackMessage = it }
                                },
                                onCopyUrl = {
                                    LunaSoundManager.playTap()
                                    downloadManager.copyUrl(item.url)
                                    snackMessage = "Download URL copied"
                                },
                                onRetry = {
                                    LunaSoundManager.playTap()
                                    downloadManager.retry(item)
                                },
                                onDelete = {
                                    LunaSoundManager.playTap()
                                    deleteFromDisk = true
                                    deleteTarget = item
                                }
                            )
                        }
                    }
                }
            }
        }

        snackMessage?.let { msg ->
            Snackbar(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(16.dp),
                containerColor = lunaSurfaceContainerColor(settings.amoledMode, settings.themeMode),
                contentColor = Color.White
            ) {
                Text(msg)
            }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = lunaSurfaceContainerColor(settings.amoledMode, settings.themeMode),
            title = { Text("Remove download?", color = Color.White) },
            text = {
                Column {
                    Text(target.fileName, color = Color.White.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { deleteFromDisk = !deleteFromDisk }
                    ) {
                        Checkbox(checked = deleteFromDisk, onCheckedChange = { deleteFromDisk = it })
                        Text("Also delete file from device", color = Color.White, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    downloadManager.delete(target, deleteFromDisk)
                    deleteTarget = null
                }) {
                    Text("Delete", color = Color(0xFFFF7A7A))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.72f))
                }
            }
        )
    }
}

@Composable
private fun DownloadCard(
    item: DownloadEntity,
    settings: Settings,
    accent: Color,
    hazeState: dev.chrisbanes.haze.HazeState,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onCopyUrl: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit
) {
    val status = runCatching { DownloadStatus.valueOf(item.status) }.getOrDefault(DownloadStatus.QUEUED)
    val isActive = status == DownloadStatus.QUEUED || status == DownloadStatus.RUNNING || status == DownloadStatus.PAUSED
    val rawProgress = if (item.totalBytes > 0L) (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    val animProgress by animateFloatAsState(rawProgress, tween(250), label = "dl-prog")

    val statusColor = when (status) {
        DownloadStatus.COMPLETED -> Color(0xFF4ADE80)
        DownloadStatus.FAILED -> Color(0xFFFF7A7A)
        DownloadStatus.PAUSED -> Color(0xFFFBBF24)
        else -> accent
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .lunaFrosted(
                hazeState = hazeState,
                blurRadius = settings.blurStrength.dp,
                dimAlpha = settings.dimStrength,
                shape = RoundedCornerShape(20.dp),
                themeMode = settings.themeMode,
                amoledMode = settings.amoledMode
            )
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = 0.16f))
                    .border(BorderStroke(1.dp, statusColor.copy(alpha = 0.40f)), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Download, null, tint = statusColor, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    item.fileName,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                val sizeLabel = when {
                    item.totalBytes > 0L -> "${formatBytes(item.downloadedBytes)} / ${formatBytes(item.totalBytes)}"
                    item.downloadedBytes > 0L -> formatBytes(item.downloadedBytes)
                    else -> item.mimeType
                }
                Text(
                    "${status.name} • $sizeLabel",
                    color = Color.White.copy(alpha = 0.62f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
            }
        }

        if (isActive) {
            Spacer(Modifier.height(10.dp))
            if (item.totalBytes > 0L) {
                LinearProgressIndicator(
                    progress = { animProgress },
                    color = accent,
                    trackColor = Color.White.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(999.dp))
                )
            } else {
                LinearProgressIndicator(
                    color = accent,
                    trackColor = Color.White.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(999.dp))
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (status == DownloadStatus.COMPLETED) {
                DownloadChip("Open", Icons.AutoMirrored.Filled.OpenInNew, accent, onOpen)
                DownloadChip("Share", Icons.Default.Share, Color.White, onShare)
            }
            if (status == DownloadStatus.FAILED) {
                DownloadChip("Retry", Icons.Default.Refresh, accent, onRetry)
            }
            DownloadChip("URL", Icons.Default.ContentCopy, Color.White, onCopyUrl)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(17.dp))
            }
        }
    }
}

@Composable
private fun DownloadChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall)
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format("%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format("%.1f MB", mb)
    return String.format("%.2f GB", mb / 1024.0)
}
