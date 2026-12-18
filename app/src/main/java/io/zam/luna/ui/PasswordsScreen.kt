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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.zam.luna.data.db.BrowserImport
import io.zam.luna.data.db.CredentialDao
import io.zam.luna.data.db.CryptoVault
import io.zam.luna.data.db.SavedCredential
import io.zam.luna.data.settings.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

@Composable
fun PasswordsScreen(
    dao: CredentialDao,
    settings: Settings,
    scope: CoroutineScope,
    onBack: () -> Unit
) {
    val items by dao.getAll().collectAsState(initial = emptyList())
    val hazeState = rememberHazeState()
    val clipboard = LocalClipboardManager.current
    var query by remember { mutableStateOf("") }
    var revealedGuids by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("") }

    LaunchedEffect(statusMessage) {
        if (statusMessage.isNotBlank()) {
            delay(2200L)
            statusMessage = ""
        }
    }

    val filtered = remember(items, query) {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) items else items.filter {
            it.origin.lowercase().contains(needle) || it.username.lowercase().contains(needle)
        }
    }

    val surfaceColor = lunaSurfaceContainerColor(settings.amoledMode, settings.themeMode)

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
                Text("Passwords", style = MaterialTheme.typography.headlineSmall, color = Color.White, modifier = Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)), RoundedCornerShape(999.dp))
                        .clickable { showAddDialog = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Add", color = Color.White, style = MaterialTheme.typography.labelMedium)
                }
            }
            Text(
                "Encrypted locally with Android Keystore AES-256-GCM",
                color = Color.White.copy(alpha = 0.56f),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 12.dp, bottom = 10.dp)
            )

            TextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("Search saved logins", color = Color.White.copy(alpha = 0.52f)) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.White.copy(alpha = 0.78f)) },
                modifier = Modifier
                    .fillMaxWidth()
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

            if (filtered.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No saved passwords", color = Color.White.copy(alpha = 0.62f))
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.guid }) { item ->
                        val isRevealed = item.guid in revealedGuids
                        val decrypted = remember(item.guid, item.encryptedPassword, isRevealed) {
                            if (isRevealed) CryptoVault.decrypt(item.encryptedPassword) else "••••••••••••"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .lunaFrosted(
                                    hazeState = hazeState,
                                    blurRadius = settings.blurStrength.dp,
                                    dimAlpha = settings.dimStrength,
                                    shape = RoundedCornerShape(18.dp),
                                    themeMode = settings.themeMode,
                                    amoledMode = settings.amoledMode
                                )
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Key, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    item.origin.removePrefix("https://").removePrefix("http://"),
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    item.username.ifBlank { "(no username)" },
                                    color = Color.White.copy(alpha = 0.72f),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    decrypted,
                                    color = Color.White.copy(alpha = 0.56f),
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = {
                                revealedGuids = if (isRevealed) revealedGuids - item.guid else revealedGuids + item.guid
                            }) {
                                Icon(
                                    if (isRevealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Reveal",
                                    tint = Color.White.copy(alpha = 0.8f)
                                )
                            }
                            IconButton(onClick = {
                                val plain = CryptoVault.decrypt(item.encryptedPassword)
                                clipboard.setText(AnnotatedString(plain))
                                statusMessage = "Password copied"
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = Color.White.copy(alpha = 0.8f))
                            }
                            IconButton(onClick = {
                                scope.launch { dao.deleteByGuid(item.guid) }
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White.copy(alpha = 0.72f))
                            }
                        }
                    }
                }
            }
        }

        if (statusMessage.isNotBlank()) {
            Snackbar(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(16.dp),
                containerColor = surfaceColor,
                contentColor = Color.White
            ) { Text(statusMessage) }
        }
    }

    if (showAddDialog) {
        var site by remember { mutableStateOf("") }
        var user by remember { mutableStateOf("") }
        var pass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = surfaceColor,
            title = { Text("Add password", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(
                        value = site,
                        onValueChange = { site = it },
                        singleLine = true,
                        label = { Text("Site (e.g. youtube.com)") }
                    )
                    TextField(
                        value = user,
                        onValueChange = { user = it },
                        singleLine = true,
                        label = { Text("Username or email") }
                    )
                    TextField(
                        value = pass,
                        onValueChange = { pass = it },
                        singleLine = true,
                        label = { Text("Password") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (site.isNotBlank() && pass.isNotBlank()) {
                        scope.launch {
                            dao.upsert(
                                SavedCredential(
                                    guid = UUID.randomUUID().toString(),
                                    origin = BrowserImport.normalizeOrigin(site.trim()),
                                    username = user.trim(),
                                    encryptedPassword = CryptoVault.encrypt(pass)
                                )
                            )
                        }
                        showAddDialog = false
                        statusMessage = "Password saved"
                    }
                }) { Text("Save", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.72f))
                }
            }
        )
    }
}
