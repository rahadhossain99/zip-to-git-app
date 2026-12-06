package com.zip2git.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.zip2git.app.R

// Exact minimal palette extracted from reference UI
val BgCanvas = Color(0xFFF1F1F1)
val SurfaceWhite = Color(0xFFFFFFFF)
val HeroBlueTop = Color(0xFF5DA7FF)
val HeroBlueBottom = Color(0xFF4B99FF)
val AccentBlue = Color(0xFF0D64D8)
val AccentSoft = Color(0xFFEBF3FF)
val InkDark = Color(0xFF333333)
val InkMuted = Color(0xFF737373)
val BorderHairline = Color(0xFFEAEAEA)
val InputBg = Color(0xFFFAFAFB)
val SuccessGreen = Color(0xFF169C5D)
val SuccessBg = Color(0xFFF2FBF6)
val SuccessBorder = Color(0xFFBFE9D2)
val DangerRed = Color(0xFFD93025)

@OptIn(ExperimentalTextApi::class)
val AnekBanglaFamily = FontFamily(
    Font(
        resId = R.font.anek_bangla,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.anek_bangla,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.anek_bangla,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.anek_bangla,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

private val Zip2GitTypography = Typography(
    headlineSmall = TextStyle(fontFamily = AnekBanglaFamily, fontWeight = FontWeight.SemiBold, fontSize = 23.sp, lineHeight = 30.sp),
    titleMedium = TextStyle(fontFamily = AnekBanglaFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = AnekBanglaFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontFamily = AnekBanglaFamily, fontWeight = FontWeight.Normal, fontSize = 13.5.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontFamily = AnekBanglaFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelMedium = TextStyle(fontFamily = AnekBanglaFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = AnekBanglaFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

private val Zip2GitColors = lightColorScheme(
    primary = AccentBlue,
    onPrimary = Color.White,
    background = BgCanvas,
    onBackground = InkDark,
    surface = SurfaceWhite,
    onSurface = InkDark,
    outline = BorderHairline,
    error = DangerRed
)

@Composable
fun Zip2GitTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Zip2GitColors,
        typography = Zip2GitTypography,
        content = content
    )
}
