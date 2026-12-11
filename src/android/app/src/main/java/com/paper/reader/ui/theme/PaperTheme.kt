package com.paper.reader.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.paper.reader.data.PaperTone
import com.paper.reader.data.ReaderTypeface

@Immutable
data class PaperColors(
    val surface: Color,
    val surfaceLowest: Color,
    val surfaceLow: Color,
    val surfaceContainer: Color,
    val surfaceHigh: Color,
    val primary: Color,
    val onPrimary: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color,
    val isDark: Boolean
)

val PaperCreamColors = PaperColors(
    surface = Color(0xFFF4F0E6),
    surfaceLowest = Color(0xFFFAF8F2),
    surfaceLow = Color(0xFFEFECE4),
    surfaceContainer = Color(0xFFE8E4DA),
    surfaceHigh = Color(0xFFDFDBD0),
    primary = Color(0xFF1A1A1A),
    onPrimary = Color(0xFFF4F0E6),
    onSurface = Color(0xFF1A1A1A),
    onSurfaceVariant = Color(0xFF5A5854),
    outline = Color(0xFF1A1A1A),
    outlineVariant = Color(0xFF8C877D), // >= 3.14:1 contrast on #F4F0E6 (WCAG AA UI border)
    isDark = false
)

val PaperGreyColors = PaperColors(
    surface = Color(0xFFE5E2E1),
    surfaceLowest = Color(0xFFECEAE8),
    surfaceLow = Color(0xFFDCD9D8),
    surfaceContainer = Color(0xFFD5D2D0),
    surfaceHigh = Color(0xFFCCC9C7),
    primary = Color(0xFF1A1A1A),
    onPrimary = Color(0xFFE5E2E1),
    onSurface = Color(0xFF1A1A1A),
    onSurfaceVariant = Color(0xFF545250),
    outline = Color(0xFF1A1A1A),
    outlineVariant = Color(0xFF827F7D), // >= 3.09:1 contrast on #E5E2E1 (WCAG AA UI border)
    isDark = false
)

val PaperNightColors = PaperColors(
    surface = Color(0xFF1A1A1A),
    surfaceLowest = Color(0xFF141414),
    surfaceLow = Color(0xFF222220),
    surfaceContainer = Color(0xFF2C2C2A),
    surfaceHigh = Color(0xFF363634),
    primary = Color(0xFFF4F0E6),
    onPrimary = Color(0xFF1A1A1A),
    onSurface = Color(0xFFF4F0E6),
    onSurfaceVariant = Color(0xFFB8B4AA),
    outline = Color(0xFFF4F0E6),
    outlineVariant = Color(0xFF6E6C66), // >= 3.32:1 contrast on #1A1A1A (WCAG AA UI border)
    isDark = true
)

val LocalPaperColors = staticCompositionLocalOf { PaperCreamColors }

object PaperType {
    val displayLgMobile = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.25).sp,
        fontWeight = FontWeight.Normal
    )
    val editorialHero = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.4).sp,
        fontWeight = FontWeight.Normal
    )
    val lockClock = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = 64.sp,
        lineHeight = 68.sp,
        letterSpacing = (-1.5).sp,
        fontWeight = FontWeight.Light
    )
    val editorialTitle = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.Normal
    )
    val microUppercase = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.2.sp,
        fontWeight = FontWeight.Medium
    )
    val headlineLgMobile = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.2).sp,
        fontWeight = FontWeight.Medium
    )
    val headlineSm = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Medium
    )
    val titleMd = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Bold
    )
    val bodyMd = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    )
    val labelLg = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
        fontWeight = FontWeight.Bold
    )
    val labelMd = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
        fontWeight = FontWeight.Normal
    )
    val metricMono = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal
    )

    fun proseFontFamily(typeface: ReaderTypeface): FontFamily = when (typeface) {
        ReaderTypeface.SERIF -> FontFamily.Serif
        ReaderTypeface.SANS -> FontFamily.SansSerif
        ReaderTypeface.MONO -> FontFamily.Monospace
    }
}

fun colorsForTone(tone: PaperTone): PaperColors = when (tone) {
    PaperTone.CREAM -> PaperCreamColors
    PaperTone.GREY -> PaperGreyColors
    PaperTone.NIGHT_INK -> PaperNightColors
}

@Composable
fun PaperTheme(
    tone: PaperTone = PaperTone.CREAM,
    content: @Composable () -> Unit
) {
    val palette = colorsForTone(tone)
    val m3Scheme = lightColorScheme(
        primary = palette.primary,
        onPrimary = palette.onPrimary,
        background = palette.surface,
        onBackground = palette.onSurface,
        surface = palette.surface,
        onSurface = palette.onSurface,
        surfaceVariant = palette.surfaceLow,
        onSurfaceVariant = palette.onSurfaceVariant,
        outline = palette.outline,
        outlineVariant = palette.outlineVariant
    )

    CompositionLocalProvider(LocalPaperColors provides palette) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = Typography(
                headlineMedium = PaperType.headlineLgMobile,
                titleMedium = PaperType.titleMd,
                bodyMedium = PaperType.bodyMd,
                labelLarge = PaperType.labelLg,
                labelMedium = PaperType.labelMd
            ),
            content = content
        )
    }
}
