package io.zam.luna.browser

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.zam.luna.data.settings.Settings
import org.json.JSONArray
import org.json.JSONObject
import org.mozilla.geckoview.Autocomplete
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.WebResponse
import java.io.File

data class IndexedTab(val index: Int, val tab: Tab)

data class PendingLoginSavePrompt(
    val option: Autocomplete.LoginSaveOption,
    val request: GeckoSession.PromptDelegate.AutocompleteRequest<Autocomplete.LoginSaveOption>,
    val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>
)

data class PendingLoginSelectPrompt(
    val options: List<Autocomplete.LoginSelectOption>,
    val request: GeckoSession.PromptDelegate.AutocompleteRequest<Autocomplete.LoginSelectOption>,
    val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>
)

class TabManager(
    private val runtime: GeckoRuntime,
    private val appContext: Context,
    settings: Settings = Settings(),
    private val downloadManager: LunaDownloadManager? = null
) {
    val tabs = mutableStateListOf<Tab>()
    var activeIndex = mutableStateOf(0)
    var switchDirection = mutableStateOf(1)
    val activeTab: Tab? get() = tabs.getOrNull(activeIndex.value)

    var pendingLoginSave by mutableStateOf<PendingLoginSavePrompt?>(null)
    var pendingLoginSelect by mutableStateOf<PendingLoginSelectPrompt?>(null)

    private var currentSettings: Settings = settings
    private val stateFile = File(appContext.filesDir, "luna_tabs_state.json")

    init {
        if (!restorePersistedTabs()) {
            newTab("about:blank", persist = false)
        }
    }

    fun updateSettings(settings: Settings) {
        currentSettings = settings
    }

    val normalCount: Int get() = tabs.count { !it.isPrivate && !it.isArchived }
    val privateCount: Int get() = tabs.count { it.isPrivate && !it.isArchived }
    fun archivedCount(private: Boolean): Int = tabs.count { it.isPrivate == private && it.isArchived }

    fun tabsFor(private: Boolean, archived: Boolean = false): List<IndexedTab> =
        tabs.mapIndexed { index, tab -> IndexedTab(index, tab) }
            .filter { it.tab.isPrivate == private && it.tab.isArchived == archived }
            .sortedWith(
                compareByDescending<IndexedTab> { it.tab.isPinned }
                    .thenByDescending { it.tab.isStarred }
                    .thenBy { it.index }
            )

    fun adjacentTabIndex(delta: Int): Int? {
        val candidates = tabs.mapIndexedNotNull { idx, tab -> if (!tab.isArchived) idx else null }
        if (candidates.size <= 1) return null
        val pos = candidates.indexOf(activeIndex.value).let { if (it < 0) 0 else it }
        val nextPos = (pos + delta + candidates.size) % candidates.size
        return candidates[nextPos]
    }

    fun newTab(
        initialUrl: String = "about:blank",
        private: Boolean = false,
        selectTab: Boolean = true,
        persist: Boolean = true
    ): Tab {
        val session = createSession(private)
        val tab = Tab(
            session = session,
            initialUrl = initialUrl,
            isPrivate = private,
            startedFromStartPage = (initialUrl == "about:blank")
        )
        wireSessionDelegates(tab)
        if (selectTab) switchDirection.value = 1
        tabs.add(tab)
        if (selectTab) {
            activeIndex.value = tabs.lastIndex
            syncActiveSessions()
        }
        if (initialUrl != "about:blank") session.loadUri(initialUrl)
        if (persist) persistTabs()
        return tab
    }

    private fun createSession(private: Boolean): GeckoSession =
        createUnopenedSession(private).also { it.open(runtime) }

    private fun createUnopenedSession(private: Boolean): GeckoSession {
        val sessionSettings = GeckoSessionSettings.Builder()
            .usePrivateMode(private)
            .useTrackingProtection(!private)
            .userAgentMode(
                if (currentSettings.desktopModeDefault) {
                    GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
                } else {
                    GeckoSessionSettings.USER_AGENT_MODE_MOBILE
                }
            )
            .build()
        return GeckoSession(sessionSettings)
    }

    private fun wireSessionDelegates(tab: Tab) {
        val session = tab.session
        session.navigationDelegate = object : GeckoSession.NavigationDelegate {
            override fun onLocationChange(
                session: GeckoSession,
                url: String?,
                perms: MutableList<GeckoSession.PermissionDelegate.ContentPermission>,
                hasUserGesture: Boolean
            ) {
                val nextUrl = url ?: tab.url
                if (nextUrl != "about:blank" && nextUrl != tab.lastPageBeforeStartPage) {
                    tab.lastPageBeforeStartPage = null
                }
                tab.url = nextUrl
                if (tab.url == "about:blank" && tab.title.isBlank()) tab.title = "New Tab"
                persistTabs()
            }

            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                tab.canGoBack = canGoBack
            }

            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) {
                tab.canGoForward = canGoForward
            }

            override fun onNewSession(session: GeckoSession, uri: String): GeckoResult<GeckoSession> {
                // GeckoView requires an UNOPENED GeckoSession for popup / OAuth windows (e.g. Google Sign-In)
                val unopened = createUnopenedSession(tab.isPrivate)
                val popupTab = Tab(
                    session = unopened,
                    initialUrl = uri.ifBlank { "about:blank" },
                    isPrivate = tab.isPrivate,
                    startedFromStartPage = false
                )
                wireSessionDelegates(popupTab)
                switchDirection.value = 1
                tabs.add(popupTab)
                activeIndex.value = tabs.lastIndex
                persistTabs()
                return GeckoResult.fromValue(unopened)
            }
        }
        session.contentDelegate = object : GeckoSession.ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) {
                val value = title.orEmpty()
                tab.title = if (value.isBlank() && (tab.url == "about:blank" || tab.url.isBlank())) {
                    "New Tab"
                } else {
                    value.ifBlank { tab.domain }
                }
                persistTabs()
            }

            override fun onCloseRequest(session: GeckoSession) {
                val idx = tabs.indexOfFirst { it.session === session }
                if (idx >= 0) {
                    close(idx, force = true)
                }
            }

            override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
                downloadManager?.enqueueFromResponse(response)
            }
        }
        session.progressDelegate = object : GeckoSession.ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) {
                tab.isLoading = true
                tab.progress = 8
            }

            override fun onPageStop(session: GeckoSession, success: Boolean) {
                tab.isLoading = false
                tab.progress = 100
            }

            override fun onProgressChange(session: GeckoSession, progress: Int) {
                tab.progress = progress.coerceIn(0, 100)
                tab.isLoading = progress < 100
            }
        }
        session.historyDelegate = object : GeckoSession.HistoryDelegate {
            override fun onHistoryStateChange(
                session: GeckoSession,
                historyList: GeckoSession.HistoryDelegate.HistoryList
            ) {
                tab.navHistory = historyList.mapIndexed { idx, item ->
                    TabNavEntry(
                        index = idx,
                        title = item.title?.takeIf { it.isNotBlank() } ?: item.uri,
                        url = item.uri
                    )
                }
                tab.navHistoryIndex = historyList.currentIndex
            }
        }
        session.promptDelegate = object : GeckoSession.PromptDelegate {
            override fun onLoginSave(
                session: GeckoSession,
                request: GeckoSession.PromptDelegate.AutocompleteRequest<Autocomplete.LoginSaveOption>
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                val opt = request.options.firstOrNull()
                if (opt != null && !tab.isPrivate) {
                    pendingLoginSave = PendingLoginSavePrompt(opt, request, result)
                } else {
                    result.complete(request.dismiss())
                }
                return result
            }

            override fun onLoginSelect(
                session: GeckoSession,
                request: GeckoSession.PromptDelegate.AutocompleteRequest<Autocomplete.LoginSelectOption>
            ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                if (request.options.isNotEmpty()) {
                    pendingLoginSelect = PendingLoginSelectPrompt(request.options.toList(), request, result)
                } else {
                    result.complete(request.dismiss())
                }
                return result
            }
        }
    }

    fun loadInActive(uri: String) {
        val tab = activeTab ?: return
        tab.lastPageBeforeStartPage = null
        tab.session.loadUri(uri)
    }

    fun goBack(tab: Tab? = activeTab): Boolean {
        val target = tab ?: return false
        return when {
            target.canGoBack -> {
                target.session.goBack()
                true
            }
            target.startedFromStartPage && target.url != "about:blank" && target.url.isNotBlank() -> {
                target.lastPageBeforeStartPage = target.url
                target.url = "about:blank"
                target.title = "New Tab"
                target.isLoading = false
                target.progress = 100
                target.session.loadUri("about:blank")
                persistTabs()
                true
            }
            else -> false
        }
    }

    fun goForward(tab: Tab? = activeTab): Boolean {
        val target = tab ?: return false
        return when {
            target.url == "about:blank" && !target.lastPageBeforeStartPage.isNullOrBlank() -> {
                val next = target.lastPageBeforeStartPage!!
                target.lastPageBeforeStartPage = null
                target.session.loadUri(next)
                true
            }
            target.canGoForward -> {
                target.session.goForward()
                true
            }
            else -> false
        }
    }

    fun jumpToHistory(tab: Tab, index: Int) {
        if (index < 0) {
            if (tab.url != "about:blank") {
                tab.lastPageBeforeStartPage = tab.url
                tab.url = "about:blank"
                tab.title = "New Tab"
                tab.isLoading = false
                tab.session.loadUri("about:blank")
            }
        } else {
            tab.lastPageBeforeStartPage = null
            tab.session.gotoHistoryIndex(index)
        }
    }

    fun close(index: Int, force: Boolean = false): Boolean {
        if (index !in tabs.indices) return false
        val tab = tabs[index]
        if (tab.isPinned && !force) return false
        val wasActive = index == activeIndex.value
        tabs.removeAt(index)
        tab.previewBitmap?.recycle()
        tab.session.close()
        val remainingActive = tabs.indexOfFirst { !it.isArchived }
        if (tabs.isEmpty() || remainingActive < 0) {
            val replacement = newTab("about:blank", persist = false)
            activeIndex.value = tabs.indexOf(replacement).coerceAtLeast(0)
        } else if (wasActive) {
            activeIndex.value = remainingActive.coerceIn(0, tabs.lastIndex)
        } else if (index < activeIndex.value) {
            activeIndex.value = (activeIndex.value - 1).coerceIn(0, tabs.lastIndex)
        }
        syncActiveSessions()
        persistTabs()
        return true
    }

    fun closeAllPrivate(keepLocked: Boolean = true) {
        val privateIndexes = tabs.mapIndexed { index, tab -> index to tab }
            .filter { it.second.isPrivate && (!keepLocked || !it.second.isLocked) }
            .map { it.first }
            .sortedDescending()
        privateIndexes.forEach { close(it, force = true) }
    }

    fun select(index: Int, direction: Int? = null): Boolean {
        if (index !in tabs.indices) return false
        val prev = activeIndex.value
        switchDirection.value = direction ?: if (index >= prev) 1 else -1
        if (tabs[index].isArchived) tabs[index].isArchived = false
        activeIndex.value = index
        syncActiveSessions()
        persistTabs()
        return true
    }

    fun stepTab(delta: Int): Boolean {
        val next = adjacentTabIndex(delta) ?: return false
        return select(next, direction = if (delta >= 0) 1 else -1)
    }

    fun setPinned(index: Int, pinned: Boolean) {
        if (index in tabs.indices) {
            tabs[index].isPinned = pinned
            persistTabs()
        }
    }

    fun setStarred(index: Int, starred: Boolean) {
        if (index in tabs.indices) {
            tabs[index].isStarred = starred
            persistTabs()
        }
    }

    fun setArchived(index: Int, archived: Boolean) {
        if (index !in tabs.indices) return
        tabs[index].isArchived = archived
        if (archived && index == activeIndex.value) {
            val next = tabs.indexOfFirst { !it.isArchived }
            if (next >= 0) {
                select(next, direction = 1)
            } else {
                newTab("about:blank", persist = false)
            }
        }
        persistTabs()
    }

    fun setLocked(index: Int, locked: Boolean) {
        if (index in tabs.indices) {
            tabs[index].isLocked = locked
            persistTabs()
        }
    }

    fun setTabGroup(index: Int, groupId: Long?) {
        if (index in tabs.indices) {
            tabs[index].groupId = groupId
            persistTabs()
        }
    }

    fun clearGroupFromTabs(groupId: Long) {
        tabs.forEach { if (it.groupId == groupId) it.groupId = null }
        persistTabs()
    }

    data class ClosedTabSnapshot(
        val url: String,
        val title: String,
        val isPrivate: Boolean,
        val isPinned: Boolean,
        val isStarred: Boolean,
        val isLocked: Boolean,
        val groupId: Long?
    )

    fun closeGroupTabs(groupId: Long): List<ClosedTabSnapshot> {
        val toClose = tabs.mapIndexedNotNull { idx, tab ->
            if (tab.groupId == groupId && !tab.isPinned) idx to tab else null
        }
        val snapshots = toClose.map { (_, tab) ->
            ClosedTabSnapshot(
                url = tab.url,
                title = tab.title,
                isPrivate = tab.isPrivate,
                isPinned = tab.isPinned,
                isStarred = tab.isStarred,
                isLocked = tab.isLocked,
                groupId = tab.groupId
            )
        }
        toClose.sortedByDescending { it.first }.forEach { (idx, _) ->
            close(idx, force = true)
        }
        return snapshots
    }

    fun restoreClosedTabs(snapshots: List<ClosedTabSnapshot>) {
        snapshots.forEach { snap ->
            val session = createSession(snap.isPrivate)
            val tab = Tab(
                session = session,
                initialUrl = snap.url,
                isPrivate = snap.isPrivate,
                startedFromStartPage = true
            ).apply {
                title = snap.title
                isPinned = snap.isPinned
                isStarred = snap.isStarred
                isLocked = snap.isLocked
                groupId = snap.groupId
            }
            wireSessionDelegates(tab)
            tabs.add(tab)
            if (snap.url != "about:blank") session.loadUri(snap.url)
        }
        syncActiveSessions()
        persistTabs()
    }

    fun moveTab(fromIndex: Int, toIndex: Int) {
        if (fromIndex !in tabs.indices || toIndex !in tabs.indices || fromIndex == toIndex) return
        val activeId = activeTab?.id
        val moved = tabs.removeAt(fromIndex)
        tabs.add(toIndex, moved)
        if (activeId != null) {
            val newActive = tabs.indexOfFirst { it.id == activeId }
            if (newActive >= 0) activeIndex.value = newActive
        }
        persistTabs()
    }

    fun syncActiveSessions() {
        tabs.forEachIndexed { index, tab ->
            if (tab.session.isOpen) {
                tab.session.setActive(index == activeIndex.value)
            }
        }
    }

    fun reloadActive() {
        activeTab?.session?.reload()
    }

    fun persistTabs() {
        runCatching {
            val persistable = tabs.filter { !it.isPrivate || it.isLocked }
            val activeId = activeTab?.id
            val root = JSONObject().apply {
                put("activeId", activeId ?: "")
                put("tabs", JSONArray().apply {
                    persistable.forEach { tab ->
                        put(JSONObject().apply {
                            put("id", tab.id)
                            put("url", tab.url)
                            put("title", tab.title)
                            put("isPrivate", tab.isPrivate)
                            put("isPinned", tab.isPinned)
                            put("isStarred", tab.isStarred)
                            put("isArchived", tab.isArchived)
                            put("isLocked", tab.isLocked)
                            if (tab.groupId != null) put("groupId", tab.groupId)
                        })
                    }
                })
            }
            stateFile.writeText(root.toString())
        }
    }

    private fun restorePersistedTabs(): Boolean {
        if (!stateFile.exists()) return false
        return runCatching {
            val root = JSONObject(stateFile.readText())
            val arr = root.optJSONArray("tabs") ?: return false
            if (arr.length() == 0) return false
            val activeId = root.optString("activeId")
            var restoredActiveIndex = 0
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("url", "about:blank").ifBlank { "about:blank" }
                val isPrivate = obj.optBoolean("isPrivate", false)
                val isLocked = obj.optBoolean("isLocked", false)
                if (isPrivate && !isLocked) continue
                val tab = Tab(
                    id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                    session = createSession(isPrivate),
                    initialUrl = url,
                    isPrivate = isPrivate,
                    startedFromStartPage = true
                ).apply {
                    title = obj.optString("title", if (url == "about:blank") "New Tab" else url)
                    isPinned = obj.optBoolean("isPinned", false)
                    isStarred = obj.optBoolean("isStarred", false)
                    isArchived = obj.optBoolean("isArchived", false)
                    this.isLocked = isLocked
                    groupId = if (obj.has("groupId")) obj.optLong("groupId") else null
                }
                wireSessionDelegates(tab)
                tabs.add(tab)
                if (tab.id == activeId) restoredActiveIndex = tabs.lastIndex
                if (url != "about:blank") tab.session.loadUri(url)
            }
            if (tabs.isEmpty()) return false
            activeIndex.value = restoredActiveIndex.coerceIn(0, tabs.lastIndex)
            syncActiveSessions()
            true
        }.getOrDefault(false)
    }
}
