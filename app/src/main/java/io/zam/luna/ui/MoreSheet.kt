package io.zam.luna.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import io.zam.luna.data.settings.Settings

@Composable
fun MoreSheetContent(
    hazeState: HazeState,
    settings: Settings,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenPasswords: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenDocument: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAddons: () -> Unit,
    onNewTab: () -> Unit,
    onNewPrivateTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(12.dp)
                .lunaFrosted(
                    hazeState = hazeState,
                    blurRadius = settings.blurStrength.dp,
                    dimAlpha = (settings.dimStrength + 0.08f).coerceAtMost(0.88f),
                    shape = RoundedCornerShape(28.dp),
                    themeMode = settings.themeMode,
                    amoledMode = settings.amoledMode
                )
                .padding(16.dp)
        ) {
            Column {
                Text("Menu", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Spacer(Modifier.height(10.dp))
                GlassRow("New tab", "Open a fresh start page", Icons.Default.Add, onClick = onNewTab)
                HairlineDivider()
                GlassRow("New private tab", "Incognito, no history saved", Icons.Default.PrivacyTip, onClick = onNewPrivateTab)
                HairlineDivider()
                GlassRow("Bookmarks", "Saved pages", Icons.Default.Bookmarks, onClick = onOpenBookmarks)
                HairlineDivider()
                GlassRow("History", "Pages you visited", Icons.Default.History, onClick = onOpenHistory)
                HairlineDivider()
                GlassRow("Downloads", "Manage downloaded files", Icons.Default.Download, onClick = onOpenDownloads)
                HairlineDivider()
                GlassRow("Passwords", "Encrypted local login vault", Icons.Default.Key, onClick = onOpenPasswords)
                HairlineDivider()
                GlassRow("Open document", "Offline PDF, Word, Excel & PowerPoint", Icons.Default.Description, onClick = onOpenDocument)
                HairlineDivider()
                GlassRow("Add-ons", "Install and manage extensions", Icons.Default.Extension, onClick = onOpenAddons)
                HairlineDivider()
                GlassRow("Settings", "Appearance, widgets, sync, privacy", Icons.Default.Settings, onClick = onOpenSettings)
            }
        }
    }
}
