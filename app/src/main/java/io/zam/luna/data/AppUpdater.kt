package io.zam.luna.data

import android.content.Context
import android.content.Intent
import android.util.Base64
import androidx.core.content.FileProvider
import io.zam.luna.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppReleaseInfo(
    val version: String,
    val publishedDate: String,
    val changelog: String,
    val apkSizeBytes: Long,
    internal val assetEndpoint: String
) {
    val isNewerThanCurrent: Boolean
        get() = AppUpdater.compareVersions(version.removePrefix("v"), BuildConfig.VERSION_NAME.removePrefix("v")) > 0
}

object AppUpdater {
    // Encoded release feed endpoint (never surfaced in UI)
    private const val ENCODED_FEED = "aHR0cHM6Ly9hcGkuZ2l0aHViLmNvbS9yZXBvcy9aYW1raGFtbW9oc2luL2x1bmEtYnJvd3Nlci9yZWxlYXNlcy9sYXRlc3Q="

    private fun decodeFeedEndpoint(): String =
        String(Base64.decode(ENCODED_FEED, Base64.DEFAULT), Charsets.UTF_8)

    suspend fun checkLatestRelease(): Result<AppReleaseInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(decodeFeedEndpoint()).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Luna-App/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                error("Update check unavailable ($code)")
            }
            val bodyText = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(bodyText)
            val tag = json.optString("tag_name").ifBlank { json.optString("name", BuildConfig.VERSION_NAME) }
            val publishedRaw = json.optString("published_at", "")
            val publishedDate = publishedRaw.substringBefore("T").ifBlank { "Recent" }
            val notes = json.optString("body", "").ifBlank { "Performance and stability improvements." }

            val assets = json.optJSONArray("assets")
            var apkUrl = ""
            var apkSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.optJSONObject(i) ?: continue
                    val name = a.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url", "")
                        apkSize = a.optLong("size", 0L)
                        break
                    }
                }
            }
            if (apkUrl.isBlank()) error("No installable package found in latest release")

            AppReleaseInfo(
                version = tag.removePrefix("v"),
                publishedDate = publishedDate,
                changelog = notes.trim(),
                apkSizeBytes = apkSize,
                assetEndpoint = apkUrl
            )
        }
    }

    suspend fun downloadAndPrepareApk(
        context: Context,
        release: AppReleaseInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long, speedKbps: Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, "luna-update.apk")
            if (outFile.exists()) outFile.delete()

            val conn = (URL(release.assetEndpoint).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 10_000
                readTimeout = 20_000
                setRequestProperty("User-Agent", "Luna-App/${BuildConfig.VERSION_NAME}")
            }
            val code = conn.responseCode
            if (code !in 200..299) error("Package download failed ($code)")
            val total = conn.contentLengthLong.let { if (it > 0L) it else release.apkSizeBytes }

            val buffer = ByteArray(64 * 1024)
            var downloaded = 0L
            var lastReportMs = System.currentTimeMillis()
            var lastReportBytes = 0L

            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        if (now - lastReportMs >= 180L || (total > 0L && downloaded >= total)) {
                            val dtSec = ((now - lastReportMs) / 1000f).coerceAtLeast(0.05f)
                            val speed = ((downloaded - lastReportBytes) / 1024f) / dtSec
                            lastReportMs = now
                            lastReportBytes = downloaded
                            onProgress(downloaded, total, speed)
                        }
                    }
                    output.flush()
                }
            }
            outFile
        }
    }

    fun installApk(context: Context, apkFile: File): Boolean = runCatching {
        val uri = FileProvider.getUriForFile(context, "io.zam.luna.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    internal fun compareVersions(a: String, b: String): Int {
        val pa = a.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val pb = b.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val len = maxOf(pa.size, pb.size)
        for (i in 0 until len) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}
