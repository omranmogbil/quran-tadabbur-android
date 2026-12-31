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
    // Calm, serene sage-forest palette inspired by minimalist printed-Mushaf apps
    val EmeraldDark = Color(0xFF3D6940)
    val EmeraldPrimary = Color(0xFF4B7A47)
    val EmeraldLight = Color(0xFFEBF3EB)

    val GoldPrimary = Color(0xFFC9A654)
    val GoldDark = Color(0xFF8C6B28)
    val GoldSoft = Color(0xFFFAF4E4)

    // Curated printed Mushaf colorway accents
    val MadaniSky = Color(0xFF5BA4C9)
    val MadaniSkyDark = Color(0xFF3A7EA2)
    val ClassicGreen = Color(0xFF3D7D44)
    val SoftMauve = Color(0xFF8E5B6F)

    val AhmedGreen = Color(0xFF3E7245)
    val GamalGold = Color(0xFF9C7632)
    val MasariBlue = Color(0xFF376385)

    // Crisp, airy light app surfaces with hairline dividers
    val ParchmentBg = Color(0xFFFAFAFA)
    val ParchmentSurface = Color(0xFFFFFFFF)
    val ParchmentBorder = Color(0xFFE6EAE6)
    val InkDark = Color(0xFF1A1E1B)
    val InkMuted = Color(0xFF6B7370)

    val SepiaBg = Color(0xFFF3E8D3)
    val SepiaSurface = Color(0xFFFAF3E4)
    val SepiaBorder = Color(0xFFDFCCA9)
    val SepiaInk = Color(0xFF2C2115)

    val NightBg = Color(0xFF111613)
    val NightSurface = Color(0xFF18201C)
    val NightSurfaceAlt = Color(0xFF202B25)
    val NightBorder = Color(0xFF2B3A32)
    val NightInk = Color(0xFFECE7DB)
    val NightMuted = Color(0xFF9AA8A0)

    fun parseHex(hex: String, fallback: Color = EmeraldPrimary): Color {
        return runCatching {
            val clean = hex.trim().removePrefix("#")
            Color(android.graphics.Color.parseColor("#$clean"))
        }.getOrElse { fallback }
    }

    fun softTint(accent: Color, isDark: Boolean): Color =
        accent.copy(alpha = if (isDark) 0.18f else 0.08f)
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
    val stoppedAyahBg: Color,
    val isDark: Boolean,
    // Mushaf-page specific serene tokens
    val bannerPrimary: Color = accent,
    val bannerSecondary: Color = accent.copy(alpha = 0.12f),
    val bannerText: Color = ink,
    val ayahRosette: Color = gold,
    val frameStroke: Color = bannerPrimary.copy(alpha = 0.45f),
    val metaInk: Color = mutedInk,
    val chromeBg: Color = if (isDark) TadabburColors.NightSurface else TadabburColors.EmeraldPrimary
)

fun ReadingTheme.toPalette(): ReaderPalette = when (this) {
    // 1. Madani Sky-Blue: crisp pure white/ivory paper, sky-blue Surah cartouche, quiet neutral meta
    ReadingTheme.PARCHMENT -> ReaderPalette(
        background = Color(0xFFFAF9F6),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFF3F6F4),
        border = Color(0xFFE7EBE8),
        ink = Color(0xFF171A18),
        mutedInk = Color(0xFF6B7370),
        accent = TadabburColors.EmeraldPrimary,
        gold = TadabburColors.MadaniSkyDark,
        highlightAyahBg = Color(0xFFEBF5FA),
        stoppedAyahBg = Color(0xFFFCF3DC),
        isDark = false,
        bannerPrimary = TadabburColors.MadaniSky,
        bannerSecondary = Color(0xFFEAF5FA),
        bannerText = Color(0xFF1E4C66),
        ayahRosette = Color(0xFF3E6F88),
        frameStroke = Color(0xFF7CB9D6),
        metaInk = Color(0xFF7C868A),
        chromeBg = TadabburColors.EmeraldPrimary
    )

    // 2. Classic Calm Green: crisp white paper, serene emerald-sage cartouche & matching frame
    ReadingTheme.CLASSIC_GREEN -> ReaderPalette(
        background = Color(0xFFF8FAF8),
        surface = Color(0xFFFFFFFF),
        surfaceVariant = Color(0xFFF1F6F1),
        border = Color(0xFFE2ECE2),
        ink = Color(0xFF161C17),
        mutedInk = Color(0xFF647366),
        accent = TadabburColors.ClassicGreen,
        gold = TadabburColors.ClassicGreen,
        highlightAyahBg = Color(0xFFE9F4EA),
        stoppedAyahBg = Color(0xFFFAF2D9),
        isDark = false,
        bannerPrimary = TadabburColors.ClassicGreen,
        bannerSecondary = Color(0xFFEBF4EC),
        bannerText = Color(0xFF235229),
        ayahRosette = TadabburColors.ClassicGreen,
        frameStroke = Color(0xFF5FA167),
        metaInk = Color(0xFF708273),
        chromeBg = TadabburColors.EmeraldPrimary
    )

    // 3. Soft Mauve / Blush Cream: warm ivory-blush paper, dusty mauve cartouche & rosettes
    ReadingTheme.SOFT_MAUVE -> ReaderPalette(
        background = Color(0xFFFAF5F3),
        surface = Color(0xFFFDFBF9),
        surfaceVariant = Color(0xFFF5ECEF),
        border = Color(0xFFEADCE1),
        ink = Color(0xFF221A1D),
        mutedInk = Color(0xFF7A686F),
        accent = TadabburColors.SoftMauve,
        gold = TadabburColors.SoftMauve,
        highlightAyahBg = Color(0xFFF5E9EE),
        stoppedAyahBg = Color(0xFFFAEFD8),
        isDark = false,
        bannerPrimary = TadabburColors.SoftMauve,
        bannerSecondary = Color(0xFFF6ECF0),
        bannerText = Color(0xFF5D3445),
        ayahRosette = TadabburColors.SoftMauve,
        frameStroke = Color(0xFFB58697),
        metaInk = Color(0xFF8C7780),
        chromeBg = Color(0xFF6E4757)
    )

    // 4. Warm Sepia Parchment: gentle cream paper for long evening sessions
    ReadingTheme.SEPIA -> ReaderPalette(
        background = TadabburColors.SepiaBg,
        surface = TadabburColors.SepiaSurface,
        surfaceVariant = Color(0xFFEDE0C8),
        border = TadabburColors.SepiaBorder,
        ink = TadabburColors.SepiaInk,
        mutedInk = Color(0xFF6E5B45),
        accent = Color(0xFF6A4E23),
        gold = TadabburColors.GoldDark,
        highlightAyahBg = Color(0xFFEBDAB9),
        stoppedAyahBg = Color(0xFFF4DFAF),
        isDark = false,
        bannerPrimary = Color(0xFFB1893C),
        bannerSecondary = Color(0xFFF2E5C7),
        bannerText = Color(0xFF4F3914),
        ayahRosette = Color(0xFF8F6B28),
        frameStroke = Color(0xFFC7A45D),
        metaInk = Color(0xFF7E6A51),
        chromeBg = Color(0xFF5A4528)
    )

    // 5. Calm Night: deep soft charcoal-forest with gentle champagne gold & low glare
    ReadingTheme.NIGHT -> ReaderPalette(
        background = TadabburColors.NightBg,
        surface = TadabburColors.NightSurface,
        surfaceVariant = TadabburColors.NightSurfaceAlt,
        border = TadabburColors.NightBorder,
        ink = TadabburColors.NightInk,
        mutedInk = TadabburColors.NightMuted,
        accent = Color(0xFF7DB57B),
        gold = TadabburColors.GoldPrimary,
        highlightAyahBg = Color(0xFF213429),
        stoppedAyahBg = Color(0xFF332B19),
        isDark = true,
        bannerPrimary = Color(0xFF8FB88C),
        bannerSecondary = Color(0xFF1F2D24),
        bannerText = Color(0xFFE6DEC8),
        ayahRosette = TadabburColors.GoldPrimary,
        frameStroke = Color(0xFF47634D),
        metaInk = Color(0xFF8B9B92),
        chromeBg = Color(0xFF18221C)
    )
}

private val LightColorScheme = lightColorScheme(
    primary = TadabburColors.EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = TadabburColors.EmeraldLight,
    onPrimaryContainer = TadabburColors.EmeraldDark,
    secondary = TadabburColors.GoldDark,
    onSecondary = Color.White,
    secondaryContainer = TadabburColors.GoldSoft,
    onSecondaryContainer = Color(0xFF4D3A10),
    tertiary = TadabburColors.MadaniSkyDark,
    onTertiary = Color.White,
    background = TadabburColors.ParchmentBg,
    onBackground = TadabburColors.InkDark,
    surface = TadabburColors.ParchmentSurface,
    onSurface = TadabburColors.InkDark,
    surfaceVariant = Color(0xFFF3F5F3),
    onSurfaceVariant = TadabburColors.InkMuted,
    outline = TadabburColors.ParchmentBorder
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF7DB57B),
    onPrimary = TadabburColors.NightBg,
    primaryContainer = TadabburColors.NightSurfaceAlt,
    onPrimaryContainer = TadabburColors.NightInk,
    secondary = TadabburColors.GoldPrimary,
    onSecondary = TadabburColors.NightBg,
    secondaryContainer = Color(0xFF243328),
    onSecondaryContainer = Color(0xFFCDE3CC),
    tertiary = Color(0xFF79B4D4),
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
