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

private val DarkColorScheme = darkColorScheme(
    primary = SovereignGoldBright,
    onPrimary = CivicNavyDeep,
    primaryContainer = CivicNavyLight,
    onPrimaryContainer = Color(0xFFEAF0FA),
    secondary = Color(0xFF7CA2E0),
    onSecondary = CivicNavyDeep,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = Color(0xFFDCE7FA),
    tertiary = SovereignGold,
    onTertiary = CivicNavyDeep,
    tertiaryContainer = Color(0xFF47370A),
    onTertiaryContainer = SovereignGoldContainer,
    background = CivicNavyDeep,
    onBackground = Color(0xFFF1F5FB),
    surface = DarkSurface,
    onSurface = Color(0xFFF1F5FB),
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = Color(0xFFB4C2DA),
    outline = DarkOutline,
    outlineVariant = Color(0xFF1F3256),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A)
)

private val LightColorScheme = lightColorScheme(
    primary = CivicNavy,
    onPrimary = Color.White,
    primaryContainer = CivicNavyContainer,
    onPrimaryContainer = OnCivicNavyContainer,
    secondary = SovereignGold,
    onSecondary = CivicNavyDeep,
    secondaryContainer = SovereignGoldContainer,
    onSecondaryContainer = OnSovereignGoldContainer,
    tertiary = CivicNavyLight,
    onTertiary = Color.White,
    tertiaryContainer = SurfaceMuted,
    onTertiaryContainer = CivicNavy,
    background = IvoryBackground,
    onBackground = Color(0xFF0E1B33),
    surface = SurfacePure,
    onSurface = Color(0xFF0E1B33),
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = Color(0xFF475773),
    outline = OutlineSubtle,
    outlineVariant = Color(0xFFE5ECF6),
    error = CrimsonRejected,
    onError = Color.White,
    errorContainer = CrimsonRejectedBg,
    onErrorContainer = Color(0xFF7F1D1D)
)

val EVotingShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EVotingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = EVotingTypography,
        shapes = EVotingShapes,
        content = content
    )
}
