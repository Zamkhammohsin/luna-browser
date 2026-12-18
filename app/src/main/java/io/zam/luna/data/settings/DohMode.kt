package io.zam.luna.data.settings

enum class DohMode(val label: String, val uri: String) {
    OFF("Off", ""),
    DEFAULT("Default", ""),
    CLOUDFLARE("Cloudflare", "https://mozilla.cloudflare-dns.com/dns-query"),
    NEXTDNS("NextDNS", "https://dns.nextdns.io"),
    ADGUARD("AdGuard DNS", "https://dns.adguard-dns.com/dns-query"),
    CUSTOM("Custom DoH URL", "")
}
