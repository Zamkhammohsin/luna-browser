package io.zam.luna.data.settings

object DnsInfo {
    fun status(settings: Settings): String = when (settings.dohMode) {
        DohMode.OFF -> "DNS-over-HTTPS is off."
        DohMode.DEFAULT -> "Using GeckoView's default resolver selection."
        DohMode.CUSTOM -> "Custom resolver: ${settings.customDohUrl.ifBlank { "not set" }}"
        else -> "Resolver: ${settings.dohMode.uri}"
    }
}
