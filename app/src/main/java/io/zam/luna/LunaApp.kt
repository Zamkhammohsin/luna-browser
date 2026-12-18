package io.zam.luna

import android.app.Application
import io.zam.luna.browser.GeckoRuntimeManager
import io.zam.luna.browser.LunaDownloadManager
import io.zam.luna.browser.TabManager
import io.zam.luna.data.db.LunaDatabase
import io.zam.luna.data.settings.Settings
import io.zam.luna.data.settings.SettingsRepository

class LunaApp : Application() {
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
    val database: LunaDatabase by lazy { LunaDatabase.get(this) }
    val downloadManager: LunaDownloadManager by lazy { LunaDownloadManager(this, database.downloadDao()) }

    @Volatile
    private var tabManagerInstance: TabManager? = null

    fun getOrCreateTabManager(initialSettings: Settings): TabManager {
        tabManagerInstance?.let { return it }
        synchronized(this) {
            tabManagerInstance?.let { return it }
            val runtime = GeckoRuntimeManager.getOrCreate(
                context = this,
                settings = initialSettings,
                credentialDao = database.credentialDao()
            )
            return TabManager(runtime, this, initialSettings, downloadManager).also {
                tabManagerInstance = it
            }
        }
    }
}
