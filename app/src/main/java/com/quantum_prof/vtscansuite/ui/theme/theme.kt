// ui/theme/theme.kt
package com.quantum_prof.vtscansuite.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

// ============================================================================
//  SQUIRCLE SHAPES
// ============================================================================
private val VetoMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(14.dp),
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

// ============================================================================
//  TYPOGRAPHY – system sans-serif, Regular & Medium weights only
// ============================================================================
private val baseTypography = Typography()
private val VetoTypography = baseTypography.copy(
    displayLarge = baseTypography.displayLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = baseTypography.displayMedium.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.3).sp
    ),
    displaySmall = baseTypography.displaySmall.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium
    ),
    headlineLarge = baseTypography.headlineLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.4).sp
    ),
    headlineMedium = baseTypography.headlineMedium.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.25).sp
    ),
    headlineSmall = baseTypography.headlineSmall.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleLarge = baseTypography.titleLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = baseTypography.titleMedium.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = baseTypography.titleSmall.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = baseTypography.bodyLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = baseTypography.bodyMedium.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = baseTypography.bodySmall.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = baseTypography.labelLarge.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium
    ),
    labelMedium = baseTypography.labelMedium.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium
    ),
    labelSmall = baseTypography.labelSmall.copy(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal
    )
)

// ============================================================================
//  SEMANTIC VERDICT COLORS
// ============================================================================
@Immutable
data class ExpressiveColors(
    val safe: Color,
    val safeContainer: Color,
    val onSafeContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color
)

private val AmoledExpressiveColors = ExpressiveColors(
    safe = AppleGreen,
    safeContainer = TintGreen,
    onSafeContainer = AppleGreen,
    danger = AppleRed,
    dangerContainer = TintRed,
    onDangerContainer = AppleRed,
    warning = AppleOrange,
    warningContainer = TintOrange,
    onWarningContainer = AppleOrange
)

val LocalExpressiveColors = staticCompositionLocalOf { AmoledExpressiveColors }

val MaterialTheme.expressive: ExpressiveColors
    @Composable
    get() = LocalExpressiveColors.current

// ============================================================================
//  FIXED DARK COLOR SCHEME
// ============================================================================
private val AmoledColorScheme = darkColorScheme(
    primary = AppleBlue,
    onPrimary = AmoledTextPrimary,
    primaryContainer = TintBlue,
    onPrimaryContainer = AppleBlue,
    secondary = ApplePurple,
    onSecondary = AmoledTextPrimary,
    secondaryContainer = AmoledSurfaceHigh,
    onSecondaryContainer = AmoledTextPrimary,
    tertiary = AppleOrange,
    onTertiary = AmoledBlack,
    tertiaryContainer = TintOrange,
    onTertiaryContainer = AppleOrange,
    error = AppleRed,
    onError = AmoledTextPrimary,
    errorContainer = TintRed,
    onErrorContainer = AppleRed,
    background = AmoledBlack,
    onBackground = AmoledTextPrimary,
    surface = AmoledBlack,
    onSurface = AmoledTextPrimary,
    surfaceVariant = AmoledSurfaceHigh,
    onSurfaceVariant = AmoledTextSecondary,
    surfaceDim = AmoledBlack,
    surfaceBright = AmoledSurfaceHigh,
    surfaceContainerLowest = AmoledBlack,
    surfaceContainerLow = AmoledSurface,
    surfaceContainer = AmoledSurface,
    surfaceContainerHigh = AmoledSurfaceHigh,
    surfaceContainerHighest = AmoledSurfaceHigh,
    inverseSurface = AmoledTextPrimary,
    inverseOnSurface = AmoledBlack,
    inversePrimary = AppleBlue,
    surfaceTint = Color.Transparent,
    scrim = Color(0xCC000000),
    outline = AmoledTextMuted,
    outlineVariant = AmoledDivider
)

@Composable
fun VTExpressTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    CompositionLocalProvider(
        LocalExpressiveColors provides AmoledExpressiveColors
    ) {
        MaterialTheme(
            colorScheme = AmoledColorScheme,
            shapes = VetoMaterialShapes,
            typography = VetoTypography,
            content = content
        )
    }
}
