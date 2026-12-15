package com.nimbus.browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.X
import com.nimbus.browser.ui.theme.NimbusTheme

@Composable
fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = NimbusTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NimbusIconButton(
            icon = Lucide.ArrowLeft,
            contentDescription = "Back",
            onClick = onBack,
            size = 40.dp,
            iconSize = 20.dp,
        )
        NimbusText(
            text = title,
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp),
            style = NimbusTheme.type.title,
            color = colors.text,
            maxLines = 1,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            content = actions,
        )
    }
}

@Composable
fun SearchInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSubmit: () -> Unit = {},
) {
    val colors = NimbusTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(NimbusTheme.shapes.small)
            .background(colors.surfaceAlt)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(icon = Lucide.Search, contentDescription = null, tint = colors.textTertiary, size = 15.dp)
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) {
                NimbusText(
                    text = placeholder,
                    modifier = Modifier.padding(vertical = 11.dp),
                    style = NimbusTheme.type.body,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = NimbusTheme.type.body.copy(color = colors.text),
                cursorBrush = SolidColor(colors.accent),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Search,
                ),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                decorationBox = { inner -> Box(Modifier.fillMaxWidth()) { inner() } },
            )
        }
        if (value.isNotEmpty()) {
            NimbusIconButton(
                icon = Lucide.X,
                contentDescription = "Clear search",
                onClick = { onValueChange("") },
                size = 26.dp,
                iconSize = 11.dp,
                tint = colors.textSecondary,
            )
        }
    }
}

@Composable
fun LetterBadge(
    text: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    background: Color = NimbusTheme.colors.accentSoft,
    contentColor: Color = NimbusTheme.colors.accent,
    shape: RoundedCornerShape = NimbusTheme.shapes.small,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        NimbusText(
            text = text.trim().take(1).uppercase().ifBlank { "?" },
            style = NimbusTheme.type.label,
            color = contentColor,
            maxLines = 1,
        )
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
) {
    val colors = NimbusTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LucideIcon(icon = icon, contentDescription = null, tint = colors.textTertiary, size = 42.dp)
        NimbusText(
            text = title,
            modifier = Modifier.padding(top = 14.dp),
            style = NimbusTheme.type.headline,
            color = colors.text,
            textAlign = TextAlign.Center,
        )
        NimbusText(
            text = message,
            modifier = Modifier.padding(top = 6.dp),
            style = NimbusTheme.type.body,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun SettingNavRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    val colors = NimbusTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(NimbusTheme.shapes.small)
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            LucideIcon(icon = icon, contentDescription = null, tint = colors.textSecondary, size = 18.dp)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            NimbusText(title, style = NimbusTheme.type.bodyStrong, color = colors.text)
            if (subtitle != null) {
                NimbusText(subtitle, style = NimbusTheme.type.caption, color = colors.textSecondary)
            }
        }
        LucideIcon(icon = Lucide.ChevronRight, contentDescription = null, tint = colors.textTertiary, size = 16.dp)
    }
}
