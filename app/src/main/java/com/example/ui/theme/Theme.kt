package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CallOfFireColorScheme = darkColorScheme(
    primary = CrimsonFire,
    onPrimary = TextPrimary,
    primaryContainer = CrimsonDark,
    onPrimaryContainer = TextPrimary,
    secondary = MythicGold,
    onSecondary = VoidObsidian,
    secondaryContainer = ArmorSurface,
    onSecondaryContainer = MythicGold,
    tertiary = VanguardBlue,
    onTertiary = VoidObsidian,
    background = VoidObsidian,
    onBackground = TextPrimary,
    surface = TacticalSlate,
    onSurface = TextPrimary,
    surfaceVariant = ArmorSurface,
    onSurfaceVariant = TextSecondary,
    outline = ArmorBorder,
    error = PhantomRed,
    onError = TextPrimary
)

@Composable
fun CallOfFireTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CallOfFireColorScheme,
        typography = AppTypography,
        content = content
    )
}
