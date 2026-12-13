package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = WarehouseAmber,
    onPrimary = Color.White,
    primaryContainer = WarehouseAmberContainer,
    onPrimaryContainer = WarehouseOnAmberContainer,
    secondary = WarehouseNavy,
    onSecondary = Color.White,
    secondaryContainer = WarehouseNavyContainer,
    onSecondaryContainer = WarehouseNavy,
    tertiary = ColdChainCyan,
    onTertiary = Color.White,
    tertiaryContainer = ColdChainBgLight,
    onTertiaryContainer = ColdChainCyan,
    background = SlateChalk,
    onBackground = InkPrimary,
    surface = PureCardWhite,
    onSurface = InkPrimary,
    surfaceVariant = Color(0xFFE7ECF2),
    onSurfaceVariant = InkSecondary,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFEEF2F6),
    surfaceContainerHigh = Color(0xFFE4EAF1),
    outline = SlateOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = AlertRed,
    onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = WarehouseAmberLight,
    onPrimary = Color(0xFF2B0E00),
    primaryContainer = Color(0xFF5A2500),
    onPrimaryContainer = Color(0xFFFFD8B5),
    secondary = Color(0xFF8AB4DF),
    onSecondary = Color(0xFF0A1D30),
    secondaryContainer = WarehouseNavySoft,
    onSecondaryContainer = Color(0xFFD6E4F0),
    tertiary = ColdChainCyanBright,
    onTertiary = Color(0xFF002438),
    tertiaryContainer = ColdChainBgDark,
    onTertiaryContainer = Color(0xFFB3E5FC),
    background = AsphaltDark,
    onBackground = InkLightPrimary,
    surface = RackCharcoal,
    onSurface = InkLightPrimary,
    surfaceVariant = RackElevated,
    onSurfaceVariant = InkLightSecondary,
    surfaceContainerLow = Color(0xFF121A24),
    surfaceContainer = RackCharcoal,
    surfaceContainerHigh = RackElevated,
    outline = DarkOutline,
    outlineVariant = Color(0xFF253445),
    error = AlertRedBright,
    onError = Color(0xFF2E0505),
)

val BayRouteShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

private fun TextStyle.scaleBy(factor: Float): TextStyle {
    return copy(
        fontSize = fontSize * factor,
        lineHeight = lineHeight * factor,
    )
}

private fun scaledTypography(base: Typography, menuScale: Float): Typography {
    val factor = menuScale.coerceIn(0.85f, 1.35f)
    if (factor == 1.0f) return base
    return Typography(
        displayLarge = base.displayLarge.scaleBy(factor),
        displayMedium = base.displayMedium.scaleBy(factor),
        displaySmall = base.displaySmall.scaleBy(factor),
        headlineLarge = base.headlineLarge.scaleBy(factor),
        headlineMedium = base.headlineMedium.scaleBy(factor),
        headlineSmall = base.headlineSmall.scaleBy(factor),
        titleLarge = base.titleLarge.scaleBy(factor),
        titleMedium = base.titleMedium.scaleBy(factor),
        titleSmall = base.titleSmall.scaleBy(factor),
        bodyLarge = base.bodyLarge.scaleBy(factor),
        bodyMedium = base.bodyMedium.scaleBy(factor),
        bodySmall = base.bodySmall.scaleBy(factor),
        labelLarge = base.labelLarge.scaleBy(factor),
        labelMedium = base.labelMedium.scaleBy(factor),
        labelSmall = base.labelSmall.scaleBy(factor),
    )
}

@Composable
fun BayRouteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    menuScale: Float = 1.0f,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val typography = remember(menuScale) { scaledTypography(AppTypography, menuScale) }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = BayRouteShapes,
        content = content,
    )
}
