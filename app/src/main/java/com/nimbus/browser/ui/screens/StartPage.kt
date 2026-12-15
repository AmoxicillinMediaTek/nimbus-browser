package com.nimbus.browser.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ArrowRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.VenetianMask
import com.composables.icons.lucide.X
import com.nimbus.browser.data.model.Bookmark
import com.nimbus.browser.ui.components.LetterBadge
import com.nimbus.browser.ui.components.LucideIcon
import com.nimbus.browser.ui.components.NimbusIconButton
import com.nimbus.browser.ui.components.NimbusText
import com.nimbus.browser.ui.theme.NimbusTheme
import com.nimbus.browser.util.UrlUtils
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun StartPage(
    incognito: Boolean,
    bookmarks: List<Bookmark>,
    onSubmit: (String) -> Unit,
    onOpenBookmark: (Bookmark) -> Unit,
    onManageBookmarks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NimbusTheme.colors
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var query by remember { mutableStateOf("") }
    var now by remember { mutableStateOf(LocalDateTime.now()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000)
        }
    }

    val timeText = remember(now) {
        now.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
    }
    val dateText = remember(now) {
        now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault()))
    }

    fun submit() {
        val text = query.trim()
        if (text.isEmpty()) return
        query = ""
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onSubmit(text)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(12.dp))
        NimbusLogo(size = 62.dp)
        Spacer(Modifier.height(12.dp))
        NimbusText(
            text = "Nimbus",
            style = NimbusTheme.type.title,
            color = colors.text,
            letterSpacing = (-0.6).sp,
        )
        if (incognito) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .clip(NimbusTheme.shapes.pill)
                    .background(colors.incognito.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LucideIcon(
                    icon = Lucide.VenetianMask,
                    contentDescription = null,
                    tint = colors.incognito,
                    size = 15.dp,
                )
                Spacer(Modifier.width(7.dp))
                NimbusText(
                    text = "Private browsing — nothing is saved",
                    style = NimbusTheme.type.caption,
                    color = colors.incognito,
                    maxLines = 1,
                )
            }
        }

        Spacer(Modifier.height(34.dp))
        NimbusText(
            text = timeText,
            style = NimbusTheme.type.display,
            color = colors.text,
            textAlign = TextAlign.Center,
        )
        NimbusText(
            text = dateText,
            modifier = Modifier.padding(top = 2.dp),
            style = NimbusTheme.type.body,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(28.dp))

        val fieldShape = NimbusTheme.shapes.large
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(6.dp, fieldShape)
                .clip(fieldShape)
                .background(colors.surface)
                .border(1.dp, colors.divider, fieldShape)
                .padding(start = 16.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LucideIcon(
                icon = Lucide.Search,
                contentDescription = null,
                tint = colors.textTertiary,
                size = 18.dp,
            )
            Spacer(Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    NimbusText(
                        text = "Search or type a URL",
                        style = NimbusTheme.type.body,
                        color = colors.textTertiary,
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = NimbusTheme.type.body.copy(color = colors.text),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go,
                    ),
                    keyboardActions = KeyboardActions(onGo = { submit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown &&
                                (event.key == Key.Enter || event.key == Key.NumPadEnter)
                            ) {
                                submit()
                                true
                            } else {
                                false
                            }
                        },
                    decorationBox = { inner -> Box(Modifier.fillMaxWidth()) { inner() } },
                )
            }
            if (query.isNotEmpty()) {
                NimbusIconButton(
                    icon = Lucide.X,
                    contentDescription = "Clear",
                    onClick = { query = "" },
                    size = 30.dp,
                    iconSize = 12.dp,
                    tint = colors.textSecondary,
                )
            } else {
                NimbusIconButton(
                    icon = Lucide.ArrowRight,
                    contentDescription = "Go",
                    onClick = { submit() },
                    size = 34.dp,
                    iconSize = 16.dp,
                    tint = colors.accent,
                    background = colors.accentSoft,
                )
            }
        }

        Spacer(Modifier.height(30.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            NimbusText(
                text = "Shortcuts",
                style = NimbusTheme.type.label,
                color = colors.textSecondary,
            )
            NimbusText(
                text = if (bookmarks.isEmpty()) "Add one" else "Edit",
                modifier = Modifier
                    .clip(NimbusTheme.shapes.pill)
                    .clickable(onClick = onManageBookmarks)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                style = NimbusTheme.type.label,
                color = colors.accent,
            )
        }

        Spacer(Modifier.height(12.dp))

        if (bookmarks.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(NimbusTheme.shapes.medium)
                    .background(colors.surface)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                NimbusText(
                    text = "No shortcuts yet",
                    style = NimbusTheme.type.bodyStrong,
                    color = colors.text,
                )
                NimbusText(
                    text = "Bookmark a page and it shows up here.",
                    modifier = Modifier.padding(top = 4.dp),
                    style = NimbusTheme.type.caption,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            val shortcuts = bookmarks.take(8)
            shortcuts.chunked(4).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    row.forEach { bookmark ->
                        ShortcutTile(
                            bookmark = bookmark,
                            modifier = Modifier.weight(1f),
                            onClick = { onOpenBookmark(bookmark) },
                        )
                    }
                    repeat(4 - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }

        Spacer(Modifier.height(28.dp))
        NimbusText(
            text = "Default home page. Change it in Settings.",
            style = NimbusTheme.type.caption,
            color = colors.textTertiary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun ShortcutTile(
    bookmark: Bookmark,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = NimbusTheme.colors
    Column(
        modifier = modifier
            .clip(NimbusTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LetterBadge(
            text = bookmark.title.ifBlank { UrlUtils.hostLabel(bookmark.url) },
            size = 46.dp,
            background = colors.surface,
            contentColor = colors.accent,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        )
        NimbusText(
            text = bookmark.title.ifBlank { UrlUtils.hostLabel(bookmark.url) },
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp),
            style = NimbusTheme.type.caption,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun NimbusLogo(size: Dp = 64.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF5BB8FF), Color(0xFF3D4FE0)),
                startY = 0f,
                endY = h,
            ),
            cornerRadius = CornerRadius(w * 0.28f),
        )
        val unit = w / 108f
        // Same mark as the launcher icon: translucent cloud behind, solid cloud in front.
        drawCloud(
            unit = unit,
            offsetX = 7f * unit,
            offsetY = -9f * unit,
            color = Color.White.copy(alpha = 0.35f),
        )
        drawCloud(unit = unit, offsetX = 0f, offsetY = 0f, color = Color.White)
    }
}

/** The Nimbus cloud, drawn on the 108x108 grid used by the launcher foreground. */
private fun DrawScope.drawCloud(unit: Float, offsetX: Float, offsetY: Float, color: Color) {
    fun x(v: Float) = offsetX + v * unit
    fun y(v: Float) = offsetY + v * unit
    drawCircle(color, radius = 15f * unit, center = Offset(x(55f), y(51f)))
    drawCircle(color, radius = 11f * unit, center = Offset(x(40f), y(58f)))
    drawCircle(color, radius = 12f * unit, center = Offset(x(68f), y(60f)))
    drawRect(
        color = color,
        topLeft = Offset(x(29f), y(58f)),
        size = Size(51f * unit, 7f * unit),
    )
    drawCircle(color, radius = 7f * unit, center = Offset(x(36f), y(65f)))
    drawCircle(color, radius = 7f * unit, center = Offset(x(73f), y(65f)))
}
