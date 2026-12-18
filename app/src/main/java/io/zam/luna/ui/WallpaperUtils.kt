package io.zam.luna.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.zam.luna.R
import io.zam.luna.data.db.Bookmark
import io.zam.luna.data.db.HistoryEntry
import io.zam.luna.data.settings.ClockFont
import io.zam.luna.data.settings.DynamicPalette
import io.zam.luna.data.settings.SearchEngine
import io.zam.luna.data.settings.Settings
import io.zam.luna.data.settings.WidgetColorPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

data class WallpaperAccent(
    val primary: Color,
    val secondary: Color,
    val glow: Color
)

data class UrlMatchSuggestion(
    val title: String,
    val url: String,
    val domain: String
)

fun wallpaperImageModel(pathOrUri: String): Any? {
    if (pathOrUri.isBlank()) return null
    return if (pathOrUri.startsWith("/")) File(pathOrUri) else pathOrUri
}

suspend fun importWallpaperToInternal(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
        val ext = when (context.contentResolver.getType(uri)) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }
        val target = File(dir, "wp_${UUID.randomUUID()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return@withContext null
        if (target.length() > 0L) target.absolutePath else {
            target.delete()
            null
        }
    }.getOrNull()
}

suspend fun importFontToInternal(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
    runCatching {
        val dir = File(context.filesDir, "fonts").apply { mkdirs() }
        val target = File(dir, "font_${UUID.randomUUID()}.ttf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        } ?: return@withContext null
        val loaded = runCatching { Typeface.createFromFile(target) }.getOrNull()
        if (loaded == null || target.length() == 0L) {
            target.delete()
            null
        } else {
            target.absolutePath
        }
    }.getOrNull()
}

fun deleteInternalFileIfOwned(context: Context, path: String) {
    if (path.isBlank() || !path.startsWith(context.filesDir.absolutePath)) return
    runCatching { File(path).delete() }
}

@Composable
fun rememberClockFontFamily(font: ClockFont, customFontPath: String): FontFamily {
    return remember(font, customFontPath) {
        when (font) {
            ClockFont.SANS -> FontFamily.SansSerif
            ClockFont.ANURATI -> FontFamily(Font(R.font.anurati_display, FontWeight.Bold))
            ClockFont.SERIF -> FontFamily.Serif
            ClockFont.MONO -> FontFamily.Monospace
            ClockFont.SCRIPT, ClockFont.ROUNDED -> FontFamily.Cursive
            ClockFont.CUSTOM -> {
                val file = customFontPath.takeIf { it.isNotBlank() }?.let(::File)
                if (file != null && file.exists()) {
                    runCatching { FontFamily(Typeface.createFromFile(file)) }.getOrDefault(FontFamily.SansSerif)
                } else {
                    FontFamily.SansSerif
                }
            }
        }
    }
}

fun resolveWidgetColor(settings: Settings, accent: WallpaperAccent): Color {
    val presetArgb = settings.widgetColor.argb
    return if (settings.widgetColor == WidgetColorPreset.AUTO || presetArgb == null) {
        lerp(Color.White, accent.primary, 0.22f)
    } else {
        Color(presetArgb)
    }
}

@Composable
fun rememberWallpaperAccent(settings: Settings, isPrivate: Boolean): WallpaperAccent {
    val context = LocalContext.current
    val fallback = remember(settings.dynamicWallpaper, settings.dynamicPalette, isPrivate) {
        when {
            isPrivate -> WallpaperAccent(
                primary = Color(0xFFB388FF),
                secondary = Color(0xFFFF6E9C),
                glow = Color(0xFF7C4DFF)
            )
            settings.dynamicWallpaper -> when (settings.dynamicPalette) {
                DynamicPalette.DAWN -> WallpaperAccent(Color(0xFFE89A82), Color(0xFFB37496), Color(0xFFC8836A))
                DynamicPalette.NOON -> WallpaperAccent(Color(0xFF7EC8F2), Color(0xFF4F88D8), Color(0xFF5B90B0))
                DynamicPalette.SUNSET -> WallpaperAccent(Color(0xFFFF8F6B), Color(0xFFC85B8E), Color(0xFFB65D4A))
                DynamicPalette.MIDNIGHT -> WallpaperAccent(Color(0xFF9CC7FF), Color(0xFF6B85C9), Color(0xFF4A6096))
            }
            else -> WallpaperAccent(
                primary = Color(0xFF9CC7FF),
                secondary = Color(0xFFC5B3FF),
                glow = Color(0xFF6E89C8)
            )
        }
    }

    var accent by remember(settings.wallpaperUri, isPrivate, settings.dynamicWallpaper, settings.dynamicPalette) {
        mutableStateOf(fallback)
    }

    LaunchedEffect(settings.wallpaperUri, isPrivate) {
        if (isPrivate || settings.wallpaperUri.isBlank()) {
            accent = fallback
        } else {
            accent = extractWallpaperAccent(context, settings.wallpaperUri) ?: fallback
        }
    }
    return accent
}

private suspend fun extractWallpaperAccent(context: Context, pathOrUri: String): WallpaperAccent? =
    withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeSampledBitmap(context, pathOrUri) ?: return@withContext null
            try {
                var bestColor = 0
                var bestScore = -1f
                var secondColor = 0
                var secondScore = -1f
                val hsv = FloatArray(3)
                for (y in 0 until bitmap.height) {
                    for (x in 0 until bitmap.width) {
                        val pixel = bitmap.getPixel(x, y)
                        android.graphics.Color.colorToHSV(pixel, hsv)
                        val sat = hsv[1]
                        val valLum = hsv[2]
                        if (valLum < 0.16f) continue
                        val score = sat * 2.2f + valLum * 0.8f
                        if (score > bestScore) {
                            secondScore = bestScore
                            secondColor = bestColor
                            bestScore = score
                            bestColor = pixel
                        } else if (score > secondScore && kotlin.math.abs(hsv[0] - hueOf(bestColor)) > 24f) {
                            secondScore = score
                            secondColor = pixel
                        }
                    }
                }
                if (bestColor == 0) return@withContext null
                val p = lightenTowardReadable(Color(bestColor))
                val s = if (secondColor != 0) lightenTowardReadable(Color(secondColor)) else lerp(p, Color.White, 0.35f)
                WallpaperAccent(primary = p, secondary = s, glow = p)
            } finally {
                bitmap.recycle()
            }
        }.getOrNull()
    }

private fun hueOf(colorInt: Int): Float {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(colorInt, hsv)
    return hsv[0]
}

private fun lightenTowardReadable(color: Color): Color {
    val lum = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
    return if (lum < 0.45f) lerp(color, Color.White, 0.48f) else lerp(color, Color.White, 0.15f)
}

private fun decodeSampledBitmap(context: Context, pathOrUri: String): Bitmap? {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    if (pathOrUri.startsWith("/")) {
        BitmapFactory.decodeFile(pathOrUri, opts)
    } else {
        context.contentResolver.openInputStream(Uri.parse(pathOrUri))?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
    }
    val maxDim = maxOf(opts.outWidth, opts.outHeight)
    if (maxDim <= 0) return null
    var sample = 1
    while (maxDim / sample > 48) sample *= 2
    val loadOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    return if (pathOrUri.startsWith("/")) {
        BitmapFactory.decodeFile(pathOrUri, loadOpts)
    } else {
        context.contentResolver.openInputStream(Uri.parse(pathOrUri))?.use {
            BitmapFactory.decodeStream(it, null, loadOpts)
        }
    }
}

fun matchLocalUrlSuggestions(
    query: String,
    history: List<HistoryEntry>,
    bookmarks: List<Bookmark>
): Pair<String?, List<UrlMatchSuggestion>> {
    val needle = query.trim().lowercase().removePrefix("https://").removePrefix("http://").removePrefix("www.")
    if (needle.isEmpty()) return null to emptyList()

    val seen = linkedMapOf<String, UrlMatchSuggestion>()
    bookmarks.forEach { b ->
        val domain = extractDomain(b.url)
        if (domain.contains(needle) || b.title.lowercase().contains(needle) || b.url.lowercase().contains(needle)) {
            seen.putIfAbsent(domain, UrlMatchSuggestion(b.title.ifBlank { domain }, b.url, domain))
        }
    }
    history.forEach { h ->
        val domain = extractDomain(h.url)
        if (domain.contains(needle) || h.title.lowercase().contains(needle) || h.url.lowercase().contains(needle)) {
            seen.putIfAbsent(domain, UrlMatchSuggestion(h.title.ifBlank { domain }, h.url, domain))
        }
    }
    val matches = seen.values.take(4)
    val inlinePrefill = matches.firstOrNull { it.domain.startsWith(needle) && it.domain.length > needle.length }?.domain
    return inlinePrefill to matches
}

private fun extractDomain(url: String): String = runCatching {
    url.substringAfter("://", url).substringBefore("/").substringBefore(":").removePrefix("www.")
}.getOrDefault(url).lowercase()

suspend fun fetchSearchSuggestions(query: String, engine: SearchEngine): List<String> =
    withContext(Dispatchers.IO) {
        val term = query.trim()
        if (term.length < 2 || term.contains("://") || term.startsWith("about:")) return@withContext emptyList()
        val encoded = URLEncoder.encode(term, "UTF-8")
        val endpoint = when (engine) {
            SearchEngine.DUCKDUCKGO, SearchEngine.BRAVE, SearchEngine.STARTPAGE, SearchEngine.CUSTOM ->
                "https://duckduckgo.com/ac/?q=$encoded&type=list"
            SearchEngine.GOOGLE ->
                "https://suggestqueries.google.com/complete/search?client=firefox&q=$encoded"
        }
        runCatching {
            val conn = URL(endpoint).openConnection() as HttpURLConnection
            conn.connectTimeout = 1_200
            conn.readTimeout = 1_200
            conn.setRequestProperty("User-Agent", "Luna/1.0 (Android)")
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val root = JSONArray(body)
            val list = root.optJSONArray(1) ?: return@runCatching emptyList()
            (0 until minOf(list.length(), 5)).mapNotNull { idx ->
                list.optString(idx).takeIf { it.isNotBlank() }
            }
        }.getOrDefault(emptyList())
    }

suspend fun fetchWeatherSummary(cityQuery: String): String? = withContext(Dispatchers.IO) {
    runCatching {
        val (lat, lon, label) = if (cityQuery.isNotBlank()) {
            val encoded = URLEncoder.encode(cityQuery.trim(), "UTF-8")
            val geoUrl = URL("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json")
            val geoConn = geoUrl.openConnection() as HttpURLConnection
            geoConn.connectTimeout = 2_500
            geoConn.readTimeout = 2_500
            val geoBody = geoConn.inputStream.bufferedReader().use { it.readText() }
            geoConn.disconnect()
            val first = JSONObject(geoBody).optJSONArray("results")?.optJSONObject(0) ?: return@withContext null
            Triple(first.getDouble("latitude"), first.getDouble("longitude"), first.optString("name", cityQuery.trim()))
        } else {
            val ipUrl = URL("https://ipwho.is/")
            val ipConn = ipUrl.openConnection() as HttpURLConnection
            ipConn.connectTimeout = 2_500
            ipConn.readTimeout = 2_500
            val ipBody = ipConn.inputStream.bufferedReader().use { it.readText() }
            ipConn.disconnect()
            val obj = JSONObject(ipBody)
            if (!obj.optBoolean("success", true)) return@withContext null
            Triple(obj.getDouble("latitude"), obj.getDouble("longitude"), obj.optString("city", "Local"))
        }

        val wUrl = URL("https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&timezone=auto")
        val wConn = wUrl.openConnection() as HttpURLConnection
        wConn.connectTimeout = 2_500
        wConn.readTimeout = 2_500
        val wBody = wConn.inputStream.bufferedReader().use { it.readText() }
        wConn.disconnect()
        val current = JSONObject(wBody).getJSONObject("current")
        val temp = kotlin.math.round(current.getDouble("temperature_2m")).toInt()
        val code = current.optInt("weather_code", 0)
        val cond = when (code) {
            0 -> "Clear"
            1, 2, 3 -> "Cloudy"
            45, 48 -> "Fog"
            51, 53, 55, 61, 63, 65, 80, 81, 82 -> "Rain"
            71, 73, 75, 85, 86 -> "Snow"
            95, 96, 99 -> "Storm"
            else -> "Mild"
        }
        "${temp}°C · $cond · $label"
    }.getOrNull()
}
