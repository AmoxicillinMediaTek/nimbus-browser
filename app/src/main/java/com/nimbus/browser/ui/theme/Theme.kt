package com.nimbus.browser.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Nimbus design tokens. Deliberately not based on Material: the browser ships its own palette,
 * type scale and corner radii so every control can be composed from Foundation primitives.
 */
@Immutable
data class NimbusColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val surfaceSunken: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val divider: Color,
    val danger: Color,
    val success: Color,
    val incognito: Color,
    val strip: Color,
    val tabActive: Color,
    val tabInactive: Color,
    val scrim: Color,
    val shadow: Color,
)

val NimbusLightColors = NimbusColors(
    isDark = false,
    background = Color(0xFFF4F5F8),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFEEF0F5),
    surfaceSunken = Color(0xFFE2E6EF),
    accent = Color(0xFF2B6CF6),
    accentSoft = Color(0xFFDDE7FF),
    onAccent = Color(0xFFFFFFFF),
    text = Color(0xFF11141B),
    textSecondary = Color(0xFF596274),
    textTertiary = Color(0xFF8A93A5),
    divider = Color(0xFFE1E5EE),
    danger = Color(0xFFD64545),
    success = Color(0xFF2E9E60),
    incognito = Color(0xFF6A5BD6),
    strip = Color(0xFFDDE2EC),
    tabActive = Color(0xFFFFFFFF),
    tabInactive = Color(0xFFEDF0F6),
    scrim = Color(0x66000000),
    shadow = Color(0x22000000),
)

val NimbusDarkColors = NimbusColors(
    isDark = true,
    background = Color(0xFF0E1014),
    surface = Color(0xFF161A21),
    surfaceAlt = Color(0xFF1E232C),
    surfaceSunken = Color(0xFF272D38),
    accent = Color(0xFF6C9BFF),
    accentSoft = Color(0xFF223255),
    onAccent = Color(0xFF08101F),
    text = Color(0xFFECEEF4),
    textSecondary = Color(0xFF9AA3B5),
    textTertiary = Color(0xFF6D7688),
    divider = Color(0xFF262C36),
    danger = Color(0xFFFF6B6B),
    success = Color(0xFF4CC38A),
    incognito = Color(0xFF9D8CFF),
    strip = Color(0xFF0A0C10),
    tabActive = Color(0xFF161A21),
    tabInactive = Color(0xFF1B2029),
    scrim = Color(0x99000000),
    shadow = Color(0x66000000),
)

@Immutable
data class NimbusTypography(
    val display: TextStyle,
    val title: TextStyle,
    val headline: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    val overline: TextStyle,
)

private val Sans = FontFamily.SansSerif

val NimbusDefaultTypography = NimbusTypography(
    display = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Light,
        fontSize = 52.sp,
        lineHeight = 58.sp,
        letterSpacing = (-1.2).sp,
    ),
    title = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp,
    ),
    headline = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.1).sp,
    ),
    body = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyStrong = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    ),
    label = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
    ),
    caption = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    overline = TextStyle(
        fontFamily = Sans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.9.sp,
    ),
)

@Immutable
data class NimbusShapes(
    val extraSmall: RoundedCornerShape,
    val small: RoundedCornerShape,
    val medium: RoundedCornerShape,
    val large: RoundedCornerShape,
    val tab: RoundedCornerShape,
    val bar: RoundedCornerShape,
    val pill: RoundedCornerShape,
)

val NimbusDefaultShapes = NimbusShapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    tab = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp),
    bar = RoundedCornerShape(14.dp),
    pill = RoundedCornerShape(percent = 50),
)

private val LocalColors = staticCompositionLocalOf { NimbusLightColors }
private val LocalTypography = staticCompositionLocalOf { NimbusDefaultTypography }
private val LocalShapes = staticCompositionLocalOf { NimbusDefaultShapes }

object NimbusTheme {
    val colors: NimbusColors
        @Composable @ReadOnlyComposable get() = LocalColors.current

    val type: NimbusTypography
        @Composable @ReadOnlyComposable get() = LocalTypography.current

    val shapes: NimbusShapes
        @Composable @ReadOnlyComposable get() = LocalShapes.current
}

@Composable
fun NimbusTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) NimbusDarkColors else NimbusLightColors
    CompositionLocalProvider(
        LocalColors provides colors,
        LocalTypography provides NimbusDefaultTypography,
        LocalShapes provides NimbusDefaultShapes,
        content = content,
    )
}
