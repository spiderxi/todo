package com.spiderxi.todo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Primary = Color(0xFF4F5BF0)
val PrimaryDark = Color(0xFF3B47D8)
val Lavender = Color(0xFFF7F6FC)
val CardWhite = Color(0xFFFFFFFF)
val Ink = Color(0xFF1D1E2C)
val Muted = Color(0xFF8B8CA3)
val Hairline = Color(0xFFECEBF4)
val SoftBlue = Color(0xFFECEEFF)
val SoftPink = Color(0xFFF7ECEC)
val Mint = Color(0xFF1FA47A)
val Danger = Color(0xFFE25C5C)
val Amber = Color(0xFFF0A33A)

private val LightColors = lightColorScheme(
    primary = Primary,
    onPrimary = Color.White,
    primaryContainer = SoftBlue,
    onPrimaryContainer = Primary,
    secondary = Color(0xFF6C6F93),
    onSecondary = Color.White,
    background = Lavender,
    onBackground = Ink,
    surface = CardWhite,
    onSurface = Ink,
    surfaceVariant = Color(0xFFF1F0FA),
    onSurfaceVariant = Muted,
    outline = Color(0xFFD7D6E6),
    error = Danger,
    onError = Color.White,
)

private val TodoTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 28.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.SemiBold,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium,
    ),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 10.sp),
)

@Composable
fun TodoTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = TodoTypography,
        content = content,
    )
}

