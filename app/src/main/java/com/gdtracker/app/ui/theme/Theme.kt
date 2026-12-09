package com.gdtracker.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val GDColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = DeepSlate,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldSoft,
    secondary = TealAccent,
    onSecondary = DeepSlate,
    tertiary = AmberWarning,
    onTertiary = DeepSlate,
    error = CrimsonUrgent,
    onError = TextPrimary,
    errorContainer = CrimsonContainer,
    onErrorContainer = TextPrimary,
    background = DeepSlate,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateElevated,
    onSurfaceVariant = TextSecondary,
    outline = SlateBorder
)

@Composable
fun GDTrackerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GDColorScheme,
        typography = GDTypography,
        content = content
    )
}
