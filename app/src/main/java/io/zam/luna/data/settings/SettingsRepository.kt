package io.zam.luna.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray

val Context.lunaDataStore: DataStore<Preferences> by preferencesDataStore(name = "luna_settings")

class SettingsRepository(private val context: Context) {
    private val store = context.lunaDataStore

    private object Keys {
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val CUSTOM_SEARCH_URL = stringPreferencesKey("custom_search_url")
        val SEARCH_SUGGESTIONS = booleanPreferencesKey("search_suggestions")
        val HOMEPAGE_URL = stringPreferencesKey("homepage_url")
        val USE_HOMEPAGE = booleanPreferencesKey("use_homepage")
        val DESKTOP_DEFAULT = booleanPreferencesKey("desktop_default")
        val TRACKING = stringPreferencesKey("tracking_level")
        val HTTPS_ONLY = booleanPreferencesKey("https_only")
        val GPC = booleanPreferencesKey("gpc")
        val JS = booleanPreferencesKey("js")
        val WALLPAPER_URI = stringPreferencesKey("wallpaper_uri")
        val SAVED_WALLPAPERS = stringPreferencesKey("saved_wallpapers")
        val SLIDESHOW_WALLPAPERS = stringPreferencesKey("slideshow_wallpapers")
        val WALLPAPER_SCHEDULE = stringPreferencesKey("wallpaper_schedule")
        val LAST_WALLPAPER_SWITCH = longPreferencesKey("last_wallpaper_switch")
        val BLUR_STRENGTH = floatPreferencesKey("blur_strength")
        val DIM_STRENGTH = floatPreferencesKey("dim_strength")
        val AMOLED_MODE = booleanPreferencesKey("amoled_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_WALLPAPER = booleanPreferencesKey("dynamic_wallpaper")
        val DYNAMIC_PALETTE = stringPreferencesKey("dynamic_palette")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val CLOCK_FONT = stringPreferencesKey("clock_font")
        val APPLY_FONT_TO_APP = booleanPreferencesKey("apply_font_to_app")
        val CUSTOM_CLOCK_FONT = stringPreferencesKey("custom_clock_font")
        val WIDGET_COLOR = stringPreferencesKey("widget_color")
        val WIDGET_SCALE = floatPreferencesKey("widget_scale")
        val WIDGET_POSITION = stringPreferencesKey("widget_position")
        val WIDGET_SHOW_CLOCK = booleanPreferencesKey("widget_show_clock")
        val WIDGET_SHOW_DAY = booleanPreferencesKey("widget_show_day")
        val WIDGET_SHOW_CALENDAR = booleanPreferencesKey("widget_show_calendar")
        val WIDGET_SHOW_WEATHER = booleanPreferencesKey("widget_show_weather")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val WEATHER_CACHED_SUMMARY = stringPreferencesKey("weather_cached_summary")
        val WEATHER_UPDATED_AT = longPreferencesKey("weather_updated_at")
        val MOZILLA_ACCOUNT_EMAIL = stringPreferencesKey("mozilla_account_email")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val LOCK_ON_MINIMIZE = booleanPreferencesKey("lock_on_minimize")
        val LOCK_INCOGNITO = booleanPreferencesKey("lock_incognito")
        val TAB_LAYOUT = stringPreferencesKey("tab_layout")
        val DOH_MODE = stringPreferencesKey("doh_mode")
        val CUSTOM_DOH_URL = stringPreferencesKey("custom_doh_url")
        val PROXY_ENABLED = booleanPreferencesKey("proxy_enabled")
        val PROXY_SCHEME = stringPreferencesKey("proxy_scheme")
        val PROXY_HOST = stringPreferencesKey("proxy_host")
        val PROXY_PORT = intPreferencesKey("proxy_port")
        val ADDRESS_BAR_POSITION = stringPreferencesKey("address_bar_position")
        val ZERO_TRACE_MODE = booleanPreferencesKey("zero_trace_mode")
        val ZERO_TRACE_WIPE_ON_EXIT = booleanPreferencesKey("zero_trace_wipe_on_exit")
        val SOUND_EFFECTS_ENABLED = booleanPreferencesKey("sound_effects_enabled")
        val SOUND_EFFECTS_VOLUME = floatPreferencesKey("sound_effects_volume")
    }

    val settings: Flow<Settings> = store.data.map { prefs ->
        Settings(
            searchEngine = enumValue(prefs[Keys.SEARCH_ENGINE], SearchEngine.DUCKDUCKGO),
            customSearchUrl = prefs[Keys.CUSTOM_SEARCH_URL] ?: "https://duckduckgo.com/?q=%s",
            searchSuggestionsEnabled = prefs[Keys.SEARCH_SUGGESTIONS] ?: true,
            homepageUrl = prefs[Keys.HOMEPAGE_URL] ?: "about:blank",
            useHomepage = prefs[Keys.USE_HOMEPAGE] ?: false,
            desktopModeDefault = prefs[Keys.DESKTOP_DEFAULT] ?: false,
            trackingLevel = enumValue(prefs[Keys.TRACKING], TrackingLevel.STRICT),
            httpsOnly = prefs[Keys.HTTPS_ONLY] ?: true,
            gpcEnabled = prefs[Keys.GPC] ?: true,
            javaScriptEnabled = prefs[Keys.JS] ?: true,
            wallpaperUri = prefs[Keys.WALLPAPER_URI] ?: "",
            savedWallpapers = decodeList(prefs[Keys.SAVED_WALLPAPERS]),
            slideshowWallpapers = decodeList(prefs[Keys.SLIDESHOW_WALLPAPERS]),
            wallpaperSchedule = enumValue(prefs[Keys.WALLPAPER_SCHEDULE], WallpaperSchedule.MANUAL),
            lastWallpaperSwitchAt = prefs[Keys.LAST_WALLPAPER_SWITCH] ?: 0L,
            blurStrength = prefs[Keys.BLUR_STRENGTH] ?: 24f,
            dimStrength = prefs[Keys.DIM_STRENGTH] ?: 0.62f,
            amoledMode = prefs[Keys.AMOLED_MODE] ?: true,
            themeMode = enumValue(prefs[Keys.THEME_MODE], AppThemeMode.DEFAULT),
            dynamicWallpaper = prefs[Keys.DYNAMIC_WALLPAPER] ?: false,
            dynamicPalette = enumValue(prefs[Keys.DYNAMIC_PALETTE], DynamicPalette.MIDNIGHT),
            clockStyle = enumValue(prefs[Keys.CLOCK_STYLE], ClockStyle.ANURATI),
            clockFont = enumValue(prefs[Keys.CLOCK_FONT], ClockFont.ANURATI),
            applyFontToApp = prefs[Keys.APPLY_FONT_TO_APP] ?: false,
            customClockFontPath = prefs[Keys.CUSTOM_CLOCK_FONT] ?: "",
            widgetColor = enumValue(prefs[Keys.WIDGET_COLOR], WidgetColorPreset.AUTO),
            widgetScale = prefs[Keys.WIDGET_SCALE] ?: 1.0f,
            widgetPosition = enumValue(prefs[Keys.WIDGET_POSITION], WidgetPosition.CENTER),
            widgetShowClock = prefs[Keys.WIDGET_SHOW_CLOCK] ?: true,
            widgetShowDay = prefs[Keys.WIDGET_SHOW_DAY] ?: true,
            widgetShowCalendar = prefs[Keys.WIDGET_SHOW_CALENDAR] ?: true,
            widgetShowWeather = prefs[Keys.WIDGET_SHOW_WEATHER] ?: true,
            weatherCity = prefs[Keys.WEATHER_CITY] ?: "",
            weatherCachedSummary = prefs[Keys.WEATHER_CACHED_SUMMARY] ?: "",
            weatherUpdatedAt = prefs[Keys.WEATHER_UPDATED_AT] ?: 0L,
            mozillaAccountEmail = prefs[Keys.MOZILLA_ACCOUNT_EMAIL] ?: "",
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            lockOnMinimize = prefs[Keys.LOCK_ON_MINIMIZE] ?: true,
            lockIncognitoTabs = prefs[Keys.LOCK_INCOGNITO] ?: false,
            tabLayoutMode = enumValue(prefs[Keys.TAB_LAYOUT], TabLayoutMode.GRID),
            dohMode = enumValue(prefs[Keys.DOH_MODE], DohMode.DEFAULT),
            customDohUrl = prefs[Keys.CUSTOM_DOH_URL] ?: "https://cloudflare-dns.com/dns-query",
            proxyEnabled = prefs[Keys.PROXY_ENABLED] ?: false,
            proxyScheme = enumValue(prefs[Keys.PROXY_SCHEME], ProxyScheme.HTTP),
            proxyHost = prefs[Keys.PROXY_HOST] ?: "",
            proxyPort = prefs[Keys.PROXY_PORT] ?: 8080,
            addressBarPosition = enumValue(prefs[Keys.ADDRESS_BAR_POSITION], AddressBarPosition.BOTTOM),
            zeroTraceMode = prefs[Keys.ZERO_TRACE_MODE] ?: false,
            zeroTraceWipeOnExit = prefs[Keys.ZERO_TRACE_WIPE_ON_EXIT] ?: false,
            soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS_ENABLED] ?: false,
            soundEffectsVolume = prefs[Keys.SOUND_EFFECTS_VOLUME] ?: 0.65f
        )
    }

    private inline fun <reified T : Enum<T>> enumValue(raw: String?, default: T): T =
        raw?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default

    private fun decodeList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i -> arr.optString(i).takeIf { it.isNotBlank() } }
        }.getOrDefault(emptyList())
    }

    private fun encodeList(items: List<String>): String =
        JSONArray().apply { items.forEach { put(it) } }.toString()

    suspend fun setSearchEngine(engine: SearchEngine) { store.edit { it[Keys.SEARCH_ENGINE] = engine.name } }
    suspend fun setCustomSearchUrl(url: String) { store.edit { it[Keys.CUSTOM_SEARCH_URL] = url } }
    suspend fun setSearchSuggestionsEnabled(enabled: Boolean) { store.edit { it[Keys.SEARCH_SUGGESTIONS] = enabled } }
    suspend fun setHomepageUrl(url: String) { store.edit { it[Keys.HOMEPAGE_URL] = url } }
    suspend fun setUseHomepage(enabled: Boolean) { store.edit { it[Keys.USE_HOMEPAGE] = enabled } }
    suspend fun setDesktopModeDefault(enabled: Boolean) { store.edit { it[Keys.DESKTOP_DEFAULT] = enabled } }
    suspend fun setTrackingLevel(level: TrackingLevel) { store.edit { it[Keys.TRACKING] = level.name } }
    suspend fun setHttpsOnly(enabled: Boolean) { store.edit { it[Keys.HTTPS_ONLY] = enabled } }
    suspend fun setGpc(enabled: Boolean) { store.edit { it[Keys.GPC] = enabled } }
    suspend fun setJavaScript(enabled: Boolean) { store.edit { it[Keys.JS] = enabled } }

    suspend fun setWallpaperUri(uri: String) {
        store.edit {
            it[Keys.WALLPAPER_URI] = uri
            it[Keys.LAST_WALLPAPER_SWITCH] = System.currentTimeMillis()
        }
    }

    suspend fun addSavedWallpaper(path: String, select: Boolean = true) {
        store.edit { prefs ->
            val current = decodeList(prefs[Keys.SAVED_WALLPAPERS])
            val updated = (listOf(path) + current.filterNot { it == path }).distinct()
            prefs[Keys.SAVED_WALLPAPERS] = encodeList(updated)
            val slide = decodeList(prefs[Keys.SLIDESHOW_WALLPAPERS])
            if (path !in slide) {
                prefs[Keys.SLIDESHOW_WALLPAPERS] = encodeList(slide + path)
            }
            if (select) {
                prefs[Keys.WALLPAPER_URI] = path
                prefs[Keys.LAST_WALLPAPER_SWITCH] = System.currentTimeMillis()
            }
        }
    }

    suspend fun removeSavedWallpaper(path: String) {
        store.edit { prefs ->
            val updated = decodeList(prefs[Keys.SAVED_WALLPAPERS]).filterNot { it == path }
            val updatedSlide = decodeList(prefs[Keys.SLIDESHOW_WALLPAPERS]).filterNot { it == path }
            prefs[Keys.SAVED_WALLPAPERS] = encodeList(updated)
            prefs[Keys.SLIDESHOW_WALLPAPERS] = encodeList(updatedSlide)
            if (prefs[Keys.WALLPAPER_URI] == path) {
                prefs[Keys.WALLPAPER_URI] = updated.firstOrNull() ?: ""
            }
        }
    }

    suspend fun toggleSlideshowWallpaper(path: String) {
        store.edit { prefs ->
            val current = decodeList(prefs[Keys.SLIDESHOW_WALLPAPERS])
            val updated = if (path in current) current.filterNot { it == path } else current + path
            prefs[Keys.SLIDESHOW_WALLPAPERS] = encodeList(updated)
        }
    }

    suspend fun setWallpaperSchedule(schedule: WallpaperSchedule) {
        store.edit {
            it[Keys.WALLPAPER_SCHEDULE] = schedule.name
            it[Keys.LAST_WALLPAPER_SWITCH] = System.currentTimeMillis()
        }
    }

    suspend fun setBlurStrength(value: Float) { store.edit { it[Keys.BLUR_STRENGTH] = value } }
    suspend fun setDimStrength(value: Float) { store.edit { it[Keys.DIM_STRENGTH] = value } }
    suspend fun setAmoledMode(enabled: Boolean) { store.edit { it[Keys.AMOLED_MODE] = enabled } }
    suspend fun setThemeMode(mode: AppThemeMode) { store.edit { it[Keys.THEME_MODE] = mode.name } }
    suspend fun setDynamicWallpaper(enabled: Boolean) { store.edit { it[Keys.DYNAMIC_WALLPAPER] = enabled } }
    suspend fun setDynamicPalette(palette: DynamicPalette) {
        store.edit {
            it[Keys.DYNAMIC_PALETTE] = palette.name
            it[Keys.LAST_WALLPAPER_SWITCH] = System.currentTimeMillis()
        }
    }
    suspend fun setClockStyle(style: ClockStyle) { store.edit { it[Keys.CLOCK_STYLE] = style.name } }
    suspend fun setClockFont(font: ClockFont) { store.edit { it[Keys.CLOCK_FONT] = font.name } }
    suspend fun setApplyFontToApp(enabled: Boolean) { store.edit { it[Keys.APPLY_FONT_TO_APP] = enabled } }
    suspend fun setCustomClockFontPath(path: String) { store.edit { it[Keys.CUSTOM_CLOCK_FONT] = path } }
    suspend fun setWidgetColor(preset: WidgetColorPreset) { store.edit { it[Keys.WIDGET_COLOR] = preset.name } }
    suspend fun setWidgetScale(scale: Float) { store.edit { it[Keys.WIDGET_SCALE] = scale } }
    suspend fun setWidgetPosition(position: WidgetPosition) { store.edit { it[Keys.WIDGET_POSITION] = position.name } }
    suspend fun setWidgetShowClock(show: Boolean) { store.edit { it[Keys.WIDGET_SHOW_CLOCK] = show } }
    suspend fun setWidgetShowDay(show: Boolean) { store.edit { it[Keys.WIDGET_SHOW_DAY] = show } }
    suspend fun setWidgetShowCalendar(show: Boolean) { store.edit { it[Keys.WIDGET_SHOW_CALENDAR] = show } }
    suspend fun setWidgetShowWeather(show: Boolean) { store.edit { it[Keys.WIDGET_SHOW_WEATHER] = show } }
    suspend fun setWeatherCity(city: String) { store.edit { it[Keys.WEATHER_CITY] = city; it[Keys.WEATHER_UPDATED_AT] = 0L } }
    suspend fun setWeatherCache(summary: String, updatedAt: Long) {
        store.edit {
            it[Keys.WEATHER_CACHED_SUMMARY] = summary
            it[Keys.WEATHER_UPDATED_AT] = updatedAt
        }
    }
    suspend fun setMozillaAccountEmail(email: String) { store.edit { it[Keys.MOZILLA_ACCOUNT_EMAIL] = email } }
    suspend fun setBiometricLock(enabled: Boolean) { store.edit { it[Keys.BIOMETRIC_LOCK] = enabled } }
    suspend fun setLockOnMinimize(enabled: Boolean) { store.edit { it[Keys.LOCK_ON_MINIMIZE] = enabled } }
    suspend fun setLockIncognito(enabled: Boolean) { store.edit { it[Keys.LOCK_INCOGNITO] = enabled } }
    suspend fun setTabLayoutMode(mode: TabLayoutMode) { store.edit { it[Keys.TAB_LAYOUT] = mode.name } }
    suspend fun setDohMode(mode: DohMode) { store.edit { it[Keys.DOH_MODE] = mode.name } }
    suspend fun setCustomDohUrl(url: String) { store.edit { it[Keys.CUSTOM_DOH_URL] = url } }
    suspend fun setProxyEnabled(enabled: Boolean) { store.edit { it[Keys.PROXY_ENABLED] = enabled } }
    suspend fun setProxyScheme(scheme: ProxyScheme) { store.edit { it[Keys.PROXY_SCHEME] = scheme.name } }
    suspend fun setProxyHost(host: String) { store.edit { it[Keys.PROXY_HOST] = host } }
    suspend fun setProxyPort(port: Int) { store.edit { it[Keys.PROXY_PORT] = port } }
    suspend fun setAddressBarPosition(pos: AddressBarPosition) { store.edit { it[Keys.ADDRESS_BAR_POSITION] = pos.name } }
    suspend fun setZeroTraceMode(enabled: Boolean) { store.edit { it[Keys.ZERO_TRACE_MODE] = enabled } }
    suspend fun setZeroTraceWipeOnExit(enabled: Boolean) { store.edit { it[Keys.ZERO_TRACE_WIPE_ON_EXIT] = enabled } }
    suspend fun setSoundEffectsEnabled(enabled: Boolean) { store.edit { it[Keys.SOUND_EFFECTS_ENABLED] = enabled } }
    suspend fun setSoundEffectsVolume(volume: Float) { store.edit { it[Keys.SOUND_EFFECTS_VOLUME] = volume } }

    suspend fun advanceScheduledWallpaperIfDue(current: Settings, now: Long = System.currentTimeMillis()) {
        val interval = current.wallpaperSchedule.intervalMs
        if (interval <= 0L) return
        val last = current.lastWallpaperSwitchAt
        if (last > 0L && now - last < interval) return

        val pool = current.slideshowWallpapers.ifEmpty { current.savedWallpapers }
        if (current.dynamicWallpaper && current.wallpaperUri.isBlank()) {
            val palettes = DynamicPalette.entries
            val next = palettes[(palettes.indexOf(current.dynamicPalette) + 1) % palettes.size]
            store.edit {
                it[Keys.DYNAMIC_PALETTE] = next.name
                it[Keys.LAST_WALLPAPER_SWITCH] = now
            }
        } else if (pool.isNotEmpty()) {
            val idx = pool.indexOf(current.wallpaperUri)
            val next = pool[(idx + 1) % pool.size]
            store.edit {
                it[Keys.WALLPAPER_URI] = next
                it[Keys.LAST_WALLPAPER_SWITCH] = now
            }
        }
    }
}
