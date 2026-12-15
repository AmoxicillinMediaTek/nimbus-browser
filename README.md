# Nimbus Browser

A complete, modern Android web browser built with **Kotlin + Jetpack Compose** and the system
**WebView**. Single activity, MVVM with `StateFlow`, DataStore persistence, and a fully custom
UI — no Material 3 / Material 2 components and no Room, Hilt or kapt. All UI primitives
(buttons, switches, sliders, dialogs, menus) are written from scratch on top of Compose
Foundation, UI and Animation, with [Lucide](https://lucide.dev) icons via `com.composables:icons-lucide`.

## Features

**Tabs**
- Desktop-Chrome style tab strip: rounded-top tabs, favicon, ellipsized title, close button, "+"
  new tab, horizontally scrollable, active tab merged visually with the toolbar.
- Long-press a tab to duplicate it, close the others or close it.
- One WebView per tab. Only the active tab's WebView is attached to the window.
- Tabs (and their sessions, via persistent WebView cookies) are restored on app restart.
- Incognito tabs: no history, no cookies accepted, DOM storage and cache disabled, discarded
  on close.

**Toolbar**
- Home, search/URL field (lock icon for HTTPS, select-all on focus, clear, reload/stop) and a
  hamburger menu.
- Typing a URL opens it (https:// is added when missing); anything else is searched on Google,
  DuckDuckGo or Bing (your choice).
- Suggestions dropdown fed by bookmarks and history.
- Thin animated loading progress bar under the toolbar.

**Start page** (built-in Compose, no WebView)
- Nimbus logo, clock/date, search field and a grid of bookmark shortcuts. Fully themed.

**Menu** — Back, Forward, Reload, Bookmark star, New tab, New incognito tab, Bookmarks, History,
Downloads, Find in page, Desktop site, Share, Settings.

**Bookmarks** — folders, search, add/edit/delete, open in a new tab.

**History** — grouped by day, search, delete single entries, clear all.

**Downloads** — handled by `DownloadManager`, with runtime storage permission on older Android
and a downloads manager screen.

**Settings**
- Appearance: System / Light / Dark (live, persisted, applied before the first frame).
- Homepage (start page or custom URL) and search engine.
- JavaScript, block pop-ups, block third-party cookies, desktop mode by default, HTTPS-first.
- Text size slider, clear browsing data (history / cookies / cache / site data), About.

**Browser behavior**
- Progress, title and favicon callbacks; offline / SSL / HTTP failures render the built-in
  error document (loaded with `loadDataWithBaseURL`) instead of a blank page.
- One navigation entry point (`TabManager.navigate`) drives both the tab state and the WebView;
  a per-tab `pendingUrl` is loaded as soon as that tab's WebView is created.
- External schemes (`tel:`, `mailto:`, `intent:`, …) handed to the system safely.
- File uploads, fullscreen video, geolocation / camera / microphone permission prompts.
- `target=_blank` and `window.open` open a new tab (and can be blocked).
- Back button: page history first, then close the tab, then leave the app.
- Edge-to-edge layout, IME aware, rotation and theme changes do not reload pages.
- Background WebViews are destroyed on `onTrimMemory` and reloaded from the tab's address when
  the tab is selected again.

## Tech

| Area | Choice |
| --- | --- |
| Language | Kotlin 2.2 |
| UI | Jetpack Compose (BOM), Foundation/UI/Animation only |
| Architecture | Single Activity, MVVM, `StateFlow`, manual DI (`AppContainer`) |
| Persistence | DataStore Preferences + kotlinx.serialization JSON |
| Min / target SDK | 26 / 35 |
| Build | Gradle Kotlin DSL, version catalog |

## Get the debug APK

Every push to `main` builds the app on GitHub Actions:

1. Open the **Actions** tab → **Android CI** → latest green run.
2. Download the **`nimbus-browser-debug-apk`** artifact (contains `app-debug.apk`).
3. Enable "install unknown apps" for your file manager and install it.

Tagging a commit (`git tag v1.0.0 && git push origin v1.0.0`) also builds an APK and attaches it
to a GitHub Release.

## Build locally

```bash
gradle assembleDebug
```

The project intentionally ships **without a Gradle wrapper JAR** — CI installs a pinned Gradle
version (`8.14.9`) through `gradle/actions/setup-gradle`. Locally, use Gradle 8.14+ with JDK 17.

## Project layout

```
app/src/main/java/com/nimbus/browser/
  MainActivity.kt          single activity, permissions, file chooser, fullscreen video
  NimbusApp.kt             application + manual DI container
  AppContainer.kt
  browser/                 Tab, TabManager, WebViewClient, WebChromeClient, host interface
  data/                    DataStore repositories, serializable models
  ui/
    BrowserViewModel.kt
    BrowserRoot.kt
    components/            tab strip, toolbar, menu, find bar, Lucide icon, primitives
    screens/               start page, bookmarks, history, downloads, settings
    theme/                 custom colors, typography, shapes
  util/
```

## Notes / limitations

- Incognito is best-effort on Android: WebView shares one cookie store, so incognito tabs
  disable cookie acceptance, DOM storage and cache while they are in use, and are torn down when
  closed. Downloads and history are never recorded for incognito tabs.
- No local build is performed on the development device; GitHub Actions is the source of truth.
