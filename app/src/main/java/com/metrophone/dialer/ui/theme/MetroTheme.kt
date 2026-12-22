package com.metrophone.dialer.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.metrophone.dialer.model.AppLanguage
import com.metrophone.dialer.model.MetroAccent

@Immutable
data class MetroPalette(
    val accent: Color,
    val accentDark: Color,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val appBar: Color,
    val onBackground: Color,
    val onBackgroundMuted: Color,
    val onBackgroundSubtle: Color,
    val hairline: Color,
    val tileSurface: Color,
    val isDark: Boolean
) {
    companion object {
        val Danger = Color(0xFFA20025)
        val Answer = Color(0xFF008A00)
        val Missed = Color(0xFFE51400)
        val Incoming = Color(0xFF60A917)
        val Outgoing = Color(0xFF1BA1E2)
    }
}

val LocalMetroPalette = staticCompositionLocalOf {
    MetroPalette(
        accent = MetroAccent.CYAN.color,
        accentDark = MetroAccent.CYAN.color.copy(alpha = 0.72f),
        background = Color.Black,
        surface = Color(0xFF111111),
        surfaceElevated = Color(0xFF1F1F1F),
        appBar = Color(0xFF141414),
        onBackground = Color.White,
        onBackgroundMuted = Color.White.copy(alpha = 0.65f),
        onBackgroundSubtle = Color.White.copy(alpha = 0.34f),
        hairline = Color.White.copy(alpha = 0.22f),
        tileSurface = Color(0xFF1D1D1D),
        isDark = true
    )
}

@Immutable
object MetroTypography {
    private val Family = FontFamily.SansSerif

    val AppLabel = TextStyle(
        fontFamily = Family,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        letterSpacing = 0.8.sp
    )

    val PivotTitle = TextStyle(
        fontFamily = Family,
        fontWeight = FontWeight.Light,
        fontSize = 44.sp,
        lineHeight = 52.sp
    )

    val PageTitle = TextStyle(
        fontFamily = Family,
        fontWeight = FontWeight.Light,
        fontSize = 38.sp,
        lineHeight = 46.sp
    )

    val CallerHero = TextStyle(
        fontFamily = Family,
        fontWeight = FontWeight.Light,
        fontSize = 36.sp,
        lineHeight = 44.sp
    )

    val DialNumber = TextStyle(
        fontFamily = Family,
        fontWeight = FontWeight.Light,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = 1.sp
    )

    val KeypadDigit = TextStyle(
        fontFamily = Family,
        fontWeight = FontWeight.Light,
        fontSize = 34.sp,
        lineHeight = 36.sp
    )

    val KeypadLetters = TextStyle(
        fontFamily = Family,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp
    )

    val ItemTitle = TextStyle(
        fontFamily = Family,
        fontWeight = FontWeight.Normal,
        fontSize = 20.sp,
        lineHeight = 26.sp
    )

    val ItemSubtitle = TextStyle(
        fontFamily = Family,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 18.sp
    )

    val TileLabel = TextStyle(
        fontFamily = Family,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 18.sp
    )

    val SectionHeader = TextStyle(
        fontFamily = Family,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    )

    val ButtonText = TextStyle(
        fontFamily = Family,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 20.sp
    )
}

@Composable
fun MetroPhoneTheme(
    accent: MetroAccent,
    darkTheme: Boolean,
    language: AppLanguage,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) {
        MetroPalette(
            accent = accent.color,
            accentDark = accent.color.copy(alpha = 0.72f),
            background = Color.Black,
            surface = Color(0xFF111111),
            surfaceElevated = Color(0xFF1F1F1F),
            appBar = Color(0xFF171717),
            onBackground = Color.White,
            onBackgroundMuted = Color.White.copy(alpha = 0.66f),
            onBackgroundSubtle = Color.White.copy(alpha = 0.34f),
            hairline = Color.White.copy(alpha = 0.24f),
            tileSurface = Color(0xFF1E1E1E),
            isDark = true
        )
    } else {
        MetroPalette(
            accent = accent.color,
            accentDark = accent.color.copy(alpha = 0.80f),
            background = Color.White,
            surface = Color(0xFFF2F2F2),
            surfaceElevated = Color(0xFFE5E5E5),
            appBar = Color(0xFFDDDDDD),
            onBackground = Color.Black,
            onBackgroundMuted = Color.Black.copy(alpha = 0.64f),
            onBackgroundSubtle = Color.Black.copy(alpha = 0.32f),
            hairline = Color.Black.copy(alpha = 0.20f),
            tileSurface = Color(0xFFE6E6E6),
            isDark = false
        )
    }

    val strings = if (language == AppLanguage.ARABIC) ArabicStrings else EnglishStrings
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalMetroPalette provides palette,
        LocalMetroStrings provides strings,
        LocalLayoutDirection provides layoutDirection,
        content = content
    )
}

object MetroTheme {
    val palette: MetroPalette
        @Composable get() = LocalMetroPalette.current

    val strings: MetroStrings
        @Composable get() = LocalMetroStrings.current
}
