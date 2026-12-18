package io.zam.luna.browser

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.mozilla.geckoview.GeckoSession

data class TabNavEntry(
    val index: Int,
    val title: String,
    val url: String
)

class Tab(
    val id: String = java.util.UUID.randomUUID().toString(),
    val session: GeckoSession,
    initialUrl: String = "about:blank",
    val isPrivate: Boolean = false,
    val startedFromStartPage: Boolean = (initialUrl == "about:blank")
) {
    var url by mutableStateOf(initialUrl)
    var title by mutableStateOf(if (initialUrl == "about:blank") "New Tab" else titleFromUrl(initialUrl))
    var canGoBack by mutableStateOf(false)
    var canGoForward by mutableStateOf(false)
    var lastPageBeforeStartPage by mutableStateOf<String?>(null)
    var navHistory by mutableStateOf<List<TabNavEntry>>(emptyList())
    var navHistoryIndex by mutableStateOf(-1)
    var previewBitmap by mutableStateOf<Bitmap?>(null)
    var progress by mutableStateOf(100)
    var isLoading by mutableStateOf(false)
    var isPinned by mutableStateOf(false)
    var isStarred by mutableStateOf(false)
    var isArchived by mutableStateOf(false)
    var isLocked by mutableStateOf(false)
    var groupId by mutableStateOf<Long?>(null)
    var securityState by mutableStateOf("Secure")

    val canGoBackEffective: Boolean
        get() = canGoBack || (startedFromStartPage && url != "about:blank" && url.isNotBlank())

    val canGoForwardEffective: Boolean
        get() = canGoForward || (url == "about:blank" && !lastPageBeforeStartPage.isNullOrBlank())

    val domain: String
        get() = runCatching {
            val raw = url.substringAfter("://", url).substringBefore("/").substringBefore(":")
            raw.removePrefix("www.").ifBlank { "start page" }
        }.getOrDefault("start page")

    val faviconUrl: String?
        get() {
            if (isPrivate || url.isBlank() || url == "about:blank" || url.startsWith("about:") || url.startsWith("moz-extension:")) {
                return null
            }
            val host = runCatching { java.net.URI(url).host }.getOrNull()?.takeIf { it.isNotBlank() } ?: return null
            return "https://www.google.com/s2/favicons?domain=$host&sz=64"
        }

    val faviconText: String
        get() = domain.take(1).uppercase()

    companion object {
        private fun titleFromUrl(value: String): String =
            value.substringAfter("://", value).substringBefore("/").ifBlank { value }
    }
}
