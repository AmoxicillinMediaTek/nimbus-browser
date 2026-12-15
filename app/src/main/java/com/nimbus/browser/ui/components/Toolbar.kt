package com.nimbus.browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.composables.icons.lucide.Globe
import com.composables.icons.lucide.History
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Menu
import com.composables.icons.lucide.RotateCw
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.X
import com.nimbus.browser.ui.BrowserSuggestion
import com.nimbus.browser.ui.theme.NimbusTheme
import com.nimbus.browser.util.UrlUtils

@Composable
fun BrowserToolbar(
    currentUrl: String,
    isLoading: Boolean,
    secure: Boolean,
    menuOpen: Boolean,
    onHome: () -> Unit,
    onMenuClick: () -> Unit,
    onMenuDismiss: () -> Unit,
    menuContent: @Composable () -> Unit,
    onSubmit: (String) -> Unit,
    onReloadOrStop: () -> Unit,
    suggestions: (String) -> List<BrowserSuggestion>,
    onSuggestion: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NimbusTheme.colors
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val gapPx = with(density) { 6.dp.roundToPx() }

    var field by remember { mutableStateOf(TextFieldValue("")) }
    var focused by remember { mutableStateOf(false) }
    var barWidthPx by remember { mutableStateOf(0) }

    LaunchedEffect(currentUrl, focused) {
        if (!focused && field.text != currentUrl) {
            field = TextFieldValue(currentUrl, TextRange(currentUrl.length))
        }
    }

    val list = remember(field.text, focused) {
        if (focused) suggestions(field.text) else emptyList()
    }

    fun submit() {
        val value = field.text.trim()
        if (value.isEmpty()) return
        field = TextFieldValue(value, TextRange(value.length))
        focused = false
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onSubmit(value)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NimbusIconButton(
            icon = Lucide.House,
            contentDescription = "Home",
            onClick = onHome,
            size = 38.dp,
            iconSize = 20.dp,
            tint = colors.text,
        )
        Spacer(Modifier.width(4.dp))

        Box(Modifier.weight(1f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .onGloballyPositioned { barWidthPx = it.size.width }
                    .background(colors.surfaceAlt, NimbusTheme.shapes.bar)
                    .padding(start = 12.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (field.text.isNotEmpty()) {
                    LucideIcon(
                        icon = if (secure) Lucide.Lock else Lucide.Globe,
                        contentDescription = null,
                        tint = if (secure) colors.success else colors.textTertiary,
                        size = 14.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (field.text.isEmpty()) {
                        NimbusText(
                            text = "Search or type a URL",
                            style = NimbusTheme.type.body,
                            color = colors.textTertiary,
                            maxLines = 1,
                        )
                    }
                    BasicTextField(
                        value = field,
                        onValueChange = { value -> field = value },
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
                            .onFocusChanged { state ->
                                if (state.isFocused && !focused) {
                                    field = field.copy(selection = TextRange(0, field.text.length))
                                }
                                focused = state.isFocused
                            }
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
                if (field.text.isNotEmpty()) {
                    NimbusIconButton(
                        icon = Lucide.X,
                        contentDescription = "Clear address",
                        onClick = { field = TextFieldValue("") },
                        size = 28.dp,
                        iconSize = 12.dp,
                        tint = colors.textSecondary,
                    )
                }
                NimbusIconButton(
                    icon = if (isLoading) Lucide.X else Lucide.RotateCw,
                    contentDescription = if (isLoading) "Stop loading" else "Reload",
                    onClick = onReloadOrStop,
                    size = 28.dp,
                    iconSize = 15.dp,
                    tint = colors.textSecondary,
                )
            }

            if (list.isNotEmpty()) {
                Popup(
                    popupPositionProvider = remember { AnchorMenuPositionProvider(gapPx = gapPx) },
                    onDismissRequest = { focused = false },
                    properties = PopupProperties(focusable = false),
                ) {
                    MenuSurface(width = with(density) { barWidthPx.toDp() }) {
                        list.forEach { suggestion ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clickable {
                                        focused = false
                                        focusManager.clearFocus()
                                        onSubmit(suggestion.url)
                                    }
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                LucideIcon(
                                    icon = if (suggestion.fromBookmarks) Lucide.Star else Lucide.History,
                                    contentDescription = null,
                                    tint = colors.textTertiary,
                                    size = 16.dp,
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    NimbusText(
                                        text = suggestion.title.ifBlank { suggestion.url },
                                        style = NimbusTheme.type.body,
                                        color = colors.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    NimbusText(
                                        text = UrlUtils.displayUrl(suggestion.url),
                                        style = NimbusTheme.type.caption,
                                        color = colors.textTertiary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.width(2.dp))
        Box {
            NimbusIconButton(
                icon = Lucide.Menu,
                contentDescription = "Menu",
                onClick = onMenuClick,
                size = 38.dp,
                iconSize = 20.dp,
                tint = colors.text,
            )
            if (menuOpen) {
                Popup(
                    popupPositionProvider = remember {
                        AnchorMenuPositionProvider(gapPx = gapPx, alignToEnd = true)
                    },
                    onDismissRequest = onMenuDismiss,
                    properties = PopupProperties(focusable = true),
                ) {
                    MenuSurface(width = 300.dp) { menuContent() }
                }
            }
        }
    }
}

/** Thin loading indicator that lives under the toolbar. */
@Composable
fun LoadingBar(progress: Float, modifier: Modifier = Modifier) {
    val colors = NimbusTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(colors.surface),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(2.dp)
                .background(colors.accent),
        )
    }
}
