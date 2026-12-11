package com.example.hridoys_toolbox.core

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AppColors {
    val Bg = Color(0xFF090D16)
    val NavBg = Color(0xFF0F1422)
    val SurfaceElevated = Color(0xFF151C2E)
    val Primary = Color(0xFF6C8CFF)
    val Secondary = Color(0xFFB38CFF)
    val TextPrimary = Color(0xFFF4F6FB)
    val TextSecondary = Color(0xFFC3C7D4)
    val TextMuted = Color(0xFF8E95A8)
    val GlassBorder = Color(0x29FFFFFF)
    val FieldFill = Color(0x0FFFFFFF)
    val Star = Color(0xFFFFD166)
    val Error = Color(0xFFFF7A7A)
    val Success = Color(0xFF4ADE80)
}

private val Scheme = darkColorScheme(
    primary = AppColors.Primary,
    onPrimary = Color.White,
    secondary = AppColors.Secondary,
    background = AppColors.Bg,
    onBackground = AppColors.TextPrimary,
    surface = AppColors.SurfaceElevated,
    onSurface = AppColors.TextPrimary,
    surfaceVariant = AppColors.NavBg,
    onSurfaceVariant = AppColors.TextSecondary,
    outline = AppColors.GlassBorder,
    error = AppColors.Error,
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 26.sp),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
)

@Composable
fun ToolboxTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = AppTypography, content = content)
}
