package com.amjad.ai.core.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object AmjadColors {
    val DeepBlack = Color(0xFF06040A)
    val Obsidian = Color(0xFF0E0A16)
    val DarkPurpleSurface = Color(0xFF171026)
    val GlassSurface = Color(0x991C1330)
    val GlassBorder = Color(0x44C084FC)
    val GlassHighlight = Color(0x28FFFFFF)
    val NeonPurple = Color(0xFFA855F7)
    val ElectricViolet = Color(0xFF7C3AED)
    val SoftLilac = Color(0xFFD8B4FE)
    val CyanAccent = Color(0xFF38BDF8)
    val SuccessGreen = Color(0xFF22C55E)
    val WarningAmber = Color(0xFFF59E0B)
    val DangerRed = Color(0xFFEF4444)
    val TextPrimary = Color(0xFFF5F3FF)
    val TextSecondary = Color(0xFFB8A9D4)
}

private val AmjadColorScheme = darkColorScheme(
    primary = AmjadColors.NeonPurple,
    onPrimary = Color.White,
    primaryContainer = AmjadColors.ElectricViolet,
    onPrimaryContainer = AmjadColors.TextPrimary,
    secondary = AmjadColors.SoftLilac,
    onSecondary = AmjadColors.DeepBlack,
    background = AmjadColors.DeepBlack,
    onBackground = AmjadColors.TextPrimary,
    surface = AmjadColors.Obsidian,
    onSurface = AmjadColors.TextPrimary,
    surfaceVariant = AmjadColors.DarkPurpleSurface,
    onSurfaceVariant = AmjadColors.TextSecondary,
    error = AmjadColors.DangerRed,
    onError = Color.White,
    outline = AmjadColors.GlassBorder
)

val AmjadTypography = Typography(
    displaySmall = TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, color = AmjadColors.TextPrimary),
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = AmjadColors.TextPrimary),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = AmjadColors.TextPrimary),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium, color = AmjadColors.TextPrimary),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp, color = AmjadColors.TextPrimary),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal, lineHeight = 19.sp, color = AmjadColors.TextSecondary),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AmjadColors.TextPrimary),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, color = AmjadColors.TextSecondary)
)

val AmjadShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun AmjadTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AmjadColorScheme,
        typography = AmjadTypography,
        shapes = AmjadShapes,
        content = content
    )
}
