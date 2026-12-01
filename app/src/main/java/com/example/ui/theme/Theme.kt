package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BudzikDarkColorScheme = darkColorScheme(
    primary = DawnAmber,
    onPrimary = OnDawnAmber,
    primaryContainer = DawnAmberContainer,
    onPrimaryContainer = OnDawnAmberContainer,
    secondary = SleepTeal,
    onSecondary = OnSleepTeal,
    secondaryContainer = SleepTealContainer,
    onSecondaryContainer = OnSleepTealContainer,
    tertiary = DawnCoral,
    onTertiary = OnDawnCoral,
    tertiaryContainer = DawnCoralContainer,
    onTertiaryContainer = MoonIvory,
    background = MidnightBg,
    onBackground = MoonIvory,
    surface = MidnightSurface,
    onSurface = MoonIvory,
    surfaceVariant = MidnightSurfaceVariant,
    onSurfaceVariant = StarlightMuted,
    surfaceContainerLowest = MidnightBg,
    surfaceContainerLow = MidnightSurface,
    surfaceContainer = MidnightSurfaceVariant,
    surfaceContainerHigh = MidnightSurfaceElevated,
    surfaceContainerHighest = Color(0xFF283654),
    outline = MidnightOutline,
    outlineVariant = MidnightOutlineSubtle,
    error = AlertRed,
    onError = Color(0xFF2B0807),
    errorContainer = AlertRedContainer,
    onErrorContainer = Color(0xFFFFDAD6)
)

private val BudzikLightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = DeepSageSecondary,
    onSecondary = Color.White,
    secondaryContainer = DeepSageContainer,
    onSecondaryContainer = OnDeepSageContainer,
    tertiary = DeepIndigoTertiary,
    onTertiary = Color.White,
    tertiaryContainer = DeepIndigoContainer,
    onTertiaryContainer = InkPrimary,
    background = DawnIvoryBg,
    onBackground = InkPrimary,
    surface = DawnIvorySurface,
    onSurface = InkPrimary,
    surfaceVariant = DawnIvorySurfaceVariant,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F1E9),
    surfaceContainer = DawnIvorySurfaceVariant,
    surfaceContainerHigh = Color(0xFFEAE0D2),
    surfaceContainerHighest = Color(0xFFE2D6C6),
    outline = DawnIvoryOutline,
    outlineVariant = Color(0xFFE7DDD0),
    error = LightError,
    onError = Color.White,
    errorContainer = LightErrorContainer,
    onErrorContainer = Color(0xFF410002)
)

val BudzikShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BudzikTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BudzikDarkColorScheme else BudzikLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BudzikTypography,
        shapes = BudzikShapes,
        content = content
    )
}
