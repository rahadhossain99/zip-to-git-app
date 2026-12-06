package com.zip2git.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.zip2git.app.R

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

val MinaBanglaFamily = FontFamily(
    Font(R.font.mina_regular, FontWeight.Normal),
    Font(R.font.mina_regular, FontWeight.Medium),
    Font(R.font.mina_bold, FontWeight.SemiBold),
    Font(R.font.mina_bold, FontWeight.Bold)
)

private val Zip2GitTypography = Typography(
    headlineSmall = TextStyle(fontFamily = MinaBanglaFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 30.sp),
    titleMedium = TextStyle(fontFamily = MinaBanglaFamily, fontWeight = FontWeight.Bold, fontSize = 15.5.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = MinaBanglaFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontFamily = MinaBanglaFamily, fontWeight = FontWeight.Normal, fontSize = 13.5.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontFamily = MinaBanglaFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelMedium = TextStyle(fontFamily = MinaBanglaFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = MinaBanglaFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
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
