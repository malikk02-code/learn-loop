package com.learnloop.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp

private val LearnLoopColors = lightColorScheme(
    primary = Color(0xFF903F00),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB45309),
    onPrimaryContainer = Color(0xFFFFF1EB),
    secondary = Color(0xFF006A63),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF99EFE5),
    onSecondaryContainer = Color(0xFF006F67),
    tertiary = Color(0xFF005998),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEEF3FF),
    onTertiaryContainer = Color(0xFF003259),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFFCF9F4),
    onBackground = Color(0xFF1C1C19),
    surface = Color(0xFFFCF9F4),
    onSurface = Color(0xFF1C1C19),
    surfaceVariant = Color(0xFFFADDCE),
    onSurfaceVariant = Color(0xFF564338),
    outline = Color(0xFF897267),
    outlineVariant = Color(0xFFDDC1B3),
    inverseSurface = Color(0xFF31302D),
    inverseOnSurface = Color(0xFFF3F0EB),
    inversePrimary = Color(0xFFFFB68E),
    surfaceDim = Color(0xFFDCDAD5),
    surfaceBright = Color(0xFFFCF9F4),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6F3EE),
    surfaceContainer = Color(0xFFF0EDE9),
    surfaceContainerHigh = Color(0xFFEBE8E3),
    surfaceContainerHighest = Color(0xFFE5E2DD)
)

private val LearnLoopDarkColors = darkColorScheme(
    primary = Color(0xFFFFB68E),
    onPrimary = Color(0xFF532200),
    primaryContainer = Color(0xFFB45309),
    onPrimaryContainer = Color(0xFFFFF1EB),
    secondary = Color(0xFF80D5CB),
    onSecondary = Color(0xFF003733),
    secondaryContainer = Color(0xFF007068),
    onSecondaryContainer = Color(0xFF9AF0E5),
    tertiary = Color(0xFF9FCAFF),
    onTertiary = Color(0xFF003259),
    tertiaryContainer = Color(0xFF0072C0),
    onTertiaryContainer = Color(0xFFEEF3FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF131411),
    onBackground = Color(0xFFE5E2DD),
    surface = Color(0xFF131411),
    onSurface = Color(0xFFE5E2DD),
    surfaceVariant = Color(0xFF564338),
    onSurfaceVariant = Color(0xFFDDC1B3),
    outline = Color(0xFFA48C7F),
    outlineVariant = Color(0xFF564338),
    inverseSurface = Color(0xFFE5E2DD),
    inverseOnSurface = Color(0xFF31302D),
    inversePrimary = Color(0xFF9B4500),
    surfaceDim = Color(0xFF131411),
    surfaceBright = Color(0xFF393936),
    surfaceContainerLowest = Color(0xFF0E0E0C),
    surfaceContainerLow = Color(0xFF1C1C19),
    surfaceContainer = Color(0xFF20201D),
    surfaceContainerHigh = Color(0xFF2A2A27),
    surfaceContainerHighest = Color(0xFF353532)
)

private val LearnLoopAfternoonColors = LearnLoopColors.copy(
    primary = Color(0xFF006A63),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF99EFE5),
    onPrimaryContainer = Color(0xFF006F67),
    secondary = Color(0xFF903F00),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFADDCE),
    onSecondaryContainer = Color(0xFF564338),
    inversePrimary = Color(0xFF80D5CB)
)

private val LearnLoopAfternoonDarkColors = LearnLoopDarkColors.copy(
    primary = Color(0xFF80D5CB),
    onPrimary = Color(0xFF003733),
    primaryContainer = Color(0xFF007068),
    onPrimaryContainer = Color(0xFF9AF0E5),
    secondary = Color(0xFFFFB68E),
    onSecondary = Color(0xFF532200),
    secondaryContainer = Color(0xFF9B4500),
    onSecondaryContainer = Color(0xFFFFF1EB),
    inversePrimary = Color(0xFF006A63)
)

private val LearnLoopNightSessionColors = darkColorScheme(
    primary = Color(0xFFF59E0B),
    onPrimary = Color(0xFF161A22),
    primaryContainer = Color(0xFFFBBF24),
    onPrimaryContainer = Color(0xFF161A22),
    secondary = Color(0xFFA5B4FC),
    onSecondary = Color(0xFF161A22),
    secondaryContainer = Color(0xFF282E4A),
    onSecondaryContainer = Color(0xFFC7D2FE),
    tertiary = Color(0xFF80D5CB),
    onTertiary = Color(0xFF003733),
    tertiaryContainer = Color(0xFF007068),
    onTertiaryContainer = Color(0xFF9AF0E5),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF161A22),
    onBackground = Color(0xFFF4F5F7),
    surface = Color(0xFF161A22),
    onSurface = Color(0xFFF4F5F7),
    surfaceVariant = Color(0xFF282E4A),
    onSurfaceVariant = Color(0xFFA1A9B8),
    outline = Color(0xFF647084),
    outlineVariant = Color(0xFF2E3648),
    inverseSurface = Color(0xFFF4F5F7),
    inverseOnSurface = Color(0xFF202632),
    inversePrimary = Color(0xFFB45309),
    surfaceDim = Color(0xFF161A22),
    surfaceBright = Color(0xFF353D4C),
    surfaceContainerLowest = Color(0xFF202632),
    surfaceContainerLow = Color(0xFF1C222D),
    surfaceContainer = Color(0xFF202632),
    surfaceContainerHigh = Color(0xFF252D3A),
    surfaceContainerHighest = Color(0xFF2E3648)
)

private val LearnLoopTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 38.sp
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp
    )
)

private val LearnLoopShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
internal fun LearnLoopTheme(
    session: String? = null,
    content: @Composable () -> Unit
) {
    val useSystemDarkTheme = isSystemInDarkTheme()
    val colorScheme = when (session) {
        "malam" -> LearnLoopNightSessionColors
        "siang" -> if (useSystemDarkTheme) LearnLoopAfternoonDarkColors else LearnLoopAfternoonColors
        else -> if (useSystemDarkTheme) LearnLoopDarkColors else LearnLoopColors
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = LearnLoopTypography,
        shapes = LearnLoopShapes,
        content = content
    )
}

@Composable
internal fun NotebookCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content
    )
}
