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

private val LightColorScheme = lightColorScheme(
    primary = SaffronOrange,
    onPrimary = Color.White,
    primaryContainer = SaffronOrangeLight,
    onPrimaryContainer = SaffronOrangeDarkText,
    secondary = RoyalNavy,
    onSecondary = Color.White,
    secondaryContainer = IceBlueContainer,
    onSecondaryContainer = DeepBlueText,
    tertiary = AzureBlue,
    onTertiary = Color.White,
    tertiaryContainer = AzureBlueLight,
    onTertiaryContainer = RoyalNavy,
    background = BankingBackground,
    onBackground = BankingInk,
    surface = BankingSurface,
    onSurface = BankingInk,
    surfaceVariant = BankingSurfaceVariant,
    onSurfaceVariant = BankingMutedInk,
    outline = BankingOutline,
    error = AlertRed,
    onError = Color.White,
    errorContainer = AlertRedBg,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkOrange,
    onPrimary = Color(0xFF2B0D02),
    primaryContainer = SaffronOrangeDeep,
    onPrimaryContainer = Color.White,
    secondary = DarkBlueAccent,
    onSecondary = DeepBlueText,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = Color(0xFFE0ECFF),
    tertiary = AzureBlueLight,
    onTertiary = DeepBlueText,
    background = DarkBg,
    onBackground = Color(0xFFF1F5F9),
    surface = DarkSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFCBD5E1),
    outline = Color(0xFF334155),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

val BankingShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SmartExpenseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SmartExpenseTypography,
        shapes = BankingShapes,
        content = content
    )
}
