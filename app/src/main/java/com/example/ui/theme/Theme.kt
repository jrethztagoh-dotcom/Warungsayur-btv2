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
    primary = DarkGreenPrimary,
    onPrimary = Color(0xFF052E16),
    primaryContainer = DarkGreenContainer,
    onPrimaryContainer = MarketGreenLight,
    secondary = DarkOrangeSecondary,
    onSecondary = Color(0xFF431407),
    secondaryContainer = DarkOrangeContainer,
    onSecondaryContainer = HarvestOrangeLight,
    tertiary = Color(0xFF93C5FD),
    tertiaryContainer = Color(0xFF1E3A8A),
    onTertiaryContainer = SlateBlueLight,
    background = DarkBg,
    onBackground = Color(0xFFF3F4F6),
    surface = DarkSurface,
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFF9CA3AF),
    outline = DarkOutline,
    error = Color(0xFFF87171),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = AlertRedLight
)

private val LightColorScheme = lightColorScheme(
    primary = MarketGreen,
    onPrimary = Color.White,
    primaryContainer = MarketGreenLight,
    onPrimaryContainer = MarketGreenDeep,
    secondary = HarvestOrange,
    onSecondary = Color.White,
    secondaryContainer = HarvestOrangeLight,
    onSecondaryContainer = HarvestOrangeDark,
    tertiary = SlateBlue,
    onTertiary = Color.White,
    tertiaryContainer = SlateBlueLight,
    onTertiaryContainer = Color(0xFF1E3A8A),
    background = SageBackground,
    onBackground = CharcoalText,
    surface = PureSurface,
    onSurface = CharcoalText,
    surfaceVariant = SoftSurface,
    onSurfaceVariant = MutedText,
    outline = OutlineBorder,
    error = AlertRed,
    onError = Color.White,
    errorContainer = AlertRedLight,
    onErrorContainer = AlertRed
)

val WarungShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun WarungSayurTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = WarungShapes,
        content = content
    )
}
