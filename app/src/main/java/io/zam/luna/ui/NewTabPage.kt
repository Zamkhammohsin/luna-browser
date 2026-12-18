package io.zam.luna.ui

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.NorthWest
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import io.zam.luna.data.db.Bookmark
import io.zam.luna.data.db.FavoriteSiteEntity
import io.zam.luna.data.db.HistoryEntry
import io.zam.luna.data.settings.ClockFont
import io.zam.luna.data.settings.ClockStyle
import io.zam.luna.data.settings.SearchEngine
import io.zam.luna.data.settings.Settings
import io.zam.luna.data.settings.WidgetColorPreset
import io.zam.luna.data.settings.WidgetPosition
import kotlinx.coroutines.delay
import java.time.LocalDateTime

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun NewTabPage(
    settings: Settings,
    hazeState: HazeState,
    isPrivate: Boolean,
    accent: WallpaperAccent,
    historyItems: List<HistoryEntry>,
    bookmarks: List<Bookmark>,
    favoriteSites: List<FavoriteSiteEntity>,
    onAddFavorite: (title: String, url: String) -> Unit,
    onUpdateFavorite: (FavoriteSiteEntity) -> Unit,
    onDeleteFavorite: (Long) -> Unit,
    onSearch: (String) -> Unit,
    onSearchEngineChange: (SearchEngine) -> Unit,
    onClockStyleChange: (ClockStyle) -> Unit,
    onClockFontChange: (ClockFont) -> Unit,
    onWidgetColorChange: (WidgetColorPreset) -> Unit,
    onWidgetPositionChange: (WidgetPosition) -> Unit,
    onSearchFocusChange: (Boolean) -> Unit,
    focusSearch: Boolean,
    onFocusConsumed: () -> Unit,
    modifier: Modifier = Modifier
) {
    var queryField by remember { mutableStateOf(TextFieldValue("")) }
    var lastRawTyped by remember { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    var webSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var clock by remember { mutableStateOf(LocalDateTime.now()) }
    var showClockCustomizer by remember { mutableStateOf(false) }
    var showAddFavoriteDialog by remember { mutableStateOf(false) }
    var editingFavorite by remember { mutableStateOf<FavoriteSiteEntity?>(null) }
    val focusRequester = remember { FocusRequester() }
    val clockFontFamily = rememberClockFontFamily(settings.clockFont, settings.customClockFontPath)
    val widgetColor = resolveWidgetColor(settings, accent)

    val (_, urlMatches) = remember(queryField.text, historyItems, bookmarks) {
        matchLocalUrlSuggestions(queryField.text, historyItems, bookmarks)
    }

    LaunchedEffect(Unit) {
        while (true) {
            clock = LocalDateTime.now()
            delay(15_000L)
        }
    }
    LaunchedEffect(focusSearch) {
        if (focusSearch) {
            focusRequester.requestFocus()
            onFocusConsumed()
        }
    }
    LaunchedEffect(queryField.text, settings.searchSuggestionsEnabled, settings.zeroTraceMode, settings.searchEngine, searchFocused) {
        val term = queryField.text.trim()
        if (!settings.searchSuggestionsEnabled || settings.zeroTraceMode || !searchFocused || term.length < 2) {
            webSuggestions = emptyList()
            return@LaunchedEffect
        }
        delay(120L)
        webSuggestions = fetchSearchSuggestions(term, settings.searchEngine)
    }

    val clockGap by animateDpAsState(
        targetValue = if (searchFocused) 14.dp else 26.dp,
        animationSpec = tween(220),
        label = "luna-clock-gap"
    )

    Box(modifier.fillMaxSize()) {
        when {
            isPrivate -> {
                IncognitoBackdrop(
                    accent = accent.primary,
                    amoledMode = settings.amoledMode,
                    modifier = Modifier.fillMaxSize().hazeSource(hazeState)
                )
            }
            settings.wallpaperUri.isNotBlank() -> {
                AsyncImage(
                    model = wallpaperImageModel(settings.wallpaperUri),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (settings.blurStrength > 0f) Modifier.blur(settings.blurStrength.dp) else Modifier)
                        .hazeSource(hazeState)
                )
            }
            settings.dynamicWallpaper -> {
                DynamicBackdrop(
                    palette = settings.dynamicPalette,
                    enabled = true,
                    modifier = Modifier.fillMaxSize().hazeSource(hazeState)
                )
            }
            else -> {
                ObsidianBackdrop(Modifier.fillMaxSize().hazeSource(hazeState), amoledMode = settings.amoledMode)
            }
        }

        val dimAlpha = if (isPrivate) 0.24f else settings.dimStrength.coerceIn(0.25f, 0.85f)
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = dimAlpha))
        )

        val cfg = LocalConfiguration.current
        val isLandscape = cfg.orientation == Configuration.ORIENTATION_LANDSCAPE
        val favCols = if (isLandscape || cfg.screenWidthDp >= 600) 6 else 4

        val arrangement = when {
            searchFocused || isLandscape -> Arrangement.Center
            settings.widgetPosition == WidgetPosition.TOP -> Arrangement.Top
            settings.widgetPosition == WidgetPosition.BOTTOM -> Arrangement.Bottom
            else -> Arrangement.Center
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .padding(horizontal = if (isLandscape) 32.dp else 24.dp)
                .padding(top = if (isLandscape) 12.dp else 24.dp, bottom = if (isPrivate) 136.dp else 104.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = arrangement
        ) {
            Column(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            if (isPrivate) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF211735).copy(alpha = 0.90f))
                        .border(BorderStroke(1.dp, accent.primary.copy(alpha = 0.35f)), RoundedCornerShape(999.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.PrivacyTip,
                        contentDescription = null,
                        tint = accent.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "PRIVATE MODE • NO HISTORY OR COOKIES SAVED",
                        color = Color(0xFFEDE6FF),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                Spacer(Modifier.height(14.dp))
            }

            if (settings.widgetShowClock || settings.widgetShowDay || settings.widgetShowCalendar || settings.widgetShowWeather) {
                ClockWidget(
                    time = clock,
                    settings = settings,
                    fontFamily = clockFontFamily,
                    widgetColor = widgetColor,
                    isCompact = searchFocused,
                    onClick = { showClockCustomizer = true }
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (isPrivate) "Luna Incognito" else "Luna • Tap widget to customize",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.48f)
                )
                Spacer(Modifier.height(clockGap))
            }

            TextField(
                value = queryField,
                onValueChange = { incoming ->
                    val raw = incoming.text
                    val isTypingForward = raw.length > lastRawTyped.length && incoming.selection.collapsed
                    lastRawTyped = raw
                    val prefill = if (isTypingForward && !raw.contains(" ") && !raw.contains(".")) {
                        matchLocalUrlSuggestions(raw, historyItems, bookmarks).first
                    } else null
                    queryField = if (prefill != null && prefill.startsWith(raw, ignoreCase = true) && prefill.length > raw.length) {
                        TextFieldValue(prefill, TextRange(raw.length, prefill.length))
                    } else {
                        incoming
                    }
                },
                singleLine = true,
                placeholder = {
                    Text(
                        if (isPrivate) "Search privately or enter URL" else "Search or enter URL",
                        color = Color.White.copy(alpha = 0.56f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    SearchEngineChip(
                        engine = settings.searchEngine,
                        onSelect = onSearchEngineChange,
                        amoledMode = settings.amoledMode,
                        themeMode = settings.themeMode,
                        accent = accent.primary
                    )
                },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            LunaSoundManager.playTap()
                            val target = queryField.text.trim()
                            if (target.isNotBlank()) {
                                onSearch(target)
                            } else {
                                focusRequester.requestFocus()
                            }
                        },
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(accent.primary.copy(alpha = 0.22f))
                            .border(BorderStroke(1.dp, accent.primary.copy(alpha = 0.42f)), CircleShape)
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "Search",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .onFocusChanged {
                        searchFocused = it.isFocused
                        onSearchFocusChange(it.isFocused)
                    }
                    .lunaFrosted(
                        hazeState = hazeState,
                        blurRadius = settings.blurStrength.dp,
                        dimAlpha = settings.dimStrength,
                        shape = RoundedCornerShape(22.dp),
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
                    cursorColor = accent.primary
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    val text = queryField.text.trim()
                    if (text.isNotBlank()) {
                        LunaSoundManager.playTap()
                        onSearch(text)
                    }
                })
            )

            AnimatedVisibility(visible = searchFocused && (urlMatches.isNotEmpty() || webSuggestions.isNotEmpty())) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .lunaFrosted(
                            hazeState = hazeState,
                            blurRadius = settings.blurStrength.dp,
                            dimAlpha = (settings.dimStrength + 0.08f).coerceAtMost(0.88f),
                            shape = RoundedCornerShape(18.dp),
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
                                .clickable { onSearch(match.url) }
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
                                onClick = { queryField = TextFieldValue(match.domain, TextRange(match.domain.length)) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.NorthWest, contentDescription = "Fill URL", tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                    webSuggestions.forEachIndexed { idx, item ->
                        if (idx > 0 || urlMatches.isNotEmpty()) HairlineDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    queryField = TextFieldValue(item, TextRange(item.length))
                                    onSearch(item)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Search, null, tint = accent.primary.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = item,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                "Search with ${settings.searchEngine.label}",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.56f)
            )

            AnimatedVisibility(visible = !searchFocused) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val tileItems: List<FavoriteSiteEntity?> = favoriteSites + listOf(null)
                    tileItems.chunked(favCols).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { fav ->
                                Box(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    if (fav != null) {
                                        FavoriteTile(
                                            site = fav,
                                            accent = accent.primary,
                                            settings = settings,
                                            hazeState = hazeState,
                                            onClick = {
                                                LunaSoundManager.playTap()
                                                onSearch(fav.url)
                                            },
                                            onLongClick = { editingFavorite = fav }
                                        )
                                    } else {
                                        AddFavoriteTile(
                                            accent = accent.primary,
                                            settings = settings,
                                            hazeState = hazeState,
                                            onClick = {
                                                LunaSoundManager.playTap()
                                                showAddFavoriteDialog = true
                                            }
                                        )
                                    }
                                }
                            }
                            repeat(favCols - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
            }
        }
    }

    if (showAddFavoriteDialog) {
        FavoriteSiteDialog(
            initialTitle = "",
            initialUrl = "",
            isEdit = false,
            settings = settings,
            accent = accent.primary,
            onDismiss = { showAddFavoriteDialog = false },
            onConfirm = { title, url ->
                onAddFavorite(title, url)
                showAddFavoriteDialog = false
            },
            onDelete = null
        )
    }

    editingFavorite?.let { fav ->
        FavoriteSiteDialog(
            initialTitle = fav.title,
            initialUrl = fav.url,
            isEdit = true,
            settings = settings,
            accent = accent.primary,
            onDismiss = { editingFavorite = null },
            onConfirm = { title, url ->
                onUpdateFavorite(fav.copy(title = title, url = url))
                editingFavorite = null
            },
            onDelete = {
                onDeleteFavorite(fav.id)
                editingFavorite = null
            }
        )
    }

    if (showClockCustomizer) {
        AlertDialog(
            onDismissRequest = { showClockCustomizer = false },
            containerColor = lunaSurfaceContainerColor(settings.amoledMode, settings.themeMode),
            title = { Text("Start Widget", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Style", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ClockStyle.entries.forEach { style ->
                            val selected = settings.clockStyle == style
                            Text(
                                style.label,
                                color = if (selected) Color(0xFF111114) else Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) accent.primary else Color.White.copy(alpha = 0.08f))
                                    .clickable { onClockStyleChange(style) }
                                    .padding(horizontal = 11.dp, vertical = 7.dp)
                            )
                        }
                    }
                    Text("Font", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ClockFont.entries.forEach { font ->
                            val selected = settings.clockFont == font
                            Text(
                                font.label,
                                color = if (selected) Color(0xFF111114) else Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) accent.primary else Color.White.copy(alpha = 0.08f))
                                    .clickable { onClockFontChange(font) }
                                    .padding(horizontal = 11.dp, vertical = 7.dp)
                            )
                        }
                    }
                    Text("Color & Position", color = Color.White.copy(alpha = 0.72f), style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        WidgetColorPreset.entries.forEach { preset ->
                            val selected = settings.widgetColor == preset
                            Text(
                                preset.label,
                                color = if (selected) Color(0xFF111114) else Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) accent.primary else Color.White.copy(alpha = 0.08f))
                                    .clickable { onWidgetColorChange(preset) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        WidgetPosition.entries.forEach { pos ->
                            val selected = settings.widgetPosition == pos
                            Text(
                                pos.label,
                                color = if (selected) Color(0xFF111114) else Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) accent.primary else Color.White.copy(alpha = 0.08f))
                                    .clickable { onWidgetPositionChange(pos) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showClockCustomizer = false }) {
                    Text("Done", color = accent.primary)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoriteTile(
    site: FavoriteSiteEntity,
    accent: Color,
    settings: Settings,
    hazeState: HazeState,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val host = remember(site.url) {
        runCatching {
            val normalized = if (site.url.contains("://")) site.url else "https://${site.url}"
            java.net.URI(normalized).host?.removePrefix("www.")
        }.getOrNull().orEmpty()
    }
    val faviconUrl = remember(host) {
        if (host.isNotBlank()) "https://www.google.com/s2/favicons?domain=$host&sz=64" else null
    }
    val label = site.title.ifBlank { host.substringBefore('.').ifBlank { site.url } }
    val monogram = label.take(1).uppercase()

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .lunaFrosted(
                    hazeState = hazeState,
                    blurRadius = settings.blurStrength.dp,
                    dimAlpha = (settings.dimStrength + 0.04f).coerceAtMost(0.88f),
                    shape = RoundedCornerShape(18.dp),
                    themeMode = settings.themeMode,
                    amoledMode = settings.amoledMode
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = monogram,
                color = accent,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (faviconUrl != null) {
                AsyncImage(
                    model = faviconUrl,
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.88f),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AddFavoriteTile(
    accent: Color,
    settings: Settings,
    hazeState: HazeState,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .lunaFrosted(
                    hazeState = hazeState,
                    blurRadius = settings.blurStrength.dp,
                    dimAlpha = settings.dimStrength,
                    shape = RoundedCornerShape(18.dp),
                    themeMode = settings.themeMode,
                    amoledMode = settings.amoledMode
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Add,
                contentDescription = "Add favorite",
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Add",
            color = Color.White.copy(alpha = 0.70f),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FavoriteSiteDialog(
    initialTitle: String,
    initialUrl: String,
    isEdit: Boolean,
    settings: Settings,
    accent: Color,
    onDismiss: () -> Unit,
    onConfirm: (title: String, url: String) -> Unit,
    onDelete: (() -> Unit)?
) {
    var title by remember { mutableStateOf(initialTitle) }
    var url by remember { mutableStateOf(initialUrl) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = lunaSurfaceContainerColor(settings.amoledMode, settings.themeMode),
        title = { Text(if (isEdit) "Edit Favorite" else "Add Favorite", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL (e.g. youtube.com)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Name (optional)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = url.isNotBlank(),
                onClick = {
                    val trimmed = url.trim()
                    val normalized = if (trimmed.contains("://")) trimmed else "https://$trimmed"
                    val resolvedTitle = title.trim().ifBlank {
                        runCatching { java.net.URI(normalized).host?.removePrefix("www.")?.substringBefore('.') }
                            .getOrNull()?.replaceFirstChar { it.uppercase() } ?: trimmed
                    }
                    onConfirm(resolvedTitle, normalized)
                }
            ) {
                Text(if (isEdit) "Save" else "Add", color = accent)
            }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Remove", color = Color(0xFFFF7A7A))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.72f))
                }
            }
        }
    )
}
