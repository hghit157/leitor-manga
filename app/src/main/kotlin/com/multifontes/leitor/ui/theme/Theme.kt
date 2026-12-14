package com.multifontes.leitor.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import com.multifontes.leitor.data.settings.ThemeMode

// Esquema escuro do app: fundo azulado, violeta como primária, rosa como secundária.
private fun darkScheme(colors: AccentColors) = darkColorScheme(
    primary = colors.primary,
    onPrimary = OnPrimary,
    primaryContainer = colors.primaryVariant,
    secondary = colors.secondary,
    onSecondary = OnPrimary,
    tertiary = Accent,
    background = Background,
    onBackground = OnBackground,
    surface = Surface,
    onSurface = OnSurface,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = OnSurfaceMuted,
    error = Error,
    outline = Divider
)

// Esquema claro: mesmo destaque, superfícies claras e texto escuro.
private fun lightScheme(colors: AccentColors) = lightColorScheme(
    primary = colors.primary,
    onPrimary = OnPrimary,
    primaryContainer = colors.primaryVariant,
    secondary = colors.secondary,
    onSecondary = OnPrimary,
    tertiary = Accent,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    error = LightError,
    outline = LightDivider
)

/** Resolve a cor de destaque escolhida nas configurações. */
fun accentColors(accent: com.multifontes.leitor.data.settings.Accent): AccentColors =
    when (accent) {
        com.multifontes.leitor.data.settings.Accent.VIOLET -> AccentViolet
        com.multifontes.leitor.data.settings.Accent.PINK -> AccentPink
        com.multifontes.leitor.data.settings.Accent.TEAL -> AccentTeal
        com.multifontes.leitor.data.settings.Accent.AMBER -> AccentAmber
    }

/**
 * Tema do app: respeita o modo escolhido (sistema/escuro/claro) e a cor de
 * destaque das configurações.
 */
@Composable
fun LeitorTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accent: com.multifontes.leitor.data.settings.Accent =
        com.multifontes.leitor.data.settings.Accent.VIOLET,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = accentColors(accent)
    val colorScheme = if (darkTheme) darkScheme(colors) else lightScheme(colors)
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
