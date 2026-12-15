package com.nimbus.browser.ui.screens

import android.app.DownloadManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nimbus.browser.data.DownloadItem
import com.nimbus.browser.ui.components.EmptyState
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RotateCw
import com.composables.icons.lucide.Trash2
import com.nimbus.browser.ui.components.LucideIcon
import com.nimbus.browser.ui.components.NimbusIconButton
import com.nimbus.browser.ui.components.NimbusText
import com.nimbus.browser.ui.components.ScreenHeader
import com.nimbus.browser.ui.theme.NimbusTheme
import com.nimbus.browser.util.Formatters

@Composable
fun DownloadsScreen(
    items: List<DownloadItem>,
    onBack: () -> Unit,
    onOpen: (DownloadItem) -> Unit,
    onDelete: (DownloadItem) -> Unit,
    onRefresh: () -> Unit,
) {
    val colors = NimbusTheme.colors

    LaunchedEffect(Unit) { onRefresh() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        ScreenHeader(
            title = "Downloads",
            onBack = onBack,
            actions = {
                NimbusIconButton(
                    icon = Lucide.RotateCw,
                    contentDescription = "Refresh",
                    onClick = onRefresh,
                    size = 40.dp,
                    iconSize = 18.dp,
                )
            },
        )

        if (items.isEmpty()) {
            EmptyState(
                icon = Lucide.Download,
                title = "No downloads",
                message = "Files you download from the web show up here.",
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            ) {
                items(items = items, key = { it.id }) { item ->
                    DownloadRow(
                        item = item,
                        onOpen = { onOpen(item) },
                        onDelete = { onDelete(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(
    item: DownloadItem,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = NimbusTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(NimbusTheme.shapes.small)
            .background(colors.surface)
            .clickable(onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(NimbusTheme.shapes.small)
                    .background(colors.surfaceAlt),
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(icon = Lucide.Download, contentDescription = null, tint = colors.accent, size = 17.dp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                NimbusText(
                    text = item.title,
                    style = NimbusTheme.type.bodyStrong,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                NimbusText(
                    text = statusText(item),
                    style = NimbusTheme.type.caption,
                    color = if (item.status == DownloadManager.STATUS_FAILED) colors.danger else colors.textSecondary,
                    maxLines = 1,
                )
            }
            NimbusIconButton(
                icon = Lucide.Trash2,
                contentDescription = "Delete download",
                onClick = onDelete,
                size = 34.dp,
                iconSize = 15.dp,
                tint = colors.textTertiary,
            )
        }
        if (item.isRunning) {
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceSunken),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(item.progress)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.accent),
                )
            }
        }
    }
}

private fun statusText(item: DownloadItem): String = when (item.status) {
    DownloadManager.STATUS_SUCCESSFUL ->
        if (item.totalBytes > 0) "Completed · ${Formatters.fileSize(item.totalBytes)}" else "Completed"
    DownloadManager.STATUS_RUNNING ->
        if (item.totalBytes > 0) "Downloading · ${(item.progress * 100).toInt()}%" else "Downloading…"
    DownloadManager.STATUS_PENDING -> "Queued"
    DownloadManager.STATUS_PAUSED -> "Paused"
    DownloadManager.STATUS_FAILED -> "Failed"
    else -> "Unknown"
}
