package com.venom.shahid.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val VenomEmerald = Color(0xFF00E5A3)
val VenomCyan = Color(0xFF00D2FF)
val VenomViolet = Color(0xFF7C4DFF)
val VenomObsidian = Color(0xFF080B12)
val VenomSurface = Color(0xFF111622)
val VenomSurfaceVariant = Color(0xFF1A2233)
val VenomDanger = Color(0xFFFF4D6A)
val VenomAmber = Color(0xFFFFB74D)

val VenomGradient = Brush.linearGradient(listOf(VenomEmerald, VenomCyan))
val VenomAccentGradient = Brush.linearGradient(listOf(VenomCyan, VenomViolet))

private val DarkColors = darkColorScheme(
    primary = VenomEmerald,
    onPrimary = Color(0xFF002016),
    primaryContainer = Color(0xFF003827),
    onPrimaryContainer = Color(0xFF76FFD0),
    secondary = VenomCyan,
    onSecondary = Color(0xFF001F28),
    secondaryContainer = Color(0xFF003647),
    onSecondaryContainer = Color(0xFFAEEBFF),
    tertiary = VenomViolet,
    onTertiary = Color.White,
    background = VenomObsidian,
    onBackground = Color(0xFFEAF0FA),
    surface = VenomSurface,
    onSurface = Color(0xFFEAF0FA),
    surfaceVariant = VenomSurfaceVariant,
    onSurfaceVariant = Color(0xFFA2B0C8),
    error = VenomDanger,
    onError = Color.White,
    outline = Color(0xFF2B364D)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF008B63),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8F7E6),
    onPrimaryContainer = Color(0xFF00281B),
    secondary = Color(0xFF007B9A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC9F0FF),
    onSecondaryContainer = Color(0xFF002430),
    tertiary = Color(0xFF5B35D5),
    onTertiary = Color.White,
    background = Color(0xFFF4F7FB),
    onBackground = Color(0xFF0F1726),
    surface = Color.White,
    onSurface = Color(0xFF0F1726),
    surfaceVariant = Color(0xFFE6ECF5),
    onSurfaceVariant = Color(0xFF475569),
    error = Color(0xFFD32F2F),
    onError = Color.White,
    outline = Color(0xFFCBD5E1)
)

val VenomTypography = Typography(
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun VenomTheme(
    themeMode: String = "DARK",
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        "LIGHT" -> false
        "SYSTEM" -> isSystemInDarkTheme()
        else -> true
    }
    MaterialTheme(
        colorScheme = if (useDark) DarkColors else LightColors,
        typography = VenomTypography,
        content = content
    )
}
