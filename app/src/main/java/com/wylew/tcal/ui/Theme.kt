package com.wylew.tcal.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Material TUI Color Palette from https://wylew.github.io/Material-TUI/
val TuiGreen = Color(0xFF00FF41)
val TuiBlack = Color(0xFF0D0208)
val TuiDarkGreen = Color(0xFF003B00)
val TuiGray = Color(0xFF151515)

// Additional colors from the design spec
val TuiAmber = Color(0xFFFFB000)
val TuiBlue = Color(0xFF00E5FF)
val TuiRed = Color(0xFFFF3D00)
val TuiPurple = Color(0xFFD500F9)

// Catppuccin Mocha Colors
val CatBase = Color(0xFF1E1E2E)
val CatSurface = Color(0xFF313244)
val CatOverlay = Color(0xFF45475A)
val CatMauve = Color(0xFFCBA6F7)
val CatSapphire = Color(0xFF74C7EC)
val CatPeach = Color(0xFFFAB387)
val CatGreen = Color(0xFFA6E3A1)
val CatRed = Color(0xFFF38BA8)
val CatYellow = Color(0xFFF9E2AF)
val CatPink = Color(0xFFF5C2E7)

enum class TuiTheme {
    CATPPUCCIN, MATRIX, AMBER, CYBER, VAPOR
}

fun getTuiColorScheme(theme: TuiTheme): ColorScheme {
    return when (theme) {
        TuiTheme.CATPPUCCIN -> darkColorScheme(
            primary = CatMauve,       // Accent 1
            onPrimary = CatBase,
            secondary = CatSapphire,   // Accent 2
            onSecondary = CatBase,
            tertiary = CatPeach,      // Accent 3
            onTertiary = CatBase,
            error = CatRed,
            onError = CatBase,
            background = CatBase,
            onBackground = CatRosewater,
            surface = CatSurface,
            onSurface = CatGreen,      // Accent 4
            surfaceVariant = CatOverlay,
            onSurfaceVariant = CatYellow, // Accent 5
            outline = CatPink          // Accent 6
        )
        TuiTheme.MATRIX -> darkColorScheme(
            primary = TuiGreen,
            onPrimary = TuiBlack,
            secondary = TuiAmber,
            onSecondary = TuiBlack,
            tertiary = TuiBlue,
            onTertiary = TuiBlack,
            error = TuiRed,
            background = TuiBlack,
            surface = TuiGray,
            onSurface = TuiGreen,
            surfaceVariant = TuiDarkGreen,
            onSurfaceVariant = TuiBlue,
            outline = TuiPurple
        )
        TuiTheme.AMBER -> darkColorScheme(
            primary = TuiAmber,
            onPrimary = TuiBlack,
            secondary = TuiBlue,
            tertiary = TuiGreen,
            background = TuiBlack,
            surface = TuiGray,
            onSurface = TuiAmber,
            outline = TuiPurple
        )
        TuiTheme.CYBER -> darkColorScheme(
            primary = TuiBlue,
            onPrimary = TuiBlack,
            secondary = TuiPurple,
            tertiary = TuiGreen,
            background = TuiBlack,
            surface = TuiGray,
            onSurface = TuiBlue,
            outline = TuiAmber
        )
        TuiTheme.VAPOR -> darkColorScheme(
            primary = TuiPurple,
            onPrimary = TuiBlack,
            secondary = TuiBlue,
            tertiary = TuiAmber,
            background = TuiBlack,
            surface = TuiGray,
            onSurface = TuiPurple,
            outline = TuiGreen
        )
    }
}

val CatRosewater = Color(0xFFF5E0DC)

val TuiTypography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    )
)

@Composable
fun TCalTheme(
    theme: TuiTheme = TuiTheme.CATPPUCCIN,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = getTuiColorScheme(theme),
        typography = TuiTypography,
        content = content
    )
}
