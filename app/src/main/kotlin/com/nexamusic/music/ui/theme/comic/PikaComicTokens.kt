package com.nexamusic.music.ui.theme.comic

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexamusic.music.R
import com.nexamusic.music.ui.ios.foundation.IosColors
import com.nexamusic.music.ui.ios.foundation.IosTypography
import com.nexamusic.music.ui.theme.PlusJakartaSansFontFamily

/**
 * Foundational design tokens for **Pika Comic — Universal Edition**.
 * Warm ivory paper primary surfaces, deep black ink outlines/typography,
 * pop-red & midnight-blue comic artwork accents, and halftone print textures.
 */
object PikaComicTokens {
    // Primary paper backgrounds
    val WarmIvory = Color(0xFFFFFDF2)
    val VintagePaper = Color(0xFFF5F0DF)
    val SoftCream = Color(0xFFEEE9D9)

    // Primary ink
    val InkBlack = Color(0xFF171511)
    val DeepBlack = Color(0xFF080807)

    // Comic accent colours
    val PopRed = Color(0xFFE51E2A)
    val DarkCrimson = Color(0xFFA50F24)
    val MidnightBlue = Color(0xFF172B58)
    val ElectricBlue = Color(0xFF263E7C)
    val MutedViolet = Color(0xFF59416D)

    // Secondary tones
    val PaperGrey = Color(0xFFD7D2C6)
    val InkGrey = Color(0xFF777269)
    val MutedBeige = Color(0xFFBEB8A9)

    // Typography families (bundled legally in res/font/)
    val DisplayFont: FontFamily = FontFamily(
        Font(R.font.bbh_bartle_regular, FontWeight.Normal),
        Font(R.font.bbh_bartle_regular, FontWeight.Bold),
        Font(R.font.bbh_bartle_regular, FontWeight.ExtraBold),
        Font(R.font.bbh_bartle_regular, FontWeight.Black),
    )
    val ScriptFont: FontFamily = FontFamily.Cursive
    val BodyFont: FontFamily = PlusJakartaSansFontFamily
}

@Immutable
data class PikaComicPalette(
    val paper: Color = PikaComicTokens.WarmIvory,
    val vintagePaper: Color = PikaComicTokens.VintagePaper,
    val cream: Color = PikaComicTokens.SoftCream,
    val ink: Color = PikaComicTokens.InkBlack,
    val deepInk: Color = PikaComicTokens.DeepBlack,
    val red: Color = PikaComicTokens.PopRed,
    val crimson: Color = PikaComicTokens.DarkCrimson,
    val blue: Color = PikaComicTokens.MidnightBlue,
    val electricBlue: Color = PikaComicTokens.ElectricBlue,
    val violet: Color = PikaComicTokens.MutedViolet,
    val paperGrey: Color = PikaComicTokens.PaperGrey,
    val inkGrey: Color = PikaComicTokens.InkGrey,
    val beige: Color = PikaComicTokens.MutedBeige,
)

/** True everywhere inside the app while **Pika Comic — Universal Edition** is active. */
val LocalPikaComicEnabled = compositionLocalOf { false }

/** Active Pika Comic palette tokens. */
val LocalPikaComicPalette = compositionLocalOf { PikaComicPalette() }

/** Maps all semantic iOS/HIG tokens to the warm ivory paper + deep black ink universe. */
fun comicIosColors(accent: Color = PikaComicTokens.PopRed): IosColors = IosColors(
    isDark = false,
    systemRed = PikaComicTokens.PopRed,
    systemOrange = Color(0xFFD96B27),
    systemYellow = Color(0xFFE6B422),
    systemGreen = Color(0xFF2E7D32),
    systemMint = Color(0xFF2A9D8F),
    systemTeal = Color(0xFF265C7C),
    systemCyan = PikaComicTokens.ElectricBlue,
    systemBlue = PikaComicTokens.MidnightBlue,
    systemIndigo = PikaComicTokens.ElectricBlue,
    systemPurple = PikaComicTokens.MutedViolet,
    systemPink = PikaComicTokens.DarkCrimson,
    systemBrown = Color(0xFF6B5344),
    systemGray = PikaComicTokens.InkGrey,
    systemGray2 = PikaComicTokens.MutedBeige,
    systemGray3 = PikaComicTokens.PaperGrey,
    systemGray4 = Color(0xFFE0DACB),
    systemGray5 = PikaComicTokens.SoftCream,
    systemGray6 = PikaComicTokens.VintagePaper,
    label = PikaComicTokens.InkBlack,
    secondaryLabel = PikaComicTokens.InkGrey,
    tertiaryLabel = PikaComicTokens.MutedBeige,
    quaternaryLabel = PikaComicTokens.PaperGrey,
    placeholderText = PikaComicTokens.InkGrey,
    systemFill = PikaComicTokens.SoftCream,
    secondarySystemFill = PikaComicTokens.PaperGrey,
    tertiarySystemFill = PikaComicTokens.VintagePaper,
    quaternarySystemFill = PikaComicTokens.WarmIvory,
    separator = PikaComicTokens.InkBlack.copy(alpha = 0.22f),
    opaqueSeparator = PikaComicTokens.InkBlack,
    systemBackground = PikaComicTokens.WarmIvory,
    secondarySystemBackground = PikaComicTokens.VintagePaper,
    tertiarySystemBackground = PikaComicTokens.SoftCream,
    systemGroupedBackground = PikaComicTokens.VintagePaper,
    secondarySystemGroupedBackground = PikaComicTokens.WarmIvory,
    tertiarySystemGroupedBackground = PikaComicTokens.SoftCream,
    accent = accent,
)

/** Material 3 color scheme aligned strictly with the warm ivory paper & ink comic system. */
fun comicMaterialColorScheme(accent: Color = PikaComicTokens.PopRed): ColorScheme = lightColorScheme(
    primary = PikaComicTokens.InkBlack,
    onPrimary = PikaComicTokens.WarmIvory,
    primaryContainer = accent,
    onPrimaryContainer = PikaComicTokens.WarmIvory,
    secondary = PikaComicTokens.MidnightBlue,
    onSecondary = PikaComicTokens.WarmIvory,
    secondaryContainer = PikaComicTokens.SoftCream,
    onSecondaryContainer = PikaComicTokens.InkBlack,
    tertiary = PikaComicTokens.MutedViolet,
    onTertiary = PikaComicTokens.WarmIvory,
    background = PikaComicTokens.WarmIvory,
    onBackground = PikaComicTokens.InkBlack,
    surface = PikaComicTokens.WarmIvory,
    onSurface = PikaComicTokens.InkBlack,
    surfaceVariant = PikaComicTokens.VintagePaper,
    onSurfaceVariant = PikaComicTokens.InkGrey,
    surfaceContainerLowest = PikaComicTokens.WarmIvory,
    surfaceContainerLow = PikaComicTokens.VintagePaper,
    surfaceContainer = PikaComicTokens.SoftCream,
    surfaceContainerHigh = PikaComicTokens.PaperGrey,
    surfaceContainerHighest = PikaComicTokens.MutedBeige,
    outline = PikaComicTokens.InkBlack,
    outlineVariant = PikaComicTokens.InkBlack.copy(alpha = 0.35f),
    error = PikaComicTokens.DarkCrimson,
    onError = PikaComicTokens.WarmIvory,
)

/** Editorial comic typography: bold condensed display + cursive script + crisp body. */
fun comicIosTypography(): IosTypography = IosTypography(
    largeTitle = TextStyle(
        fontFamily = PikaComicTokens.DisplayFont,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-0.6).sp,
    ),
    title = TextStyle(
        fontFamily = PikaComicTokens.DisplayFont,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = (-0.4).sp,
    ),
    title2 = TextStyle(
        fontFamily = PikaComicTokens.DisplayFont,
        fontSize = 19.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.2).sp,
    ),
    title3 = TextStyle(
        fontFamily = PikaComicTokens.BodyFont,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.2).sp,
    ),
    headline = TextStyle(
        fontFamily = PikaComicTokens.BodyFont,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Bold,
    ),
    subheadline = TextStyle(
        fontFamily = PikaComicTokens.ScriptFont,
        fontSize = 17.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.SemiBold,
        fontStyle = FontStyle.Italic,
    ),
    body = TextStyle(
        fontFamily = PikaComicTokens.BodyFont,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
    ),
    callout = TextStyle(
        fontFamily = PikaComicTokens.BodyFont,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    footnote = TextStyle(
        fontFamily = PikaComicTokens.BodyFont,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    caption = TextStyle(
        fontFamily = PikaComicTokens.BodyFont,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.4.sp,
    ),
    caption2 = TextStyle(
        fontFamily = PikaComicTokens.BodyFont,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
    ),
)

fun comicMaterialTypography(): Typography {
    val disp = PikaComicTokens.DisplayFont
    val body = PikaComicTokens.BodyFont
    return Typography(
        displayLarge = TextStyle(fontFamily = disp, fontWeight = FontWeight.Black, fontSize = 36.sp, lineHeight = 40.sp, letterSpacing = (-0.8).sp),
        displayMedium = TextStyle(fontFamily = disp, fontWeight = FontWeight.Black, fontSize = 28.sp, lineHeight = 32.sp, letterSpacing = (-0.5).sp),
        displaySmall = TextStyle(fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 26.sp),
        headlineLarge = TextStyle(fontFamily = disp, fontWeight = FontWeight.Black, fontSize = 24.sp, lineHeight = 28.sp),
        headlineMedium = TextStyle(fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, lineHeight = 24.sp),
        headlineSmall = TextStyle(fontFamily = body, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, lineHeight = 22.sp),
        titleLarge = TextStyle(fontFamily = disp, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, lineHeight = 23.sp),
        titleMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 20.sp),
        titleSmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp),
        bodyLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 21.sp),
        bodyMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 19.sp),
        bodySmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
        labelLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = 0.4.sp),
        labelMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp),
        labelSmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Bold, fontSize = 10.sp, lineHeight = 13.sp, letterSpacing = 0.6.sp),
    )
}

/** Crisp, slightly squared comic-panel shapes (replaces generic Material rounded pills). */
val PikaComicShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(14.dp),
)
