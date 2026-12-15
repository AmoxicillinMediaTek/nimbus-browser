package com.nimbus.browser.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.BookMarked
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.Folder
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Trash2
import com.nimbus.browser.data.model.Bookmark
import com.nimbus.browser.ui.components.EmptyState
import com.nimbus.browser.ui.components.LetterBadge
import com.nimbus.browser.ui.components.LucideIcon
import com.nimbus.browser.ui.components.NimbusDialog
import com.nimbus.browser.ui.components.NimbusIconButton
import com.nimbus.browser.ui.components.NimbusPrimaryButton
import com.nimbus.browser.ui.components.NimbusText
import com.nimbus.browser.ui.components.NimbusTextField
import com.nimbus.browser.ui.components.ScreenHeader
import com.nimbus.browser.ui.components.SearchInput
import com.nimbus.browser.ui.theme.NimbusTheme
import com.nimbus.browser.util.UrlUtils

@Composable
fun BookmarksScreen(
    bookmarks: List<Bookmark>,
    onBack: () -> Unit,
    onOpen: (Bookmark) -> Unit,
    onOpenNewTab: (Bookmark) -> Unit,
    onAdd: (String, String, String) -> Unit,
    onUpdate: (Bookmark) -> Unit,
    onDelete: (String) -> Unit,
) {
    val colors = NimbusTheme.colors
    var query by remember { mutableStateOf("") }
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Bookmark?>(null) }
    var collapsed by remember { mutableStateOf(emptySet<String>()) }

    val filtered = remember(bookmarks, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            bookmarks
        } else {
            bookmarks.filter {
                it.title.lowercase().contains(q) || it.url.lowercase().contains(q) ||
                    it.folder.lowercase().contains(q)
            }
        }
    }
    val grouped = remember(filtered) { filtered.groupBy { it.folder.trim() } }
    val folders = remember(grouped) {
        grouped.keys.sortedWith(compareBy({ it.isNotBlank() }, { it.lowercase() }))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        ScreenHeader(
            title = "Bookmarks",
            onBack = onBack,
            actions = {
                NimbusIconButton(
                    icon = Lucide.Plus,
                    contentDescription = "Add bookmark",
                    onClick = { adding = true },
                    size = 40.dp,
                    iconSize = 18.dp,
                )
            },
        )
        SearchInput(value = query, onValueChange = { query = it }, placeholder = "Search bookmarks")

        if (filtered.isEmpty()) {
            EmptyState(
                icon = Lucide.BookMarked,
                title = if (bookmarks.isEmpty()) "No bookmarks yet" else "Nothing found",
                message = if (bookmarks.isEmpty()) {
                    "Tap the star in the menu to save a page, or add one with the plus button."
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
                folders.forEach { folder ->
                    item(key = "folder-$folder") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    collapsed = if (folder in collapsed) {
                                        collapsed - folder
                                    } else {
                                        collapsed + folder
                                    }
                                }
                                .padding(top = 14.dp, bottom = 6.dp, start = 4.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LucideIcon(
                                icon = Lucide.Folder,
                                contentDescription = null,
                                tint = colors.textTertiary,
                                size = 14.dp,
                            )
                            Spacer(Modifier.width(8.dp))
                            NimbusText(
                                text = folder.ifBlank { "Bookmarks" }.uppercase(),
                                style = NimbusTheme.type.overline,
                                color = colors.textTertiary,
                            )
                            Spacer(Modifier.weight(1f))
                            NimbusText(
                                text = grouped[folder].orEmpty().size.toString(),
                                style = NimbusTheme.type.caption,
                                color = colors.textTertiary,
                            )
                        }
                    }
                    if (folder !in collapsed) {
                        items(items = grouped[folder].orEmpty(), key = { it.id }) { bookmark ->
                            BookmarkRow(
                                bookmark = bookmark,
                                onOpen = { onOpen(bookmark) },
                                onEdit = { editing = bookmark },
                                onDelete = { onDelete(bookmark.id) },
                                onOpenNewTab = { onOpenNewTab(bookmark) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (adding) {
        BookmarkEditorDialog(
            initial = null,
            onDismiss = { adding = false },
            onSave = { title, url, folder ->
                onAdd(title, url, folder)
                adding = false
            },
        )
    }

    val current = editing
    if (current != null) {
        BookmarkEditorDialog(
            initial = current,
            onDismiss = { editing = null },
            onSave = { title, url, folder ->
                onUpdate(current.copy(title = title, url = url, folder = folder))
                editing = null
            },
            onDelete = {
                onDelete(current.id)
                editing = null
            },
        )
    }
}

@Composable
private fun BookmarkRow(
    bookmark: Bookmark,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenNewTab: () -> Unit,
) {
    val colors = NimbusTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(NimbusTheme.shapes.small)
            .clickable(onClick = onOpen)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LetterBadge(
            text = bookmark.title.ifBlank { UrlUtils.hostLabel(bookmark.url) },
            size = 34.dp,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
        ) {
            NimbusText(
                text = bookmark.title.ifBlank { UrlUtils.hostLabel(bookmark.url) },
                style = NimbusTheme.type.bodyStrong,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            NimbusText(
                text = UrlUtils.displayUrl(bookmark.url),
                style = NimbusTheme.type.caption,
                color = colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        NimbusIconButton(
            icon = Lucide.ExternalLink,
            contentDescription = "Open in new tab",
            onClick = onOpenNewTab,
            size = 34.dp,
            iconSize = 15.dp,
            tint = colors.textSecondary,
        )
        NimbusIconButton(
            icon = Lucide.Pencil,
            contentDescription = "Edit bookmark",
            onClick = onEdit,
            size = 34.dp,
            iconSize = 15.dp,
            tint = colors.textSecondary,
        )
        NimbusIconButton(
            icon = Lucide.Trash2,
            contentDescription = "Delete bookmark",
            onClick = onDelete,
            size = 34.dp,
            iconSize = 15.dp,
            tint = colors.danger,
        )
    }
}

@Composable
private fun BookmarkEditorDialog(
    initial: Bookmark?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var url by remember(initial?.id) { mutableStateOf(initial?.url.orEmpty()) }
    var folder by remember(initial?.id) { mutableStateOf(initial?.folder.orEmpty()) }

    NimbusDialog(
        title = if (initial == null) "New bookmark" else "Edit bookmark",
        onDismiss = onDismiss,
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NimbusTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = "Title",
                )
                NimbusTextField(
                    value = url,
                    onValueChange = { url = it },
                    placeholder = "https://example.com",
                    keyboardType = KeyboardType.Uri,
                )
                NimbusTextField(
                    value = folder,
                    onValueChange = { folder = it },
                    placeholder = "Folder (optional)",
                )
            }
        },
        actions = {
            if (onDelete != null) {
                NimbusPrimaryButton(
                    text = "Delete",
                    onClick = onDelete,
                    filled = false,
                    danger = true,
                )
            }
            NimbusPrimaryButton(text = "Cancel", onClick = onDismiss, filled = false)
            NimbusPrimaryButton(
                text = "Save",
                onClick = { onSave(title.trim(), url.trim(), folder.trim()) },
            )
        },
    )
}
