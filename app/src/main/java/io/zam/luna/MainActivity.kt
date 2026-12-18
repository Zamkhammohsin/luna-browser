package io.zam.luna

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import io.zam.luna.browser.GeckoRuntimeManager
import io.zam.luna.browser.LunaDownloadManager
import io.zam.luna.browser.TabManager
import io.zam.luna.data.db.Bookmark
import io.zam.luna.data.db.FavoriteSiteEntity
import io.zam.luna.data.db.HistoryDao
import io.zam.luna.data.db.HistoryEntry
import io.zam.luna.data.db.LunaDatabase
import io.zam.luna.data.db.TabGroupEntity
import io.zam.luna.data.settings.Settings
import io.zam.luna.data.settings.SettingsRepository
import io.zam.luna.ui.AddonsScreen
import io.zam.luna.ui.AppUsageTracker
import io.zam.luna.ui.BiometricGate
import io.zam.luna.ui.BookmarksScreen
import io.zam.luna.ui.BrowserScreen
import io.zam.luna.ui.DocumentViewerScreen
import io.zam.luna.ui.DownloadsScreen
import io.zam.luna.ui.HistoryScreen
import io.zam.luna.ui.LunaSoundManager
import io.zam.luna.ui.ObsidianBackdrop
import io.zam.luna.ui.PasswordsScreen
import io.zam.luna.ui.SettingsScreen
import io.zam.luna.ui.fetchWeatherSummary
import io.zam.luna.ui.lunaRootBackgroundColor
import io.zam.luna.ui.rememberBiometricGate
import io.zam.luna.ui.rememberClockFontFamily
import io.zam.luna.ui.theme.LunaTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.mozilla.geckoview.StorageController

class MainActivity : FragmentActivity() {
    companion object {
        const val ACTION_NEW_TAB = "io.zam.luna.ACTION_NEW_TAB"
        const val ACTION_NEW_PRIVATE_TAB = "io.zam.luna.ACTION_NEW_PRIVATE_TAB"
    }

    private val pendingAction = mutableStateOf<String?>(null)
    private val pendingDocument = mutableStateOf<Pair<Uri, String?>?>(null)

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_VIEW && intent.data != null) {
            pendingDocument.value = intent.data!! to intent.type
        } else {
            pendingAction.value = intent.action
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enableMaxRefreshRate()

        val app = application as LunaApp
        val settingsRepo = app.settingsRepository
        val db = app.database
        LunaSoundManager.init(this)

        lifecycleScope.launch {
            val initial = settingsRepo.settings.first()
            LunaSoundManager.configure(initial.soundEffectsEnabled, initial.soundEffectsVolume)
            settingsRepo.advanceScheduledWallpaperIfDue(initial)
            val tabManager = app.getOrCreateTabManager(initial)
            handleIncomingIntent(intent)

            setContent {
                val current by settingsRepo.settings.collectAsState(initial = initial)
                LaunchedEffect(
                    current.httpsOnly,
                    current.gpcEnabled,
                    current.javaScriptEnabled,
                    current.trackingLevel,
                    current.dohMode,
                    current.customDohUrl,
                    current.proxyEnabled,
                    current.proxyScheme,
                    current.proxyHost,
                    current.proxyPort,
                    current.desktopModeDefault
                ) {
                    tabManager.updateSettings(current)
                    GeckoRuntimeManager.getIfCreated()?.let { GeckoRuntimeManager.applySettings(it, current) }
                }

                LaunchedEffect(current.soundEffectsEnabled, current.soundEffectsVolume) {
                    LunaSoundManager.configure(current.soundEffectsEnabled, current.soundEffectsVolume)
                }

                val appFontFamily = if (current.applyFontToApp) {
                    rememberClockFontFamily(current.clockFont, current.customClockFontPath)
                } else {
                    FontFamily.SansSerif
                }

                LunaTheme(amoledMode = current.amoledMode, fontFamily = appFontFamily) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = lunaRootBackgroundColor(current.amoledMode)
                    ) {
                        LunaRoot(
                            activity = this@MainActivity,
                            tabManager = tabManager,
                            downloadManager = app.downloadManager,
                            settings = current,
                            settingsRepo = settingsRepo,
                            db = db,
                            historyDao = db.historyDao(),
                            pendingAction = pendingAction.value,
                            onActionConsumed = { pendingAction.value = null },
                            pendingDocument = pendingDocument.value,
                            onDocumentConsumed = { pendingDocument.value = null },
                            onExit = { finish() }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    @Suppress("DEPRECATION")
    private fun enableMaxRefreshRate() {
        runCatching {
            val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display else windowManager.defaultDisplay
            val activeMode = currentDisplay?.mode ?: return
            val bestMode = currentDisplay.supportedModes
                .filter { it.physicalWidth == activeMode.physicalWidth && it.physicalHeight == activeMode.physicalHeight }
                .maxByOrNull { it.refreshRate }
            if (bestMode != null && bestMode.modeId != activeMode.modeId) {
                window.attributes = window.attributes.apply {
                    preferredDisplayModeId = bestMode.modeId
                }
            }
        }
    }
}

private enum class Screen { BROWSER, SETTINGS, BOOKMARKS, HISTORY, PASSWORDS, DOWNLOADS, ADDONS, DOC_VIEWER }

@Composable
private fun LunaRoot(
    activity: FragmentActivity,
    tabManager: TabManager,
    downloadManager: LunaDownloadManager,
    settings: Settings,
    settingsRepo: SettingsRepository,
    db: LunaDatabase,
    historyDao: HistoryDao,
    pendingAction: String?,
    onActionConsumed: () -> Unit,
    pendingDocument: Pair<Uri, String?>?,
    onDocumentConsumed: () -> Unit,
    onExit: () -> Unit
) {
    var screen by remember { mutableStateOf(Screen.BROWSER) }
    var activeDocument by remember { mutableStateOf<Pair<Uri, String?>?>(null) }
    var focusStartSearch by remember { mutableStateOf(false) }
    var appLocked by remember { mutableStateOf(false) }
    var lockMessage by remember { mutableStateOf("") }
    var isAuthenticating by remember { mutableStateOf(false) }
    var incognitoUnlocked by remember { mutableStateOf(false) }
    var unlockedTabs by remember { mutableStateOf<Set<String>>(emptySet()) }
    var tabsSectionPrivate by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val historyItems by historyDao.getAll().collectAsState(initial = emptyList())
    val bookmarks by db.bookmarkDao().getAll().collectAsState(initial = emptyList())
    val favoriteSites by db.favoriteSiteDao().getAll().collectAsState(initial = emptyList())
    val tabGroups by db.tabGroupDao().getAll().collectAsState(initial = emptyList())

    val biometricGate: BiometricGate = rememberBiometricGate(
        onAuthStateChange = { active -> isAuthenticating = active }
    )

    val activeIsPrivate = tabManager.activeTab?.isPrivate == true
    val shouldSecureWindow = activeIsPrivate || appLocked || tabsSectionPrivate

    DisposableEffect(shouldSecureWindow) {
        if (shouldSecureWindow) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {}
    }

    LaunchedEffect(settings.widgetShowWeather, settings.weatherCity) {
        if (settings.widgetShowWeather) {
            val stale = System.currentTimeMillis() - settings.weatherUpdatedAt > 1_800_000L
            if (stale || settings.weatherCachedSummary.isBlank()) {
                val summary = fetchWeatherSummary(settings.weatherCity)
                if (summary != null) {
                    settingsRepo.setWeatherCache(summary, System.currentTimeMillis())
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, settings.biometricLockEnabled, settings.lockOnMinimize, settings.zeroTraceMode, settings.zeroTraceWipeOnExit) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    AppUsageTracker.onForeground()
                    scope.launch { settingsRepo.advanceScheduledWallpaperIfDue(settings) }
                }
                Lifecycle.Event.ON_RESUME -> {
                    AppUsageTracker.onForeground()
                    if (appLocked && !isAuthenticating) {
                        biometricGate(
                            "Unlock Luna",
                            {
                                appLocked = false
                                lockMessage = ""
                            },
                            { msg -> lockMessage = msg }
                        )
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    AppUsageTracker.onBackground(activity)
                    tabManager.persistTabs()
                    if (settings.zeroTraceMode && settings.zeroTraceWipeOnExit) {
                        GeckoRuntimeManager.getIfCreated()?.storageController?.clearData(StorageController.ClearFlags.ALL)
                    }
                    if (!isAuthenticating) {
                        incognitoUnlocked = false
                        unlockedTabs = emptySet()
                        if (settings.biometricLockEnabled && settings.lockOnMinimize) {
                            appLocked = true
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = screen != Screen.BROWSER && !appLocked) { screen = Screen.BROWSER }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            activeDocument = uri to null
            screen = Screen.DOC_VIEWER
        }
    }

    LaunchedEffect(pendingDocument) {
        val doc = pendingDocument ?: return@LaunchedEffect
        activeDocument = doc
        screen = Screen.DOC_VIEWER
        onDocumentConsumed()
    }

    LaunchedEffect(pendingAction) {
        when (pendingAction) {
            MainActivity.ACTION_NEW_TAB -> {
                tabManager.newTab(startUrl(settings), private = false)
                focusStartSearch = true
                screen = Screen.BROWSER
                onActionConsumed()
            }
            MainActivity.ACTION_NEW_PRIVATE_TAB -> {
                tabManager.newTab("about:blank", private = true)
                focusStartSearch = true
                screen = Screen.BROWSER
                onActionConsumed()
            }
            else -> Unit
        }
    }

    val openPasswordsWithGate: () -> Unit = {
        if (settings.biometricLockEnabled) {
            biometricGate(
                "Unlock Password Vault",
                { screen = Screen.PASSWORDS },
                { }
            )
        } else {
            screen = Screen.PASSWORDS
        }
    }

    Box(Modifier.fillMaxSize()) {
        when (screen) {
            Screen.BROWSER -> BrowserScreen(
                tabManager = tabManager,
                downloadManager = downloadManager,
                settings = settings,
                historyItems = historyItems,
                bookmarks = bookmarks,
                favoriteSites = favoriteSites,
                onAddFavorite = { title, url ->
                    scope.launch {
                        db.favoriteSiteDao().insert(
                            FavoriteSiteEntity(title = title, url = url, sortOrder = favoriteSites.size)
                        )
                    }
                },
                onUpdateFavorite = { site ->
                    scope.launch { db.favoriteSiteDao().update(site) }
                },
                onDeleteFavorite = { id ->
                    scope.launch { db.favoriteSiteDao().deleteById(id) }
                },
                tabGroups = tabGroups,
                onCreateTabGroup = { name, colorHex, assignIndices ->
                    scope.launch {
                        val gid = db.tabGroupDao().insert(
                            TabGroupEntity(name = name, colorHex = colorHex, sortOrder = tabGroups.size)
                        )
                        assignIndices.forEach { idx -> tabManager.setTabGroup(idx, gid) }
                    }
                },
                onToggleGroupCollapsed = { gid, collapsed ->
                    scope.launch { db.tabGroupDao().setCollapsed(gid, collapsed) }
                },
                onDeleteTabGroup = { gid ->
                    scope.launch {
                        tabManager.clearGroupFromTabs(gid)
                        db.tabGroupDao().deleteById(gid)
                    }
                },
                biometricGate = biometricGate,
                incognitoUnlocked = incognitoUnlocked,
                onIncognitoUnlockedChange = { incognitoUnlocked = it },
                unlockedTabs = unlockedTabs,
                onUnlockTab = { id -> unlockedTabs = unlockedTabs + id },
                onEnableBiometricLock = {
                    scope.launch { settingsRepo.setBiometricLock(true) }
                },
                onTabsSectionPrivacyChange = { tabsSectionPrivate = it },
                onAddHistory = { url, title ->
                    scope.launch {
                        if (!settings.zeroTraceMode &&
                            tabManager.activeTab?.isPrivate != true &&
                            url.isNotBlank() && url != "about:blank"
                        ) {
                            historyDao.insert(HistoryEntry(url = url, title = title))
                        }
                    }
                },
                onBookmarkTab = { url, title ->
                    scope.launch {
                        db.bookmarkDao().insert(Bookmark(url = url, title = title))
                    }
                },
                onSearchEngineChange = { engine ->
                    scope.launch { settingsRepo.setSearchEngine(engine) }
                },
                onClockStyleChange = { style ->
                    scope.launch { settingsRepo.setClockStyle(style) }
                },
                onClockFontChange = { font ->
                    scope.launch { settingsRepo.setClockFont(font) }
                },
                onWidgetColorChange = { preset ->
                    scope.launch { settingsRepo.setWidgetColor(preset) }
                },
                onWidgetPositionChange = { pos ->
                    scope.launch { settingsRepo.setWidgetPosition(pos) }
                },
                focusStartSearch = focusStartSearch,
                onStartSearchFocusConsumed = { focusStartSearch = false },
                onTabLayoutModeChange = { mode -> scope.launch { settingsRepo.setTabLayoutMode(mode) } },
                onOpenBookmarks = { screen = Screen.BOOKMARKS },
                onOpenHistory = { screen = Screen.HISTORY },
                onOpenPasswords = openPasswordsWithGate,
                onOpenDownloads = { screen = Screen.DOWNLOADS },
                onOpenDocument = {
                    docPickerLauncher.launch(
                        arrayOf(
                            "application/pdf",
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                        )
                    )
                },
                onOpenSettings = { screen = Screen.SETTINGS },
                onOpenAddons = { screen = Screen.ADDONS },
                onExit = onExit
            )
            Screen.SETTINGS -> SettingsScreen(
                repository = settingsRepo,
                settings = settings,
                bookmarkDao = db.bookmarkDao(),
                historyDao = historyDao,
                credentialDao = db.credentialDao(),
                biometricGate = biometricGate,
                onBack = { screen = Screen.BROWSER },
                onOpenDownloads = { screen = Screen.DOWNLOADS },
                onOpenAddons = { screen = Screen.ADDONS },
                onOpenPasswords = openPasswordsWithGate,
                onOpenMozillaSignIn = {
                    tabManager.newTab("https://accounts.mozilla.com/", private = false)
                    screen = Screen.BROWSER
                }
            )
            Screen.BOOKMARKS -> BookmarksScreen(
                dao = db.bookmarkDao(),
                settings = settings,
                scope = scope,
                onOpen = { url ->
                    tabManager.loadInActive(url)
                    screen = Screen.BROWSER
                },
                onBack = { screen = Screen.BROWSER }
            )
            Screen.HISTORY -> HistoryScreen(
                dao = historyDao,
                settings = settings,
                scope = scope,
                onOpen = { url ->
                    tabManager.loadInActive(url)
                    screen = Screen.BROWSER
                },
                onBack = { screen = Screen.BROWSER }
            )
            Screen.PASSWORDS -> PasswordsScreen(
                dao = db.credentialDao(),
                settings = settings,
                scope = scope,
                onBack = { screen = Screen.BROWSER }
            )
            Screen.DOWNLOADS -> DownloadsScreen(
                dao = db.downloadDao(),
                downloadManager = downloadManager,
                settings = settings,
                onBack = { screen = Screen.BROWSER }
            )
            Screen.ADDONS -> {
                val controller = GeckoRuntimeManager.getIfCreated()?.webExtensionController
                if (controller != null) {
                    AddonsScreen(
                        controller = controller,
                        settings = settings,
                        onBack = { screen = Screen.BROWSER },
                        onOpenExtensionPage = { url ->
                            tabManager.loadInActive(url)
                            screen = Screen.BROWSER
                        }
                    )
                }
            }
            Screen.DOC_VIEWER -> {
                val doc = activeDocument
                if (doc != null) {
                    DocumentViewerScreen(
                        uri = doc.first,
                        explicitMimeType = doc.second,
                        settings = settings,
                        credentialDao = db.credentialDao(),
                        onBack = { screen = Screen.BROWSER }
                    )
                } else {
                    screen = Screen.BROWSER
                }
            }
        }

        if (appLocked) {
            LunaLockOverlay(
                amoledMode = settings.amoledMode,
                message = lockMessage,
                onUnlockClick = {
                    biometricGate(
                        "Unlock Luna",
                        {
                            appLocked = false
                            lockMessage = ""
                        },
                        { msg -> lockMessage = msg }
                    )
                }
            )
        }
    }
}

@Composable
private fun LunaLockOverlay(amoledMode: Boolean, message: String, onUnlockClick: () -> Unit) {
    Box(Modifier.fillMaxSize().background(lunaRootBackgroundColor(amoledMode))) {
        ObsidianBackdrop(Modifier.fillMaxSize(), amoledMode = amoledMode)
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.Lock,
                contentDescription = null,
                tint = Color(0xFFC7B8FF),
                modifier = Modifier.size(44.dp)
            )
            Spacer(Modifier.height(14.dp))
            Text("Luna is locked", style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Spacer(Modifier.height(6.dp))
            Text(
                message.ifBlank { "Authenticate to resume your session" },
                color = Color.White.copy(alpha = 0.68f),
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(22.dp))
            Text(
                "Unlock",
                color = Color(0xFF111114),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White)
                    .border(BorderStroke(1.dp, Color.White), RoundedCornerShape(999.dp))
                    .clickable(onClick = onUnlockClick)
                    .padding(horizontal = 28.dp, vertical = 12.dp)
            )
        }
    }
}

private fun startUrl(settings: Settings): String =
    if (settings.useHomepage && settings.homepageUrl.isNotBlank()) settings.homepageUrl else "about:blank"
