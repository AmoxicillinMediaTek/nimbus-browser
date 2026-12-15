package com.nimbus.browser.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.composables.icons.lucide.Globe
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.VenetianMask
import com.composables.icons.lucide.X
import com.nimbus.browser.browser.Tab
import com.nimbus.browser.ui.theme.NimbusTheme

@Composable
fun TabStrip(
    tabs: List<Tab>,
    activeTabId: String?,
    onSelect: (Tab) -> Unit,
    onClose: (Tab) -> Unit,
    onNewTab: () -> Unit,
    onDuplicate: (Tab) -> Unit,
    onCloseOthers: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NimbusTheme.colors
    val listState = rememberLazyListState()
    val activeIndex = tabs.indexOfFirst { it.id == activeTabId }

    LaunchedEffect(activeTabId, tabs.size) {
        if (activeIndex >= 0) {
            listState.animateScrollToItem(activeIndex)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .background(colors.strip),
        verticalAlignment = Alignment.Bottom,
    ) {
        LazyRow(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.Bottom,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            items(items = tabs, key = { tab -> tab.id }) { tab ->
                TabItem(
                    tab = tab,
                    active = tab.id == activeTabId,
                    onSelect = { onSelect(tab) },
                    onClose = { onClose(tab) },
                    onDuplicate = { onDuplicate(tab) },
                    onCloseOthers = { onCloseOthers(tab) },
                )
            }
        }
        Box(
            modifier = Modifier
                .height(42.dp)
                .width(40.dp),
            contentAlignment = Alignment.Center,
        ) {
            NimbusIconButton(
                icon = Lucide.Plus,
                contentDescription = "New tab",
                onClick = onNewTab,
                size = 32.dp,
                iconSize = 17.dp,
                tint = colors.textSecondary,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TabItem(
    tab: Tab,
    active: Boolean,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    onDuplicate: () -> Unit,
    onCloseOthers: () -> Unit,
) {
    val colors = NimbusTheme.colors
    val shape = NimbusTheme.shapes.tab
    val density = LocalDensity.current
    var showMenu by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .height(42.dp)
            .padding(top = if (active) 0.dp else 7.dp),
    ) {
        Row(
            modifier = Modifier
                .width(168.dp)
                .fillMaxHeight()
                .clip(shape)
                .background(if (active) colors.tabActive else colors.tabInactive)
                .combinedClickable(onClick = onSelect, onLongClick = { showMenu = true })
                .padding(start = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Favicon(tab = tab, size = 16.dp)
            Spacer(Modifier.width(8.dp))
            NimbusText(
                text = tab.displayTitle,
                modifier = Modifier.weight(1f),
                style = NimbusTheme.type.caption,
                color = if (active) colors.text else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(
                    icon = Lucide.X,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    size = 12.dp,
                )
            }
        }

        if (showMenu) {
            Popup(
                popupPositionProvider = remember {
                    AnchorMenuPositionProvider(gapPx = with(density) { 4.dp.roundToPx() })
                },
                onDismissRequest = { showMenu = false },
                properties = PopupProperties(focusable = true),
            ) {
                MenuSurface(width = 200.dp) {
                    MenuRow(
                        label = "Duplicate",
                        icon = Lucide.Plus,
                        onClick = {
                            showMenu = false
                            onDuplicate()
                        },
                    )
                    MenuRow(
                        label = "Close others",
                        icon = Lucide.X,
                        onClick = {
                            showMenu = false
                            onCloseOthers()
                        },
                    )
                    MenuRow(
                        label = "Close tab",
                        icon = Lucide.Trash2,
                        onClick = {
                            showMenu = false
                            onClose()
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun Favicon(tab: Tab, size: Dp = 16.dp) {
    val colors = NimbusTheme.colors
    val bitmap = tab.favicon
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
        } else {
            LucideIcon(
                icon = if (tab.incognito) Lucide.VenetianMask else Lucide.Globe,
                contentDescription = null,
                tint = if (tab.incognito) colors.incognito else colors.textTertiary,
                size = size,
            )
        }
    }
}
