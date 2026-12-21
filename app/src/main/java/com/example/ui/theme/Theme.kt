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
    val container: Color,
    val border: Color,
    val tray: Color,
    val pillBackground: Color,
    val pillInk: Color,
    val contentInk: Color,
    val secondaryInk: Color
)

@Immutable
data class FichasPalette(
    val isDark: Boolean,
    val dockBackground: Color,
    val dockBorder: Color,
    val hairline: Color,
    val high: PrioritySurfaceTokens,
    val medium: PrioritySurfaceTokens,
    val low: PrioritySurfaceTokens,
    val none: PrioritySurfaceTokens,
    val accentBlue: Color,
    val accentGreen: Color,
    val accentRed: Color,
    val accentAmber: Color
)

private val LightFichasPalette = FichasPalette(
    isDark = false,
    dockBackground = Color(0xF0FFFFFF),
    dockBorder = SoftHairlineLight,
    hairline = SoftHairlineLight,
    high = PrioritySurfaceTokens(
        container = HighCardLight,
        border = HighCardBorderLight,
        tray = HighTrayLight,
        pillBackground = HighPillBgLight,
        pillInk = HighPillInkLight,
        contentInk = CharcoalInk,
        secondaryInk = Color(0xFF5A4340)
    ),
    medium = PrioritySurfaceTokens(
        container = MediumCardLight,
        border = MediumCardBorderLight,
        tray = MediumTrayLight,
        pillBackground = MediumPillBgLight,
        pillInk = MediumPillInkLight,
        contentInk = CharcoalInk,
        secondaryInk = Color(0xFF5E5233)
    ),
    low = PrioritySurfaceTokens(
        container = LowCardLight,
        border = LowCardBorderLight,
        tray = LowTrayLight,
        pillBackground = LowPillBgLight,
        pillInk = LowPillInkLight,
        contentInk = CharcoalInk,
        secondaryInk = Color(0xFF3E5947)
    ),
    none = PrioritySurfaceTokens(
        container = NoneCardLight,
        border = NoneCardBorderLight,
        tray = NoneTrayLight,
        pillBackground = NonePillBgLight,
        pillInk = NonePillInkLight,
        contentInk = CharcoalInk,
        secondaryInk = SecondarySlate
    ),
    accentBlue = AppleBlue,
    accentGreen = AppleGreen,
    accentRed = AppleRed,
    accentAmber = AppleAmber
)

private val DarkFichasPalette = FichasPalette(
    isDark = true,
    dockBackground = Color(0xEB1C1C1E),
    dockBorder = SoftHairlineDark,
    hairline = SoftHairlineDark,
    high = PrioritySurfaceTokens(
        container = HighCardDark,
        border = HighCardBorderDark,
        tray = HighTrayDark,
        pillBackground = HighPillBgDark,
        pillInk = HighPillInkDark,
        contentInk = OffWhiteInk,
        secondaryInk = Color(0xFFD6B9B5)
    ),
    medium = PrioritySurfaceTokens(
        container = MediumCardDark,
        border = MediumCardBorderDark,
        tray = MediumTrayDark,
        pillBackground = MediumPillBgDark,
        pillInk = MediumPillInkDark,
        contentInk = OffWhiteInk,
        secondaryInk = Color(0xFFD9CBA6)
    ),
    low = PrioritySurfaceTokens(
        container = LowCardDark,
        border = LowCardBorderDark,
        tray = LowTrayDark,
        pillBackground = LowPillBgDark,
        pillInk = LowPillInkDark,
        contentInk = OffWhiteInk,
        secondaryInk = Color(0xFFBCD4C4)
    ),
    none = PrioritySurfaceTokens(
        container = NoneCardDark,
        border = NoneCardBorderDark,
        tray = NoneTrayDark,
        pillBackground = NonePillBgDark,
        pillInk = NonePillInkDark,
        contentInk = OffWhiteInk,
        secondaryInk = SecondarySlateDark
    ),
    accentBlue = AppleBlueDark,
    accentGreen = AppleGreen,
    accentRed = AppleRed,
    accentAmber = AppleAmber
)

val LocalFichasPalette = staticCompositionLocalOf { LightFichasPalette }

private val LightColorScheme = lightColorScheme(
    primary = CharcoalInk,
    onPrimary = CrispWhite,
    primaryContainer = SubtleFillLight,
    onPrimaryContainer = CharcoalInk,
    secondary = AppleBlue,
    onSecondary = CrispWhite,
    secondaryContainer = Color(0xFFE5F1FF),
    onSecondaryContainer = Color(0xFF004080),
    background = PorcelainBackground,
    onBackground = CharcoalInk,
    surface = CrispWhite,
    onSurface = CharcoalInk,
    surfaceVariant = SubtleFillLight,
    onSurfaceVariant = SecondarySlate,
    outline = SoftHairlineLight,
    error = AppleRed,
    onError = CrispWhite
)

private val DarkColorScheme = darkColorScheme(
    primary = OffWhiteInk,
    onPrimary = CharcoalInk,
    primaryContainer = ElevatedDarkSecondary,
    onPrimaryContainer = OffWhiteInk,
    secondary = AppleBlueDark,
    onSecondary = CrispWhite,
    secondaryContainer = Color(0xFF0A2E52),
    onSecondaryContainer = Color(0xFFB8DAFF),
    background = TrueBlackBackground,
    onBackground = OffWhiteInk,
    surface = ElevatedDark,
    onSurface = OffWhiteInk,
    surfaceVariant = ElevatedDarkSecondary,
    onSurfaceVariant = SecondarySlateDark,
    outline = SoftHairlineDark,
    error = AppleRed,
    onError = CrispWhite
)

val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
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
