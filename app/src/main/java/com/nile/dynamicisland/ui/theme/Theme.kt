package com.nile.dynamicisland.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.nile.dynamicisland.R

val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold)
)

object IslandColors {
    val PureBlack = Color(0xFF000000)
    val SurfaceCard = Color(0xFF0F1014)
    val SurfaceElevated = Color(0xFF171921)
    val BorderSubtle = Color(0x18FFFFFF)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)
    val AccentGreen = Color(0xFF34D399)
    val AccentCyan = Color(0xFF22D3EE)
    val AccentBlue = Color(0xFF60A5FA)
    val AccentOrange = Color(0xFFFB923C)
    val AccentRed = Color(0xFFEF4444)
    val AccentPurple = Color(0xFFA78BFA)
}

private val DarkScheme = darkColorScheme(
    primary = IslandColors.AccentCyan,
    onPrimary = Color.Black,
    secondary = IslandColors.AccentGreen,
    onSecondary = Color.Black,
    background = IslandColors.PureBlack,
    onBackground = IslandColors.TextPrimary,
    surface = IslandColors.SurfaceCard,
    onSurface = IslandColors.TextPrimary,
    surfaceVariant = IslandColors.SurfaceElevated,
    onSurfaceVariant = IslandColors.TextSecondary,
    outline = IslandColors.BorderSubtle
)

val IslandTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        color = IslandColors.TextPrimary
    ),
    titleLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        color = IslandColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        color = IslandColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = IslandColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        color = IslandColors.TextPrimary
    ),
    labelSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        color = IslandColors.TextSecondary
    )
)

@Composable
fun DynamicIslandTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkScheme,
        typography = IslandTypography,
        content = content
    )
}
