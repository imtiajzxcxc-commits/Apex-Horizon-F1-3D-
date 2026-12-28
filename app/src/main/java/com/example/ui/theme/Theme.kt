package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorOverlaySubtle = androidx.compose.ui.graphics.Color(0xFF1F2838)

private val ApexDarkColorScheme = darkColorScheme(
    primary = RacingScarlet,
    onPrimary = TextPrimary,
    primaryContainer = RacingScarletDark,
    onPrimaryContainer = TextPrimary,
    secondary = DrsCyan,
    onSecondary = CarbonObsidian,
    secondaryContainer = DrsCyanDim,
    onSecondaryContainer = TextPrimary,
    tertiary = ErsGold,
    onTertiary = CarbonObsidian,
    background = CarbonObsidian,
    onBackground = TextPrimary,
    surface = PaddockSlate,
    onSurface = TextPrimary,
    surfaceVariant = PaddockElevated,
    onSurfaceVariant = TextSecondary,
    outline = HairlineSteel,
    outlineVariant = ColorOverlaySubtle,
    error = RacingScarlet,
    onError = TextPrimary
)

val ApexShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun ApexHorizonTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ApexDarkColorScheme,
        typography = AppTypography,
        shapes = ApexShapes,
        content = content
    )
}
