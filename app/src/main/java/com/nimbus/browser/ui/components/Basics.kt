package com.nimbus.browser.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.nimbus.browser.ui.theme.NimbusTheme

/** Plain text primitive: BasicText with the Nimbus type scale and palette. */
@Composable
fun NimbusText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = NimbusTheme.type.body,
    color: Color = NimbusTheme.colors.text,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign = TextAlign.Start,
    letterSpacing: TextUnit = TextUnit.Unspecified,
) {
    val merged = style.copy(color = color, textAlign = textAlign)
    BasicText(
        text = text,
        modifier = modifier,
        style = if (letterSpacing == TextUnit.Unspecified) merged else merged.copy(letterSpacing = letterSpacing),
        overflow = overflow,
        maxLines = maxLines,
    )
}

@Composable
fun NimbusIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = NimbusTheme.colors.text,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    enabled: Boolean = true,
    background: Color = Color.Transparent,
    pressedBackground: Color = NimbusTheme.colors.surfaceSunken,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bg by animateColorAsState(
        targetValue = if (pressed && enabled) pressedBackground else background,
        animationSpec = tween(durationMillis = 120),
        label = "iconButtonBackground",
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        LucideIcon(
            icon = icon,
            contentDescription = null,
            tint = if (enabled) tint else tint.copy(alpha = 0.4f),
            size = iconSize,
        )
    }
}

@Composable
fun NimbusDivider(
    modifier: Modifier = Modifier,
    color: Color = NimbusTheme.colors.divider,
    thickness: Dp = 1.dp,
) {
    Box(modifier.fillMaxWidth().height(thickness).background(color))
}

@Composable
fun NimbusSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = NimbusTheme.colors
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.accent else colors.surfaceSunken,
        label = "switchTrack",
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 3.dp,
        label = "switchThumb",
    )
    Box(
        modifier = modifier
            .width(46.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(if (enabled) trackColor else trackColor.copy(alpha = 0.5f))
            .clickable(enabled = enabled) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .shadow(2.dp, CircleShape)
                .background(if (checked) colors.onAccent else colors.surface, CircleShape),
        )
    }
}

@Composable
fun NimbusCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NimbusTheme.colors
    Box(
        modifier = modifier
            .size(22.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (checked) colors.accent else Color.Transparent)
            .border(
                width = 1.5.dp,
                color = if (checked) colors.accent else colors.textTertiary,
                shape = RoundedCornerShape(7.dp),
            )
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            LucideIcon(
                icon = Lucide.Check,
                contentDescription = null,
                tint = colors.onAccent,
                size = 14.dp,
            )
        }
    }
}

/** Slider built on pointerInput so no Material component is needed. */
@Composable
fun NimbusSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
) {
    val colors = NimbusTheme.colors
    val density = LocalDensity.current
    var widthPx by remember { mutableStateOf(1f) }
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val thumbSize = 20.dp
    val thumbPx = with(density) { thumbSize.toPx() }

    fun update(x: Float) {
        val usable = (widthPx - thumbPx).coerceAtLeast(1f)
        val f = ((x - thumbPx / 2f) / usable).coerceIn(0f, 1f)
        onValueChange(valueRange.start + f * span)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .pointerInput(Unit) { detectTapGestures { update(it.x) } }
            .pointerInput(Unit) { detectDragGestures { change, _ -> update(change.position.x) } },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(colors.surfaceSunken),
        )
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .height(5.dp)
                .clip(CircleShape)
                .background(colors.accent),
        )
        Box(
            Modifier
                .offset(x = with(density) { ((widthPx - thumbPx) * fraction).toDp() })
                .size(thumbSize)
                .shadow(3.dp, CircleShape)
                .background(colors.surface, CircleShape)
                .border(2.dp, colors.accent, CircleShape),
        )
    }
}

@Composable
fun NimbusPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    filled: Boolean = true,
    danger: Boolean = false,
) {
    val colors = NimbusTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val base = when {
        danger -> colors.danger
        filled -> colors.accent
        else -> Color.Transparent
    }
    val bg by animateColorAsState(
        targetValue = if (pressed) base.copy(alpha = if (filled || danger) 0.82f else 0.12f) else base,
        label = "buttonBackground",
    )
    val shape = NimbusTheme.shapes.small
    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(shape)
            .background(if (filled || danger) bg else Color.Transparent)
            .then(
                if (!filled && !danger) Modifier.border(BorderStroke(1.dp, colors.divider), shape)
                else Modifier,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        NimbusText(
            text = text,
            style = NimbusTheme.type.label,
            color = when {
                danger -> Color.White
                filled -> colors.onAccent
                else -> colors.text
            },
            maxLines = 1,
        )
    }
}

@Composable
fun NimbusChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val colors = NimbusTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) colors.accentSoft else colors.surfaceAlt,
        label = "chipBackground",
    )
    val fg = if (selected) colors.accent else colors.textSecondary
    Row(
        modifier = modifier
            .height(38.dp)
            .clip(NimbusTheme.shapes.pill)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            LucideIcon(icon = icon, contentDescription = null, tint = fg, size = 15.dp)
        }
        NimbusText(text, style = NimbusTheme.type.label, color = fg, maxLines = 1)
    }
}

@Composable
fun NimbusTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: () -> Unit = {},
    enabled: Boolean = true,
    textStyle: TextStyle = NimbusTheme.type.body,
    onFocusChanged: (Boolean) -> Unit = {},
) {
    val colors = NimbusTheme.colors
    Box(
        modifier = modifier
            .clip(NimbusTheme.shapes.small)
            .background(colors.surfaceAlt)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty() && placeholder.isNotEmpty()) {
            NimbusText(placeholder, style = textStyle, color = colors.textTertiary, maxLines = 1)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            textStyle = textStyle.copy(color = colors.text),
            singleLine = singleLine,
            cursorBrush = SolidColor(colors.accent),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(
                onGo = { onImeAction() },
                onDone = { onImeAction() },
                onSearch = { onImeAction() },
                onSend = { onImeAction() },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { onFocusChanged(it.isFocused) },
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth()) { inner() }
            },
        )
    }
}

@Composable
fun NimbusDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
    actions: @Composable () -> Unit,
) {
    val colors = NimbusTheme.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = true,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(24.dp, NimbusTheme.shapes.large)
                .clip(NimbusTheme.shapes.large)
                .background(colors.surface)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            NimbusText(title, style = NimbusTheme.type.headline, color = colors.text)
            content()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.weight(1f))
                actions()
            }
        }
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    NimbusText(
        text = text.uppercase(),
        modifier = modifier.padding(top = 18.dp, bottom = 8.dp, start = 4.dp),
        style = NimbusTheme.type.overline,
        color = NimbusTheme.colors.textTertiary,
        letterSpacing = 0.9.sp,
    )
}

@Composable
fun SettingToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NimbusTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 4.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            NimbusText(title, style = NimbusTheme.type.bodyStrong, color = colors.text)
            if (subtitle != null) {
                NimbusText(
                    subtitle,
                    modifier = Modifier.padding(top = 2.dp),
                    style = NimbusTheme.type.caption,
                    color = colors.textSecondary,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        NimbusSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun NimbusCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = NimbusTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(NimbusTheme.shapes.medium)
            .background(colors.surface)
            .padding(16.dp),
    ) {
        content()
    }
}
