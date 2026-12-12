package com.example.hridoys_toolbox.core

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AppColors {
    val Bg = Color(0xFF05070D)
    val NavBg = Color(0xFF0B0F1C)
    val SurfaceElevated = Color(0xFF111827)
    val SurfaceGlass = Color(0x0FFFFFFF)
    val Primary = Color(0xFF7C8CFF)
    val Secondary = Color(0xFFB388FF)
    val AccentCyan = Color(0xFF38E1FF)
    val AccentPink = Color(0xFFFF7AC6)
    val TextPrimary = Color(0xFFF7F8FF)
    val TextSecondary = Color(0xFFC6CBDD)
    val TextMuted = Color(0xFF8B93A9)
    val GlassBorder = Color(0x1FFFFFFF)
    val FieldFill = Color(0x0DFFFFFF)
    val Star = Color(0xFFFFD166)
    val Error = Color(0xFFFF7A7A)
    val Success = Color(0xFF4ADE80)

    val BrandGradient = Brush.linearGradient(
        listOf(Color(0xFF5B7CFF), Color(0xFF9D6BFF), Color(0xFFFF7AC6)),
    )
    val CyanGradient = Brush.linearGradient(
        listOf(Color(0xFF22D3EE), Color(0xFF5B7CFF)),
    )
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
    headlineLarge = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 40.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 26.sp),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 23.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.2.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp),
)

@Composable
fun ToolboxTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, typography = AppTypography, content = content)
}

/** Deep-space background with soft aurora glows behind every screen. */
@Composable
fun AppBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxSize()
            .background(AppColors.Bg)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF2A2E6E).copy(alpha = 0.55f), Color.Transparent),
                    center = Offset(120f, 0f),
                    radius = 900f,
                )
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF4A1E5C).copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(1100f, 500f),
                    radius = 1000f,
                )
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0B3B4D).copy(alpha = 0.40f), Color.Transparent),
                    center = Offset(200f, 1900f),
                    radius = 1100f,
                )
            )
    ) {
        content()
    }
}
