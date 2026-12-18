package io.zam.luna.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FontDownload
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.zam.luna.BuildConfig
import io.zam.luna.browser.GeckoRuntimeManager
import io.zam.luna.data.AppReleaseInfo
import io.zam.luna.data.AppUpdater
import io.zam.luna.data.db.Bookmark
import io.zam.luna.data.db.BookmarkDao
import io.zam.luna.data.db.BrowserImport
import io.zam.luna.data.db.CredentialDao
import io.zam.luna.data.db.HistoryDao
import io.zam.luna.data.settings.AddressBarPosition
import io.zam.luna.data.settings.AppThemeMode
import io.zam.luna.data.settings.ClockFont
import io.zam.luna.data.settings.ClockStyle
import io.zam.luna.data.settings.DnsInfo
import io.zam.luna.data.settings.DohMode
import io.zam.luna.data.settings.DynamicPalette
import io.zam.luna.data.settings.ProxyScheme
import io.zam.luna.data.settings.SearchEngine
import io.zam.luna.data.settings.Settings
import io.zam.luna.data.settings.SettingsRepository
import io.zam.luna.data.settings.TrackingLevel
import io.zam.luna.data.settings.WallpaperSchedule
import io.zam.luna.data.settings.WidgetColorPreset
import io.zam.luna.data.settings.WidgetPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.mozilla.geckoview.StorageController
import java.time.LocalDateTime
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    repository: SettingsRepository,
    settings: Settings,
    bookmarkDao: BookmarkDao,
    historyDao: HistoryDao,
    credentialDao: CredentialDao,
    biometricGate: BiometricGate,
    onBack: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenAddons: () -> Unit,
    onOpenPasswords: () -> Unit,
    onOpenMozillaSignIn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val current by repository.settings.collectAsState(initial = settings)
    val hazeState = rememberHazeState()
    val accent = rememberWallpaperAccent(current, isPrivate = false)
    val installedBrowsers = remember { BrowserImport.detectInstalledBrowsers(context) }

    var showClearDialog by remember { mutableStateOf(false) }
    var showEngineDialog by remember { mutableStateOf(false) }
    var showTrackingDialog by remember { mutableStateOf(false) }
    var showDohDialog by remember { mutableStateOf(false) }
    var showMozillaDialog by remember { mutableStateOf(false) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var latestRelease by remember { mutableStateOf<AppReleaseInfo?>(null) }
    var updateDownloadProgress by remember { mutableStateOf<Float?>(null) }
    var updateDownloadSpeed by remember { mutableStateOf("") }
    var preparedApk by remember { mutableStateOf<java.io.File?>(null) }
    var statusMessage by remember { mutableStateOf("") }

    LaunchedEffect(statusMessage) {
        if (statusMessage.isNotBlank()) {
            delay(2800L)
            statusMessage = ""
        }
    }

    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = importWallpaperToInternal(context, uri)
                if (savedPath != null) {
                    repository.addSavedWallpaper(savedPath, select = true)
                    statusMessage = "Wallpaper saved & applied"
                } else {
                    statusMessage = "Could not import selected wallpaper"
                }
            }
        }
    }

    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val fontPath = importFontToInternal(context, uri)
                if (fontPath != null) {
                    deleteInternalFileIfOwned(context, current.customClockFontPath)
                    repository.setCustomClockFontPath(fontPath)
                    repository.setClockFont(ClockFont.CUSTOM)
                    statusMessage = "Custom clock font applied"
                } else {
                    statusMessage = "Invalid font file (select .ttf or .otf)"
                }
            }
        }
    }

    val browserImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    BrowserImport.importFromDocument(context, uri, bookmarkDao, historyDao, credentialDao)
                }.onSuccess { summary ->
                    statusMessage = "Imported ${summary.bookmarksImported} bookmarks, ${summary.historyImported} history, ${summary.passwordsImported} passwords"
                }.onFailure { err ->
                    statusMessage = "Import failed: ${err.message ?: "unsupported file"}"
                }
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bookmarks = withContext(Dispatchers.IO) { bookmarkDao.getAllOnce() }
                val payload = JSONObject().apply {
                    put("version", 4)
                    put("settings", JSONObject().apply {
                        put("searchEngine", current.searchEngine.name)
                        put("customSearchUrl", current.customSearchUrl)
                        put("searchSuggestionsEnabled", current.searchSuggestionsEnabled)
                        put("homepageUrl", current.homepageUrl)
                        put("useHomepage", current.useHomepage)
                        put("desktopModeDefault", current.desktopModeDefault)
                        put("trackingLevel", current.trackingLevel.name)
                        put("httpsOnly", current.httpsOnly)
                        put("gpcEnabled", current.gpcEnabled)
                        put("javaScriptEnabled", current.javaScriptEnabled)
                        put("wallpaperUri", current.wallpaperUri)
                        put("wallpaperSchedule", current.wallpaperSchedule.name)
                        put("blurStrength", current.blurStrength.toDouble())
                        put("dimStrength", current.dimStrength.toDouble())
                        put("amoledMode", current.amoledMode)
                        put("themeMode", current.themeMode.name)
                        put("dynamicWallpaper", current.dynamicWallpaper)
                        put("dynamicPalette", current.dynamicPalette.name)
                        put("clockStyle", current.clockStyle.name)
                        put("clockFont", current.clockFont.name)
                        put("applyFontToApp", current.applyFontToApp)
                        put("widgetColor", current.widgetColor.name)
                        put("widgetScale", current.widgetScale.toDouble())
                        put("widgetPosition", current.widgetPosition.name)
                        put("widgetShowClock", current.widgetShowClock)
                        put("widgetShowDay", current.widgetShowDay)
                        put("widgetShowCalendar", current.widgetShowCalendar)
                        put("widgetShowWeather", current.widgetShowWeather)
                        put("weatherCity", current.weatherCity)
                        put("biometricLockEnabled", current.biometricLockEnabled)
                        put("lockOnMinimize", current.lockOnMinimize)
                        put("lockIncognitoTabs", current.lockIncognitoTabs)
                        put("tabLayoutMode", current.tabLayoutMode.name)
                        put("dohMode", current.dohMode.name)
                        put("customDohUrl", current.customDohUrl)
                        put("proxyEnabled", current.proxyEnabled)
                        put("proxyScheme", current.proxyScheme.name)
                        put("proxyHost", current.proxyHost)
                        put("proxyPort", current.proxyPort)
                    })
                    put("bookmarks", JSONArray().apply {
                        bookmarks.forEach { b ->
                            put(JSONObject().apply {
                                put("url", b.url)
                                put("title", b.title)
                                put("createdAt", b.createdAt)
                            })
                        }
                    })
                }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(payload.toString(2)) }
                }
                statusMessage = "Backup exported"
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val text = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                    }
                    val root = JSONObject(text)
                    val s = root.optJSONObject("settings")
                    if (s != null) {
                        repository.setSearchEngine(enumByName(s.optString("searchEngine"), SearchEngine.DUCKDUCKGO))
                        repository.setCustomSearchUrl(s.optString("customSearchUrl", current.customSearchUrl))
                        repository.setSearchSuggestionsEnabled(s.optBoolean("searchSuggestionsEnabled", current.searchSuggestionsEnabled))
                        repository.setHomepageUrl(s.optString("homepageUrl", current.homepageUrl))
                        repository.setUseHomepage(s.optBoolean("useHomepage", current.useHomepage))
                        repository.setDesktopModeDefault(s.optBoolean("desktopModeDefault", current.desktopModeDefault))
                        repository.setTrackingLevel(enumByName(s.optString("trackingLevel"), TrackingLevel.STRICT))
                        repository.setHttpsOnly(s.optBoolean("httpsOnly", current.httpsOnly))
                        repository.setGpc(s.optBoolean("gpcEnabled", current.gpcEnabled))
                        repository.setJavaScript(s.optBoolean("javaScriptEnabled", current.javaScriptEnabled))
                        repository.setWallpaperSchedule(enumByName(s.optString("wallpaperSchedule"), current.wallpaperSchedule))
                        repository.setBlurStrength(s.optDouble("blurStrength", current.blurStrength.toDouble()).toFloat())
                        repository.setDimStrength(s.optDouble("dimStrength", current.dimStrength.toDouble()).toFloat())
                        repository.setAmoledMode(s.optBoolean("amoledMode", current.amoledMode))
                        repository.setThemeMode(enumByName(s.optString("themeMode"), current.themeMode))
                        repository.setDynamicWallpaper(s.optBoolean("dynamicWallpaper", current.dynamicWallpaper))
                        repository.setDynamicPalette(enumByName(s.optString("dynamicPalette"), DynamicPalette.MIDNIGHT))
                        repository.setClockStyle(enumByName(s.optString("clockStyle"), current.clockStyle))
                        repository.setClockFont(enumByName(s.optString("clockFont"), current.clockFont))
                        repository.setApplyFontToApp(s.optBoolean("applyFontToApp", current.applyFontToApp))
                        repository.setWidgetColor(enumByName(s.optString("widgetColor"), current.widgetColor))
                        repository.setWidgetScale(s.optDouble("widgetScale", current.widgetScale.toDouble()).toFloat())
                        repository.setWidgetPosition(enumByName(s.optString("widgetPosition"), current.widgetPosition))
                        repository.setWidgetShowClock(s.optBoolean("widgetShowClock", current.widgetShowClock))
                        repository.setWidgetShowDay(s.optBoolean("widgetShowDay", current.widgetShowDay))
                        repository.setWidgetShowCalendar(s.optBoolean("widgetShowCalendar", current.widgetShowCalendar))
                        repository.setWidgetShowWeather(s.optBoolean("widgetShowWeather", current.widgetShowWeather))
                        repository.setWeatherCity(s.optString("weatherCity", current.weatherCity))
                        repository.setBiometricLock(s.optBoolean("biometricLockEnabled", current.biometricLockEnabled))
                        repository.setLockOnMinimize(s.optBoolean("lockOnMinimize", current.lockOnMinimize))
                        repository.setLockIncognito(s.optBoolean("lockIncognitoTabs", current.lockIncognitoTabs))
                        repository.setTabLayoutMode(enumByName(s.optString("tabLayoutMode"), current.tabLayoutMode))
                        repository.setDohMode(enumByName(s.optString("dohMode"), DohMode.DEFAULT))
                        repository.setCustomDohUrl(s.optString("customDohUrl", current.customDohUrl))
                        repository.setProxyEnabled(s.optBoolean("proxyEnabled", current.proxyEnabled))
                        repository.setProxyScheme(enumByName(s.optString("proxyScheme"), ProxyScheme.HTTP))
                        repository.setProxyHost(s.optString("proxyHost", current.proxyHost))
                        repository.setProxyPort(s.optInt("proxyPort", current.proxyPort))
                    }
                    val arr = root.optJSONArray("bookmarks") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val b = arr.optJSONObject(i) ?: continue
                        val url = b.optString("url")
                        if (url.isBlank()) continue
                        withContext(Dispatchers.IO) {
                            bookmarkDao.insert(
                                Bookmark(
                                    url = url,
                                    title = b.optString("title", url),
                                    createdAt = b.optLong("createdAt", System.currentTimeMillis())
                                )
                            )
                        }
                    }
                }.onSuccess { statusMessage = "Backup imported" }
                    .onFailure { statusMessage = "Import failed: ${it.message ?: "invalid file"}" }
            }
        }
    }

    val dialogBg = lunaSurfaceContainerColor(current.amoledMode, current.themeMode)

    Box(Modifier.fillMaxSize().background(lunaRootBackgroundColor(current.amoledMode))) {
        ObsidianBackdrop(Modifier.fillMaxSize().hazeSource(hazeState), amoledMode = current.amoledMode)
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding())
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.widthIn(max = 760.dp).fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(Modifier.width(4.dp))
                Text("Settings", style = MaterialTheme.typography.headlineSmall, color = Color.White)
            }

            Spacer(Modifier.height(14.dp))
            SectionTitle("Appearance & Live Preview")
            GlassCard(hazeState, current) {
                WallpaperLivePreview(settings = current, accent = accent)

                Spacer(Modifier.height(14.dp))
                Text("Theme mode", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        PaletteChip(
                            label = mode.label,
                            selected = current.themeMode == mode,
                            accent = accent.primary,
                            onClick = { scope.launch { repository.setThemeMode(mode) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                ToggleRow("Dark / AMOLED mode", "True OLED black backgrounds across the app", current.amoledMode) { checked ->
                    scope.launch { repository.setAmoledMode(checked) }
                }
                Spacer(Modifier.height(10.dp))
                Text("Address bar position", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AddressBarPosition.entries.forEach { pos ->
                        PaletteChip(
                            label = pos.label,
                            selected = current.addressBarPosition == pos,
                            accent = accent.primary,
                            onClick = {
                                LunaSoundManager.playToggle()
                                scope.launch { repository.setAddressBarPosition(pos) }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                ToggleRow("UI sound effects", "Subtle tactile clicks on taps, tabs & toggles", current.soundEffectsEnabled) { checked ->
                    scope.launch { repository.setSoundEffectsEnabled(checked) }
                    LunaSoundManager.configure(checked, current.soundEffectsVolume)
                    if (checked) LunaSoundManager.playToggle()
                }
                if (current.soundEffectsEnabled) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Sound volume (${(current.soundEffectsVolume * 100).roundToInt()}%)",
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.labelSmall
                    )
                    Slider(
                        value = current.soundEffectsVolume,
                        onValueChange = { v ->
                            LunaSoundManager.configure(true, v)
                            scope.launch { repository.setSoundEffectsVolume(v) }
                        },
                        valueRange = 0.1f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = accent.primary,
                            activeTrackColor = accent.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                        )
                    )
                }

                HairlineDivider()
                GlassRow(
                    "Add custom wallpaper",
                    if (current.wallpaperUri.isBlank()) "Pick an image to preview & save" else "Tap to add another wallpaper",
                    Icons.Default.Image,
                    onClick = { wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                ) { Icon(Icons.Default.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f)) }

                if (current.wallpaperUri.isNotBlank()) {
                    HairlineDivider()
                    GlassRow("Clear active image wallpaper", "Return to dynamic/obsidian backdrop", Icons.Default.Close, onClick = {
                        scope.launch { repository.setWallpaperUri("") }
                    })
                }

                if (current.savedWallpapers.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Saved wallpapers (${current.savedWallpapers.size}) • Tap to select, Slide to include",
                        color = Color.White.copy(alpha = 0.68f),
                        style = MaterialTheme.typography.labelSmall
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(end = 6.dp)
                    ) {
                        items(current.savedWallpapers, key = { it }) { path ->
                            SavedWallpaperThumb(
                                path = path,
                                isSelected = path == current.wallpaperUri,
                                inSlideshow = path in current.slideshowWallpapers,
                                accent = accent.primary,
                                onSelect = { scope.launch { repository.setWallpaperUri(path) } },
                                onToggleSlideshow = { scope.launch { repository.toggleSlideshowWallpaper(path) } },
                                onRemove = {
                                    scope.launch {
                                        repository.removeSavedWallpaper(path)
                                        deleteInternalFileIfOwned(context, path)
                                    }
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Slideshow rotation", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WallpaperSchedule.entries.forEach { schedule ->
                            PaletteChip(
                                label = schedule.label,
                                selected = current.wallpaperSchedule == schedule,
                                accent = accent.primary,
                                onClick = { scope.launch { repository.setWallpaperSchedule(schedule) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                HairlineDivider()
                ToggleRow("Dynamic wallpaper", "Ambient gradients when no image is active", current.dynamicWallpaper) { checked ->
                    scope.launch { repository.setDynamicWallpaper(checked) }
                }
                AnimatedVisibility(visible = current.dynamicWallpaper) {
                    Column(Modifier.padding(top = 6.dp, bottom = 6.dp)) {
                        Text("Dynamic palette", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DynamicPalette.entries.forEach { palette ->
                                PaletteChip(
                                    label = palette.label,
                                    selected = current.dynamicPalette == palette,
                                    accent = accent.primary,
                                    onClick = { scope.launch { repository.setDynamicPalette(palette) } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("Dynamic rotation schedule", color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WallpaperSchedule.entries.forEach { schedule ->
                                PaletteChip(
                                    label = schedule.label,
                                    selected = current.wallpaperSchedule == schedule,
                                    accent = accent.primary,
                                    onClick = { scope.launch { repository.setWallpaperSchedule(schedule) } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                HairlineDivider()
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("App blur strength", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    Text("${current.blurStrength.roundToInt()} dp", color = accent.primary, style = MaterialTheme.typography.bodySmall)
                }
                Slider(
                    value = current.blurStrength,
                    onValueChange = { scope.launch { repository.setBlurStrength(it) } },
                    valueRange = 0f..40f,
                    colors = SliderDefaults.colors(
                        thumbColor = accent.primary,
                        activeTrackColor = accent.primary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    )
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Dim strength", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    Text("${(current.dimStrength * 100).roundToInt()}%", color = accent.primary, style = MaterialTheme.typography.bodySmall)
                }
                Slider(
                    value = current.dimStrength,
                    onValueChange = { scope.launch { repository.setDimStrength(it) } },
                    valueRange = 0.25f..0.85f,
                    colors = SliderDefaults.colors(
                        thumbColor = accent.primary,
                        activeTrackColor = accent.primary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    )
                )
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle("Start Widget (Clock, Calendar, Day & Weather)")
            GlassCard(hazeState, current) {
                val previewFont = rememberClockFontFamily(current.clockFont, current.customClockFontPath)
                val previewWidgetColor = resolveWidgetColor(current, accent)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        current.wallpaperUri.isNotBlank() -> AsyncImage(
                            model = wallpaperImageModel(current.wallpaperUri),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (current.blurStrength > 0f) Modifier.blur(current.blurStrength.dp) else Modifier)
                        )
                        current.dynamicWallpaper -> DynamicBackdrop(
                            palette = current.dynamicPalette,
                            enabled = true,
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> ObsidianBackdrop(Modifier.fillMaxSize(), amoledMode = current.amoledMode)
                    }
                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = current.dimStrength.coerceIn(0.25f, 0.85f))))
                    ClockWidget(
                        time = LocalDateTime.now(),
                        settings = current,
                        fontFamily = previewFont,
                        widgetColor = previewWidgetColor,
                        isCompact = true
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text("Widget style", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClockStyle.entries.forEach { style ->
                        PaletteChip(
                            label = style.label,
                            selected = current.clockStyle == style,
                            accent = accent.primary,
                            onClick = { scope.launch { repository.setClockStyle(style) } }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Font", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClockFont.entries.forEach { font ->
                        PaletteChip(
                            label = font.label,
                            selected = current.clockFont == font,
                            accent = accent.primary,
                            onClick = { scope.launch { repository.setClockFont(font) } }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                ToggleRow(
                    "Use selected font across app",
                    "Apply font style to Luna menus, tabs, and settings",
                    current.applyFontToApp
                ) { checked ->
                    scope.launch { repository.setApplyFontToApp(checked) }
                }
                HairlineDivider()
                GlassRow(
                    "Import custom font (.ttf / .otf)",
                    if (current.customClockFontPath.isBlank()) "Select a font file from device" else "Custom font loaded",
                    Icons.Default.FontDownload,
                    onClick = { fontPicker.launch(arrayOf("*/*")) }
                ) { Icon(Icons.Default.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f)) }
                if (current.customClockFontPath.isNotBlank()) {
                    HairlineDivider()
                    GlassRow("Remove custom font", "Revert to Anurati / Sans", Icons.Default.Close, onClick = {
                        scope.launch {
                            deleteInternalFileIfOwned(context, current.customClockFontPath)
                            repository.setCustomClockFontPath("")
                            if (current.clockFont == ClockFont.CUSTOM) repository.setClockFont(ClockFont.ANURATI)
                        }
                    })
                }

                HairlineDivider()
                Spacer(Modifier.height(8.dp))
                Text("Widget color", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WidgetColorPreset.entries.forEach { preset ->
                        PaletteChip(
                            label = preset.label,
                            selected = current.widgetColor == preset,
                            accent = accent.primary,
                            onClick = { scope.launch { repository.setWidgetColor(preset) } }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("Widget position", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WidgetPosition.entries.forEach { pos ->
                        PaletteChip(
                            label = pos.label,
                            selected = current.widgetPosition == pos,
                            accent = accent.primary,
                            onClick = { scope.launch { repository.setWidgetPosition(pos) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Widget size", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    Text("${(current.widgetScale * 100).roundToInt()}%", color = accent.primary, style = MaterialTheme.typography.bodySmall)
                }
                Slider(
                    value = current.widgetScale,
                    onValueChange = { scope.launch { repository.setWidgetScale(it) } },
                    valueRange = 0.75f..1.35f,
                    colors = SliderDefaults.colors(
                        thumbColor = accent.primary,
                        activeTrackColor = accent.primary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                    )
                )

                HairlineDivider()
                ToggleRow("Show Clock", "Display time on start page", current.widgetShowClock) {
                    scope.launch { repository.setWidgetShowClock(it) }
                }
                HairlineDivider()
                ToggleRow("Show Day", "Display weekday name", current.widgetShowDay) {
                    scope.launch { repository.setWidgetShowDay(it) }
                }
                HairlineDivider()
                ToggleRow("Show Calendar Date", "Display calendar date & month", current.widgetShowCalendar) {
                    scope.launch { repository.setWidgetShowCalendar(it) }
                }
                HairlineDivider()
                ToggleRow("Show Weather", "Display live weather condition & temperature", current.widgetShowWeather) {
                    scope.launch { repository.setWidgetShowWeather(it) }
                }
                AnimatedVisibility(visible = current.widgetShowWeather) {
                    Column(Modifier.padding(top = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f)) {
                                FrostedTextField(
                                    value = current.weatherCity,
                                    onValueChange = { scope.launch { repository.setWeatherCity(it) } },
                                    label = "Weather city (blank = auto IP)"
                                )
                            }
                            IconButton(onClick = {
                                scope.launch {
                                    val fresh = fetchWeatherSummary(current.weatherCity)
                                    if (fresh != null) {
                                        repository.setWeatherCache(fresh, System.currentTimeMillis())
                                        statusMessage = "Weather updated: $fresh"
                                    } else {
                                        statusMessage = "Unable to refresh weather"
                                    }
                                }
                            }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Refresh weather", tint = accent.primary)
                            }
                        }
                        if (current.weatherCachedSummary.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Current: ${current.weatherCachedSummary}",
                                color = Color.White.copy(alpha = 0.65f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle("Search & General")
            GlassCard(hazeState, current) {
                GlassRow("Search engine", current.searchEngine.label, Icons.Default.Search, onClick = { showEngineDialog = true }) {
                    Icon(Icons.Default.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f))
                }
                if (current.searchEngine == SearchEngine.CUSTOM) {
                    HairlineDivider()
                    FrostedTextField(
                        value = current.customSearchUrl,
                        onValueChange = { scope.launch { repository.setCustomSearchUrl(it) } },
                        label = "Custom search URL (%s for query)"
                    )
                }
                HairlineDivider()
                ToggleRow(
                    "Real-time search suggestions",
                    "Show live suggestions and URL prefills while typing",
                    current.searchSuggestionsEnabled
                ) { checked ->
                    scope.launch { repository.setSearchSuggestionsEnabled(checked) }
                }
                HairlineDivider()
                ToggleRow("Use homepage on new tabs", "Open a custom homepage instead of start page", current.useHomepage) { checked ->
                    scope.launch { repository.setUseHomepage(checked) }
                }
                if (current.useHomepage) {
                    Spacer(Modifier.height(8.dp))
                    FrostedTextField(
                        value = current.homepageUrl,
                        onValueChange = { scope.launch { repository.setHomepageUrl(it) } },
                        label = "Homepage URL"
                    )
                }
                HairlineDivider()
                ToggleRow("Desktop site by default", "Request desktop mode for new sessions", current.desktopModeDefault) { checked ->
                    scope.launch { repository.setDesktopModeDefault(checked) }
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle("Accounts, Passwords & Import")
            GlassCard(hazeState, current) {
                GlassRow(
                    "Password manager",
                    "View, add, and manage encrypted local logins",
                    Icons.Default.Key,
                    onClick = onOpenPasswords
                ) { Icon(Icons.Default.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f)) }
                HairlineDivider()
                GlassRow(
                    "Import from other browsers",
                    "Import HTML bookmarks, CSV passwords, or JSON history (Chrome/Firefox/Brave/Edge)",
                    Icons.Default.FileUpload,
                    onClick = { browserImportLauncher.launch(arrayOf("*/*")) }
                ) { Icon(Icons.Default.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f)) }
                if (installedBrowsers.isNotEmpty()) {
                    Text(
                        "Detected on device: ${installedBrowsers.joinToString { it.label }}. Android isolates each browser's private data folder, so export bookmarks/passwords (.html / .csv / .json) from your local or desktop browser and select the file above.",
                        color = Color.White.copy(alpha = 0.56f),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                HairlineDivider()
                GlassRow(
                    "Mozilla Account",
                    if (current.mozillaAccountEmail.isBlank()) "Sign in to accounts.mozilla.com" else "Account: ${current.mozillaAccountEmail}",
                    Icons.Default.AccountCircle,
                    onClick = { showMozillaDialog = true }
                ) { Icon(Icons.Default.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f)) }
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle("Privacy & Security")
            GlassCard(hazeState, current) {
                GlassRow("Tracking protection", current.trackingLevel.label, Icons.Default.Shield, onClick = { showTrackingDialog = true }) {
                    Icon(Icons.Default.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f))
                }
                HairlineDivider()
                ToggleRow("HTTPS-Only mode", "Upgrade or block insecure connections", current.httpsOnly) { checked ->
                    scope.launch {
                        repository.setHttpsOnly(checked)
                        GeckoRuntimeManager.getIfCreated()?.let { GeckoRuntimeManager.applySettings(it, current.copy(httpsOnly = checked)) }
                    }
                }
                HairlineDivider()
                ToggleRow("Global Privacy Control (GPC)", "Tell sites not to sell or share data", current.gpcEnabled) { checked ->
                    scope.launch {
                        repository.setGpc(checked)
                        GeckoRuntimeManager.getIfCreated()?.let { GeckoRuntimeManager.applySettings(it, current.copy(gpcEnabled = checked)) }
                    }
                }
                HairlineDivider()
                ToggleRow("JavaScript", "Disable to block scripts (may break sites)", current.javaScriptEnabled) { checked ->
                    scope.launch {
                        repository.setJavaScript(checked)
                        GeckoRuntimeManager.getIfCreated()?.let { GeckoRuntimeManager.applySettings(it, current.copy(javaScriptEnabled = checked)) }
                    }
                }
                HairlineDivider()
                ToggleRow("Lock with biometrics", "Require fingerprint, face, or PIN", current.biometricLockEnabled) { checked ->
                    if (checked) {
                        biometricGate(
                            "Enable device lock",
                            { scope.launch { repository.setBiometricLock(true) } },
                            { message -> statusMessage = message }
                        )
                    } else {
                        scope.launch { repository.setBiometricLock(false); repository.setLockIncognito(false) }
                    }
                }
                if (current.biometricLockEnabled) {
                    HairlineDivider()
                    ToggleRow("Lock when minimized", "Require unlock when Luna returns from background", current.lockOnMinimize) { checked ->
                        scope.launch { repository.setLockOnMinimize(checked) }
                    }
                    HairlineDivider()
                    ToggleRow("Lock Incognito tabs", "Prompt before opening the Incognito section", current.lockIncognitoTabs) { checked ->
                        scope.launch { repository.setLockIncognito(checked) }
                    }
                }
                HairlineDivider()
                ToggleRow(
                    "Zero-Trace Privacy Mode (Don't save anything)",
                    "Never log history, autofill, or search suggestions even in normal tabs",
                    current.zeroTraceMode
                ) { checked ->
                    LunaSoundManager.playToggle()
                    scope.launch { repository.setZeroTraceMode(checked) }
                }
                if (current.zeroTraceMode) {
                    HairlineDivider()
                    ToggleRow(
                        "Also wipe cookies & cache on exit",
                        "Automatically clear site storage when Luna goes to background",
                        current.zeroTraceWipeOnExit
                    ) { checked ->
                        LunaSoundManager.playToggle()
                        scope.launch { repository.setZeroTraceWipeOnExit(checked) }
                    }
                }
                HairlineDivider()
                GlassRow("Clear browsing data", "History, cookies, cache, and site data", Icons.Default.DeleteSweep, onClick = { showClearDialog = true }) {
                    Icon(Icons.Default.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f))
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle("Network & DNS")
            GlassCard(hazeState, current) {
                GlassRow("DNS-over-HTTPS", current.dohMode.label, Icons.Default.Shield, onClick = { showDohDialog = true }) {
                    Icon(Icons.Default.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f))
                }
                Text(
                    DnsInfo.status(current),
                    color = Color.White.copy(alpha = 0.62f),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 6.dp)
                )
                if (current.dohMode == DohMode.CUSTOM) {
                    Spacer(Modifier.height(8.dp))
                    FrostedTextField(
                        value = current.customDohUrl,
                        onValueChange = { value ->
                            scope.launch {
                                repository.setCustomDohUrl(value)
                                GeckoRuntimeManager.getIfCreated()?.let { GeckoRuntimeManager.applySettings(it, current.copy(customDohUrl = value)) }
                            }
                        },
                        label = "Custom DoH URL"
                    )
                }
                HairlineDivider()
                ToggleRow("HTTP / SOCKS5 proxy", "Apply supported GeckoView proxy preferences", current.proxyEnabled) { checked ->
                    scope.launch {
                        repository.setProxyEnabled(checked)
                        GeckoRuntimeManager.getIfCreated()?.let { GeckoRuntimeManager.applySettings(it, current.copy(proxyEnabled = checked)) }
                    }
                }
                if (current.proxyEnabled) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ProxyScheme.entries.forEach { scheme ->
                            PaletteChip(
                                label = scheme.label,
                                selected = current.proxyScheme == scheme,
                                accent = accent.primary,
                                onClick = {
                                    scope.launch {
                                        repository.setProxyScheme(scheme)
                                        GeckoRuntimeManager.getIfCreated()?.let { GeckoRuntimeManager.applySettings(it, current.copy(proxyScheme = scheme)) }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    FrostedTextField(
                        value = current.proxyHost,
                        onValueChange = { value ->
                            scope.launch {
                                repository.setProxyHost(value)
                                GeckoRuntimeManager.getIfCreated()?.let { GeckoRuntimeManager.applySettings(it, current.copy(proxyHost = value)) }
                            }
                        },
                        label = "Proxy host"
                    )
                    Spacer(Modifier.height(8.dp))
                    FrostedTextField(
                        value = current.proxyPort.toString(),
                        onValueChange = { value ->
                            value.toIntOrNull()?.let { port ->
                                scope.launch {
                                    repository.setProxyPort(port)
                                    GeckoRuntimeManager.getIfCreated()?.let { GeckoRuntimeManager.applySettings(it, current.copy(proxyPort = port)) }
                                }
                            }
                        },
                        label = "Proxy port"
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "GeckoView may restrict runtime proxy changes on Android; supported network preferences are applied cleanly.",
                        color = Color.White.copy(alpha = 0.56f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle("Downloads & Extensions")
            GlassCard(hazeState, current) {
                GlassRow("Downloads manager", "View active & completed downloads", Icons.Default.Download, onClick = onOpenDownloads) {
                    Icon(Icons.Default.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f))
                }
                HairlineDivider()
                GlassRow("Add-ons manager", "Install and manage .xpi extensions", Icons.Default.Extension, onClick = onOpenAddons) {
                    Icon(Icons.Default.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f))
                }
                HairlineDivider()
                GlassRow("Export Luna backup", "Save bookmarks and settings as JSON", Icons.Default.Download, onClick = { exportLauncher.launch("luna-backup.json") }) {
                    Icon(Icons.Default.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f))
                }
                HairlineDivider()
                GlassRow("Import Luna backup", "Restore bookmarks and settings", Icons.Default.Tune, onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) }) {
                    Icon(Icons.Default.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f))
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle("App Updates")
            GlassCard(hazeState, current) {
                GlassRow(
                    title = if (checkingUpdate) "Checking for updates…" else "Check for updates",
                    subtitle = "Installed: v${BuildConfig.VERSION_NAME}",
                    icon = Icons.Default.Refresh,
                    onClick = {
                        if (!checkingUpdate) {
                            LunaSoundManager.playTap()
                            checkingUpdate = true
                            scope.launch {
                                AppUpdater.checkLatestRelease()
                                    .onSuccess { info ->
                                        latestRelease = info
                                        if (!info.isNewerThanCurrent) {
                                            statusMessage = "Luna is up to date (v${BuildConfig.VERSION_NAME})"
                                        }
                                    }
                                    .onFailure { err ->
                                        statusMessage = err.message ?: "Could not check for updates"
                                    }
                                checkingUpdate = false
                            }
                        }
                    }
                ) {
                    Icon(Icons.Default.ChevronRight, null, tint = Color.White.copy(alpha = 0.6f))
                }

                latestRelease?.takeIf { it.isNewerThanCurrent }?.let { rel ->
                    HairlineDivider()
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Update available: v${BuildConfig.VERSION_NAME} → v${rel.version}",
                        color = accent.primary,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Released: ${rel.publishedDate}",
                        color = Color.White.copy(alpha = 0.56f),
                        style = MaterialTheme.typography.labelSmall
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        rel.changelog,
                        color = Color.White.copy(alpha = 0.82f),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(10.dp))

                    updateDownloadProgress?.let { prog ->
                        LinearProgressIndicator(
                            progress = { prog },
                            color = accent.primary,
                            trackColor = Color.White.copy(alpha = 0.10f),
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp))
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${(prog * 100).roundToInt()}%${if (updateDownloadSpeed.isNotBlank()) " • $updateDownloadSpeed" else ""}",
                            color = Color.White.copy(alpha = 0.65f),
                            style = MaterialTheme.typography.labelSmall
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val readyApk = preparedApk
                        if (readyApk != null && readyApk.exists()) {
                            PaletteChip(
                                label = "Install v${rel.version}",
                                selected = true,
                                accent = accent.primary,
                                onClick = {
                                    if (!AppUpdater.installApk(context, readyApk)) {
                                        statusMessage = "Allow app installs in Android settings"
                                    }
                                }
                            )
                        } else if (updateDownloadProgress == null) {
                            PaletteChip(
                                label = "Download & Update",
                                selected = true,
                                accent = accent.primary,
                                onClick = {
                                    LunaSoundManager.playTap()
                                    updateDownloadProgress = 0f
                                    scope.launch {
                                        AppUpdater.downloadAndPrepareApk(context, rel) { dl, total, kbps ->
                                            updateDownloadProgress = if (total > 0L) (dl.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                                            updateDownloadSpeed = if (kbps >= 1024f) String.format("%.1f MB/s", kbps / 1024f) else String.format("%.0f KB/s", kbps)
                                        }.onSuccess { file ->
                                            preparedApk = file
                                            updateDownloadProgress = null
                                            AppUpdater.installApk(context, file)
                                        }.onFailure { err ->
                                            updateDownloadProgress = null
                                            statusMessage = err.message ?: "Update download failed"
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                "Made by zam with love💝",
                color = Color.White.copy(alpha = 0.56f),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(Modifier.height(24.dp))
            }
        }

        if (statusMessage.isNotBlank()) {
            Snackbar(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(16.dp),
                containerColor = dialogBg,
                contentColor = Color.White
            ) { Text(statusMessage) }
        }
    }

    if (showEngineDialog) {
        FrostedChoiceDialog(
            title = "Search engine",
            options = SearchEngine.entries.map { it.label },
            selected = current.searchEngine.label,
            containerColor = dialogBg,
            onSelect = { label ->
                val selected = SearchEngine.entries.first { it.label == label }
                scope.launch { repository.setSearchEngine(selected) }
                showEngineDialog = false
            },
            onDismiss = { showEngineDialog = false }
        )
    }
    if (showTrackingDialog) {
        FrostedChoiceDialog(
            title = "Tracking protection",
            options = TrackingLevel.entries.map { it.label },
            selected = current.trackingLevel.label,
            containerColor = dialogBg,
            onSelect = { label ->
                val selected = TrackingLevel.entries.first { it.label == label }
                scope.launch {
                    repository.setTrackingLevel(selected)
                    GeckoRuntimeManager.getIfCreated()?.let { GeckoRuntimeManager.applySettings(it, current.copy(trackingLevel = selected)) }
                }
                showTrackingDialog = false
            },
            onDismiss = { showTrackingDialog = false }
        )
    }
    if (showDohDialog) {
        FrostedChoiceDialog(
            title = "DNS-over-HTTPS",
            options = DohMode.entries.map { it.label },
            selected = current.dohMode.label,
            containerColor = dialogBg,
            onSelect = { label ->
                val selected = DohMode.entries.first { it.label == label }
                scope.launch {
                    repository.setDohMode(selected)
                    GeckoRuntimeManager.getIfCreated()?.let { GeckoRuntimeManager.applySettings(it, current.copy(dohMode = selected)) }
                }
                showDohDialog = false
            },
            onDismiss = { showDohDialog = false }
        )
    }
    if (showMozillaDialog) {
        var emailDraft by remember(current.mozillaAccountEmail) { mutableStateOf(current.mozillaAccountEmail) }
        AlertDialog(
            onDismissRequest = { showMozillaDialog = false },
            containerColor = dialogBg,
            title = { Text("Mozilla Account", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Sign in on accounts.mozilla.com inside Luna to keep your Mozilla web session active. Note: full end-to-end Firefox Sync database replication requires Mozilla's Rust application-services Sync SDK (not bundled in GeckoView standalone).",
                        color = Color.White.copy(alpha = 0.74f),
                        style = MaterialTheme.typography.bodySmall
                    )
                    FrostedTextField(
                        value = emailDraft,
                        onValueChange = { emailDraft = it },
                        label = "Account email label (optional)"
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { repository.setMozillaAccountEmail(emailDraft.trim()) }
                    showMozillaDialog = false
                    onOpenMozillaSignIn()
                }) { Text("Open Mozilla Sign-In", color = accent.primary) }
            },
            dismissButton = {
                TextButton(onClick = {
                    scope.launch { repository.setMozillaAccountEmail(emailDraft.trim()) }
                    showMozillaDialog = false
                }) { Text("Save & Close", color = Color.White.copy(alpha = 0.78f)) }
            }
        )
    }
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = dialogBg,
            title = { Text("Clear browsing data?", color = Color.White) },
            text = {
                Text(
                    "This clears history, cookies, cache, and site data for this browser profile.",
                    color = Color.White.copy(alpha = 0.78f)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showClearDialog = false
                    scope.launch {
                        withContext(Dispatchers.IO) { historyDao.clear() }
                        GeckoRuntimeManager.getIfCreated()?.storageController
                            ?.clearData(StorageController.ClearFlags.ALL)
                        statusMessage = "Browsing data cleared"
                    }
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

@Composable
private fun WallpaperLivePreview(settings: Settings, accent: WallpaperAccent) {
    val previewHaze = rememberHazeState()
    val clockFontFamily = rememberClockFontFamily(settings.clockFont, settings.customClockFontPath)
    val widgetColor = resolveWidgetColor(settings, accent)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(224.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)), RoundedCornerShape(18.dp))
    ) {
        when {
            settings.wallpaperUri.isNotBlank() -> {
                AsyncImage(
                    model = wallpaperImageModel(settings.wallpaperUri),
                    contentDescription = "Wallpaper preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (settings.blurStrength > 0f) Modifier.blur(settings.blurStrength.dp) else Modifier)
                        .hazeSource(previewHaze)
                )
            }
            settings.dynamicWallpaper -> {
                DynamicBackdrop(
                    palette = settings.dynamicPalette,
                    enabled = true,
                    modifier = Modifier.fillMaxSize().hazeSource(previewHaze)
                )
            }
            else -> {
                ObsidianBackdrop(Modifier.fillMaxSize().hazeSource(previewHaze), amoledMode = settings.amoledMode)
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = settings.dimStrength.coerceIn(0.25f, 0.85f)))
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "LIVE PREVIEW • ${settings.themeMode.label.uppercase()} • ${if (settings.amoledMode) "AMOLED" else "DARK"}",
                color = accent.primary,
                style = MaterialTheme.typography.labelSmall
            )
            ClockWidget(
                time = LocalDateTime.now(),
                settings = settings,
                fontFamily = clockFontFamily,
                widgetColor = widgetColor,
                isCompact = true
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .lunaBarSurface(
                        hazeState = previewHaze,
                        blurRadius = settings.blurStrength.dp,
                        dimAlpha = settings.dimStrength,
                        themeMode = settings.themeMode,
                        amoledMode = settings.amoledMode,
                        incognito = false,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Search or enter URL",
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accent.primary)
                )
            }
        }
    }
}

@Composable
private fun SavedWallpaperThumb(
    path: String,
    isSelected: Boolean,
    inSlideshow: Boolean,
    accent: Color,
    onSelect: () -> Unit,
    onToggleSlideshow: () -> Unit,
    onRemove: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 88.dp, height = 120.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(
                BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) accent else Color.White.copy(alpha = 0.14f)),
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onSelect)
    ) {
        AsyncImage(
            model = wallpaperImageModel(path),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(13.dp))
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(5.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (inSlideshow) accent.copy(alpha = 0.90f) else Color.Black.copy(alpha = 0.62f))
                .clickable(onClick = onToggleSlideshow)
                .padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (inSlideshow) Icons.Default.Check else Icons.Default.Slideshow,
                contentDescription = "Slideshow",
                tint = if (inSlideshow) Color(0xFF111114) else Color.White,
                modifier = Modifier.size(12.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                "Slide",
                color = if (inSlideshow) Color(0xFF111114) else Color.White,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        color = Color.White.copy(alpha = 0.72f),
        style = MaterialTheme.typography.labelLarge,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = Color.White.copy(alpha = 0.66f), style = MaterialTheme.typography.bodySmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF5A6578),
                uncheckedThumbColor = Color.White.copy(alpha = 0.9f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.18f),
                uncheckedBorderColor = Color.White.copy(alpha = 0.2f)
            )
        )
    }
}

@Composable
private fun PaletteChip(
    label: String,
    selected: Boolean,
    accent: Color = Color.White,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Text(
        text = label,
        color = if (selected) Color(0xFF111114) else Color.White.copy(alpha = 0.78f),
        style = MaterialTheme.typography.labelSmall,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) accent else Color.White.copy(alpha = 0.07f))
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)), RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        textAlign = TextAlign.Center
    )
}

@Composable
private fun FrostedTextField(value: String, onValueChange: (String) -> Unit, label: String) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        label = { Text(label, color = Color.White.copy(alpha = 0.6f)) },
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)), RoundedCornerShape(14.dp)),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.White.copy(alpha = 0.05f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
            disabledContainerColor = Color.White.copy(alpha = 0.04f),
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            disabledIndicatorColor = Color.Transparent,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = Color.White
        )
    )
}

@Composable
private fun FrostedChoiceDialog(
    title: String,
    options: List<String>,
    selected: String,
    containerColor: Color,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = containerColor,
        title = { Text(title, color = Color.White) },
        text = {
            Column {
                options.forEach { option ->
                    val isSelected = option == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) Color.White.copy(alpha = 0.10f) else Color.Transparent)
                            .clickable { onSelect(option) }
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(option, color = Color.White, modifier = Modifier.weight(1f))
                        if (isSelected) {
                            Text(
                                "Selected",
                                color = Color.White.copy(alpha = 0.6f),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = Color.White.copy(alpha = 0.75f)) } }
    )
}

private inline fun <reified T : Enum<T>> enumByName(raw: String?, default: T): T =
    raw?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default
