package com.nimbus.browser.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nimbus.browser.browser.PageError
import com.nimbus.browser.browser.PageErrorKind
import com.nimbus.browser.ui.components.IconKind
import com.nimbus.browser.ui.components.NimbusIcon
import com.nimbus.browser.ui.components.NimbusPrimaryButton
import com.nimbus.browser.ui.components.NimbusText
import com.nimbus.browser.ui.theme.NimbusTheme
import com.nimbus.browser.util.UrlUtils

@Composable
fun ErrorPage(
    error: PageError,
    onRetry: () -> Unit,
    onGoBack: () -> Unit,
) {
    val colors = NimbusTheme.colors
    val isSsl = error.kind == PageErrorKind.Ssl
    val accent = if (isSsl) colors.danger else colors.textSecondary

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(NimbusTheme.shapes.large)
                    .background(colors.surface),
                contentAlignment = Alignment.Center,
            ) {
                NimbusIcon(
                    kind = if (isSsl) IconKind.Lock else IconKind.Warning,
                    tint = accent,
                    modifier = Modifier.size(30.dp),
                    strokeWidth = 1.5.dp,
                )
            }
            Spacer(Modifier.height(20.dp))
            NimbusText(
                text = error.title,
                style = NimbusTheme.type.title,
                color = colors.text,
                textAlign = TextAlign.Center,
            )
            NimbusText(
                text = error.message,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .widthIn(max = 420.dp),
                style = NimbusTheme.type.body,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            if (error.url.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                NimbusText(
                    text = UrlUtils.displayUrl(error.url),
                    modifier = Modifier
                        .clip(NimbusTheme.shapes.pill)
                        .background(colors.surfaceAlt)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .widthIn(max = 420.dp),
                    style = NimbusTheme.type.caption,
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (error.detail.isNotBlank() && error.kind == PageErrorKind.Network) {
                NimbusText(
                    text = error.detail,
                    modifier = Modifier.padding(top = 10.dp),
                    style = NimbusTheme.type.caption,
                    color = colors.textTertiary,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(26.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NimbusPrimaryButton(text = "Go back", onClick = onGoBack, filled = false)
                if (error.canRetry) {
                    NimbusPrimaryButton(text = "Try again", onClick = onRetry)
                }
            }
            Spacer(Modifier.width(1.dp))
        }
    }
}
