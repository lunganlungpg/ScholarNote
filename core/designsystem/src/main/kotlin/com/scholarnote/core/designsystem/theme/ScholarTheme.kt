package com.scholarnote.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp
import com.scholarnote.core.model.AccentPreset
import com.scholarnote.core.model.ThemeMode

@Immutable
data class ScholarExtendedColors(
    val deskBackground: Color,
    val paperSurface: Color,
    val paperElevated: Color,
    val paperBorder: Color,
    val mutedInk: Color,
    val inkPrimary: Color,
    val subtleHighlight: Color,
    val isDarkSurface: Boolean
)

val LocalScholarColors = staticCompositionLocalOf {
    ScholarExtendedColors(
        deskBackground = Color(0xFFF6F7FA),
        paperSurface = Color(0xFFFFFFFF),
        paperElevated = Color(0xFFFDFDFE),
        paperBorder = Color(0xFFE3E7EE),
        mutedInk = Color(0xFF5D6675),
        inkPrimary = Color(0xFF151922),
        subtleHighlight = Color(0xFFEEF2F7),
        isDarkSurface = false
    )
}

val ScholarShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val ScholarTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun ScholarNoteTheme(
    themeMode: ThemeMode,
    accentPreset: AccentPreset,
    systemIsDark: Boolean,
    content: @Composable () -> Unit
) {
    val effectiveMode = when (themeMode) {
        ThemeMode.SYSTEM -> if (systemIsDark) ThemeMode.DARK else ThemeMode.LIGHT
        else -> themeMode
    }

    val accent = Color(accentPreset.primaryArgb)
    val accentSecondary = Color(accentPreset.secondaryArgb)

    val (colorScheme, extended) = when (effectiveMode) {
        ThemeMode.DARK -> buildDarkPalette(accent, accentSecondary)
        ThemeMode.WARM_PAPER -> buildWarmPaperPalette(accent, accentSecondary)
        ThemeMode.LIGHT, ThemeMode.SYSTEM -> buildLightPalette(accent, accentSecondary)
    }

    CompositionLocalProvider(LocalScholarColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ScholarTypography,
            shapes = ScholarShapes,
            content = content
        )
    }
}

private fun buildLightPalette(
    accent: Color,
    secondary: Color
): Pair<ColorScheme, ScholarExtendedColors> {
    val scheme = lightColorScheme(
        primary = accent,
        onPrimary = Color.White,
        primaryContainer = accent.copy(alpha = 0.14f),
        onPrimaryContainer = accent,
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = secondary.copy(alpha = 0.15f),
        onSecondaryContainer = secondary,
        background = Color(0xFFF6F7FA),
        onBackground = Color(0xFF151922),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF151922),
        surfaceVariant = Color(0xFFEDF0F5),
        onSurfaceVariant = Color(0xFF566070),
        outline = Color(0xFFD9DFE9)
    )
    val ext = ScholarExtendedColors(
        deskBackground = Color(0xFFF6F7FA),
        paperSurface = Color(0xFFFFFFFF),
        paperElevated = Color(0xFFFCFDFF),
        paperBorder = Color(0xFFE3E7EE),
        mutedInk = Color(0xFF5C6676),
        inkPrimary = Color(0xFF151922),
        subtleHighlight = Color(0xFFEDF1F7),
        isDarkSurface = false
    )
    return scheme to ext
}

private fun buildWarmPaperPalette(
    accent: Color,
    secondary: Color
): Pair<ColorScheme, ScholarExtendedColors> {
    val scheme = lightColorScheme(
        primary = accent,
        onPrimary = Color(0xFFFDFBF7),
        primaryContainer = accent.copy(alpha = 0.14f),
        onPrimaryContainer = accent,
        secondary = secondary,
        onSecondary = Color(0xFFFDFBF7),
        secondaryContainer = Color(0xFFECE2D0),
        onSecondaryContainer = Color(0xFF3A2E21),
        background = Color(0xFFF3EDE1),
        onBackground = Color(0xFF241E17),
        surface = Color(0xFFFAF5EA),
        onSurface = Color(0xFF241E17),
        surfaceVariant = Color(0xFFEDE4D4),
        onSurfaceVariant = Color(0xFF5E5142),
        outline = Color(0xFFDAD0BE)
    )
    val ext = ScholarExtendedColors(
        deskBackground = Color(0xFFF3EDE1),
        paperSurface = Color(0xFFFAF5EA),
        paperElevated = Color(0xFFFDF9F0),
        paperBorder = Color(0xFFE2D8C6),
        mutedInk = Color(0xFF635647),
        inkPrimary = Color(0xFF241E17),
        subtleHighlight = Color(0xFFEFE7D6),
        isDarkSurface = false
    )
    return scheme to ext
}

private fun buildDarkPalette(
    accent: Color,
    secondary: Color
): Pair<ColorScheme, ScholarExtendedColors> {
    val liftedAccent = accent.copy(
        red = (accent.red + 0.25f).coerceAtMost(0.95f),
        green = (accent.green + 0.25f).coerceAtMost(0.95f),
        blue = (accent.blue + 0.28f).coerceAtMost(0.98f)
    )
    val scheme = darkColorScheme(
        primary = liftedAccent,
        onPrimary = Color(0xFF0E141B),
        primaryContainer = accent.copy(alpha = 0.28f),
        onPrimaryContainer = Color(0xFFE5ECF6),
        secondary = secondary,
        onSecondary = Color(0xFF0E141B),
        secondaryContainer = Color(0xFF26303D),
        onSecondaryContainer = Color(0xFFD6E0EC),
        background = Color(0xFF101318),
        onBackground = Color(0xFFECEFF4),
        surface = Color(0xFF191D24),
        onSurface = Color(0xFFECEFF4),
        surfaceVariant = Color(0xFF232933),
        onSurfaceVariant = Color(0xFFA7B1C2),
        outline = Color(0xFF313947)
    )
    val ext = ScholarExtendedColors(
        deskBackground = Color(0xFF101318),
        paperSurface = Color(0xFF191D24),
        paperElevated = Color(0xFF20252E),
        paperBorder = Color(0xFF2C3340),
        mutedInk = Color(0xFFA3AEBF),
        inkPrimary = Color(0xFFECEFF4),
        subtleHighlight = Color(0xFF222833),
        isDarkSurface = true
    )
    return scheme to ext
}
