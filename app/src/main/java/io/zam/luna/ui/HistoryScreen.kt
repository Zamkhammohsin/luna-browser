package io.zam.luna.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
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
import io.zam.luna.data.db.HistoryDao
import io.zam.luna.data.db.HistoryEntry
import io.zam.luna.data.settings.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private data class HistoryGroup(val label: String, val entries: List<HistoryEntry>)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    dao: HistoryDao,
    settings: Settings,
    scope: CoroutineScope,
    onOpen: (String) -> Unit,
    onBack: () -> Unit
) {
    val items by dao.getAll().collectAsState(initial = emptyList())
    val hazeState = rememberHazeState()
    var query by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }

    val filtered = remember(items, query) {
        val needle = query.trim()
        if (needle.isBlank()) {
            items
        } else {
            items.filter {
                it.title.contains(needle, ignoreCase = true) || it.url.contains(needle, ignoreCase = true)
            }
        }
    }
    val groups = remember(filtered) { groupHistory(filtered) }

    Box(Modifier.fillMaxSize().background(lunaRootBackgroundColor(settings.amoledMode))) {
        ObsidianBackdrop(Modifier.fillMaxSize().hazeSource(hazeState), amoledMode = settings.amoledMode)
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text("History", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { showClearDialog = true }) {
                    Icon(Icons.Default.Delete, contentDescription = "Clear history", tint = Color.White)
                }
            }
            Spacer(Modifier.height(12.dp))
            TextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("Search history", color = Color.White.copy(alpha = 0.52f)) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.White.copy(alpha = 0.78f)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .lunaFrosted(
                        hazeState = hazeState,
                        blurRadius = settings.blurStrength.dp,
                        dimAlpha = settings.dimStrength,
                        shape = RoundedCornerShape(18.dp),
                        themeMode = settings.themeMode,
                        amoledMode = settings.amoledMode
                    ),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Color.White
                )
            )
            Spacer(Modifier.height(12.dp))

            if (groups.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No history yet", color = Color.White.copy(alpha = 0.62f))
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    groups.forEach { group ->
                        item(key = "header-${group.label}") {
                            Text(
                                group.label,
                                color = Color.White.copy(alpha = 0.70f),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(lunaRootBackgroundColor(settings.amoledMode).copy(alpha = 0.92f))
                                    .padding(vertical = 6.dp, horizontal = 4.dp)
                            )
                        }
                        items(group.entries, key = { it.id }) { entry ->
                            HistoryRow(
                                entry = entry,
                                settings = settings,
                                hazeState = hazeState,
                                onClick = { onOpen(entry.url) },
                                onDelete = { scope.launch { dao.deleteById(entry.id) } }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = lunaSurfaceContainerColor(settings.amoledMode, settings.themeMode),
            title = { Text("Clear history?", color = Color.White) },
            text = { Text("All visited pages will be removed.", color = Color.White.copy(alpha = 0.78f)) },
            confirmButton = {
                TextButton(onClick = {
                    showClearDialog = false
                    scope.launch { dao.clear() }
                }) { Text("Clear", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.75f))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistoryRow(
    entry: HistoryEntry,
    settings: Settings,
    hazeState: dev.chrisbanes.haze.HazeState,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        }
    )
    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF7A2E3E).copy(alpha = 0.88f))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White)
            }
        },
        enableDismissFromStartToEnd = false,
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .lunaFrosted(
                    hazeState = hazeState,
                    blurRadius = settings.blurStrength.dp,
                    dimAlpha = settings.dimStrength,
                    shape = RoundedCornerShape(16.dp),
                    themeMode = settings.themeMode,
                    amoledMode = settings.amoledMode
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(
                        BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    domainOf(entry.url).take(1).uppercase(),
                    color = Color.White,
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    entry.title.ifBlank { domainOf(entry.url) },
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    domainOf(entry.url),
                    color = Color.White.copy(alpha = 0.62f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                Instant.ofEpochMilli(entry.visitedAt)
                    .atZone(ZoneId.systemDefault())
                    .toLocalTime()
                    .format(DateTimeFormatter.ofPattern("HH:mm")),
                color = Color.White.copy(alpha = 0.62f),
                style = MaterialTheme.typography.bodySmall
            )
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White.copy(alpha = 0.78f))
            }
        }
    }
}

private fun groupHistory(entries: List<HistoryEntry>): List<HistoryGroup> {
    if (entries.isEmpty()) return emptyList()
    val today = LocalDate.now()
    val yesterday = today.minusDays(1)
    val zone = ZoneId.systemDefault()
    val buckets = linkedMapOf<String, MutableList<HistoryEntry>>()
    entries.forEach { entry ->
        val date = Instant.ofEpochMilli(entry.visitedAt).atZone(zone).toLocalDate()
        val label = when (date) {
            today -> "Today"
            yesterday -> "Yesterday"
            else -> "Earlier"
        }
        buckets.getOrPut(label) { mutableListOf() }.add(entry)
    }
    return listOf("Today", "Yesterday", "Earlier")
        .filter { buckets.containsKey(it) }
        .map { HistoryGroup(it, buckets.getValue(it)) }
}

private fun domainOf(url: String): String = runCatching {
    url.substringAfter("://", url).substringBefore("/").substringBefore(":").removePrefix("www.")
}.getOrDefault(url).ifBlank { "start page" }
