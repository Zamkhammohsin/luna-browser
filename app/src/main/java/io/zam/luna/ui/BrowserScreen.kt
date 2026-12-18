package io.zam.luna.ui

import androidx.activity.compose.BackHandler
import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items as lazyItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.zam.luna.BuildConfig
import io.zam.luna.browser.IndexedTab
import io.zam.luna.browser.LunaDownloadManager
import io.zam.luna.browser.Tab
import io.zam.luna.browser.TabManager
import io.zam.luna.data.AppReleaseInfo
import io.zam.luna.data.AppUpdater
import io.zam.luna.data.db.Bookmark
import io.zam.luna.data.db.DownloadStatus
import io.zam.luna.data.db.FavoriteSiteEntity
import io.zam.luna.data.db.HistoryEntry
import io.zam.luna.data.db.TabGroupEntity
import io.zam.luna.data.settings.AddressBarPosition
import io.zam.luna.data.settings.AppThemeMode
import io.zam.luna.data.settings.ClockFont
import io.zam.luna.data.settings.ClockStyle
import io.zam.luna.data.settings.SearchEngine
import io.zam.luna.data.settings.Settings
import io.zam.luna.data.settings.TabLayoutMode
import io.zam.luna.data.settings.WidgetColorPreset
import io.zam.luna.data.settings.WidgetPosition
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.mozilla.geckoview.GeckoView
import kotlin.math.abs

private enum class TabSection { NORMAL, INCOGNITO }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun BrowserScreen(
    tabManager: TabManager,
    downloadManager: LunaDownloadManager,
    settings: Settings,
    historyItems: List<HistoryEntry>,
    bookmarks: List<Bookmark>,
    favoriteSites: List<FavoriteSiteEntity>,
    onAddFavorite: (title: String, url: String) -> Unit,
    onUpdateFavorite: (FavoriteSiteEntity) -> Unit,
    onDeleteFavorite: (Long) -> Unit,
    tabGroups: List<TabGroupEntity>,
    onCreateTabGroup: (name: String, colorHex: Long, assignIndices: List<Int>) -> Unit,
    onToggleGroupCollapsed: (groupId: Long, collapsed: Boolean) -> Unit,
    onDeleteTabGroup: (groupId: Long) -> Unit,
    biometricGate: BiometricGate,
    incognitoUnlocked: Boolean,
    onIncognitoUnlockedChange: (Boolean) -> Unit,
    unlockedTabs: Set<String>,
    onUnlockTab: (String) -> Unit,
    onEnableBiometricLock: () -> Unit,
    onTabsSectionPrivacyChange: (Boolean) -> Unit,
    onAddHistory: (String, String) -> Unit,
    onBookmarkTab: (url: String, title: String) -> Unit,
    onSearchEngineChange: (SearchEngine) -> Unit,
    onClockStyleChange: (ClockStyle) -> Unit,
    onClockFontChange: (ClockFont) -> Unit,
    onWidgetColorChange: (WidgetColorPreset) -> Unit,
    onWidgetPositionChange: (WidgetPosition) -> Unit,
    focusStartSearch: Boolean,
    onStartSearchFocusConsumed: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenPasswords: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenDocument: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAddons: () -> Unit,
    onTabLayoutModeChange: (TabLayoutMode) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hazeState = rememberHazeState()
    val focusManager: FocusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val activeTab = tabManager.activeTab
    val isPrivate = activeTab?.isPrivate == true
    val accent = rememberWallpaperAccent(settings, isPrivate)

    var urlField by remember(activeTab?.id) {
        mutableStateOf(TextFieldValue(displayUrl(activeTab?.url)))
    }
    var lastUrlRawTyped by remember(activeTab?.id) { mutableStateOf("") }
    var urlEditing by remember(activeTab?.id) { mutableStateOf(false) }
    var newTabSearchFocused by remember(activeTab?.id) { mutableStateOf(false) }
    var webSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    val urlFocusRequester = remember { FocusRequester() }

    var showTabs by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var showTelemetry by remember { mutableStateOf(false) }
    var pendingUpdate by remember { mutableStateOf<AppReleaseInfo?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var updateProgress by remember { mutableStateOf<Float?>(null) }
    var updateSpeed by remember { mutableStateOf("") }
    var preparedUpdateApk by remember { mutableStateOf<java.io.File?>(null) }
    var showBackHistory by remember { mutableStateOf(false) }
    val appContext = LocalContext.current

    LaunchedEffect(Unit) {
        AppUpdater.checkLatestRelease().onSuccess { rel ->
            if (rel.isNewerThanCurrent) {
                pendingUpdate = rel
            }
        }
    }
    var showForwardHistory by remember { mutableStateOf(false) }
    var toastMessage by remember { mutableStateOf<String?>(null) }
    var geckoViewRef by remember { mutableStateOf<GeckoView?>(null) }

    val dragOffsetPx = remember { Animatable(0f) }

    val (_, urlMatches) = remember(urlField.text, historyItems, bookmarks, urlEditing) {
        if (!urlEditing) null to emptyList()
        else matchLocalUrlSuggestions(urlField.text, historyItems, bookmarks)
    }

    LaunchedEffect(activeTab?.id, activeTab?.url) {
        if (!urlEditing) urlField = TextFieldValue(displayUrl(activeTab?.url))
    }
    LaunchedEffect(activeTab?.id, activeTab?.url, activeTab?.title) {
        val tab = activeTab ?: return@LaunchedEffect
        if (!tab.isPrivate && tab.url.isNotBlank() && tab.url != "about:blank") {
            onAddHistory(tab.url, tab.title)
        }
    }
    LaunchedEffect(activeTab?.id, activeTab?.isLoading, activeTab?.url) {
        val tab = activeTab ?: return@LaunchedEffect
        val view = geckoViewRef ?: return@LaunchedEffect
        if (!tab.isLoading && tab.url != "about:blank" && tab.url.isNotBlank()) {
            delay(400L)
            runCatching {
                view.capturePixels().accept({ bmp ->
                    if (bmp != null) {
                        val old = tab.previewBitmap
                        tab.previewBitmap = bmp
                        if (old != null && old !== bmp && !old.isRecycled) old.recycle()
                    }
                }, {})
            }
        }
    }
    LaunchedEffect(urlEditing) {
        if (urlEditing) {
            urlFocusRequester.requestFocus()
            urlField = urlField.copy(selection = TextRange(0, urlField.text.length))
        } else {
            webSuggestions = emptyList()
        }
    }
    LaunchedEffect(urlField.text, urlEditing, settings.searchSuggestionsEnabled, settings.zeroTraceMode, settings.searchEngine) {
        if (!urlEditing || !settings.searchSuggestionsEnabled || settings.zeroTraceMode || urlField.text.trim().length < 2) {
            webSuggestions = emptyList()
            return@LaunchedEffect
        }
        delay(120L)
        webSuggestions = fetchSearchSuggestions(urlField.text, settings.searchEngine)
    }
    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2600L)
            toastMessage = null
        }
    }
    LaunchedEffect(showTabs) {
        if (!showTabs) onTabsSectionPrivacyChange(false)
    }

    BackHandler(
        enabled = showTelemetry || showTabs || showMore || urlEditing || newTabSearchFocused ||
            activeTab?.canGoBackEffective == true || activeTab?.url == "about:blank"
    ) {
        when {
            showTelemetry -> showTelemetry = false
            showTabs -> showTabs = false
            showMore -> showMore = false
            urlEditing -> {
                urlEditing = false
                focusManager.clearFocus()
            }
            newTabSearchFocused -> {
                newTabSearchFocused = false
                focusManager.clearFocus()
            }
            activeTab?.canGoBackEffective == true -> tabManager.goBack(activeTab)
            else -> onExit()
        }
    }

    val cfg = LocalConfiguration.current
    val isLandscape = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE
    val barIsTop = settings.addressBarPosition == AddressBarPosition.TOP
    val barHeightDp = if (isLandscape) 68.dp else 82.dp
    val bottomInset = if (!barIsTop) (if (isPrivate) barHeightDp + 28.dp else barHeightDp) else 0.dp
    val topBarInset = if (barIsTop) (if (isPrivate) barHeightDp + 28.dp else barHeightDp) else 0.dp
    val showBottomBar = !(newTabSearchFocused && activeTab?.url == "about:blank" && !urlEditing)

    val captureActivePreview: () -> Unit = {
        val tab = activeTab
        val view = geckoViewRef
        if (tab != null && view != null && tab.url != "about:blank") {
            runCatching {
                view.capturePixels().accept({ bmp ->
                    if (bmp != null) tab.previewBitmap = bmp
                }, {})
            }
        }
    }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .background(lunaRootBackgroundColor(settings.amoledMode))
    ) {
        val widthPx = with(LocalDensity.current) { maxWidth.toPx() }.coerceAtLeast(1f)
        val offset = dragOffsetPx.value
        val incomingDelta = if (offset < 0f) 1 else -1
        val incomingIdx = if (abs(offset) > 1f) tabManager.adjacentTabIndex(incomingDelta) else null
        val incomingTab = incomingIdx?.let { tabManager.tabs.getOrNull(it) }

        ObsidianBackdrop(Modifier.fillMaxSize().hazeSource(hazeState), amoledMode = settings.amoledMode)

        // Incoming adjacent tab shown live during interactive half-swipe
        if (incomingTab != null) {
            val incomingX = if (offset < 0f) offset + widthPx else offset - widthPx
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = incomingX
                    }
            ) {
                IncomingTabLayer(
                    tab = incomingTab,
                    settings = settings,
                    hazeState = hazeState,
                    historyItems = historyItems,
                    bookmarks = bookmarks,
                    topInset = topBarInset,
                    bottomInset = bottomInset
                )
            }
        }

        // Active tab surface translated 1:1 with finger
        val dragFraction = (abs(offset) / widthPx).coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = offset
                    val s = 1f - 0.035f * dragFraction
                    scaleX = s
                    scaleY = s
                }
        ) {
            if (activeTab != null) {
                AndroidView(
                    factory = { ctx ->
                        GeckoView(ctx).apply {
                            setViewBackend(GeckoView.BACKEND_TEXTURE_VIEW)
                            setSession(activeTab.session)
                            geckoViewRef = this
                        }
                    },
                    update = { view ->
                        view.setSession(activeTab.session)
                        geckoViewRef = view
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(top = topBarInset, bottom = bottomInset)
                        .let { if (barIsTop) it.navigationBarsPadding() else it }
                )
            }

            if (activeTab != null && activeTab.url == "about:blank") {
                NewTabPage(
                    settings = settings,
                    hazeState = hazeState,
                    isPrivate = isPrivate,
                    accent = accent,
                    historyItems = historyItems,
                    bookmarks = bookmarks,
                    favoriteSites = favoriteSites,
                    onAddFavorite = onAddFavorite,
                    onUpdateFavorite = onUpdateFavorite,
                    onDeleteFavorite = onDeleteFavorite,
                    onSearch = { query ->
                        val resolved = resolveInput(query, settings)
                        if (resolved.isNotBlank()) tabManager.loadInActive(resolved)
                    },
                    onSearchEngineChange = onSearchEngineChange,
                    onClockStyleChange = onClockStyleChange,
                    onClockFontChange = onClockFontChange,
                    onWidgetColorChange = onWidgetColorChange,
                    onWidgetPositionChange = onWidgetPositionChange,
                    onSearchFocusChange = { newTabSearchFocused = it },
                    focusSearch = focusStartSearch,
                    onFocusConsumed = onStartSearchFocusConsumed,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (showBottomBar) {
            val suggestionsBlock: @Composable () -> Unit = {
                AnimatedVisibility(visible = urlEditing && (urlMatches.isNotEmpty() || webSuggestions.isNotEmpty())) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .lunaFrosted(
                                hazeState = hazeState,
                                blurRadius = settings.blurStrength.dp,
                                dimAlpha = (settings.dimStrength + 0.08f).coerceAtMost(0.88f),
                                shape = RoundedCornerShape(20.dp),
                                themeMode = settings.themeMode,
                                amoledMode = settings.amoledMode
                            )
                            .padding(vertical = 4.dp)
                    ) {
                        urlMatches.forEachIndexed { idx, match ->
                            if (idx > 0) HairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        LunaSoundManager.playTap()
                                        tabManager.loadInActive(match.url)
                                        urlEditing = false
                                        focusManager.clearFocus()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Public, null, tint = accent.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(match.domain, color = Color.White, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(match.url, color = Color.White.copy(alpha = 0.56f), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(
                                    onClick = { urlField = TextFieldValue(match.domain, TextRange(match.domain.length)) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Default.NorthWest, contentDescription = "Fill", tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                        webSuggestions.forEachIndexed { idx, suggestion ->
                            if (idx > 0 || urlMatches.isNotEmpty()) HairlineDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        LunaSoundManager.playTap()
                                        val resolved = resolveInput(suggestion, settings)
                                        if (resolved.isNotBlank()) tabManager.loadInActive(resolved)
                                        urlEditing = false
                                        focusManager.clearFocus()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Search, null, tint = accent.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(suggestion, color = Color.White, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(if (barIsTop) Alignment.TopCenter else Alignment.BottomCenter)
                    .then(
                        if (barIsTop) Modifier.statusBarsPadding().imePadding()
                        else Modifier.navigationBarsPadding().imePadding()
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                if (!barIsTop) {
                    suggestionsBlock()
                }

                // Bottom navigation pill with 1:1 interactive horizontal swipe
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .lunaBarSurface(
                            hazeState = hazeState,
                            blurRadius = settings.blurStrength.dp,
                            dimAlpha = settings.dimStrength,
                            themeMode = settings.themeMode,
                            amoledMode = settings.amoledMode,
                            incognito = isPrivate
                        )
                        .pointerInput(tabManager.tabs.size, urlEditing, widthPx) {
                            val tracker = VelocityTracker()
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                tracker.resetTracking()
                                tracker.addPosition(down.uptimeMillis, down.position)
                                var totalDx = 0f
                                var totalDy = 0f
                                var draggingHorizontally = false
                                var previewCaptured = false

                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    val delta = change.position - change.previousPosition
                                    totalDx += delta.x
                                    totalDy += delta.y
                                    tracker.addPosition(change.uptimeMillis, change.position)

                                    if (!draggingHorizontally && !urlEditing &&
                                        abs(totalDx) > 18f && abs(totalDx) > abs(totalDy) * 1.2f &&
                                        tabManager.adjacentTabIndex(1) != null
                                    ) {
                                        draggingHorizontally = true
                                        if (!previewCaptured) {
                                            previewCaptured = true
                                            captureActivePreview()
                                        }
                                    }

                                    if (draggingHorizontally) {
                                        event.changes.forEach { it.consume() }
                                        scope.launch {
                                            dragOffsetPx.snapTo(totalDx.coerceIn(-widthPx, widthPx))
                                        }
                                    }
                                }

                                if (draggingHorizontally) {
                                    val vx = tracker.calculateVelocity().x
                                    val cur = totalDx.coerceIn(-widthPx, widthPx)
                                    val shouldSwitch = abs(cur) > widthPx * 0.25f || abs(vx) > 550f
                                    scope.launch {
                                        if (shouldSwitch) {
                                            val dir = if (cur < 0f) 1 else -1
                                            val target = if (dir > 0) -widthPx else widthPx
                                            dragOffsetPx.animateTo(
                                                targetValue = target,
                                                animationSpec = spring(dampingRatio = 0.92f, stiffness = 520f)
                                            )
                                            if (tabManager.stepTab(dir)) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                            dragOffsetPx.snapTo(0f)
                                        } else {
                                            dragOffsetPx.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(dampingRatio = 0.85f, stiffness = 460f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    AestheticLoadingBar(
                        isLoading = activeTab?.isLoading == true,
                        progressPercent = activeTab?.progress ?: 0,
                        accent = accent,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 1.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box {
                            NavigationArrow(
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                description = "Back",
                                enabled = activeTab?.canGoBackEffective == true,
                                onClick = { tabManager.goBack(activeTab) },
                                onLongClick = {
                                    if (activeTab != null && (activeTab.navHistory.isNotEmpty() || activeTab.canGoBackEffective)) {
                                        showBackHistory = true
                                    }
                                }
                            )
                            if (activeTab != null) {
                                BackForwardHistoryMenu(
                                    expanded = showBackHistory,
                                    tab = activeTab,
                                    isBack = true,
                                    settings = settings,
                                    accent = accent.primary,
                                    onDismiss = { showBackHistory = false },
                                    onSelectIndex = { idx ->
                                        showBackHistory = false
                                        tabManager.jumpToHistory(activeTab, idx)
                                    }
                                )
                            }
                        }
                        Box {
                            NavigationArrow(
                                icon = Icons.AutoMirrored.Filled.ArrowForward,
                                description = "Forward",
                                enabled = activeTab?.canGoForwardEffective == true,
                                onClick = { tabManager.goForward(activeTab) },
                                onLongClick = {
                                    if (activeTab != null && activeTab.navHistory.isNotEmpty()) {
                                        showForwardHistory = true
                                    }
                                }
                            )
                            if (activeTab != null) {
                                BackForwardHistoryMenu(
                                    expanded = showForwardHistory,
                                    tab = activeTab,
                                    isBack = false,
                                    settings = settings,
                                    accent = accent.primary,
                                    onDismiss = { showForwardHistory = false },
                                    onSelectIndex = { idx ->
                                        showForwardHistory = false
                                        tabManager.jumpToHistory(activeTab, idx)
                                    }
                                )
                            }
                        }
                        UrlPill(
                            value = urlField,
                            onValueChange = { incoming ->
                                val raw = incoming.text
                                val isTypingForward = raw.length > lastUrlRawTyped.length && incoming.selection.collapsed
                                lastUrlRawTyped = raw
                                val prefill = if (isTypingForward && !raw.contains(" ") && !raw.contains(".")) {
                                    matchLocalUrlSuggestions(raw, historyItems, bookmarks).first
                                } else null
                                urlField = if (prefill != null && prefill.startsWith(raw, ignoreCase = true) && prefill.length > raw.length) {
                                    TextFieldValue(prefill, TextRange(raw.length, prefill.length))
                                } else {
                                    incoming
                                }
                            },
                            onFocusChange = { focused ->
                                if (focused) LunaSoundManager.playTap()
                                urlEditing = focused
                            },
                            onGo = {
                                LunaSoundManager.playTap()
                                val text = urlField.text.trim()
                                val resolved = resolveInput(text, settings)
                                if (resolved.isNotBlank()) tabManager.loadInActive(resolved)
                                urlEditing = false
                                focusManager.clearFocus()
                            },
                            onReload = {
                                LunaSoundManager.playTap()
                                tabManager.reloadActive()
                            },
                            engine = settings.searchEngine,
                            onEngineSelect = onSearchEngineChange,
                            amoledMode = settings.amoledMode,
                            themeMode = settings.themeMode,
                            accent = accent.primary,
                            isPrivate = isPrivate,
                            zeroTraceMode = settings.zeroTraceMode,
                            focusRequester = urlFocusRequester,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .combinedClickable(
                                    onClick = {
                                        LunaSoundManager.playTab()
                                        captureActivePreview()
                                        val target = if (settings.useHomepage && !isPrivate) settings.homepageUrl else "about:blank"
                                        tabManager.newTab(target, private = isPrivate)
                                    },
                                    onLongClick = {
                                        LunaSoundManager.playTab()
                                        captureActivePreview()
                                        tabManager.newTab("about:blank", private = !isPrivate)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "New tab",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = { LunaSoundManager.playTap(); captureActivePreview(); showTabs = true }, modifier = Modifier.size(38.dp)) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Default.Tab,
                                    contentDescription = "Tabs",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    "${tabManager.normalCount}/${tabManager.privateCount}",
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontSize = 10.sp
                                )
                            }
                        }
                        IconButton(onClick = { LunaSoundManager.playTap(); showMore = true }, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Default.MoreHoriz, contentDescription = "More", tint = Color.White)
                        }
                    }
                }

                if (barIsTop) {
                    suggestionsBlock()
                }

                if (isPrivate) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0xFF16121F).copy(alpha = 0.94f))
                            .border(
                                BorderStroke(1.dp, accent.primary.copy(alpha = 0.30f)),
                                RoundedCornerShape(999.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.PrivacyTip,
                            contentDescription = null,
                            tint = accent.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Incognito", color = Color(0xFFE6DEFF), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (showTabs) {
            ModalBottomSheet(
                onDismissRequest = { showTabs = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color.Transparent,
                dragHandle = null
            ) {
                TabsSheetContent(
                    tabManager = tabManager,
                    tabGroups = tabGroups,
                    onCreateTabGroup = onCreateTabGroup,
                    onToggleGroupCollapsed = onToggleGroupCollapsed,
                    onDeleteTabGroup = onDeleteTabGroup,
                    hazeState = hazeState,
                    settings = settings,
                    accent = accent,
                    biometricGate = biometricGate,
                    onEnableBiometricLock = onEnableBiometricLock,
                    onToast = { toastMessage = it },
                    incognitoUnlocked = incognitoUnlocked,
                    onIncognitoUnlocked = onIncognitoUnlockedChange,
                    unlockedTabs = unlockedTabs,
                    onUnlockTab = onUnlockTab,
                    onSectionPrivacyChange = onTabsSectionPrivacyChange,
                    onBookmarkTab = { tab ->
                        val url = tab.url.takeIf { it.isNotBlank() && it != "about:blank" }
                        if (url != null) {
                            onBookmarkTab(url, tab.title.ifBlank { tab.domain })
                            toastMessage = "Bookmarked ${tab.domain}"
                        } else {
                            toastMessage = "Open a page to bookmark"
                        }
                    },
                    onLayoutModeChange = onTabLayoutModeChange,
                    onClose = { showTabs = false }
                )
            }
        }
        if (showMore) {
            ModalBottomSheet(
                onDismissRequest = { showMore = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color.Transparent,
                dragHandle = null
            ) {
                MoreSheetContent(
                    hazeState = hazeState,
                    settings = settings,
                    onOpenBookmarks = { showMore = false; onOpenBookmarks() },
                    onOpenHistory = { showMore = false; onOpenHistory() },
                    onOpenPasswords = { showMore = false; onOpenPasswords() },
                    onOpenDownloads = { showMore = false; onOpenDownloads() },
                    onOpenDocument = { showMore = false; onOpenDocument() },
                    onOpenSettings = { showMore = false; onOpenSettings() },
                    onOpenAddons = { showMore = false; onOpenAddons() },
                    onNewTab = {
                        tabManager.newTab(if (settings.useHomepage) settings.homepageUrl else "about:blank")
                        showMore = false
                    },
                    onNewPrivateTab = {
                        tabManager.newTab("about:blank", private = true)
                        showMore = false
                    }
                )
            }
        }

        // Password save prompt from GeckoView Autocomplete
        val savePrompt = tabManager.pendingLoginSave
        if (savePrompt != null) {
            val entry = savePrompt.option.value
            AlertDialog(
                onDismissRequest = {
                    savePrompt.result.complete(savePrompt.request.dismiss())
                    tabManager.pendingLoginSave = null
                },
                containerColor = lunaSurfaceContainerColor(settings.amoledMode, settings.themeMode),
                title = { Text("Save password?", color = Color.White) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(entry.origin, color = accent.primary, style = MaterialTheme.typography.labelMedium)
                        Text("Username: ${entry.username.ifBlank { "(none)" }}", color = Color.White)
                        Text("Encrypted locally with Android Keystore AES-256.", color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        savePrompt.result.complete(savePrompt.request.confirm(savePrompt.option))
                        tabManager.pendingLoginSave = null
                        toastMessage = "Password saved to Luna Vault"
                    }) { Text("Save", color = accent.primary) }
                },
                dismissButton = {
                    TextButton(onClick = {
                        savePrompt.result.complete(savePrompt.request.dismiss())
                        tabManager.pendingLoginSave = null
                    }) { Text("Not now", color = Color.White.copy(alpha = 0.72f)) }
                }
            )
        }

        // Password autofill picker from GeckoView Autocomplete
        val selectPrompt = tabManager.pendingLoginSelect
        if (selectPrompt != null) {
            AlertDialog(
                onDismissRequest = {
                    selectPrompt.result.complete(selectPrompt.request.dismiss())
                    tabManager.pendingLoginSelect = null
                },
                containerColor = lunaSurfaceContainerColor(settings.amoledMode, settings.themeMode),
                title = { Text("Autofill password", color = Color.White) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        selectPrompt.options.forEach { option ->
                            val item = option.value
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .clickable {
                                        selectPrompt.result.complete(selectPrompt.request.confirm(option))
                                        tabManager.pendingLoginSelect = null
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Key, null, tint = accent.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(item.username.ifBlank { "(no username)" }, color = Color.White)
                                    Text(item.origin, color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = {
                        selectPrompt.result.complete(selectPrompt.request.dismiss())
                        tabManager.pendingLoginSelect = null
                    }) { Text("Cancel", color = Color.White.copy(alpha = 0.72f)) }
                }
            )
        }

        // Top-right Update Pending pill (if newer release exists) + Telemetry HUD toggle button
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = if (barIsTop) topBarInset + 6.dp else 8.dp, end = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            pendingUpdate?.let { rel ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(accent.primary.copy(alpha = 0.22f))
                        .border(BorderStroke(1.dp, accent.primary.copy(alpha = 0.65f)), RoundedCornerShape(999.dp))
                        .clickable {
                            LunaSoundManager.playTap()
                            showUpdateDialog = true
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        Icons.Default.SystemUpdate,
                        contentDescription = "Update available",
                        tint = accent.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        "v${rel.version}",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(lunaSurfaceContainerColor(settings.amoledMode, settings.themeMode).copy(alpha = 0.86f))
                    .border(
                        BorderStroke(1.dp, if (showTelemetry) accent.primary else Color.White.copy(alpha = 0.14f)),
                        RoundedCornerShape(999.dp)
                    )
                    .clickable {
                        LunaSoundManager.playToggle()
                        showTelemetry = !showTelemetry
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(
                    Icons.Default.Speed,
                    contentDescription = "Telemetry",
                    tint = if (showTelemetry) accent.primary else Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        if (showUpdateDialog) {
            pendingUpdate?.let { rel ->
                AlertDialog(
                    onDismissRequest = { if (updateProgress == null) showUpdateDialog = false },
                    containerColor = lunaSurfaceContainerColor(settings.amoledMode, settings.themeMode),
                    title = { Text("Update Available", color = Color.White) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "v${BuildConfig.VERSION_NAME} → v${rel.version}",
                                color = accent.primary,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                "Released: ${rel.publishedDate}",
                                color = Color.White.copy(alpha = 0.58f),
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                rel.changelog,
                                color = Color.White.copy(alpha = 0.84f),
                                style = MaterialTheme.typography.bodySmall
                            )
                            updateProgress?.let { prog ->
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { prog },
                                    color = accent.primary,
                                    trackColor = Color.White.copy(alpha = 0.10f),
                                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(999.dp))
                                )
                                Text(
                                    "${(prog * 100).toInt()}%${if (updateSpeed.isNotBlank()) " • $updateSpeed" else ""}",
                                    color = Color.White.copy(alpha = 0.65f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    },
                    confirmButton = {
                        val readyApk = preparedUpdateApk
                        if (readyApk != null && readyApk.exists()) {
                            TextButton(onClick = {
                                if (!AppUpdater.installApk(appContext, readyApk)) {
                                    toastMessage = "Allow app installs in Android settings"
                                }
                            }) {
                                Text("Install", color = accent.primary)
                            }
                        } else if (updateProgress == null) {
                            TextButton(onClick = {
                                LunaSoundManager.playTap()
                                updateProgress = 0f
                                scope.launch {
                                    AppUpdater.downloadAndPrepareApk(appContext, rel) { dl, total, kbps ->
                                        updateProgress = if (total > 0L) (dl.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                                        updateSpeed = if (kbps >= 1024f) String.format("%.1f MB/s", kbps / 1024f) else String.format("%.0f KB/s", kbps)
                                    }.onSuccess { file ->
                                        preparedUpdateApk = file
                                        updateProgress = null
                                        AppUpdater.installApk(appContext, file)
                                    }.onFailure { err ->
                                        updateProgress = null
                                        toastMessage = err.message ?: "Update download failed"
                                    }
                                }
                            }) {
                                Text("Download & Update", color = accent.primary)
                            }
                        }
                    },
                    dismissButton = {
                        if (updateProgress == null) {
                            TextButton(onClick = { showUpdateDialog = false }) {
                                Text("Later", color = Color.White.copy(alpha = 0.72f))
                            }
                        }
                    }
                )
            }
        }

        TelemetryHudOverlay(
            visible = showTelemetry,
            hazeState = hazeState,
            settings = settings,
            accent = accent.primary,
            onDismiss = { showTelemetry = false }
        )

        // Zen Browser-style download starting & completion pill
        val dlBanner = downloadManager.bannerEvent
        LaunchedEffect(dlBanner?.id, dlBanner?.status) {
            if (dlBanner != null) {
                delay(4200L)
                downloadManager.dismissBanner()
            }
        }
        AnimatedVisibility(
            visible = dlBanner != null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = if (barIsTop) topBarInset + 8.dp else 10.dp, start = 16.dp, end = 56.dp)
        ) {
            dlBanner?.let { ev ->
                val pulse = rememberInfiniteTransition(label = "zen-dl-pulse")
                val ringScale by pulse.animateFloat(
                    initialValue = 0.85f,
                    targetValue = 1.28f,
                    animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
                    label = "zen-dl-scale"
                )
                val isDone = ev.status == DownloadStatus.COMPLETED
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .lunaFrosted(
                            hazeState = hazeState,
                            blurRadius = settings.blurStrength.dp,
                            dimAlpha = (settings.dimStrength + 0.12f).coerceAtMost(0.92f),
                            shape = RoundedCornerShape(999.dp),
                            themeMode = settings.themeMode,
                            amoledMode = settings.amoledMode
                        )
                        .clickable {
                            LunaSoundManager.playTap()
                            downloadManager.dismissBanner()
                            onOpenDownloads()
                        }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(24.dp)) {
                        if (!isDone) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer { scaleX = ringScale; scaleY = ringScale }
                                    .clip(CircleShape)
                                    .background(accent.primary.copy(alpha = 0.24f))
                            )
                        }
                        Icon(
                            Icons.Default.Download,
                            contentDescription = null,
                            tint = if (isDone) Color(0xFF4ADE80) else accent.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = if (isDone) "Downloaded ${ev.fileName}" else "Starting ${ev.fileName}…",
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "View",
                        color = accent.primary,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        val message = toastMessage
        if (message != null) {
            Text(
                text = message,
                color = Color.White,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(lunaSurfaceContainerColor(settings.amoledMode, settings.themeMode).copy(alpha = 0.94f))
                    .border(BorderStroke(1.dp, accent.primary.copy(alpha = 0.28f)), RoundedCornerShape(999.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun IncomingTabLayer(
    tab: Tab,
    settings: Settings,
    hazeState: HazeState,
    historyItems: List<HistoryEntry>,
    bookmarks: List<Bookmark>,
    topInset: Dp,
    bottomInset: Dp
) {
    val accent = rememberWallpaperAccent(settings, tab.isPrivate)
    if (tab.url == "about:blank") {
        NewTabPage(
            settings = settings,
            hazeState = hazeState,
            isPrivate = tab.isPrivate,
            accent = accent,
            historyItems = historyItems,
            bookmarks = bookmarks,
            favoriteSites = emptyList(),
            onAddFavorite = { _, _ -> },
            onUpdateFavorite = {},
            onDeleteFavorite = {},
            onSearch = {},
            onSearchEngineChange = {},
            onClockStyleChange = {},
            onClockFontChange = {},
            onWidgetColorChange = {},
            onWidgetPositionChange = {},
            onSearchFocusChange = {},
            focusSearch = false,
            onFocusConsumed = {},
            modifier = Modifier.fillMaxSize()
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(lunaRootBackgroundColor(settings.amoledMode))
                .statusBarsPadding()
                .padding(top = topInset, bottom = bottomInset)
        ) {
            val bmp = tab.previewBitmap
            if (bmp != null && !bmp.isRecycled) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = tab.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    SiteLogoBadge(tab = tab, size = 56.dp, accent = accent.primary)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        tab.title.ifBlank { tab.domain },
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(tab.domain, color = accent.primary, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun SiteLogoBadge(
    tab: Tab,
    size: Dp,
    accent: Color
) {
    val iconUrl = tab.faviconUrl
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (tab.isPrivate) Color(0xFF3A2C52) else Color.White.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center
    ) {
        when {
            tab.url == "about:blank" -> {
                Icon(
                    if (tab.isPrivate) Icons.Default.PrivacyTip else Icons.Default.Home,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(size * 0.62f)
                )
            }
            iconUrl != null -> {
                AsyncImage(
                    model = iconUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }
            else -> {
                Text(
                    tab.faviconText,
                    color = Color.White,
                    fontSize = (size.value * 0.48f).sp
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NavigationArrow(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .combinedClickable(
                enabled = enabled,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White.copy(alpha = if (enabled) 1f else 0.30f),
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun BackForwardHistoryMenu(
    expanded: Boolean,
    tab: Tab,
    isBack: Boolean,
    settings: Settings,
    accent: Color,
    onDismiss: () -> Unit,
    onSelectIndex: (Int) -> Unit
) {
    val entries = remember(tab.navHistory, tab.navHistoryIndex, isBack) {
        val list = tab.navHistory
        val cur = tab.navHistoryIndex
        if (isBack) {
            if (cur > 0) list.subList(0, cur).reversed() else emptyList()
        } else {
            if (cur in 0 until list.lastIndex) list.subList(cur + 1, list.size) else emptyList()
        }
    }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = lunaSurfaceContainerColor(settings.amoledMode, settings.themeMode),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = if (settings.themeMode == AppThemeMode.FROSTED) 0.24f else 0.12f))
    ) {
        entries.forEach { item ->
            DropdownMenuItem(
                text = {
                    Column {
                        Text(item.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(item.url, color = Color.White.copy(alpha = 0.56f), style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                onClick = { onSelectIndex(item.index) }
            )
        }
        if (isBack && tab.startedFromStartPage && tab.url != "about:blank") {
            DropdownMenuItem(
                text = { Text("Start Page", color = accent) },
                leadingIcon = { Icon(Icons.Default.Home, null, tint = accent) },
                onClick = { onSelectIndex(-1) }
            )
        }
    }
}

@Composable
private fun UrlPill(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onGo: () -> Unit,
    onReload: () -> Unit,
    engine: SearchEngine,
    onEngineSelect: (SearchEngine) -> Unit,
    amoledMode: Boolean,
    themeMode: AppThemeMode,
    accent: Color,
    isPrivate: Boolean,
    zeroTraceMode: Boolean,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isPrivate) Color(0xFF241B33).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.06f)
            )
            .border(
                BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SearchEngineChip(
            engine = engine,
            onSelect = onEngineSelect,
            amoledMode = amoledMode,
            themeMode = themeMode,
            accent = accent
        )
        Spacer(Modifier.width(7.dp))
        if (zeroTraceMode) {
            Icon(
                Icons.Default.VisibilityOff,
                contentDescription = "Zero-Trace Privacy Mode active",
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.text.isEmpty()) {
                Text(
                    "Search or enter URL",
                    color = Color.White.copy(alpha = 0.52f),
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = Color.White,
                    fontSize = 14.sp
                ),
                cursorBrush = SolidColor(accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { onGo() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged { onFocusChange(it.isFocused) }
            )
        }
        IconButton(onClick = onReload, modifier = Modifier.size(28.dp)) {
            Icon(
                Icons.Default.Refresh,
                contentDescription = "Reload",
                tint = Color.White.copy(alpha = 0.82f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

private val TAB_GROUP_COLORS = listOf(
    "Slate" to 0xFF64748BL,
    "Indigo" to 0xFF6366F1L,
    "Emerald" to 0xFF10B981L,
    "Amber" to 0xFFF59E0BL,
    "Rose" to 0xFFF43F5EL,
    "Violet" to 0xFF8B5CF6L
)

@Composable
private fun TabsSheetContent(
    tabManager: TabManager,
    tabGroups: List<TabGroupEntity>,
    onCreateTabGroup: (name: String, colorHex: Long, assignIndices: List<Int>) -> Unit,
    onToggleGroupCollapsed: (groupId: Long, collapsed: Boolean) -> Unit,
    onDeleteTabGroup: (groupId: Long) -> Unit,
    hazeState: HazeState,
    settings: Settings,
    accent: WallpaperAccent,
    biometricGate: BiometricGate,
    onEnableBiometricLock: () -> Unit,
    onToast: (String) -> Unit,
    incognitoUnlocked: Boolean,
    onIncognitoUnlocked: (Boolean) -> Unit,
    unlockedTabs: Set<String>,
    onUnlockTab: (String) -> Unit,
    onSectionPrivacyChange: (Boolean) -> Unit,
    onBookmarkTab: (Tab) -> Unit,
    onLayoutModeChange: (TabLayoutMode) -> Unit,
    onClose: () -> Unit
) {
    var section by remember {
        mutableStateOf(if (tabManager.activeTab?.isPrivate == true) TabSection.INCOGNITO else TabSection.NORMAL)
    }
    var showArchived by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedTabIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var assignGroupTargetIndices by remember { mutableStateOf<List<Int>>(emptyList()) }
    var showGroupPicker by remember { mutableStateOf(false) }
    var undoGroupClose by remember { mutableStateOf<Pair<String, List<TabManager.ClosedTabSnapshot>>?>(null) }

    LaunchedEffect(section) {
        onSectionPrivacyChange(section == TabSection.INCOGNITO)
        selectedTabIds = emptySet()
    }
    LaunchedEffect(undoGroupClose) {
        if (undoGroupClose != null) {
            delay(4500L)
            undoGroupClose = null
        }
    }

    val isIncognito = section == TabSection.INCOGNITO
    val entries = tabManager.tabsFor(private = isIncognito, archived = showArchived)
    val archivedTotal = tabManager.archivedCount(private = isIncognito)
    val activeIdx = tabManager.activeIndex.value

    val groupedEntries = remember(entries, tabGroups) {
        val groupMap = tabGroups.associateBy { it.id }
        val byGroup = entries.groupBy { entry ->
            val gid = entry.tab.groupId
            if (gid != null && groupMap.containsKey(gid)) gid else null
        }
        val orderedGroups = tabGroups.filter { byGroup.containsKey(it.id) }
        val ungrouped = byGroup[null].orEmpty()
        orderedGroups to ungrouped
    }

    val cfg = LocalConfiguration.current
    val isWide = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE || cfg.screenWidthDp >= 600
    val gridCols = if (isWide) 3 else 2
    val listHeight = if (cfg.orientation == Configuration.ORIENTATION_LANDSCAPE) 240.dp else 360.dp

    Box(
        Modifier.fillMaxWidth(),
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Tabs", style = MaterialTheme.typography.titleLarge, color = Color.White)
                // Safari-style tab counter badge
                Text(
                    text = "${entries.size} ${if (entries.size == 1) "Tab" else "Tabs"}",
                    color = accent.primary,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(accent.primary.copy(alpha = 0.16f))
                        .border(BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f)), RoundedCornerShape(999.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
                Spacer(Modifier.weight(1f))
                SheetActionButton(
                    label = if (selectionMode) "Done" else "Select",
                    icon = if (selectionMode) Icons.Default.Check else Icons.Default.CheckBoxOutlineBlank
                ) {
                    LunaSoundManager.playTap()
                    selectionMode = !selectionMode
                    if (!selectionMode) selectedTabIds = emptySet()
                }
                SheetActionButton("New", Icons.Default.Add) {
                    LunaSoundManager.playTab()
                    tabManager.newTab(
                        if (settings.useHomepage && !isIncognito) settings.homepageUrl else "about:blank",
                        private = isIncognito
                    )
                    showArchived = false
                }
            }
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SectionChip(
                    label = "Normal (${tabManager.normalCount})",
                    selected = section == TabSection.NORMAL,
                    modifier = Modifier.weight(1f),
                    onClick = { LunaSoundManager.playTap(); section = TabSection.NORMAL; showArchived = false }
                )
                SectionChip(
                    label = "Incognito (${tabManager.privateCount})",
                    selected = section == TabSection.INCOGNITO,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        LunaSoundManager.playTap()
                        val needsUnlock = settings.biometricLockEnabled &&
                            settings.lockIncognitoTabs &&
                            !incognitoUnlocked
                        if (needsUnlock) {
                            biometricGate(
                                "Unlock Incognito tabs",
                                {
                                    onIncognitoUnlocked(true)
                                    section = TabSection.INCOGNITO
                                    showArchived = false
                                },
                                { message -> onToast(message) }
                            )
                        } else {
                            section = TabSection.INCOGNITO
                            showArchived = false
                        }
                    }
                )
            }
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TabLayoutMode.entries.forEach { mode ->
                    LayoutChip(
                        label = mode.label,
                        selected = !showArchived && settings.tabLayoutMode == mode,
                        onClick = {
                            LunaSoundManager.playTap()
                            showArchived = false
                            onLayoutModeChange(mode)
                        }
                    )
                }
                Spacer(Modifier.weight(1f))
                LayoutChip(
                    label = "+ Group",
                    selected = false,
                    onClick = {
                        LunaSoundManager.playTap()
                        assignGroupTargetIndices = emptyList()
                        showCreateGroupDialog = true
                    }
                )
                LayoutChip(
                    label = "Close all",
                    selected = false,
                    onClick = {
                        LunaSoundManager.playTab()
                        val toClose = entries.filter { !it.tab.isPinned }
                        if (toClose.isEmpty()) {
                            onToast("Only pinned tabs remain")
                        } else {
                            toClose.sortedByDescending { it.index }.forEach {
                                tabManager.close(it.index, force = true)
                            }
                            if (tabManager.tabsFor(private = isIncognito, archived = false).isEmpty()) {
                                tabManager.newTab(
                                    if (settings.useHomepage && !isIncognito) settings.homepageUrl else "about:blank",
                                    private = isIncognito
                                )
                            }
                            selectionMode = false
                            selectedTabIds = emptySet()
                            onToast("Closed all tabs • opened new tab")
                        }
                    }
                )
                if (archivedTotal > 0 || showArchived) {
                    LayoutChip(
                        label = "Arch ($archivedTotal)",
                        selected = showArchived,
                        onClick = { showArchived = !showArchived }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            undoGroupClose?.let { (gName, snapshots) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.primary.copy(alpha = 0.16f))
                        .border(BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f)), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Closed group \"$gName\"",
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "UNDO",
                        color = accent.primary,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                tabManager.restoreClosedTabs(snapshots)
                                undoGroupClose = null
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (settings.lockIncognitoTabs && isIncognito) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF16121F).copy(alpha = 0.92f))
                        .border(BorderStroke(1.dp, accent.primary.copy(alpha = 0.28f)), RoundedCornerShape(14.dp))
                        .clickable {
                            if (settings.biometricLockEnabled) {
                                val next = !incognitoUnlocked
                                if (next) {
                                    biometricGate(
                                        "Unlock Incognito tabs",
                                        { onIncognitoUnlocked(true) },
                                        { message -> onToast(message) }
                                    )
                                } else {
                                    onIncognitoUnlocked(false)
                                }
                            } else {
                                onToast("Enable biometrics in Settings first")
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Lock, null, tint = accent.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (incognitoUnlocked) "Incognito unlocked" else "Incognito locked",
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            if (entries.isEmpty()) {
                Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                    Text(
                        when {
                            showArchived -> "No archived tabs"
                            isIncognito -> "No Incognito tabs"
                            else -> "No tabs"
                        },
                        color = Color.White.copy(alpha = 0.62f)
                    )
                }
            } else {
                val closeEntry: (IndexedTab) -> Unit = { entry ->
                    LunaSoundManager.playTab()
                    val closed = tabManager.close(entry.index)
                    if (!closed && entry.tab.isPinned) {
                        onToast("Pinned tab — long-press to unpin")
                    }
                }
                val toggleLockEntry: (IndexedTab) -> Unit = { entry ->
                    val targetLocked = !entry.tab.isLocked
                    if (targetLocked && !settings.biometricLockEnabled) {
                        biometricGate(
                            "Lock tab with device security",
                            {
                                onEnableBiometricLock()
                                tabManager.setLocked(entry.index, true)
                                onToast("Tab locked & saved across restarts")
                            },
                            { msg -> onToast(msg) }
                        )
                    } else {
                        tabManager.setLocked(entry.index, targetLocked)
                        onToast(if (targetLocked) "Tab locked & preserved" else "Tab unlocked")
                    }
                }
                val toggleSelectEntry: (IndexedTab) -> Unit = { entry ->
                    LunaSoundManager.playTap()
                    val id = entry.tab.id
                    selectedTabIds = if (id in selectedTabIds) selectedTabIds - id else selectedTabIds + id
                }
                val moveEntryBy: (IndexedTab, Int) -> Unit = { entry, delta ->
                    val pos = entries.indexOfFirst { it.tab.id == entry.tab.id }
                    val targetPos = pos + delta
                    if (pos >= 0 && targetPos in entries.indices) {
                        tabManager.moveTab(entry.index, entries[targetPos].index)
                    }
                }
                val (orderedGroups, ungrouped) = groupedEntries
                val groupById = tabGroups.associateBy { it.id }

                when (settings.tabLayoutMode) {
                    TabLayoutMode.GRID -> LazyVerticalGrid(
                        columns = GridCells.Fixed(gridCols),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(listHeight)
                    ) {
                        orderedGroups.forEach { grp ->
                            val grpTabs = entries.filter { it.tab.groupId == grp.id }
                            item(key = "grp-hdr-${grp.id}", span = { GridItemSpan(gridCols) }) {
                                TabGroupHeaderPill(
                                    group = grp,
                                    count = grpTabs.size,
                                    onToggleCollapse = { onToggleGroupCollapsed(grp.id, !grp.isCollapsed) },
                                    onCloseGroup = {
                                        LunaSoundManager.playTab()
                                        val snaps = tabManager.closeGroupTabs(grp.id)
                                        if (snaps.isNotEmpty()) {
                                            undoGroupClose = grp.name to snaps
                                        }
                                        onDeleteTabGroup(grp.id)
                                    }
                                )
                            }
                            if (!grp.isCollapsed) {
                                gridItems(grpTabs, key = { it.tab.id }) { entry ->
                                    TabCard(
                                        entry = entry,
                                        isActive = entry.index == activeIdx,
                                        groupColor = Color(grp.colorHex),
                                        selectionMode = selectionMode,
                                        isSelected = entry.tab.id in selectedTabIds,
                                        incognito = isIncognito,
                                        settings = settings,
                                        accent = accent.primary,
                                        biometricGate = biometricGate,
                                        onToast = onToast,
                                        unlocked = !entry.tab.isLocked || entry.tab.id in unlockedTabs,
                                        onUnlock = { onUnlockTab(entry.tab.id) },
                                        onSelect = {
                                            if (selectionMode) toggleSelectEntry(entry)
                                            else { LunaSoundManager.playTap(); tabManager.select(entry.index); onClose() }
                                        },
                                        onPin = { tabManager.setPinned(entry.index, !entry.tab.isPinned) },
                                        onStar = { tabManager.setStarred(entry.index, !entry.tab.isStarred) },
                                        onBookmark = { onBookmarkTab(entry.tab) },
                                        onArchive = { tabManager.setArchived(entry.index, !entry.tab.isArchived) },
                                        onToggleLock = { toggleLockEntry(entry) },
                                        onAddToGroup = {
                                            assignGroupTargetIndices = listOf(entry.index)
                                            showGroupPicker = true
                                        },
                                        onRemoveFromGroup = if (entry.tab.groupId != null) {
                                            { tabManager.setTabGroup(entry.index, null) }
                                        } else null,
                                        onMoveStep = { step -> moveEntryBy(entry, step) },
                                        onClose = { closeEntry(entry) }
                                    )
                                }
                            }
                        }
                        gridItems(ungrouped, key = { it.tab.id }) { entry ->
                            TabCard(
                                entry = entry,
                                isActive = entry.index == activeIdx,
                                groupColor = null,
                                selectionMode = selectionMode,
                                isSelected = entry.tab.id in selectedTabIds,
                                incognito = isIncognito,
                                settings = settings,
                                accent = accent.primary,
                                biometricGate = biometricGate,
                                onToast = onToast,
                                unlocked = !entry.tab.isLocked || entry.tab.id in unlockedTabs,
                                onUnlock = { onUnlockTab(entry.tab.id) },
                                onSelect = {
                                    if (selectionMode) toggleSelectEntry(entry)
                                    else { LunaSoundManager.playTap(); tabManager.select(entry.index); onClose() }
                                },
                                onPin = { tabManager.setPinned(entry.index, !entry.tab.isPinned) },
                                onStar = { tabManager.setStarred(entry.index, !entry.tab.isStarred) },
                                onBookmark = { onBookmarkTab(entry.tab) },
                                onArchive = { tabManager.setArchived(entry.index, !entry.tab.isArchived) },
                                onToggleLock = { toggleLockEntry(entry) },
                                onAddToGroup = {
                                    assignGroupTargetIndices = listOf(entry.index)
                                    showGroupPicker = true
                                },
                                onRemoveFromGroup = null,
                                onMoveStep = { step -> moveEntryBy(entry, step) },
                                onClose = { closeEntry(entry) }
                            )
                        }
                    }
                    TabLayoutMode.CHROME -> LazyVerticalGrid(
                        columns = GridCells.Fixed(gridCols),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.height(listHeight)
                    ) {
                        orderedGroups.forEach { grp ->
                            val grpTabs = entries.filter { it.tab.groupId == grp.id }
                            item(key = "grp-hdr-${grp.id}", span = { GridItemSpan(gridCols) }) {
                                TabGroupHeaderPill(
                                    group = grp,
                                    count = grpTabs.size,
                                    onToggleCollapse = { onToggleGroupCollapsed(grp.id, !grp.isCollapsed) },
                                    onCloseGroup = {
                                        LunaSoundManager.playTab()
                                        val snaps = tabManager.closeGroupTabs(grp.id)
                                        if (snaps.isNotEmpty()) undoGroupClose = grp.name to snaps
                                        onDeleteTabGroup(grp.id)
                                    }
                                )
                            }
                            if (!grp.isCollapsed) {
                                gridItems(grpTabs, key = { it.tab.id }) { entry ->
                                    ChromeTabCard(
                                        entry = entry,
                                        isActive = entry.index == activeIdx,
                                        groupColor = Color(grp.colorHex),
                                        selectionMode = selectionMode,
                                        isSelected = entry.tab.id in selectedTabIds,
                                        incognito = isIncognito,
                                        settings = settings,
                                        accent = accent.primary,
                                        onClick = {
                                            if (selectionMode) toggleSelectEntry(entry)
                                            else if (entry.tab.isLocked && entry.tab.id !in unlockedTabs) {
                                                biometricGate(
                                                    "Unlock tab",
                                                    { onUnlockTab(entry.tab.id); tabManager.select(entry.index); onClose() },
                                                    { message -> onToast(message) }
                                                )
                                            } else {
                                                LunaSoundManager.playTap(); tabManager.select(entry.index); onClose()
                                            }
                                        },
                                        onPin = { tabManager.setPinned(entry.index, !entry.tab.isPinned) },
                                        onStar = { tabManager.setStarred(entry.index, !entry.tab.isStarred) },
                                        onBookmark = { onBookmarkTab(entry.tab) },
                                        onArchive = { tabManager.setArchived(entry.index, !entry.tab.isArchived) },
                                        onToggleLock = { toggleLockEntry(entry) },
                                        onAddToGroup = {
                                            assignGroupTargetIndices = listOf(entry.index)
                                            showGroupPicker = true
                                        },
                                        onRemoveFromGroup = { tabManager.setTabGroup(entry.index, null) },
                                        onMoveStep = { step -> moveEntryBy(entry, step) },
                                        onClose = { closeEntry(entry) }
                                    )
                                }
                            }
                        }
                        gridItems(ungrouped, key = { it.tab.id }) { entry ->
                            ChromeTabCard(
                                entry = entry,
                                isActive = entry.index == activeIdx,
                                groupColor = null,
                                selectionMode = selectionMode,
                                isSelected = entry.tab.id in selectedTabIds,
                                incognito = isIncognito,
                                settings = settings,
                                accent = accent.primary,
                                onClick = {
                                    if (selectionMode) toggleSelectEntry(entry)
                                    else if (entry.tab.isLocked && entry.tab.id !in unlockedTabs) {
                                        biometricGate(
                                            "Unlock tab",
                                            { onUnlockTab(entry.tab.id); tabManager.select(entry.index); onClose() },
                                            { message -> onToast(message) }
                                        )
                                    } else {
                                        LunaSoundManager.playTap(); tabManager.select(entry.index); onClose()
                                    }
                                },
                                onPin = { tabManager.setPinned(entry.index, !entry.tab.isPinned) },
                                onStar = { tabManager.setStarred(entry.index, !entry.tab.isStarred) },
                                onBookmark = { onBookmarkTab(entry.tab) },
                                onArchive = { tabManager.setArchived(entry.index, !entry.tab.isArchived) },
                                onToggleLock = { toggleLockEntry(entry) },
                                onAddToGroup = {
                                    assignGroupTargetIndices = listOf(entry.index)
                                    showGroupPicker = true
                                },
                                onRemoveFromGroup = null,
                                onMoveStep = { step -> moveEntryBy(entry, step) },
                                onClose = { closeEntry(entry) }
                            )
                        }
                    }
                    TabLayoutMode.COMPACT -> LazyVerticalGrid(
                        columns = GridCells.Adaptive(76.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(300.dp)
                    ) {
                        gridItems(entries, key = { it.tab.id }) { entry ->
                            val grpColor = entry.tab.groupId?.let { groupById[it]?.colorHex }?.let { Color(it) }
                            CompactTabCard(
                                entry = entry,
                                isActive = entry.index == activeIdx,
                                groupColor = grpColor,
                                selectionMode = selectionMode,
                                isSelected = entry.tab.id in selectedTabIds,
                                incognito = isIncognito,
                                settings = settings,
                                accent = accent.primary,
                                onClick = {
                                    if (selectionMode) {
                                        toggleSelectEntry(entry)
                                    } else if (entry.tab.isLocked && entry.tab.id !in unlockedTabs) {
                                        biometricGate(
                                            "Unlock tab",
                                            { onUnlockTab(entry.tab.id); tabManager.select(entry.index); onClose() },
                                            { message -> onToast(message) }
                                        )
                                    } else {
                                        LunaSoundManager.playTap()
                                        tabManager.select(entry.index)
                                        onClose()
                                    }
                                },
                                onPin = { tabManager.setPinned(entry.index, !entry.tab.isPinned) },
                                onStar = { tabManager.setStarred(entry.index, !entry.tab.isStarred) },
                                onBookmark = { onBookmarkTab(entry.tab) },
                                onArchive = { tabManager.setArchived(entry.index, !entry.tab.isArchived) },
                                onToggleLock = { toggleLockEntry(entry) },
                                onAddToGroup = {
                                    assignGroupTargetIndices = listOf(entry.index)
                                    showGroupPicker = true
                                },
                                onRemoveFromGroup = if (entry.tab.groupId != null) {
                                    { tabManager.setTabGroup(entry.index, null) }
                                } else null,
                                onClose = { closeEntry(entry) }
                            )
                        }
                    }
                    TabLayoutMode.LIST -> LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(listHeight)
                    ) {
                        orderedGroups.forEach { grp ->
                            val grpTabs = entries.filter { it.tab.groupId == grp.id }
                            item(key = "grp-hdr-${grp.id}") {
                                TabGroupHeaderPill(
                                    group = grp,
                                    count = grpTabs.size,
                                    onToggleCollapse = { onToggleGroupCollapsed(grp.id, !grp.isCollapsed) },
                                    onCloseGroup = {
                                        LunaSoundManager.playTab()
                                        val snaps = tabManager.closeGroupTabs(grp.id)
                                        if (snaps.isNotEmpty()) {
                                            undoGroupClose = grp.name to snaps
                                        }
                                        onDeleteTabGroup(grp.id)
                                    }
                                )
                            }
                            if (!grp.isCollapsed) {
                                lazyItems(grpTabs, key = { it.tab.id }) { entry ->
                                    TabCard(
                                        entry = entry,
                                        isActive = entry.index == activeIdx,
                                        groupColor = Color(grp.colorHex),
                                        selectionMode = selectionMode,
                                        isSelected = entry.tab.id in selectedTabIds,
                                        incognito = isIncognito,
                                        settings = settings,
                                        accent = accent.primary,
                                        biometricGate = biometricGate,
                                        onToast = onToast,
                                        unlocked = !entry.tab.isLocked || entry.tab.id in unlockedTabs,
                                        onUnlock = { onUnlockTab(entry.tab.id) },
                                        onSelect = {
                                            if (selectionMode) toggleSelectEntry(entry)
                                            else { LunaSoundManager.playTap(); tabManager.select(entry.index); onClose() }
                                        },
                                        onPin = { tabManager.setPinned(entry.index, !entry.tab.isPinned) },
                                        onStar = { tabManager.setStarred(entry.index, !entry.tab.isStarred) },
                                        onBookmark = { onBookmarkTab(entry.tab) },
                                        onArchive = { tabManager.setArchived(entry.index, !entry.tab.isArchived) },
                                        onToggleLock = { toggleLockEntry(entry) },
                                        onAddToGroup = {
                                            assignGroupTargetIndices = listOf(entry.index)
                                            showGroupPicker = true
                                        },
                                        onRemoveFromGroup = if (entry.tab.groupId != null) {
                                            { tabManager.setTabGroup(entry.index, null) }
                                        } else null,
                                        onMoveStep = { step -> moveEntryBy(entry, step) },
                                        onClose = { closeEntry(entry) }
                                    )
                                }
                            }
                        }
                        lazyItems(ungrouped, key = { it.tab.id }) { entry ->
                            TabCard(
                                entry = entry,
                                isActive = entry.index == activeIdx,
                                groupColor = null,
                                selectionMode = selectionMode,
                                isSelected = entry.tab.id in selectedTabIds,
                                incognito = isIncognito,
                                settings = settings,
                                accent = accent.primary,
                                biometricGate = biometricGate,
                                onToast = onToast,
                                unlocked = !entry.tab.isLocked || entry.tab.id in unlockedTabs,
                                onUnlock = { onUnlockTab(entry.tab.id) },
                                onSelect = {
                                    if (selectionMode) toggleSelectEntry(entry)
                                    else { LunaSoundManager.playTap(); tabManager.select(entry.index); onClose() }
                                },
                                onPin = { tabManager.setPinned(entry.index, !entry.tab.isPinned) },
                                onStar = { tabManager.setStarred(entry.index, !entry.tab.isStarred) },
                                onBookmark = { onBookmarkTab(entry.tab) },
                                onArchive = { tabManager.setArchived(entry.index, !entry.tab.isArchived) },
                                onToggleLock = { toggleLockEntry(entry) },
                                onAddToGroup = {
                                    assignGroupTargetIndices = listOf(entry.index)
                                    showGroupPicker = true
                                },
                                onRemoveFromGroup = null,
                                onMoveStep = { step -> moveEntryBy(entry, step) },
                                onClose = { closeEntry(entry) }
                            )
                        }
                    }
                }

                if (selectionMode && selectedTabIds.isNotEmpty()) {
                    val selectedEntries = entries.filter { it.tab.id in selectedTabIds }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(BorderStroke(1.dp, accent.primary.copy(alpha = 0.32f)), RoundedCornerShape(16.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${selectedEntries.size} selected",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LayoutChip(
                                label = "Group",
                                selected = true,
                                onClick = {
                                    LunaSoundManager.playTap()
                                    assignGroupTargetIndices = selectedEntries.map { it.index }
                                    showGroupPicker = true
                                }
                            )
                            LayoutChip(
                                label = "Pin",
                                selected = false,
                                onClick = {
                                    LunaSoundManager.playToggle()
                                    val allPinned = selectedEntries.all { it.tab.isPinned }
                                    selectedEntries.forEach { tabManager.setPinned(it.index, !allPinned) }
                                    selectionMode = false
                                    selectedTabIds = emptySet()
                                }
                            )
                            LayoutChip(
                                label = "Close",
                                selected = false,
                                onClick = {
                                    LunaSoundManager.playTab()
                                    selectedEntries.sortedByDescending { it.index }.forEach {
                                        tabManager.close(it.index)
                                    }
                                    if (tabManager.tabsFor(private = isIncognito, archived = false).isEmpty()) {
                                        tabManager.newTab(
                                            if (settings.useHomepage && !isIncognito) settings.homepageUrl else "about:blank",
                                            private = isIncognito
                                        )
                                    }
                                    selectionMode = false
                                    selectedTabIds = emptySet()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
    }

    if (showCreateGroupDialog) {
        CreateTabGroupDialog(
            settings = settings,
            accent = accent.primary,
            onDismiss = { showCreateGroupDialog = false },
            onCreate = { name, colorHex ->
                onCreateTabGroup(name, colorHex, assignGroupTargetIndices)
                showCreateGroupDialog = false
                selectionMode = false
                selectedTabIds = emptySet()
            }
        )
    }

    if (showGroupPicker) {
        AlertDialog(
            onDismissRequest = { showGroupPicker = false },
            containerColor = lunaSurfaceContainerColor(settings.amoledMode, settings.themeMode),
            title = { Text("Add to group", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tabGroups.forEach { grp ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .border(BorderStroke(1.dp, Color(grp.colorHex).copy(alpha = 0.45f)), RoundedCornerShape(12.dp))
                                .clickable {
                                    assignGroupTargetIndices.forEach { idx -> tabManager.setTabGroup(idx, grp.id) }
                                    showGroupPicker = false
                                    selectionMode = false
                                    selectedTabIds = emptySet()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(grp.colorHex)))
                            Spacer(Modifier.width(10.dp))
                            Text(grp.name, color = Color.White, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.primary.copy(alpha = 0.16f))
                            .border(BorderStroke(1.dp, accent.primary.copy(alpha = 0.40f)), RoundedCornerShape(12.dp))
                            .clickable {
                                showGroupPicker = false
                                showCreateGroupDialog = true
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CreateNewFolder, null, tint = accent.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Create new group…", color = Color.White, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGroupPicker = false }) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.72f))
                }
            }
        )
    }
}

@Composable
private fun TabGroupHeaderPill(
    group: TabGroupEntity,
    count: Int,
    onToggleCollapse: () -> Unit,
    onCloseGroup: () -> Unit
) {
    val dotColor = Color(group.colorHex)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(dotColor.copy(alpha = 0.14f))
            .border(BorderStroke(1.dp, dotColor.copy(alpha = 0.45f)), RoundedCornerShape(14.dp))
            .clickable(onClick = onToggleCollapse)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(dotColor))
        Spacer(Modifier.width(8.dp))
        Text(
            text = "${group.name} ($count)",
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Icon(
            imageVector = if (group.isCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
            contentDescription = if (group.isCollapsed) "Expand group" else "Collapse group",
            tint = Color.White.copy(alpha = 0.75f),
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Close group",
            tint = Color.White.copy(alpha = 0.75f),
            modifier = Modifier
                .size(16.dp)
                .clickable(onClick = onCloseGroup)
        )
    }
}

@Composable
private fun CreateTabGroupDialog(
    settings: Settings,
    accent: Color,
    onDismiss: () -> Unit,
    onCreate: (name: String, colorHex: Long) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(TAB_GROUP_COLORS[1].second) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = lunaSurfaceContainerColor(settings.amoledMode, settings.themeMode),
        title = { Text("New Tab Group", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Group name") },
                    singleLine = true
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TAB_GROUP_COLORS.forEach { (_, hex) ->
                        val selected = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    BorderStroke(if (selected) 2.5.dp else 1.dp, if (selected) Color.White else Color.White.copy(alpha = 0.2f)),
                                    CircleShape
                                )
                                .clickable { selectedColor = hex }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(name.trim().ifBlank { "Group" }, selectedColor) }
            ) {
                Text("Create", color = accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.White.copy(alpha = 0.72f))
            }
        }
    )
}

@Composable
private fun SectionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Text(
        text = label,
        color = if (selected) Color(0xFF111114) else Color.White.copy(alpha = 0.78f),
        style = MaterialTheme.typography.labelMedium,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) Color.White else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center
    )
}

@Composable
private fun LayoutChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = label,
        color = if (selected) Color.White else Color.White.copy(alpha = 0.56f),
        style = MaterialTheme.typography.labelSmall,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f))
            .border(
                BorderStroke(1.dp, Color.White.copy(alpha = if (selected) 0.20f else 0.08f)),
                RoundedCornerShape(999.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TabCard(
    entry: IndexedTab,
    isActive: Boolean,
    groupColor: Color?,
    selectionMode: Boolean,
    isSelected: Boolean,
    incognito: Boolean,
    settings: Settings,
    accent: Color,
    biometricGate: BiometricGate,
    onToast: (String) -> Unit,
    unlocked: Boolean,
    onUnlock: () -> Unit,
    onSelect: () -> Unit,
    onPin: () -> Unit,
    onStar: () -> Unit,
    onBookmark: () -> Unit,
    onArchive: () -> Unit,
    onToggleLock: () -> Unit,
    onAddToGroup: () -> Unit,
    onRemoveFromGroup: (() -> Unit)?,
    onMoveStep: (Int) -> Unit = {},
    onClose: () -> Unit
) {
    val tab = entry.tab
    var menuOpen by remember { mutableStateOf(false) }
    var dragAccumX by remember { mutableStateOf(0f) }
    var dragAccumY by remember { mutableStateOf(0f) }
    val background = when {
        isSelected -> accent.copy(alpha = 0.20f)
        isActive -> accent.copy(alpha = 0.14f)
        incognito -> Color(0xFF16121F).copy(alpha = 0.92f)
        else -> Color.White.copy(alpha = 0.06f)
    }
    val borderColor = when {
        isSelected -> accent
        isActive -> accent
        groupColor != null -> groupColor.copy(alpha = 0.55f)
        incognito -> Color.White.copy(alpha = 0.16f)
        else -> Color.White.copy(alpha = 0.09f)
    }
    val borderWidth = if (isActive || isSelected) 2.dp else 1.dp

    Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(background)
                .border(
                    BorderStroke(borderWidth, borderColor),
                    RoundedCornerShape(16.dp)
                )
                .combinedClickable(
                    onClick = {
                        if (selectionMode || unlocked) {
                            onSelect()
                        } else {
                            biometricGate(
                                "Unlock tab",
                                { onUnlock(); onSelect() },
                                { message -> onToast(message) }
                            )
                        }
                    },
                    onLongClick = { if (!selectionMode) menuOpen = true }
                )
                .padding(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selectionMode) {
                    Icon(
                        imageVector = if (isSelected) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                        contentDescription = null,
                        tint = if (isSelected) accent else Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                SiteLogoBadge(tab = tab, size = 28.dp, accent = accent)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        tab.title.ifBlank { "New Tab" },
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        tab.domain,
                        color = Color.White.copy(alpha = 0.60f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!selectionMode) {
                    Icon(
                        Icons.Default.DragIndicator,
                        contentDescription = "Drag to reorder",
                        tint = Color.White.copy(alpha = 0.45f),
                        modifier = Modifier
                            .size(18.dp)
                            .pointerInput(entry.tab.id) {
                                detectDragGestures(
                                    onDragStart = { dragAccumX = 0f; dragAccumY = 0f },
                                    onDragEnd = { dragAccumX = 0f; dragAccumY = 0f },
                                    onDragCancel = { dragAccumX = 0f; dragAccumY = 0f }
                                ) { change, dragAmount ->
                                    change.consume()
                                    dragAccumX += dragAmount.x
                                    dragAccumY += dragAmount.y
                                    val stepThreshold = 75f
                                    if (dragAccumX > stepThreshold || dragAccumY > stepThreshold) {
                                        onMoveStep(1)
                                        dragAccumX = 0f
                                        dragAccumY = 0f
                                    } else if (dragAccumX < -stepThreshold || dragAccumY < -stepThreshold) {
                                        onMoveStep(-1)
                                        dragAccumX = 0f
                                        dragAccumY = 0f
                                    }
                                }
                            }
                    )
                    Spacer(Modifier.width(4.dp))
                    IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close tab",
                            tint = Color.White.copy(alpha = if (tab.isPinned) 0.35f else 0.80f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            if (tab.isPinned || tab.isStarred || tab.isLocked || tab.isArchived || groupColor != null) {
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (groupColor != null) Box(Modifier.size(8.dp).clip(CircleShape).background(groupColor))
                    if (tab.isPinned) Icon(Icons.Default.PushPin, null, tint = accent, modifier = Modifier.size(13.dp))
                    if (tab.isStarred) Icon(Icons.Default.Star, null, tint = Color(0xFFFFD56B), modifier = Modifier.size(13.dp))
                    if (tab.isLocked) Icon(Icons.Default.Lock, null, tint = accent, modifier = Modifier.size(13.dp))
                    if (tab.isArchived) Icon(Icons.Default.Archive, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(13.dp))
                }
            }
        }

        TabLongPressMenu(
            expanded = menuOpen,
            tab = tab,
            settings = settings,
            accent = accent,
            onDismiss = { menuOpen = false },
            onPin = onPin,
            onStar = onStar,
            onBookmark = onBookmark,
            onArchive = onArchive,
            onToggleLock = onToggleLock,
            onAddToGroup = onAddToGroup,
            onRemoveFromGroup = onRemoveFromGroup
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChromeTabCard(
    entry: IndexedTab,
    isActive: Boolean,
    groupColor: Color?,
    selectionMode: Boolean,
    isSelected: Boolean,
    incognito: Boolean,
    settings: Settings,
    accent: Color,
    onClick: () -> Unit,
    onPin: () -> Unit,
    onStar: () -> Unit,
    onBookmark: () -> Unit,
    onArchive: () -> Unit,
    onToggleLock: () -> Unit,
    onAddToGroup: () -> Unit,
    onRemoveFromGroup: (() -> Unit)?,
    onMoveStep: (Int) -> Unit,
    onClose: () -> Unit
) {
    val tab = entry.tab
    var menuOpen by remember { mutableStateOf(false) }
    var dragAccumX by remember { mutableStateOf(0f) }
    var dragAccumY by remember { mutableStateOf(0f) }
    val borderColor = when {
        isSelected || isActive -> accent
        groupColor != null -> groupColor.copy(alpha = 0.65f)
        incognito -> Color.White.copy(alpha = 0.16f)
        else -> Color.White.copy(alpha = 0.12f)
    }
    val headerBg = when {
        isSelected || isActive -> accent.copy(alpha = 0.22f)
        incognito -> Color(0xFF1F1830)
        else -> Color(0xFF1C1C22)
    }

    Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(178.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(if (incognito) Color(0xFF100C18) else Color(0xFF111115))
                .border(BorderStroke(if (isActive || isSelected) 2.dp else 1.dp, borderColor), RoundedCornerShape(18.dp))
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { if (!selectionMode) menuOpen = true }
                )
        ) {
            // Chrome-style top bar: favicon + title + drag + close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SiteLogoBadge(tab = tab, size = 18.dp, accent = accent)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tab.title.ifBlank { "New Tab" },
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selectionMode) {
                    Icon(
                        imageVector = if (isSelected) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                        contentDescription = null,
                        tint = if (isSelected) accent else Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Icon(
                        Icons.Default.DragIndicator,
                        contentDescription = "Drag to reorder",
                        tint = Color.White.copy(alpha = 0.45f),
                        modifier = Modifier
                            .size(16.dp)
                            .pointerInput(entry.tab.id) {
                                detectDragGestures(
                                    onDragStart = { dragAccumX = 0f; dragAccumY = 0f },
                                    onDragEnd = { dragAccumX = 0f; dragAccumY = 0f },
                                    onDragCancel = { dragAccumX = 0f; dragAccumY = 0f }
                                ) { change, dragAmount ->
                                    change.consume()
                                    dragAccumX += dragAmount.x
                                    dragAccumY += dragAmount.y
                                    val stepThreshold = 75f
                                    if (dragAccumX > stepThreshold || dragAccumY > stepThreshold) {
                                        onMoveStep(1)
                                        dragAccumX = 0f
                                        dragAccumY = 0f
                                    } else if (dragAccumX < -stepThreshold || dragAccumY < -stepThreshold) {
                                        onMoveStep(-1)
                                        dragAccumX = 0f
                                        dragAccumY = 0f
                                    }
                                }
                            }
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close tab",
                        tint = Color.White.copy(alpha = if (tab.isPinned) 0.35f else 0.85f),
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(onClick = onClose)
                    )
                }
            }

            // Tall page preview thumbnail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val bmp = tab.previewBitmap
                if (bmp != null && !bmp.isRecycled && tab.url != "about:blank") {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = tab.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        SiteLogoBadge(tab = tab, size = 34.dp, accent = accent)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (tab.url == "about:blank") "Start Page" else tab.domain,
                            color = Color.White.copy(alpha = 0.62f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (tab.isPinned || tab.isStarred || tab.isLocked || groupColor != null) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.Black.copy(alpha = 0.68f))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (groupColor != null) Box(Modifier.size(7.dp).clip(CircleShape).background(groupColor))
                        if (tab.isPinned) Icon(Icons.Default.PushPin, null, tint = accent, modifier = Modifier.size(11.dp))
                        if (tab.isStarred) Icon(Icons.Default.Star, null, tint = Color(0xFFFFD56B), modifier = Modifier.size(11.dp))
                        if (tab.isLocked) Icon(Icons.Default.Lock, null, tint = accent, modifier = Modifier.size(11.dp))
                    }
                }
            }
        }

        TabLongPressMenu(
            expanded = menuOpen,
            tab = tab,
            settings = settings,
            accent = accent,
            onDismiss = { menuOpen = false },
            onPin = onPin,
            onStar = onStar,
            onBookmark = onBookmark,
            onArchive = onArchive,
            onToggleLock = onToggleLock,
            onAddToGroup = onAddToGroup,
            onRemoveFromGroup = onRemoveFromGroup
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactTabCard(
    entry: IndexedTab,
    isActive: Boolean,
    groupColor: Color?,
    selectionMode: Boolean,
    isSelected: Boolean,
    incognito: Boolean,
    settings: Settings,
    accent: Color,
    onClick: () -> Unit,
    onPin: () -> Unit,
    onStar: () -> Unit,
    onBookmark: () -> Unit,
    onArchive: () -> Unit,
    onToggleLock: () -> Unit,
    onAddToGroup: () -> Unit,
    onRemoveFromGroup: (() -> Unit)?,
    onMoveStep: (Int) -> Unit = {},
    onClose: () -> Unit
) {
    val tab = entry.tab
    var menuOpen by remember { mutableStateOf(false) }
    var dragAccumX by remember { mutableStateOf(0f) }
    var dragAccumY by remember { mutableStateOf(0f) }
    val background = when {
        isSelected -> accent.copy(alpha = 0.22f)
        isActive -> accent.copy(alpha = 0.14f)
        incognito -> Color(0xFF16121F).copy(alpha = 0.94f)
        else -> Color.White.copy(alpha = 0.06f)
    }
    val borderColor = when {
        isSelected || isActive -> accent
        groupColor != null -> groupColor.copy(alpha = 0.55f)
        else -> Color.White.copy(alpha = 0.10f)
    }

    Box {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(background)
                .border(
                    BorderStroke(if (isActive || isSelected) 2.dp else 1.dp, borderColor),
                    RoundedCornerShape(14.dp)
                )
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { if (!selectionMode) menuOpen = true }
                )
                .padding(10.dp)
        ) {
            if (selectionMode) {
                Icon(
                    imageVector = if (isSelected) Icons.Default.CheckBox else Icons.Default.CheckBoxOutlineBlank,
                    contentDescription = null,
                    tint = if (isSelected) accent else Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.align(Alignment.TopEnd).size(15.dp)
                )
            } else {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Close tab",
                    tint = Color.White.copy(alpha = if (tab.isPinned) 0.35f else 0.78f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(14.dp)
                        .clickable(onClick = onClose)
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SiteLogoBadge(tab = tab, size = 32.dp, accent = accent)
                Spacer(Modifier.height(6.dp))
                Text(
                    tab.title.ifBlank { "New" },
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (tab.isPinned || tab.isStarred || tab.isLocked || groupColor != null) {
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (groupColor != null) Box(Modifier.size(7.dp).clip(CircleShape).background(groupColor))
                        if (tab.isPinned) Icon(Icons.Default.PushPin, null, tint = accent, modifier = Modifier.size(11.dp))
                        if (tab.isStarred) Icon(Icons.Default.Star, null, tint = Color(0xFFFFD56B), modifier = Modifier.size(11.dp))
                        if (tab.isLocked) Icon(Icons.Default.Lock, null, tint = accent, modifier = Modifier.size(11.dp))
                    }
                }
            }
        }

        TabLongPressMenu(
            expanded = menuOpen,
            tab = tab,
            settings = settings,
            accent = accent,
            onDismiss = { menuOpen = false },
            onPin = onPin,
            onStar = onStar,
            onBookmark = onBookmark,
            onArchive = onArchive,
            onToggleLock = onToggleLock,
            onAddToGroup = onAddToGroup,
            onRemoveFromGroup = onRemoveFromGroup
        )
    }
}

@Composable
private fun TabLongPressMenu(
    expanded: Boolean,
    tab: Tab,
    settings: Settings,
    accent: Color,
    onDismiss: () -> Unit,
    onPin: () -> Unit,
    onStar: () -> Unit,
    onBookmark: () -> Unit,
    onArchive: () -> Unit,
    onToggleLock: () -> Unit,
    onAddToGroup: () -> Unit,
    onRemoveFromGroup: (() -> Unit)?
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = lunaSurfaceContainerColor(settings.amoledMode, settings.themeMode),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = if (settings.themeMode == AppThemeMode.FROSTED) 0.24f else 0.12f))
    ) {
        DropdownMenuItem(
            text = { Text(if (tab.isPinned) "Unpin" else "Pin", color = Color.White) },
            onClick = { onDismiss(); onPin() },
            leadingIcon = { Icon(Icons.Default.PushPin, null, tint = accent) }
        )
        DropdownMenuItem(
            text = { Text(if (tab.isStarred) "Unstar" else "Star", color = Color.White) },
            onClick = { onDismiss(); onStar() },
            leadingIcon = { Icon(Icons.Default.Star, null, tint = Color(0xFFFFD56B)) }
        )
        DropdownMenuItem(
            text = { Text("Add to group…", color = Color.White) },
            onClick = { onDismiss(); onAddToGroup() },
            leadingIcon = { Icon(Icons.Default.CreateNewFolder, null, tint = accent) }
        )
        if (onRemoveFromGroup != null) {
            DropdownMenuItem(
                text = { Text("Remove from group", color = Color.White) },
                onClick = { onDismiss(); onRemoveFromGroup() },
                leadingIcon = { Icon(Icons.Default.Close, null, tint = Color.White.copy(alpha = 0.72f)) }
            )
        }
        DropdownMenuItem(
            text = { Text("Bookmark", color = Color.White) },
            onClick = { onDismiss(); onBookmark() },
            leadingIcon = { Icon(Icons.Default.BookmarkAdd, null, tint = Color.White) }
        )
        DropdownMenuItem(
            text = { Text(if (tab.isArchived) "Unarchive" else "Archive", color = Color.White) },
            onClick = { onDismiss(); onArchive() },
            leadingIcon = {
                Icon(
                    if (tab.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                    null,
                    tint = Color.White
                )
            }
        )
        DropdownMenuItem(
            text = { Text(if (tab.isLocked) "Unlock tab" else "Lock tab (keep saved)", color = Color.White) },
            onClick = { onDismiss(); onToggleLock() },
            leadingIcon = { Icon(Icons.Default.Lock, null, tint = accent) }
        )
    }
}

@Composable
private fun SheetActionButton(label: String, icon: ImageVector, onClick: () -> Unit) {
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

private fun displayUrl(url: String?): String =
    if (url.isNullOrBlank() || url == "about:blank") "" else url

private fun resolveInput(input: String, settings: Settings): String {
    val trimmed = input.trim()
    if (trimmed.isEmpty()) return "about:blank"
    if (trimmed == "about:blank") return "about:blank"
    if (trimmed.startsWith("about:") || trimmed.startsWith("moz-extension:")) return trimmed
    val looksLikeUrl = Regex("""^(https?://)?([a-zA-Z0-9-]+\.)+[a-zA-Z]{2,}(/.*)?$""").matches(trimmed) ||
        trimmed.startsWith("http://") || trimmed.startsWith("https://") ||
        (trimmed.contains(".") && !trimmed.contains(" "))
    return when {
        trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
        looksLikeUrl -> "https://$trimmed"
        else -> settings.searchEngine.searchUrl(trimmed, settings.customSearchUrl)
    }
}
