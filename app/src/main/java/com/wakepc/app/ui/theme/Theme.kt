package com.wakepc.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val WakeCyan = Color(0xFF38BDF8)
val WakeCyanDeep = Color(0xFF0284C7)
val WakeEmerald = Color(0xFF34D399)
val WakeEmeraldDark = Color(0xFF059669)
val WakeAmber = Color(0xFFFBBF24)
val WakeAmberDark = Color(0xFFD97706)
val WakeRose = Color(0xFFFB7185)
val WakeRoseDark = Color(0xFFE11D48)

private val DarkColors = darkColorScheme(
    primary = WakeCyan,
    onPrimary = Color(0xFF061523),
    primaryContainer = Color(0xFF0F2D45),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = WakeEmerald,
    onSecondary = Color(0xFF052016),
    secondaryContainer = Color(0xFF0F3528),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = WakeAmber,
    onTertiary = Color(0xFF231802),
    tertiaryContainer = Color(0xFF3B2B07),
    onTertiaryContainer = Color(0xFFFDE68A),
    background = Color(0xFF090E16),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF090E16),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF131C2B),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLow = Color(0xFF101826),
    surfaceContainer = Color(0xFF141E2F),
    surfaceContainerHigh = Color(0xFF1B273B),
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E293B),
    error = WakeRose,
    onError = Color(0xFF2B0711),
    errorContainer = Color(0xFF431220),
    onErrorContainer = Color(0xFFFECDD3)
)

private val LightColors = lightColorScheme(
    primary = WakeCyanDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = WakeEmeraldDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = WakeAmberDark,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = Color(0xFFF3F6FA),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFF3F6FA),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEFF4FA),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = WakeRoseDark,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337)
)

private val WakeTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFamily = FontFamily.SansSerif
    )
)

@Composable
fun WakePCTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = WakeTypography,
        content = content
    )
}
