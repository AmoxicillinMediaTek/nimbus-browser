package com.nimbus.browser.data.model

enum class ThemeMode {
    System,
    Light,
    Dark,
}

enum class HomePageMode {
    StartPage,
    Custom,
}

enum class SearchEngine(val label: String, val template: String) {
    Google("Google", "https://www.google.com/search?q=%s"),
    DuckDuckGo("DuckDuckGo", "https://duckduckgo.com/?q=%s"),
    Bing("Bing", "https://www.bing.com/search?q=%s");

    companion object {
        fun fromKey(key: String?): SearchEngine = entries.firstOrNull { it.name == key } ?: Google
    }
}

data class Settings(
    val theme: ThemeMode = ThemeMode.System,
    val homepageMode: HomePageMode = HomePageMode.StartPage,
    val customHomepage: String = "",
    val searchEngine: SearchEngine = SearchEngine.Google,
    val javaScript: Boolean = true,
    val blockPopups: Boolean = true,
    val blockThirdPartyCookies: Boolean = true,
    val desktopMode: Boolean = false,
    val httpsFirst: Boolean = false,
    val textZoom: Int = 100,
) {
    /** Empty string means "use the built-in start page". */
    val homepageUrl: String
        get() = if (homepageMode == HomePageMode.Custom) customHomepage.trim() else ""
}
