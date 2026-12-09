package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class DiningSafetyColors(
    val safeContent: Color,
    val safeContainer: Color,
    val cautionContent: Color,
    val cautionContainer: Color,
    val avoidContent: Color,
    val avoidContainer: Color
)

val LocalDiningSafetyColors = staticCompositionLocalOf {
    DiningSafetyColors(
        safeContent = SafeBadgeLight,
        safeContainer = SafeBadgeBgLight,
        cautionContent = CautionBadgeLight,
        cautionContainer = CautionBadgeBgLight,
        avoidContent = AvoidBadgeLight,
        avoidContainer = AvoidBadgeBgLight
    )
}

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = TerracottaOnPrimary,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = TerracottaOnContainer,
    secondary = SaffronSecondary,
    onSecondary = SaffronOnSecondary,
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = SaffronOnContainer,
    tertiary = HerbTertiary,
    onTertiary = HerbOnTertiary,
    tertiaryContainer = HerbContainer,
    onTertiaryContainer = HerbOnContainer,
    background = ParchmentBackground,
    onBackground = EspressoOnBackground,
    surface = LinenSurface,
    onSurface = EspressoOnBackground,
    surfaceVariant = LinenSurfaceVariant,
    onSurfaceVariant = WarmSlateOnVariant,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6EFE5),
    surfaceContainer = Color(0xFFF0E7DA),
    surfaceContainerHigh = Color(0xFFE9DFD0),
    surfaceContainerHighest = Color(0xFFE1D6C5),
    outline = ParchmentOutline,
    outlineVariant = ParchmentOutlineVariant,
    error = ChiliError,
    onError = ChiliOnError,
    errorContainer = ChiliContainer,
    onErrorContainer = ChiliOnContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = EmberPrimaryDark,
    onPrimary = EmberOnPrimaryDark,
    primaryContainer = EmberContainerDark,
    onPrimaryContainer = EmberOnContainerDark,
    secondary = HoneySecondaryDark,
    onSecondary = HoneyOnSecondaryDark,
    secondaryContainer = HoneyContainerDark,
    onSecondaryContainer = HoneyOnContainerDark,
    tertiary = LeafTertiaryDark,
    onTertiary = LeafOnTertiaryDark,
    tertiaryContainer = LeafContainerDark,
    onTertiaryContainer = LeafOnContainerDark,
    background = CharcoalBackgroundDark,
    onBackground = BoneOnBackgroundDark,
    surface = SmokedSurfaceDark,
    onSurface = BoneOnBackgroundDark,
    surfaceVariant = SmokedSurfaceVariantDark,
    onSurfaceVariant = SandOnVariantDark,
    surfaceContainerLowest = Color(0xFF100D0B),
    surfaceContainerLow = Color(0xFF1D1815),
    surfaceContainer = Color(0xFF231D19),
    surfaceContainerHigh = Color(0xFF2D2520),
    surfaceContainerHighest = Color(0xFF372E28),
    outline = CharcoalOutlineDark,
    outlineVariant = CharcoalOutlineVariantDark,
    error = RoseErrorDark,
    onError = RoseOnErrorDark,
    errorContainer = RoseContainerDark,
    onErrorContainer = RoseOnContainerDark
)

val MenuLensShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MenuLensTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val safetyColors = if (darkTheme) {
        DiningSafetyColors(
            safeContent = SafeBadgeDark,
            safeContainer = SafeBadgeBgDark,
            cautionContent = CautionBadgeDark,
            cautionContainer = CautionBadgeBgDark,
            avoidContent = AvoidBadgeDark,
            avoidContainer = AvoidBadgeBgDark
        )
    } else {
        DiningSafetyColors(
            safeContent = SafeBadgeLight,
            safeContainer = SafeBadgeBgLight,
            cautionContent = CautionBadgeLight,
            cautionContainer = CautionBadgeBgLight,
            avoidContent = AvoidBadgeLight,
            avoidContainer = AvoidBadgeBgLight
        )
    }

    CompositionLocalProvider(LocalDiningSafetyColors provides safetyColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = MenuLensShapes,
            content = content
        )
    }
}
