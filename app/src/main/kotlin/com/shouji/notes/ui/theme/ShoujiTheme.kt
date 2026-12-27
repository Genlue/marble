package com.shouji.notes.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.shouji.notes.data.ThemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

@Immutable
data class ShoujiColors(
    val isDark: Boolean,
    val canvas: Color,
    val canvasAlt: Color,
    val ink: Color,
    val inkSoft: Color,
    val inkFaint: Color,
    val card: Color,
    val cardSoft: Color,
    val hairline: Color,
    val accent: Color,
    val accentSoft: Color,
    val sage: Color,
    val apricot: Color,
    val sky: Color,
    val lilac: Color,
    val glassTint: Color,
    val glassTintStrong: Color,
    val glassTintSoft: Color,
    val glassInk: Color,
    val glassInkSoft: Color,
    val glassStroke: Color,
    val onAccent: Color,
    val scrim: Color,
    val paper: Color,
    val toastBg: Color,
    val toastInk: Color,
    val inputField: Color,
)

private val LightColors = ShoujiColors(
    isDark = false,
    canvas = Color(0xFFF7F2EB),
    canvasAlt = Color(0xFFEFE7DC),
    ink = Color(0xFF27282C),
    inkSoft = Color(0xFF716B64),
    inkFaint = Color(0xFFA49B91),
    card = Color(0xFFFFFDF9),
    cardSoft = Color(0xFFF4EEE6),
    hairline = Color(0xFFEAE0D4),
    accent = Color(0xFFD26A4D),
    accentSoft = Color(0xFFF7DED2),
    sage = Color(0xFF7C9A84),
    apricot = Color(0xFFF1C5A2),
    sky = Color(0xFFB6CFDB),
    lilac = Color(0xFFD7C6DE),
    glassTint = Color.White.copy(alpha = 0.46f),
    glassTintStrong = Color.White.copy(alpha = 0.68f),
    glassTintSoft = Color.White.copy(alpha = 0.26f),
    glassInk = Color(0xFF25262A),
    glassInkSoft = Color(0xFF6E6860),
    glassStroke = Color.White.copy(alpha = 0.86f),
    onAccent = Color(0xFFFFFCF8),
    scrim = Color(0xFF211A15).copy(alpha = 0.36f),
    paper = Color(0xFFFFFCF6),
    toastBg = Color(0xFF282522).copy(alpha = 0.90f),
    toastInk = Color(0xFFFCF7EF),
    inputField = Color(0xFFFFFEFA).copy(alpha = 0.84f),
)

private val DarkColors = ShoujiColors(
    isDark = true,
    canvas = Color(0xFF171615),
    canvasAlt = Color(0xFF1F1C19),
    ink = Color(0xFFF4EEE5),
    inkSoft = Color(0xFFC0B6A9),
    inkFaint = Color(0xFF8E857B),
    card = Color(0xFF24221F),
    cardSoft = Color(0xFF2E2A26),
    hairline = Color(0xFF3B3630),
    accent = Color(0xFFEE9173),
    accentSoft = Color(0xFF4B2F27),
    sage = Color(0xFF94B19B),
    apricot = Color(0xFFB58362),
    sky = Color(0xFF6D8E9E),
    lilac = Color(0xFF89749A),
    glassTint = Color(0xFF2A2622).copy(alpha = 0.54f),
    glassTintStrong = Color(0xFF322D28).copy(alpha = 0.72f),
    glassTintSoft = Color(0xFF221F1C).copy(alpha = 0.34f),
    glassInk = Color(0xFFF7F0E6),
    glassInkSoft = Color(0xFFC4BBAD),
    glassStroke = Color.White.copy(alpha = 0.20f),
    onAccent = Color(0xFFFFFAF4),
    scrim = Color.Black.copy(alpha = 0.56f),
    paper = Color(0xFF24211E),
    toastBg = Color(0xFFF4EDE3).copy(alpha = 0.92f),
    toastInk = Color(0xFF262320),
    inputField = Color(0xFF26231F).copy(alpha = 0.86f),
)

val LocalShoujiColors = staticCompositionLocalOf { LightColors }

object ShoujiTheme {
    val colors: ShoujiColors
        @Composable get() = LocalShoujiColors.current
}

fun resolveDarkTheme(mode: ThemeMode, systemDark: Boolean): Boolean = when (mode) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun ShoujiTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val dark = resolveDarkTheme(themeMode, systemDark)
    val colors = remember(dark) { if (dark) DarkColors else LightColors }
    val miuixColors = remember(dark) {
        if (dark) {
            darkColorScheme(primary = Color(0xFFEE9173), surface = Color(0xFF171615), background = Color(0xFF171615))
        } else {
            lightColorScheme(primary = Color(0xFFD26A4D), surface = Color(0xFFF7F2EB), background = Color(0xFFF7F2EB))
        }
    }
    CompositionLocalProvider(LocalShoujiColors provides colors) {
        MiuixTheme(colors = miuixColors, content = content)
    }
}

/** Editorial type scale: literary serif titles + calm, highly readable sans body. */
object ShoujiType {
    val display = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 35.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.3).sp,
    )
    val pageTitle = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 27.sp,
        lineHeight = 35.sp,
        letterSpacing = 0.1.sp,
    )
    val artworkTitle = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 25.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.1.sp,
    )
    val artworkTitleLarge = artworkTitle.copy(fontSize = 31.sp, lineHeight = 42.sp)
    val quoteTitle = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 27.sp,
        lineHeight = 39.sp,
        letterSpacing = 0.2.sp,
    )
    val sectionTitle = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 28.sp,
    )
    val body = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.5.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.25.sp,
    )
    val bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.15.sp,
    )
    val label = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
    )
    val caption = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    )
    val micro = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 9.5.sp,
        lineHeight = 13.sp,
        letterSpacing = 1.3.sp,
    )
    val button = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.3.sp,
    )
    val buttonSmall = button.copy(fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.2.sp)
    val numeric = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 42.sp,
        lineHeight = 46.sp,
    )
    val italic = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 19.sp,
        lineHeight = 30.sp,
        letterSpacing = 0.3.sp,
    )
}
