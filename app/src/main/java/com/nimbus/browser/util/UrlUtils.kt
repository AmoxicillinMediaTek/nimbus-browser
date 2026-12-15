package com.nimbus.browser.util

import android.net.Uri

/**
 * Turns whatever the user typed into something a WebView can load, and provides small helpers
 * used by the toolbar / tab strip. Kept free of Android UI dependencies apart from Uri.
 */
object UrlUtils {

    private val explicitSchemeRegex = Regex("^([a-zA-Z][a-zA-Z0-9+.\\-]*):")

    private val knownSchemes = setOf(
        "http", "https", "ftp", "file", "content", "about", "data", "javascript",
        "mailto", "tel", "sms", "smsto", "mms", "market", "intent", "geo", "blob",
        "chrome", "view-source",
    )

    private val hostRegex = Regex(
        "^(?:[a-zA-Z0-9](?:[a-zA-Z0-9\\-]{0,61}[a-zA-Z0-9])?\\.)+[a-zA-Z]{2,63}" +
            "(?::\\d{1,5})?(?:[/?#].*)?$",
    )

    private val ipv4Regex = Regex("^\\d{1,3}(?:\\.\\d{1,3}){3}(?::\\d{1,5})?(?:[/?#].*)?$")

    private val localhostRegex = Regex("^localhost(?::\\d{1,5})?(?:[/?#].*)?$", RegexOption.IGNORE_CASE)

    private val searchLikePrefixes = listOf("about:", "chrome:")

    fun hasScheme(input: String): Boolean {
        val match = explicitSchemeRegex.find(input) ?: return false
        val scheme = match.groupValues[1].lowercase()
        return scheme in knownSchemes || input.contains("://")
    }

    fun isLikelyUrl(input: String): Boolean {
        val text = input.trim()
        if (text.isEmpty() || text.any { it.isWhitespace() }) return false
        if (hasScheme(text)) return true
        return hostRegex.matches(text) || ipv4Regex.matches(text) || localhostRegex.matches(text)
    }

    /** Normalizes user input into a loadable URL, adding https:// or falling back to search. */
    fun normalize(input: String, searchTemplate: String): String {
        val text = input.trim()
        if (text.isEmpty()) return ""
        if (hasScheme(text)) return text
        if (isLikelyUrl(text)) return "https://$text"
        // "about:blank" style inputs without a recognised scheme stay searches.
        if (searchLikePrefixes.any { text.startsWith(it, ignoreCase = true) && isLikelyUrl(text) }) return text
        val encoded = Uri.encode(text)
        return searchTemplate.replace("%s", encoded)
    }

    fun isHttpUrl(url: String): Boolean =
        url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)

    fun isSecure(url: String): Boolean = url.startsWith("https://", ignoreCase = true)

    fun host(url: String): String = try {
        Uri.parse(url).host ?: ""
    } catch (_: Exception) {
        ""
    }

    fun displayUrl(url: String): String {
        if (url.isBlank()) return ""
        var out = url
        out = out.removePrefix("https://").removePrefix("http://")
        if (out.endsWith("/")) out = out.dropLast(1)
        return out
    }

    fun hostLabel(url: String): String {
        val host = host(url)
        if (host.isNotBlank()) return host.removePrefix("www.")
        return displayUrl(url)
    }

    fun upgradeToHttps(url: String): String =
        if (url.startsWith("http://", ignoreCase = true)) "https://" + url.substring(7) else url

    fun isLocalHost(url: String): Boolean {
        val host = host(url).lowercase()
        return host.isEmpty() ||
            host == "localhost" ||
            host.startsWith("127.") ||
            host.startsWith("10.") ||
            host.startsWith("192.168.") ||
            host.startsWith("172.16.") ||
            host.endsWith(".local") ||
            !host.contains('.')
    }

    fun fileNameFromUrl(url: String, mimeType: String = ""): String {
        val candidate = try {
            Uri.parse(url).lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        } ?: "download"
        val withoutQuery = candidate.substringBefore('?')
        return if (withoutQuery.contains('.')) withoutQuery else {
            val extension = when {
                mimeType.contains("html") -> ".html"
                mimeType.contains("pdf") -> ".pdf"
                mimeType.contains("image/png") -> ".png"
                mimeType.contains("image/jpeg") -> ".jpg"
                mimeType.contains("zip") -> ".zip"
                mimeType.startsWith("text/") -> ".txt"
                mimeType.contains("octet-stream") -> ".bin"
                else -> ""
            }
            withoutQuery + extension
        }
    }

    fun sanitizeFileName(name: String): String {
        val cleaned = name.replace(Regex("[\\\\/:*?\"<>|\\r\\n]"), "_").trim()
        return cleaned.ifBlank { "download" }
    }
}
