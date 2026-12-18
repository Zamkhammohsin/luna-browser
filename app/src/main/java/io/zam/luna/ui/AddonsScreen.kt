package io.zam.luna.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.zam.luna.data.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private data class AmoAddon(
    val id: String,
    val name: String,
    val summary: String,
    val iconUrl: String,
    val xpiUrl: String
)

@Composable
fun AddonsScreen(
    controller: WebExtensionController,
    settings: Settings,
    onBack: () -> Unit,
    onOpenExtensionPage: (String) -> Unit
) {
    val hazeState = rememberHazeState()
    var extensions by remember { mutableStateOf<List<WebExtension>>(emptyList()) }
    var status by remember { mutableStateOf("") }
    var pendingInstallPrompt by remember { mutableStateOf<InstallPromptState?>(null) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<AmoAddon>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }

    fun refresh() {
        controller.list().accept({ list -> extensions = list ?: emptyList() }, { err ->
            status = err?.message ?: "Failed to list add-ons"
        })
    }

    LaunchedEffect(Unit) { refresh() }

    LaunchedEffect(query) {
        val term = query.trim()
        if (term.length < 2) {
            results = emptyList()
            searching = false
        } else {
            searching = true
            delay(350L)
            val found = runCatching { searchAmo(term) }
            searching = false
            found.onSuccess { results = it }
                .onFailure { error -> status = error.message ?: "Add-on search failed" }
        }
    }

    DisposableEffect(controller) {
        val delegate = object : WebExtensionController.PromptDelegate {
            override fun onInstallPromptRequest(
                extension: WebExtension,
                permissions: Array<out String>,
                origins: Array<out String>,
                dataCollectionPermissions: Array<out String>
            ): GeckoResult<WebExtension.PermissionPromptResponse> {
                val result = GeckoResult<WebExtension.PermissionPromptResponse>()
                pendingInstallPrompt = InstallPromptState(
                    extensionName = extension.metaData?.name ?: extension.id ?: "Extension",
                    permissions = permissions.toList(),
                    origins = origins.toList(),
                    dataCollection = dataCollectionPermissions.toList(),
                    result = result
                )
                return result
            }
        }
        controller.promptDelegate = delegate
        onDispose {
            if (controller.promptDelegate === delegate) controller.promptDelegate = null
        }
    }

    val xpiPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            status = "Installing add-on..."
            controller.install(uri.toString()).accept({ ext ->
                status = "Installed ${ext?.metaData?.name ?: "add-on"}"
                refresh()
            }, { err ->
                status = err?.message ?: "Install failed"
            })
        }
    }

    fun installFromUrl(url: String, label: String) {
        if (url.isBlank()) {
            status = "No download URL available for $label"
            return
        }
        status = "Installing $label..."
        controller.install(url).accept({ ext ->
            status = "Installed ${ext?.metaData?.name ?: label}"
            refresh()
        }, { err ->
            status = err?.message ?: "Install failed for $label"
        })
    }

    Box(Modifier.fillMaxSize().background(lunaRootBackgroundColor(settings.amoledMode))) {
        ObsidianBackdrop(Modifier.fillMaxSize().hazeSource(hazeState), amoledMode = settings.amoledMode)
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    "Add-ons",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                SheetActionButtonLike("Install .xpi", Icons.Default.Add) {
                    xpiPicker.launch(
                        arrayOf("application/x-xpinstall", "application/zip", "application/octet-stream", "*/*")
                    )
                }
            }
            if (status.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(status, color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(14.dp))

            TextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("Search add-ons.mozilla.org", color = Color.White.copy(alpha = 0.52f)) },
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

            Spacer(Modifier.height(14.dp))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    GlassCard(
                        hazeState = hazeState,
                        settings = settings
                    ) {
                        Text("Recommended", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        GlassRow("uBlock Origin", "Signed add-on from addons.mozilla.org", Icons.Default.Extension, onClick = {
                            installFromUrl(
                                "https://addons.mozilla.org/firefox/downloads/latest/ublock-origin/latest.xpi",
                                "uBlock Origin"
                            )
                        }) { Icon(Icons.Default.Public, null, tint = Color.White.copy(alpha = 0.7f)) }
                        HairlineDivider()
                        GlassRow("Dark Reader", "Signed add-on from addons.mozilla.org", Icons.Default.Extension, onClick = {
                            installFromUrl(
                                "https://addons.mozilla.org/firefox/downloads/latest/darkreader/latest.xpi",
                                "Dark Reader"
                            )
                        }) { Icon(Icons.Default.Public, null, tint = Color.White.copy(alpha = 0.7f)) }
                    }
                }

                if (query.trim().length >= 2) {
                    item {
                        Text(
                            if (searching) "Searching add-ons..." else "Search results (${results.size})",
                            color = Color.White.copy(alpha = 0.72f),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 4.dp)
                        )
                    }
                    items(results, key = { it.id }) { addon ->
                        AmoAddonCard(
                            addon = addon,
                            settings = settings,
                            hazeState = hazeState,
                            onInstall = {
                                val url = addon.xpiUrl.ifBlank {
                                    "https://addons.mozilla.org/firefox/downloads/latest/${addon.id}/latest.xpi"
                                }
                                installFromUrl(url, addon.name)
                            }
                        )
                    }
                }

                item {
                    Text(
                        "Installed extensions (${extensions.size})",
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 4.dp)
                    )
                }
                items(extensions, key = { it.id ?: it.hashCode().toString() }) { ext ->
                    ExtensionCard(
                        hazeState = hazeState,
                        settings = settings,
                        extension = ext,
                        onToggle = { enabled ->
                            val op = if (enabled) {
                                controller.enable(ext, WebExtensionController.EnableSource.USER)
                            } else {
                                controller.disable(ext, WebExtensionController.EnableSource.USER)
                            }
                            op.accept({
                                status = if (enabled) {
                                    "Enabled ${ext.metaData?.name ?: "add-on"}"
                                } else {
                                    "Disabled ${ext.metaData?.name ?: "add-on"}"
                                }
                                refresh()
                            }, { err ->
                                status = err?.message ?: "Failed to update add-on"
                            })
                        },
                        onUninstall = {
                            controller.uninstall(ext).accept({
                                status = "Uninstalled ${ext.metaData?.name ?: "add-on"}"
                                refresh()
                            }, { err ->
                                status = err?.message ?: "Failed to uninstall"
                            })
                        },
                        onOpenOptions = {
                            val target = ext.metaData?.optionsPageUrl
                                ?: ext.metaData?.homepageUrl
                                ?: ext.metaData?.baseUrl
                            if (!target.isNullOrBlank()) {
                                onOpenExtensionPage(target)
                            } else {
                                status = "This extension has no options page"
                            }
                        }
                    )
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    val prompt = pendingInstallPrompt
    if (prompt != null) {
        AlertDialog(
            onDismissRequest = {
                prompt.result.complete(WebExtension.PermissionPromptResponse(false, false, false))
                pendingInstallPrompt = null
            },
            containerColor = lunaSurfaceContainerColor(settings.amoledMode, settings.themeMode),
            title = { Text("Install add-on?", color = Color.White) },
            text = {
                Column {
                    Text(prompt.extensionName, color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    if (prompt.permissions.isNotEmpty()) {
                        Text("Permissions:", color = Color.White.copy(alpha = 0.8f))
                        prompt.permissions.take(6).forEach {
                            Text("• $it", color = Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (prompt.origins.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Site access:", color = Color.White.copy(alpha = 0.8f))
                        prompt.origins.take(4).forEach {
                            Text("• $it", color = Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    if (prompt.dataCollection.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Data collection:", color = Color.White.copy(alpha = 0.8f))
                        prompt.dataCollection.take(4).forEach {
                            Text("• $it", color = Color.White.copy(alpha = 0.68f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    prompt.result.complete(WebExtension.PermissionPromptResponse(true, false, true))
                    pendingInstallPrompt = null
                }) { Text("Allow", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = {
                    prompt.result.complete(WebExtension.PermissionPromptResponse(false, false, false))
                    pendingInstallPrompt = null
                }) { Text("Cancel", color = Color.White.copy(alpha = 0.75f)) }
            }
        )
    }
}

private data class InstallPromptState(
    val extensionName: String,
    val permissions: List<String>,
    val origins: List<String>,
    val dataCollection: List<String>,
    val result: GeckoResult<WebExtension.PermissionPromptResponse>
)

@Composable
private fun AmoAddonCard(
    addon: AmoAddon,
    settings: Settings,
    hazeState: HazeState,
    onInstall: () -> Unit
) {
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
            if (addon.iconUrl.isNotBlank()) {
                AsyncImage(
                    model = addon.iconUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                )
            } else {
                Icon(Icons.Default.Extension, null, tint = Color.White, modifier = Modifier.size(36.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(addon.name, color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text(
                    addon.summary,
                    color = Color.White.copy(alpha = 0.68f),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 2
                )
            }
            Spacer(Modifier.width(8.dp))
            SmallAction("Install", Icons.Default.Add, onInstall)
        }
    }
}

@Composable
private fun ExtensionCard(
    hazeState: HazeState,
    settings: Settings,
    extension: WebExtension,
    onToggle: (Boolean) -> Unit,
    onUninstall: () -> Unit,
    onOpenOptions: () -> Unit
) {
    val meta = extension.metaData
    val name = meta?.name ?: extension.id ?: "Extension"
    val desc = meta?.description ?: "No description"
    val enabled = meta?.enabled == true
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
            Icon(Icons.Default.Extension, contentDescription = null, tint = Color.White)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(name, color = Color.White, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (enabled) "Enabled" else "Disabled",
                    color = Color.White.copy(alpha = 0.62f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF5A6578),
                    uncheckedThumbColor = Color.White.copy(alpha = 0.9f),
                    uncheckedTrackColor = Color.White.copy(alpha = 0.18f),
                    uncheckedBorderColor = Color.White.copy(alpha = 0.2f)
                )
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            desc,
            color = Color.White.copy(alpha = 0.72f),
            style = MaterialTheme.typography.bodySmall,
            maxLines = 3
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SmallAction("Options", Icons.AutoMirrored.Filled.OpenInNew, onOpenOptions)
            SmallAction("Remove", Icons.Default.Delete, onUninstall)
        }
    }
}

@Composable
private fun SmallAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun SheetActionButtonLike(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}

private suspend fun searchAmo(query: String): List<AmoAddon> = withContext(Dispatchers.IO) {
    val encoded = URLEncoder.encode(query, "UTF-8")
    val url = URL("https://addons.mozilla.org/api/v5/addons/search/?q=$encoded&app=android&type=extension")
    val connection = url.openConnection() as HttpURLConnection
    connection.connectTimeout = 10_000
    connection.readTimeout = 10_000
    connection.setRequestProperty("User-Agent", "Luna/1.0 (Android GeckoView)")
    val text = connection.inputStream.bufferedReader().use { it.readText() }
    connection.disconnect()
    val array = JSONObject(text).optJSONArray("results") ?: JSONArray()
    (0 until array.length()).mapNotNull { index ->
        val obj = array.optJSONObject(index) ?: return@mapNotNull null
        val id = obj.optString("id")
        if (id.isBlank()) return@mapNotNull null
        val name = localizedText(obj.optJSONObject("name"), "Luna add-on")
        val summary = localizedText(obj.optJSONObject("summary"), "")
        val icon = obj.optString("icon_url")
        val file = obj.optJSONObject("current_version")?.optJSONObject("file")
        val xpi = file?.optString("url").orEmpty()
        AmoAddon(id, name, summary, icon, xpi)
    }
}

private fun localizedText(value: JSONObject?, fallback: String): String {
    if (value == null) return fallback
    val preferred = value.optString("en-US").takeIf { it.isNotBlank() }
    if (preferred != null) return preferred
    val first = value.keys().asSequence().map { value.optString(it) }.firstOrNull { it.isNotBlank() }
    return first ?: fallback
}
