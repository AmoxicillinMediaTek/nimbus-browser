package com.nimbus.browser.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nimbus.browser.data.model.HistoryEntry
import com.nimbus.browser.ui.components.EmptyState
import com.composables.icons.lucide.History
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import com.nimbus.browser.ui.components.NimbusDialog
import com.nimbus.browser.ui.components.NimbusIconButton
import com.nimbus.browser.ui.components.NimbusPrimaryButton
import com.nimbus.browser.ui.components.NimbusText
import com.nimbus.browser.ui.components.ScreenHeader
import com.nimbus.browser.ui.components.SearchInput
import com.nimbus.browser.ui.theme.NimbusTheme
import com.nimbus.browser.util.Formatters
import com.nimbus.browser.util.UrlUtils

@Composable
fun HistoryScreen(
    history: List<HistoryEntry>,
    onBack: () -> Unit,
    onOpen: (HistoryEntry) -> Unit,
    onDelete: (String) -> Unit,
    onClearAll: () -> Unit,
) {
    val colors = NimbusTheme.colors
    var query by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }

    val filtered = remember(history, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            history
        } else {
            history.filter { it.title.lowercase().contains(q) || it.url.lowercase().contains(q) }
        }
    }
    val grouped = remember(filtered) { filtered.groupBy { Formatters.dayBucket(it.visitedAt) } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        ScreenHeader(
            title = "History",
            onBack = onBack,
            actions = {
                NimbusIconButton(
                    icon = Lucide.Trash2,
                    contentDescription = "Clear history",
                    onClick = { confirmClear = true },
                    size = 40.dp,
                    iconSize = 18.dp,
                    tint = colors.danger,
                    enabled = history.isNotEmpty(),
                )
            },
        )
        SearchInput(value = query, onValueChange = { query = it }, placeholder = "Search history")

        if (filtered.isEmpty()) {
            EmptyState(
                icon = Lucide.History,
                title = if (history.isEmpty()) "No history yet" else "Nothing found",
                message = if (history.isEmpty()) {
                    "Pages you visit appear here (incognito tabs are never recorded)."
                } else {
                    "Try a different search term."
                },
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            ) {
                grouped.forEach { (bucket, entries) ->
                    item(key = "bucket-$bucket") {
                        NimbusText(
                            text = bucket,
                            modifier = Modifier.padding(top = 16.dp, bottom = 6.dp, start = 4.dp),
                            style = NimbusTheme.type.overline,
                            color = colors.textTertiary,
                        )
                    }
                    items(items = entries, key = { it.id }) { entry ->
                        HistoryRow(
                            entry = entry,
                            onClick = { onOpen(entry) },
                            onDelete = { onDelete(entry.id) },
                        )
                    }
                }
                item { Spacer(Modifier.size(24.dp)) }
            }
        }
    }

    if (confirmClear) {
        NimbusDialog(
            title = "Clear all history?",
            onDismiss = { confirmClear = false },
            content = {
                NimbusText(
                    text = "This removes every entry from browsing history on this device. It cannot be undone.",
                    style = NimbusTheme.type.body,
                    color = colors.textSecondary,
                )
            },
                    actions = {
                NimbusPrimaryButton(text = "Cancel", onClick = { confirmClear = false }, filled = false)
                NimbusPrimaryButton(
                    text = "Clear",
                    onClick = {
                        confirmClear = false
                        onClearAll()
                    },
                    danger = true,
                )
            },
        )
    }
}

@Composable
private fun HistoryRow(
    entry: HistoryEntry,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = NimbusTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(NimbusTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NimbusText(
            text = Formatters.timeOfDay(entry.visitedAt),
            style = NimbusTheme.type.caption,
            color = colors.textTertiary,
            maxLines = 1,
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            NimbusText(
                text = entry.title.ifBlank { UrlUtils.hostLabel(entry.url) },
                style = NimbusTheme.type.bodyStrong,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            NimbusText(
                text = UrlUtils.displayUrl(entry.url),
                style = NimbusTheme.type.caption,
                color = colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        NimbusIconButton(
            icon = Lucide.X,
            contentDescription = "Remove from history",
            onClick = onDelete,
            size = 32.dp,
            iconSize = 12.dp,
            tint = colors.textTertiary,
        )
    }
}
