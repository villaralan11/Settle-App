package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class PrioritySurfaceTokens(
    val accent: Color,
    val container: Color,
    val border: Color,
    val tray: Color,
    val pillBackground: Color,
    val pillInk: Color,
    val contentInk: Color,
    val secondaryInk: Color,
    val badgeTint: Color
)

@Immutable
data class FichasPalette(
    val isDark: Boolean,
    val dockBackground: Color,
    val dockBorder: Color,
    val hairline: Color,
    val separator: Color,
    val surfaceElevated: Color,
    val segmentThumb: Color,
    val tertiaryInk: Color,
    val high: PrioritySurfaceTokens,
    val medium: PrioritySurfaceTokens,
    val low: PrioritySurfaceTokens,
    val none: PrioritySurfaceTokens,
    val accentBlue: Color,
    val accentCyan: Color,
    val accentGreen: Color,
    val accentRed: Color,
    val accentAmber: Color,
    val accentGray: Color,
    val accentActionBlue: Color,
    val accentPurple: Color,
    val accentCoral: Color
)

private val LightFichasPalette = FichasPalette(
    isDark = false,
    dockBackground = Color(0xCCFFFFFF),
    dockBorder = LightHairlineBorder,
    hairline = LightHairlineBorder,
    separator = LightSeparator,
    surfaceElevated = LightElevatedSurface,
    segmentThumb = LightSegmentThumb,
    tertiaryInk = LightTertiaryInk,
    high = PrioritySurfaceTokens(
        accent = IosRedLight,
        container = LightCardSurface,
        border = LightHairlineBorder,
        tray = LightElevatedSurface,
        pillBackground = IosRedLight.copy(alpha = 0.12f),
        pillInk = IosRedLight,
        contentInk = LightPrimaryInk,
        secondaryInk = LightSecondaryInk,
        badgeTint = IosRedLight.copy(alpha = 0.14f)
    ),
    medium = PrioritySurfaceTokens(
        accent = IosOrangeLight,
        container = LightCardSurface,
        border = LightHairlineBorder,
        tray = LightElevatedSurface,
        pillBackground = IosOrangeLight.copy(alpha = 0.14f),
        pillInk = IosOrangeLight,
        contentInk = LightPrimaryInk,
        secondaryInk = LightSecondaryInk,
        badgeTint = IosOrangeLight.copy(alpha = 0.15f)
    ),
    low = PrioritySurfaceTokens(
        accent = IosGreenLight,
        container = LightCardSurface,
        border = LightHairlineBorder,
        tray = LightElevatedSurface,
        pillBackground = IosGreenLight.copy(alpha = 0.14f),
        pillInk = IosGreenLight,
        contentInk = LightPrimaryInk,
        secondaryInk = LightSecondaryInk,
        badgeTint = IosGreenLight.copy(alpha = 0.15f)
    ),
    none = PrioritySurfaceTokens(
        accent = IosGrayLight,
        container = LightCardSurface,
        border = LightHairlineBorder,
        tray = LightElevatedSurface,
        pillBackground = IosGrayLight.copy(alpha = 0.14f),
        pillInk = IosGrayLight,
        contentInk = LightPrimaryInk,
        secondaryInk = LightSecondaryInk,
        badgeTint = IosGrayLight.copy(alpha = 0.15f)
    ),
    accentBlue = IosBlueLight,
    accentCyan = IosCyanLight,
    accentGreen = IosGreenLight,
    accentRed = IosRedLight,
    accentAmber = IosOrangeLight,
    accentGray = IosGrayLight,
    accentActionBlue = IosActionBlue,
    accentPurple = IosPurpleLight,
    accentCoral = IosCoralBadge
)

private val DarkFichasPalette = FichasPalette(
    isDark = true,
    dockBackground = Color(0xCC1C1C1E),
    dockBorder = DarkHairlineBorder,
    hairline = DarkHairlineBorder,
    separator = DarkSeparator,
    surfaceElevated = DarkElevatedSurface,
    segmentThumb = DarkSegmentThumb,
    tertiaryInk = DarkTertiaryInk,
    high = PrioritySurfaceTokens(
        accent = IosRedDark,
        container = DarkCardSurface,
        border = DarkHairlineBorder,
        tray = DarkElevatedSurface,
        pillBackground = IosRedDark.copy(alpha = 0.16f),
        pillInk = IosRedDark,
        contentInk = DarkPrimaryInk,
        secondaryInk = DarkSecondaryInk,
        badgeTint = IosRedDark.copy(alpha = 0.18f)
    ),
    medium = PrioritySurfaceTokens(
        accent = IosOrangeDark,
        container = DarkCardSurface,
        border = DarkHairlineBorder,
        tray = DarkElevatedSurface,
        pillBackground = IosOrangeDark.copy(alpha = 0.16f),
        pillInk = IosOrangeDark,
        contentInk = DarkPrimaryInk,
        secondaryInk = DarkSecondaryInk,
        badgeTint = IosOrangeDark.copy(alpha = 0.18f)
    ),
    low = PrioritySurfaceTokens(
        accent = IosGreenDark,
        container = DarkCardSurface,
        border = DarkHairlineBorder,
        tray = DarkElevatedSurface,
        pillBackground = IosGreenDark.copy(alpha = 0.16f),
        pillInk = IosGreenDark,
        contentInk = DarkPrimaryInk,
        secondaryInk = DarkSecondaryInk,
        badgeTint = IosGreenDark.copy(alpha = 0.18f)
    ),
    none = PrioritySurfaceTokens(
        accent = IosGrayDark,
        container = DarkCardSurface,
        border = DarkHairlineBorder,
        tray = DarkElevatedSurface,
        pillBackground = IosGrayDark.copy(alpha = 0.18f),
        pillInk = IosGrayDark,
        contentInk = DarkPrimaryInk,
        secondaryInk = DarkSecondaryInk,
        badgeTint = IosGrayDark.copy(alpha = 0.18f)
    ),
    accentBlue = IosBlueDark,
    accentCyan = IosCyanDark,
    accentGreen = IosGreenDark,
    accentRed = IosRedDark,
    accentAmber = IosOrangeDark,
    accentGray = IosGrayDark,
    accentActionBlue = IosActionBlue,
    accentPurple = IosPurpleDark,
    accentCoral = IosCoralBadge
)

val LocalFichasPalette = staticCompositionLocalOf { DarkFichasPalette }

private val LightColorScheme = lightColorScheme(
    primary = LightPrimaryInk,
    onPrimary = LightCardSurface,
    primaryContainer = LightElevatedSurface,
    onPrimaryContainer = LightPrimaryInk,
    secondary = IosBlueLight,
    onSecondary = Color.White,
    secondaryContainer = IosBlueLight.copy(alpha = 0.12f),
    onSecondaryContainer = IosBlueLight,
    background = LightGroupedBg,
    onBackground = LightPrimaryInk,
    surface = LightCardSurface,
    onSurface = LightPrimaryInk,
    surfaceVariant = LightElevatedSurface,
    onSurfaceVariant = LightSecondaryInk,
    outline = LightHairlineBorder,
    error = IosRedLight,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimaryInk,
    onPrimary = OledBlack,
    primaryContainer = DarkElevatedSurface,
    onPrimaryContainer = DarkPrimaryInk,
    secondary = IosBlueDark,
    onSecondary = Color.White,
    secondaryContainer = IosBlueDark.copy(alpha = 0.16f),
    onSecondaryContainer = IosBlueDark,
    background = OledBlack,
    onBackground = DarkPrimaryInk,
    surface = DarkCardSurface,
    onSurface = DarkPrimaryInk,
    surfaceVariant = DarkElevatedSurface,
    onSurfaceVariant = DarkSecondaryInk,
    outline = DarkHairlineBorder,
    error = IosRedDark,
    onError = Color.White
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FichasTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val palette = if (darkTheme) DarkFichasPalette else LightFichasPalette

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalFichasPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
