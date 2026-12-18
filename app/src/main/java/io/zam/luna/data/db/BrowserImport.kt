package io.zam.luna.data.db

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.util.UUID

data class InstalledBrowserInfo(
    val label: String,
    val packageName: String
)

data class BrowserImportSummary(
    val bookmarksImported: Int = 0,
    val historyImported: Int = 0,
    val passwordsImported: Int = 0
)

object BrowserImport {
    private val knownBrowsers = listOf(
        "Chrome" to "com.android.chrome",
        "Firefox" to "org.mozilla.firefox",
        "Firefox Nightly" to "org.mozilla.fenix",
        "Brave" to "com.brave.browser",
        "Edge" to "com.microsoft.emmx",
        "Opera" to "com.opera.browser",
        "Vivaldi" to "com.vivaldi.browser",
        "DuckDuckGo" to "com.duckduckgo.mobile.android"
    )

    fun detectInstalledBrowsers(context: Context): List<InstalledBrowserInfo> {
        val pm = context.packageManager
        return knownBrowsers.mapNotNull { (label, pkg) ->
            val installed = runCatching {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
            }.getOrNull() != null
            if (installed) InstalledBrowserInfo(label, pkg) else null
        }
    }

    suspend fun importFromDocument(
        context: Context,
        uri: Uri,
        bookmarkDao: BookmarkDao,
        historyDao: HistoryDao,
        credentialDao: CredentialDao
    ): BrowserImportSummary = withContext(Dispatchers.IO) {
        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: error("Unable to read selected file")
        val trimmed = raw.trimStart()
        when {
            trimmed.startsWith("{") || trimmed.startsWith("[") ->
                importJson(trimmed, bookmarkDao, historyDao, credentialDao)
            trimmed.contains("<A ", ignoreCase = true) || trimmed.contains("NETSCAPE-Bookmark-file", ignoreCase = true) ->
                importHtmlBookmarks(raw, bookmarkDao)
            else ->
                importCsvPasswords(raw, credentialDao)
        }
    }

    private suspend fun importHtmlBookmarks(html: String, bookmarkDao: BookmarkDao): BrowserImportSummary {
        val existing = bookmarkDao.getAllOnce().map { it.url }.toHashSet()
        val regex = Regex("""<A\s+[^>]*HREF="([^"]+)"[^>]*>(.*?)</A>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        var count = 0
        regex.findAll(html).forEach { match ->
            val url = match.groupValues[1].trim()
            val title = match.groupValues[2].replace(Regex("<[^>]+>"), "").trim().ifBlank { url }
            if ((url.startsWith("http://") || url.startsWith("https://")) && url !in existing) {
                existing.add(url)
                bookmarkDao.insert(Bookmark(url = url, title = title))
                count++
            }
        }
        return BrowserImportSummary(bookmarksImported = count)
    }

    private suspend fun importCsvPasswords(csv: String, credentialDao: CredentialDao): BrowserImportSummary {
        val lines = csv.lineSequence().filter { it.isNotBlank() }.toList()
        if (lines.size < 2) return BrowserImportSummary()
        val headers = parseCsvRow(lines.first()).map { it.trim().lowercase() }
        val urlIdx = headers.indexOfFirst { it in listOf("url", "origin", "login_uri", "hostname") }
        val userIdx = headers.indexOfFirst { it in listOf("username", "login_username", "user", "email") }
        val passIdx = headers.indexOfFirst { it in listOf("password", "login_password", "pass") }
        if (urlIdx < 0 || passIdx < 0) error("CSV must have url/origin and password columns")

        var count = 0
        lines.drop(1).forEach { line ->
            val cols = parseCsvRow(line)
            val rawUrl = cols.getOrNull(urlIdx)?.trim().orEmpty()
            val user = cols.getOrNull(userIdx)?.trim().orEmpty()
            val pass = cols.getOrNull(passIdx) ?: ""
            if (rawUrl.isNotBlank() && pass.isNotBlank()) {
                val origin = normalizeOrigin(rawUrl)
                val existing = credentialDao.findExact(origin, user)
                credentialDao.upsert(
                    SavedCredential(
                        guid = existing?.guid ?: UUID.randomUUID().toString(),
                        origin = origin,
                        username = user,
                        encryptedPassword = CryptoVault.encrypt(pass),
                        updatedAt = System.currentTimeMillis()
                    )
                )
                count++
            }
        }
        return BrowserImportSummary(passwordsImported = count)
    }

    private suspend fun importJson(
        text: String,
        bookmarkDao: BookmarkDao,
        historyDao: HistoryDao,
        credentialDao: CredentialDao
    ): BrowserImportSummary {
        var bookmarksCount = 0
        var historyCount = 0
        var passwordsCount = 0
        val existingBookmarks = bookmarkDao.getAllOnce().map { it.url }.toHashSet()

        if (text.startsWith("[")) {
            val arr = JSONArray(text)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val url = obj.optString("url").ifBlank { obj.optString("uri") }
                val title = obj.optString("title", url)
                if (url.startsWith("http") && url !in existingBookmarks) {
                    existingBookmarks.add(url)
                    bookmarkDao.insert(Bookmark(url = url, title = title))
                    bookmarksCount++
                }
            }
            return BrowserImportSummary(bookmarksImported = bookmarksCount)
        }

        val root = JSONObject(text)
        root.optJSONArray("bookmarks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val b = arr.optJSONObject(i) ?: continue
                val url = b.optString("url")
                if (url.isNotBlank() && url !in existingBookmarks) {
                    existingBookmarks.add(url)
                    bookmarkDao.insert(Bookmark(url = url, title = b.optString("title", url)))
                    bookmarksCount++
                }
            }
        }
        val histArr = root.optJSONArray("Browser History") ?: root.optJSONArray("history")
        histArr?.let { arr ->
            for (i in 0 until minOf(arr.length(), 1000)) {
                val h = arr.optJSONObject(i) ?: continue
                val url = h.optString("url")
                if (url.startsWith("http")) {
                    val tsUsec = h.optLong("time_usec", 0L)
                    val ts = if (tsUsec > 0L) tsUsec / 1000L else h.optLong("visitedAt", System.currentTimeMillis())
                    historyDao.insert(HistoryEntry(url = url, title = h.optString("title", url), visitedAt = ts))
                    historyCount++
                }
            }
        }
        root.optJSONArray("logins")?.let { arr ->
            for (i in 0 until arr.length()) {
                val l = arr.optJSONObject(i) ?: continue
                val origin = normalizeOrigin(l.optString("origin").ifBlank { l.optString("hostname") })
                val user = l.optString("username")
                val pass = l.optString("password")
                if (origin.isNotBlank() && pass.isNotBlank()) {
                    credentialDao.upsert(
                        SavedCredential(
                            guid = UUID.randomUUID().toString(),
                            origin = origin,
                            username = user,
                            encryptedPassword = CryptoVault.encrypt(pass)
                        )
                    )
                    passwordsCount++
                }
            }
        }
        // Firefox places/bookmarks JSON tree
        if (root.has("children")) {
            bookmarksCount += walkFirefoxBookmarks(root, existingBookmarks, bookmarkDao)
        }
        return BrowserImportSummary(bookmarksCount, historyCount, passwordsCount)
    }

    private suspend fun walkFirefoxBookmarks(
        node: JSONObject,
        existing: MutableSet<String>,
        bookmarkDao: BookmarkDao
    ): Int {
        var count = 0
        val uri = node.optString("uri")
        if (uri.startsWith("http") && uri !in existing) {
            existing.add(uri)
            bookmarkDao.insert(Bookmark(url = uri, title = node.optString("title", uri)))
            count++
        }
        val children = node.optJSONArray("children") ?: return count
        for (i in 0 until children.length()) {
            children.optJSONObject(i)?.let { count += walkFirefoxBookmarks(it, existing, bookmarkDao) }
        }
        return count
    }

    private fun parseCsvRow(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    fun normalizeOrigin(raw: String): String = runCatching {
        val withScheme = if (raw.contains("://")) raw else "https://$raw"
        val u = URI(withScheme)
        val port = if (u.port > 0) ":${u.port}" else ""
        "${u.scheme}://${u.host}$port"
    }.getOrDefault(raw)
}
