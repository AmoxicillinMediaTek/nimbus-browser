package com.nimbus.browser.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nimbus.browser.data.model.HomePageMode
import com.nimbus.browser.data.model.SearchEngine
import com.nimbus.browser.data.model.Settings
import com.nimbus.browser.data.model.ThemeMode
import androidx.compose.ui.graphics.vector.ImageVector
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Globe
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Monitor
import com.composables.icons.lucide.Moon
import com.composables.icons.lucide.Sun
import com.composables.icons.lucide.Trash2
import com.nimbus.browser.ui.components.LucideIcon
import com.nimbus.browser.ui.components.NimbusCheckbox
import com.nimbus.browser.ui.components.NimbusChip
import com.nimbus.browser.ui.components.NimbusDialog
import com.nimbus.browser.ui.components.NimbusDivider
import com.nimbus.browser.ui.components.NimbusPrimaryButton
import com.nimbus.browser.ui.components.NimbusSlider
import com.nimbus.browser.ui.components.NimbusSwitch
import com.nimbus.browser.ui.components.NimbusText
import com.nimbus.browser.ui.components.NimbusTextField
import com.nimbus.browser.ui.components.ScreenHeader
import com.nimbus.browser.ui.components.SettingToggleRow
import com.nimbus.browser.ui.theme.NimbusTheme

@Composable
fun SettingsScreen(
    settings: Settings,
    versionName: String,
    onBack: () -> Unit,
    onTheme: (ThemeMode) -> Unit,
    onHomepageMode: (HomePageMode) -> Unit,
    onCustomHomepage: (String) -> Unit,
    onSearchEngine: (SearchEngine) -> Unit,
    onJavaScript: (Boolean) -> Unit,
    onBlockPopups: (Boolean) -> Unit,
    onBlockThirdPartyCookies: (Boolean) -> Unit,
    onDesktopMode: (Boolean) -> Unit,
    onHttpsFirst: (Boolean) -> Unit,
    onTextZoom: (Int) -> Unit,
    onClearData: (Boolean, Boolean, Boolean, Boolean) -> Unit,
) {
    val colors = NimbusTheme.colors
    var homepageDraft by remember(settings.customHomepage) { mutableStateOf(settings.customHomepage) }
    var zoom by remember(settings.textZoom) { mutableStateOf(settings.textZoom) }
    var showClearDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        ScreenHeader(title = "Settings", onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            SettingsSection(title = "Appearance") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeOption(
                        label = "System",
                        icon = Lucide.Monitor,
                        selected = settings.theme == ThemeMode.System,
                        onClick = { onTheme(ThemeMode.System) },
                        modifier = Modifier.weight(1f),
                    )
                    ThemeOption(
                        label = "Light",
                        icon = Lucide.Sun,
                        selected = settings.theme == ThemeMode.Light,
                        onClick = { onTheme(ThemeMode.Light) },
                        modifier = Modifier.weight(1f),
                    )
                    ThemeOption(
                        label = "Dark",
                        icon = Lucide.Moon,
                        selected = settings.theme == ThemeMode.Dark,
                        onClick = { onTheme(ThemeMode.Dark) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            SettingsSection(title = "Home page") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NimbusChip(
                        text = "Start page",
                        selected = settings.homepageMode == HomePageMode.StartPage,
                        onClick = { onHomepageMode(HomePageMode.StartPage) },
                    )
                    NimbusChip(
                        text = "Custom URL",
                        selected = settings.homepageMode == HomePageMode.Custom,
                        onClick = { onHomepageMode(HomePageMode.Custom) },
                    )
                }
                if (settings.homepageMode == HomePageMode.Custom) {
                    Spacer(Modifier.height(10.dp))
                    NimbusTextField(
                        value = homepageDraft,
                        onValueChange = { homepageDraft = it },
                        placeholder = "https://example.org",
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done,
                        onImeAction = { onCustomHomepage(homepageDraft) },
                    )
                    Spacer(Modifier.height(10.dp))
                    NimbusPrimaryButton(
                        text = "Save home page",
                        onClick = { onCustomHomepage(homepageDraft) },
                    )
                }
            }

            SettingsSection(title = "Search engine") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SearchEngine.entries.forEach { engine ->
                        NimbusChip(
                            text = engine.label,
                            selected = settings.searchEngine == engine,
                            onClick = { onSearchEngine(engine) },
                        )
                    }
                }
            }

            SettingsSection(title = "Privacy & content") {
                SettingToggleRow(
                    title = "JavaScript",
                    subtitle = "Turn off to block scripts (many sites break).",
                    checked = settings.javaScript,
                    onCheckedChange = onJavaScript,
                )
                NimbusDivider()
                SettingToggleRow(
                    title = "Block pop-ups",
                    subtitle = "Blocks window.open calls from pages.",
                    checked = settings.blockPopups,
                    onCheckedChange = onBlockPopups,
                )
                NimbusDivider()
                SettingToggleRow(
                    title = "Block third-party cookies",
                    subtitle = "Stops cross-site cookie storage.",
                    checked = settings.blockThirdPartyCookies,
                    onCheckedChange = onBlockThirdPartyCookies,
                )
                NimbusDivider()
                SettingToggleRow(
                    title = "Desktop mode by default",
                    subtitle = "Requests the desktop version of pages.",
                    checked = settings.desktopMode,
                    onCheckedChange = onDesktopMode,
                )
                NimbusDivider()
                SettingToggleRow(
                    title = "Always try HTTPS",
                    subtitle = "Upgrades http:// links, falling back if needed.",
                    checked = settings.httpsFirst,
                    onCheckedChange = onHttpsFirst,
                )
            }

            SettingsSection(title = "Text size") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NimbusText(
                        text = "Page text",
                        style = NimbusTheme.type.bodyStrong,
                        color = colors.text,
                    )
                    Spacer(Modifier.weight(1f))
                    NimbusText(
                        text = "$zoom%",
                        style = NimbusTheme.type.label,
                        color = colors.accent,
                    )
                }
                NimbusSlider(
                    value = zoom.toFloat(),
                    onValueChange = { value ->
                        val rounded = (value / 5f).toInt() * 5
                        zoom = rounded.coerceIn(50, 200)
                        onTextZoom(zoom)
                    },
                    valueRange = 50f..200f,
                    modifier = Modifier.padding(top = 6.dp),
                )
                NimbusText(
                    text = "The quick brown fox jumps over the lazy dog.",
                    modifier = Modifier.padding(top = 4.dp),
                    style = NimbusTheme.type.body.copy(fontSize = (15 * zoom / 100).sp),
                    color = colors.textSecondary,
                )
            }

            SettingsSection(title = "Data") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(NimbusTheme.shapes.small)
                        .clickable { showClearDialog = true }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LucideIcon(icon = Lucide.Trash2, contentDescription = null, tint = colors.danger, size = 18.dp)
                    Spacer(Modifier.width(12.dp))
                    NimbusText(
                        text = "Clear browsing data",
                        modifier = Modifier.weight(1f),
                        style = NimbusTheme.type.bodyStrong,
                        color = colors.danger,
                    )
                    LucideIcon(icon = Lucide.ChevronRight, contentDescription = null, tint = colors.textTertiary, size = 16.dp)
                }
            }

            SettingsSection(title = "About") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(NimbusTheme.shapes.small)
                            .background(colors.accentSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        LucideIcon(icon = Lucide.Globe, contentDescription = null, tint = colors.accent, size = 22.dp)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp),
                    ) {
                        NimbusText(
                            text = "Nimbus Browser",
                            style = NimbusTheme.type.bodyStrong,
                            color = colors.text,
                        )
                        NimbusText(
                            text = "Version $versionName",
                            style = NimbusTheme.type.caption,
                            color = colors.textSecondary,
                        )
                    }
                }
                NimbusText(
                    text = "A small, private browser built with Kotlin and Jetpack Compose. " +
                        "No analytics, no accounts, no Material Design.",
                    modifier = Modifier.padding(top = 12.dp),
                    style = NimbusTheme.type.caption,
                    color = colors.textSecondary,
                )
            }

            Spacer(Modifier.height(32.dp))
        }
    }

    if (showClearDialog) {
        ClearDataDialog(
            onDismiss = { showClearDialog = false },
            onClear = { history, cookies, cache, siteData ->
                showClearDialog = false
                onClearData(history, cookies, cache, siteData)
            },
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = NimbusTheme.colors
    NimbusText(
        text = title.uppercase(),
        modifier = Modifier.padding(start = 4.dp, top = 20.dp, bottom = 8.dp),
        style = NimbusTheme.type.overline,
        color = colors.textTertiary,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(NimbusTheme.shapes.medium)
            .background(colors.surface)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        content = content,
    )
}

@Composable
private fun ThemeOption(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NimbusTheme.colors
    Column(
        modifier = modifier
            .clip(NimbusTheme.shapes.small)
            .background(if (selected) colors.accentSoft else colors.surfaceAlt)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LucideIcon(
            icon = icon,
            contentDescription = null,
            tint = if (selected) colors.accent else colors.textSecondary,
            size = 20.dp,
        )
        NimbusText(
            text = label,
            modifier = Modifier.padding(top = 6.dp),
            style = NimbusTheme.type.caption,
            color = if (selected) colors.accent else colors.textSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun ClearDataDialog(
    onDismiss: () -> Unit,
    onClear: (Boolean, Boolean, Boolean, Boolean) -> Unit,
) {
    val colors = NimbusTheme.colors
    var history by remember { mutableStateOf(true) }
    var cookies by remember { mutableStateOf(false) }
    var cache by remember { mutableStateOf(true) }
    var siteData by remember { mutableStateOf(false) }

    NimbusDialog(
        title = "Clear browsing data",
        onDismiss = onDismiss,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ClearOption("Browsing history", history) { history = it }
                ClearOption("Cookies", cookies) { cookies = it }
                ClearOption("Cache", cache) { cache = it }
                ClearOption("Site data (storage, databases)", siteData) { siteData = it }
                NimbusText(
                    text = "This action cannot be undone.",
                    modifier = Modifier.padding(top = 8.dp),
                    style = NimbusTheme.type.caption,
                    color = colors.textTertiary,
                )
            }
        },
        actions = {
            NimbusPrimaryButton(text = "Cancel", onClick = onDismiss, filled = false)
            NimbusPrimaryButton(
                text = "Clear",
                onClick = { onClear(history, cookies, cache, siteData) },
                danger = true,
            )
        },
    )
}

@Composable
private fun ClearOption(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NimbusCheckbox(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(Modifier.width(12.dp))
        NimbusText(
            text = label,
            style = NimbusTheme.type.body,
            color = NimbusTheme.colors.text,
        )
    }
}

/** Kept for the settings switch row preview area. */
@Composable
private fun PreviewSwitch(on: Boolean) {
    NimbusSwitch(checked = on, onCheckedChange = {})
}
