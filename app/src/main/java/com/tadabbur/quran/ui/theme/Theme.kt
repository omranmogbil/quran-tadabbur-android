package com.tadabbur.quran.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tadabbur.quran.R
import com.tadabbur.quran.model.ReadingTheme
import com.tadabbur.quran.model.ScholarLens

val QuranFontFamily = FontFamily(
    Font(R.font.amiri_quran, FontWeight.Normal)
)

val EditorialFontFamily = FontFamily(
    Font(R.font.amiri_regular, FontWeight.Normal),
    Font(R.font.amiri_bold, FontWeight.Bold)
)

val UiFontFamily = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.Bold)
)

object TadabburColors {
    val EmeraldDark = Color(0xFF0E3B2E)
    val EmeraldPrimary = Color(0xFF165442)
    val EmeraldLight = Color(0xFFE7F2EE)

    val GoldPrimary = Color(0xFFC8A24A)
    val GoldDark = Color(0xFF9A7324)
    val GoldSoft = Color(0xFFFBF3E0)

    val AhmedGreen = Color(0xFF1B6B53)
    val AhmedGreenSoft = Color(0xFFE6F4EF)

    val GamalGold = Color(0xFFA67C2E)
    val GamalGoldSoft = Color(0xFFFAF1DD)

    val MasariBlue = Color(0xFF244E73)
    val MasariBlueSoft = Color(0xFFE7EFF6)

    val ParchmentBg = Color(0xFFFAF6EE)
    val ParchmentSurface = Color(0xFFFFFFFF)
    val ParchmentBorder = Color(0xFFE4D8BE)
    val InkDark = Color(0xFF1B2420)
    val InkMuted = Color(0xFF5D6A64)

    val SepiaBg = Color(0xFFF1E5CE)
    val SepiaSurface = Color(0xFFF9F1E1)
    val SepiaBorder = Color(0xFFD5BE96)
    val SepiaInk = Color(0xFF2E2215)

    val NightBg = Color(0xFF0A1612)
    val NightSurface = Color(0xFF12251F)
    val NightSurfaceAlt = Color(0xFF19332B)
    val NightBorder = Color(0xFF26473C)
    val NightInk = Color(0xFFEDE6D6)
    val NightMuted = Color(0xFF9EB3AA)

    fun lensAccent(lens: ScholarLens): Color = when (lens) {
        ScholarLens.AHMED -> AhmedGreen
        ScholarLens.GAMAL -> GamalGold
        ScholarLens.MASARI -> MasariBlue
    }

    fun lensSoftBg(lens: ScholarLens, isDark: Boolean): Color = if (isDark) {
        when (lens) {
            ScholarLens.AHMED -> Color(0xFF14382C)
            ScholarLens.GAMAL -> Color(0xFF332813)
            ScholarLens.MASARI -> Color(0xFF15293B)
        }
    } else {
        when (lens) {
            ScholarLens.AHMED -> AhmedGreenSoft
            ScholarLens.GAMAL -> GamalGoldSoft
            ScholarLens.MASARI -> MasariBlueSoft
        }
    }

    fun lensAccentById(id: String): Color = lensAccent(ScholarLens.fromId(id))
}

data class ReaderPalette(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val border: Color,
    val ink: Color,
    val mutedInk: Color,
    val accent: Color,
    val gold: Color,
    val highlightAyahBg: Color,
    val isDark: Boolean
)

fun ReadingTheme.toPalette(): ReaderPalette = when (this) {
    ReadingTheme.PARCHMENT -> ReaderPalette(
        background = TadabburColors.ParchmentBg,
        surface = TadabburColors.ParchmentSurface,
        surfaceVariant = Color(0xFFF3ECE0),
        border = TadabburColors.ParchmentBorder,
        ink = TadabburColors.InkDark,
        mutedInk = TadabburColors.InkMuted,
        accent = TadabburColors.EmeraldDark,
        gold = TadabburColors.GoldDark,
        highlightAyahBg = Color(0xFFE7F3EE),
        isDark = false
    )
    ReadingTheme.SEPIA -> ReaderPalette(
        background = TadabburColors.SepiaBg,
        surface = TadabburColors.SepiaSurface,
        surfaceVariant = Color(0xFFE9DABF),
        border = TadabburColors.SepiaBorder,
        ink = TadabburColors.SepiaInk,
        mutedInk = Color(0xFF6B5842),
        accent = Color(0xFF4A371E),
        gold = TadabburColors.GoldDark,
        highlightAyahBg = Color(0xFFE5D2AE),
        isDark = false
    )
    ReadingTheme.NIGHT -> ReaderPalette(
        background = TadabburColors.NightBg,
        surface = TadabburColors.NightSurface,
        surfaceVariant = TadabburColors.NightSurfaceAlt,
        border = TadabburColors.NightBorder,
        ink = TadabburColors.NightInk,
        mutedInk = TadabburColors.NightMuted,
        accent = TadabburColors.GoldPrimary,
        gold = TadabburColors.GoldPrimary,
        highlightAyahBg = Color(0xFF1A3D31),
        isDark = true
    )
}

private val LightColorScheme = lightColorScheme(
    primary = TadabburColors.EmeraldDark,
    onPrimary = Color.White,
    primaryContainer = TadabburColors.EmeraldLight,
    onPrimaryContainer = TadabburColors.EmeraldDark,
    secondary = TadabburColors.GoldDark,
    onSecondary = Color.White,
    secondaryContainer = TadabburColors.GoldSoft,
    onSecondaryContainer = Color(0xFF4B360C),
    tertiary = TadabburColors.MasariBlue,
    onTertiary = Color.White,
    background = TadabburColors.ParchmentBg,
    onBackground = TadabburColors.InkDark,
    surface = TadabburColors.ParchmentSurface,
    onSurface = TadabburColors.InkDark,
    surfaceVariant = Color(0xFFF2EBDD),
    onSurfaceVariant = TadabburColors.InkMuted,
    outline = TadabburColors.ParchmentBorder
)

private val DarkColorScheme = darkColorScheme(
    primary = TadabburColors.GoldPrimary,
    onPrimary = TadabburColors.NightBg,
    primaryContainer = TadabburColors.NightSurfaceAlt,
    onPrimaryContainer = TadabburColors.NightInk,
    secondary = Color(0xFF49A082),
    onSecondary = TadabburColors.NightBg,
    secondaryContainer = Color(0xFF14352A),
    onSecondaryContainer = Color(0xFFBFE6D7),
    tertiary = Color(0xFF6EA0CC),
    background = TadabburColors.NightBg,
    onBackground = TadabburColors.NightInk,
    surface = TadabburColors.NightSurface,
    onSurface = TadabburColors.NightInk,
    surfaceVariant = TadabburColors.NightSurfaceAlt,
    onSurfaceVariant = TadabburColors.NightMuted,
    outline = TadabburColors.NightBorder
)

private val AppTypography = Typography(
    displaySmall = TextStyle(fontFamily = EditorialFontFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontFamily = EditorialFontFamily, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontFamily = EditorialFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp),
    labelMedium = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = UiFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp)
)

@Composable
fun QuranTadabburTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = AppTypography,
        content = content
    )
}
