package io.zam.luna.data.settings

import java.net.URLEncoder

enum class SearchEngine(val label: String) {
    DUCKDUCKGO("DuckDuckGo"),
    GOOGLE("Google"),
    BRAVE("Brave Search"),
    STARTPAGE("Startpage"),
    CUSTOM("Custom");

    fun searchUrl(query: String, customTemplate: String): String {
        val q = URLEncoder.encode(query, "UTF-8")
        return when (this) {
            DUCKDUCKGO -> "https://duckduckgo.com/?q=$q"
            GOOGLE -> "https://www.google.com/search?q=$q"
            BRAVE -> "https://search.brave.com/search?q=$q"
            STARTPAGE -> "https://www.startpage.com/sp/search?query=$q"
            CUSTOM -> {
                val template = customTemplate.trim().ifBlank { "https://duckduckgo.com/?q=%s" }
                if (template.contains("%s")) template.replace("%s", q) else "$template$q"
            }
        }
    }
}
