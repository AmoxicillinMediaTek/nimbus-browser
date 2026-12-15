package com.nimbus.browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupPositionProvider
import com.nimbus.browser.ui.theme.NimbusTheme

/**
 * Anchors a popup to the composable that declares it. Used for the tab long-press menu, the
 * hamburger panel and the search suggestions.
 */
class AnchorMenuPositionProvider(
    private val gapPx: Int = 0,
    private val alignToEnd: Boolean = false,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x = if (alignToEnd) anchorBounds.right - popupContentSize.width else anchorBounds.left
        val below = anchorBounds.bottom + gapPx
        val above = anchorBounds.top - popupContentSize.height - gapPx
        val y = if (below + popupContentSize.height <= windowSize.height) below else above
        return IntOffset(
            x.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0)),
            y.coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0)),
        )
    }
}

@Composable
fun MenuSurface(
    modifier: Modifier = Modifier,
    width: Dp? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = NimbusTheme.colors
    val shape = NimbusTheme.shapes.medium
    Column(
        modifier = modifier
            .then(if (width != null) Modifier.width(width) else Modifier)
            .shadow(18.dp, shape)
            .clip(shape)
            .background(colors.surface)
            .padding(vertical = 6.dp),
        content = content,
    )
}

@Composable
fun MenuRow(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = NimbusTheme.colors.text,
    iconTint: Color = NimbusTheme.colors.textSecondary,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = NimbusTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .height(44.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LucideIcon(icon = icon, contentDescription = null, tint = iconTint, size = 18.dp)
        Spacer(Modifier.width(14.dp))
        NimbusText(
            text = label,
            modifier = Modifier.weight(1f),
            style = NimbusTheme.type.bodyStrong,
            color = tint,
            maxLines = 1,
        )
        trailing?.invoke()
    }
}

@Composable
fun MenuIconAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NimbusTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        NimbusIconButton(
            icon = icon,
            contentDescription = label,
            onClick = onClick,
            size = 40.dp,
            iconSize = 20.dp,
            background = colors.surfaceAlt,
            tint = colors.text,
        )
        NimbusText(
            text = label,
            modifier = Modifier.padding(top = 4.dp),
            style = NimbusTheme.type.caption,
            color = colors.textSecondary,
            maxLines = 1,
        )
    }
}

@Composable
fun RoundIcon(
    icon: ImageVector,
    tint: Color,
    size: Dp = 32.dp,
    background: Color = Color.Transparent,
    iconSize: Dp = 18.dp,
) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.size(size).clip(CircleShape).background(background),
        contentAlignment = Alignment.Center,
    ) {
        LucideIcon(icon = icon, contentDescription = null, tint = tint, size = iconSize)
    }
}
