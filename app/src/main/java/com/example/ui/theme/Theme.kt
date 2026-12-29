package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = UbuntuOrange,
    onPrimary = OnUbuntuOrange,
    primaryContainer = UbuntuOrangeSoft,
    onPrimaryContainer = UbuntuOrangeBright,
    secondary = TelemetryCyan,
    onSecondary = AubergineVoid,
    secondaryContainer = TelemetryCyanContainer,
    onSecondaryContainer = TelemetryCyan,
    tertiary = BridgeViolet,
    onTertiary = AubergineVoid,
    tertiaryContainer = BridgeVioletContainer,
    onTertiaryContainer = BridgeViolet,
    background = AubergineVoid,
    onBackground = TextPrimaryDark,
    surface = AubergineSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = AubergineSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = AubergineVoid,
    surfaceContainerLow = AubergineSurface,
    surfaceContainer = AubergineSurfaceHigh,
    surfaceContainerHigh = AubergineSurfaceHighest,
    outline = AubergineBorder,
    outlineVariant = AubergineSurfaceHighest,
    error = StatusFail,
    onError = AubergineVoid,
    errorContainer = StatusFailContainer,
    onErrorContainer = StatusFail
)

private val LightColorScheme = lightColorScheme(
    primary = UbuntuOrange,
    onPrimary = OnUbuntuOrange,
    primaryContainer = LightOrangeContainer,
    onPrimaryContainer = UbuntuOrange,
    secondary = TelemetryCyanDark,
    onSecondary = LightSurface,
    secondaryContainer = LightCyanContainer,
    onSecondaryContainer = TelemetryCyanDark,
    tertiary = BridgeVioletContainer,
    onTertiary = LightSurface,
    tertiaryContainer = LightVioletContainer,
    onTertiaryContainer = BridgeVioletContainer,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightSurfaceHighest,
    outline = LightOutline,
    outlineVariant = LightSurfaceHighest,
    error = StatusFail,
    onError = LightSurface,
    errorContainer = LightOrangeContainer,
    onErrorContainer = StatusFail
)

@Composable
fun UDroidTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
