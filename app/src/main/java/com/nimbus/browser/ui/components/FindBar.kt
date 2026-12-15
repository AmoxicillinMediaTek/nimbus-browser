package com.nimbus.browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronUp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.X
import com.nimbus.browser.ui.theme.NimbusTheme

@Composable
fun FindBar(
    query: String,
    resultText: String,
    onQueryChange: (String) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = NimbusTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NimbusTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = "Find in page",
            modifier = Modifier.weight(1f),
            imeAction = ImeAction.Search,
            onImeAction = onNext,
            textStyle = NimbusTheme.type.body,
        )
        NimbusText(
            text = resultText,
            modifier = Modifier.padding(horizontal = 8.dp),
            style = NimbusTheme.type.caption,
            color = colors.textSecondary,
            maxLines = 1,
        )
        NimbusIconButton(
            icon = Lucide.ChevronUp,
            contentDescription = "Previous match",
            onClick = onPrevious,
            size = 32.dp,
            iconSize = 16.dp,
            tint = colors.textSecondary,
        )
        NimbusIconButton(
            icon = Lucide.ChevronDown,
            contentDescription = "Next match",
            onClick = onNext,
            size = 32.dp,
            iconSize = 16.dp,
            tint = colors.textSecondary,
        )
        Spacer(Modifier.width(2.dp))
        NimbusIconButton(
            icon = Lucide.X,
            contentDescription = "Close find bar",
            onClick = onClose,
            size = 32.dp,
            iconSize = 14.dp,
            tint = colors.textSecondary,
        )
    }
}
