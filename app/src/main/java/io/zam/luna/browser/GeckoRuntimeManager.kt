package io.zam.luna.browser

import android.content.Context
import io.zam.luna.data.db.CredentialDao
import io.zam.luna.data.db.CryptoVault
import io.zam.luna.data.db.SavedCredential
import io.zam.luna.data.settings.DohMode
import io.zam.luna.data.settings.Settings
import io.zam.luna.data.settings.TrackingLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.mozilla.geckoview.Autocomplete
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoPreferenceController
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings
import java.net.URI
import java.util.UUID

object GeckoRuntimeManager {
    @Volatile
    private var runtime: GeckoRuntime? = null
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun getOrCreate(context: Context, settings: Settings, credentialDao: CredentialDao): GeckoRuntime {
        val existing = runtime
        if (existing != null) {
            attachAutocomplete(existing, credentialDao)
            applySettings(existing, settings)
            return existing
        }
        synchronized(this) {
            runtime?.let {
                attachAutocomplete(it, credentialDao)
                applySettings(it, settings)
                return it
            }
            val created = create(context, settings)
            runtime = created
            attachAutocomplete(created, credentialDao)
            applySettings(created, settings)
            return created
        }
    }

    fun getIfCreated(): GeckoRuntime? = runtime

    private fun attachAutocomplete(rt: GeckoRuntime, dao: CredentialDao) {
        if (rt.autocompleteStorageDelegate != null) return
        rt.autocompleteStorageDelegate = object : Autocomplete.StorageDelegate {
            override fun onLoginFetch(domain: String): GeckoResult<Array<Autocomplete.LoginEntry>> {
                val result = GeckoResult<Array<Autocomplete.LoginEntry>>()
                ioScope.launch {
                    val host = runCatching { URI(domain).host ?: domain }.getOrDefault(domain)
                    val matches = dao.findForOrigin(domain, host)
                    val entries = matches.map { item ->
                        Autocomplete.LoginEntry.Builder()
                            .guid(item.guid)
                            .origin(item.origin)
                            .formActionOrigin(item.formActionOrigin)
                            .httpRealm(item.httpRealm)
                            .username(item.username)
                            .password(CryptoVault.decrypt(item.encryptedPassword))
                            .build()
                    }.toTypedArray()
                    result.complete(entries)
                }
                return result
            }

            override fun onLoginFetch(): GeckoResult<Array<Autocomplete.LoginEntry>> {
                val result = GeckoResult<Array<Autocomplete.LoginEntry>>()
                ioScope.launch {
                    val entries = dao.getAllOnce().map { item ->
                        Autocomplete.LoginEntry.Builder()
                            .guid(item.guid)
                            .origin(item.origin)
                            .formActionOrigin(item.formActionOrigin)
                            .httpRealm(item.httpRealm)
                            .username(item.username)
                            .password(CryptoVault.decrypt(item.encryptedPassword))
                            .build()
                    }.toTypedArray()
                    result.complete(entries)
                }
                return result
            }

            override fun onLoginSave(login: Autocomplete.LoginEntry) {
                ioScope.launch {
                    val existing = dao.findExact(login.origin, login.username)
                    val guid = login.guid?.takeIf { it.isNotBlank() }
                        ?: existing?.guid
                        ?: UUID.randomUUID().toString()
                    dao.upsert(
                        SavedCredential(
                            guid = guid,
                            origin = login.origin,
                            formActionOrigin = login.formActionOrigin.orEmpty(),
                            httpRealm = login.httpRealm.orEmpty(),
                            username = login.username,
                            encryptedPassword = CryptoVault.encrypt(login.password),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }

            override fun onLoginUsed(login: Autocomplete.LoginEntry, usedFields: Int) {
                ioScope.launch {
                    val existing = dao.findExact(login.origin, login.username) ?: return@launch
                    dao.upsert(existing.copy(updatedAt = System.currentTimeMillis()))
                }
            }
        }
    }

    fun applySettings(runtime: GeckoRuntime, settings: Settings) {
        val s = runtime.settings
        s.allowInsecureConnections = if (settings.httpsOnly) {
            GeckoRuntimeSettings.HTTPS_ONLY
        } else {
            GeckoRuntimeSettings.ALLOW_ALL
        }
        s.setGlobalPrivacyControl(settings.gpcEnabled)
        s.setJavaScriptEnabled(settings.javaScriptEnabled)
        s.setDohAutoselectEnabled(false)
        s.setTrustedRecursiveResolverMode(trrMode(settings))
        s.setTrustedRecursiveResolverUri(trrUri(settings))
        applyProxy(settings)

        val antiTracking = when (settings.trackingLevel) {
            TrackingLevel.STRICT -> ContentBlocking.AntiTracking.STRICT
            TrackingLevel.STANDARD -> ContentBlocking.AntiTracking.DEFAULT
            TrackingLevel.OFF -> ContentBlocking.AntiTracking.NONE
        }
        val strictSocial = settings.trackingLevel == TrackingLevel.STRICT
        s.contentBlocking.setAntiTracking(antiTracking)
        s.contentBlocking.setStrictSocialTrackingProtection(strictSocial)
        s.contentBlocking.setCookieBehavior(
            if (settings.trackingLevel == TrackingLevel.OFF) {
                ContentBlocking.CookieBehavior.ACCEPT_ALL
            } else {
                ContentBlocking.CookieBehavior.ACCEPT_NON_TRACKERS
            }
        )
    }

    private fun create(context: Context, settings: Settings): GeckoRuntime {
        val antiTracking = when (settings.trackingLevel) {
            TrackingLevel.STRICT -> ContentBlocking.AntiTracking.STRICT
            TrackingLevel.STANDARD -> ContentBlocking.AntiTracking.DEFAULT
            TrackingLevel.OFF -> ContentBlocking.AntiTracking.NONE
        }
        val strictSocial = settings.trackingLevel == TrackingLevel.STRICT
        val runtimeSettings = GeckoRuntimeSettings.Builder()
            .allowInsecureConnections(
                if (settings.httpsOnly) GeckoRuntimeSettings.HTTPS_ONLY
                else GeckoRuntimeSettings.ALLOW_ALL
            )
            .globalPrivacyControlEnabled(settings.gpcEnabled)
            .javaScriptEnabled(settings.javaScriptEnabled)
            .trustedRecursiveResolverMode(trrMode(settings))
            .trustedRecursiveResolverUri(trrUri(settings))
            .contentBlocking(
                ContentBlocking.Settings.Builder()
                    .antiTracking(antiTracking)
                    .strictSocialTrackingProtection(strictSocial)
                    .cookieBehavior(
                        if (settings.trackingLevel == TrackingLevel.OFF) {
                            ContentBlocking.CookieBehavior.ACCEPT_ALL
                        } else {
                            ContentBlocking.CookieBehavior.ACCEPT_NON_TRACKERS
                        }
                    )
                    .build()
            )
            .build()
        return GeckoRuntime.create(context.applicationContext, runtimeSettings)
    }

    private fun trrMode(settings: Settings): Int = when (settings.dohMode) {
        DohMode.OFF -> GeckoRuntimeSettings.TRR_MODE_DISABLED
        DohMode.DEFAULT -> GeckoRuntimeSettings.TRR_MODE_OFF
        DohMode.CUSTOM -> if (settings.customDohUrl.isBlank()) {
            GeckoRuntimeSettings.TRR_MODE_OFF
        } else {
            GeckoRuntimeSettings.TRR_MODE_FIRST
        }
        DohMode.CLOUDFLARE, DohMode.NEXTDNS, DohMode.ADGUARD -> GeckoRuntimeSettings.TRR_MODE_FIRST
    }

    private fun trrUri(settings: Settings): String = when (settings.dohMode) {
        DohMode.CUSTOM -> settings.customDohUrl.trim()
        DohMode.OFF, DohMode.DEFAULT -> ""
        else -> settings.dohMode.uri
    }

    private fun applyProxy(settings: Settings) {
        if (runtime == null) return
        val branch = GeckoPreferenceController.PREF_BRANCH_USER
        runCatching {
            if (!settings.proxyEnabled || settings.proxyHost.isBlank()) {
                GeckoPreferenceController.setGeckoPref("network.proxy.type", 0, branch)
                return
            }
            val port = settings.proxyPort.coerceIn(1, 65535)
            val type = if (settings.proxyScheme.name == "SOCKS5") 5 else 1
            GeckoPreferenceController.setGeckoPref("network.proxy.type", type, branch)
            GeckoPreferenceController.setGeckoPref("network.proxy.http", settings.proxyHost, branch)
            GeckoPreferenceController.setGeckoPref("network.proxy.http_port", port, branch)
            GeckoPreferenceController.setGeckoPref("network.proxy.socks", settings.proxyHost, branch)
            GeckoPreferenceController.setGeckoPref("network.proxy.socks_port", port, branch)
            GeckoPreferenceController.setGeckoPref("network.proxy.socks_version", 5, branch)
            GeckoPreferenceController.setGeckoPref("network.proxy.share_proxy_settings", true, branch)
        }
    }
}
