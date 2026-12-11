package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val WallyLightColorScheme = lightColorScheme(
    primary = WallyForestGreen,
    onPrimary = Color.White,
    primaryContainer = WallyMintContainer,
    onPrimaryContainer = WallyDeepGreen,
    secondary = WallyGold,
    onSecondary = WallyCharcoal,
    secondaryContainer = WallyGoldSoft,
    onSecondaryContainer = Color(0xFF4A3500),
    tertiary = WallyEmerald,
    onTertiary = Color.White,
    tertiaryContainer = WallyMintSoft,
    onTertiaryContainer = WallyDeepGreen,
    background = WallyCream,
    onBackground = WallyCharcoal,
    surface = WallyCreamElevated,
    onSurface = WallyCharcoal,
    surfaceVariant = WallyCreamSurface,
    onSurfaceVariant = WallyMutedText,
    outline = WallyOutline,
    outlineVariant = Color(0xFFE7E2D6),
    error = WallyCoral,
    onError = Color.White,
    errorContainer = WallyCoralSoft,
    onErrorContainer = Color(0xFF7A1E16)
)

private val WallyDarkColorScheme = darkColorScheme(
    primary = WallyDarkMint,
    onPrimary = WallyDeepGreen,
    primaryContainer = WallyForestGreen,
    onPrimaryContainer = WallyMintSoft,
    secondary = WallyDarkGold,
    onSecondary = WallyCharcoal,
    secondaryContainer = Color(0xFF4B3800),
    onSecondaryContainer = WallyGoldSoft,
    tertiary = WallyMint,
    onTertiary = WallyDeepGreen,
    tertiaryContainer = Color(0xFF19422C),
    onTertiaryContainer = WallyMintSoft,
    background = WallyDarkBackground,
    onBackground = WallyDarkCream,
    surface = WallyDarkSurface,
    onSurface = WallyDarkCream,
    surfaceVariant = WallyDarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB5C7BC),
    outline = Color(0xFF334C3D),
    outlineVariant = Color(0xFF23362B),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF56120B),
    errorContainer = Color(0xFF6B1E18),
    onErrorContainer = WallyCoralSoft
)

val WallyShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun WallyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) WallyDarkColorScheme else WallyLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = WallyTypography,
        shapes = WallyShapes,
        content = content
    )
}
