package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LiquidGlassColorScheme = darkColorScheme(
    primary = FrostCyan,
    onPrimary = PureWhite,
    primaryContainer = FrostCyanContainer,
    onPrimaryContainer = PureWhite,
    secondary = IceMint,
    onSecondary = PureWhite,
    secondaryContainer = IceMintContainer,
    onSecondaryContainer = PureWhite,
    tertiary = CryoAmber,
    onTertiary = PureWhite,
    tertiaryContainer = CryoAmberContainer,
    onTertiaryContainer = PureWhite,
    error = CryoCoral,
    onError = PureWhite,
    errorContainer = CryoCoralContainer,
    onErrorContainer = PureWhite,
    background = CryoNight,
    onBackground = PureWhite,
    surface = CryoSurface,
    onSurface = PureWhite,
    surfaceVariant = CryoSurfaceElevated,
    onSurfaceVariant = SoftWhite,
    surfaceContainerLow = CryoSurface,
    surfaceContainer = CryoSurfaceElevated,
    surfaceContainerHigh = CryoSurfaceHighest,
    outline = CryoOutline,
    outlineVariant = Color(0x33FFFFFF)
)

@Composable
fun AutoFreezerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LiquidGlassColorScheme,
        typography = AutoFreezerTypography,
        content = content
    )
}
