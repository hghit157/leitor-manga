package com.multifontes.leitor.ui.theme

import androidx.compose.ui.graphics.Color

// Paleta dark estilo otaku: fundo quase preto azulado, violeta + rosa.
val Background = Color(0xFF0D0D17)
val Surface = Color(0xFF171724)
val SurfaceVariant = Color(0xFF23233A)
val SurfaceElevated = Color(0xFF2A2A44)
val Primary = Color(0xFF8B5CF6) // violeta
val PrimaryVariant = Color(0xFF7C3AED)
val Secondary = Color(0xFFEC4899) // rosa
val Accent = Color(0xFFF59E0B) // âmbar, para selos e destaques
val OnBackground = Color(0xFFF1F1F8)
val OnSurface = Color(0xFFE7E7F0)
val OnSurfaceMuted = Color(0xFF9C9CB8)
val Error = Color(0xFFEF4444)
val OnPrimary = Color(0xFFFFFFFF)
val Divider = Color(0xFF2E2E48)

// Paleta clara: fundo quase branco, superfícies claras, texto escuro.
val LightBackground = Color(0xFFF7F7FC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE9E9F2)
val LightSurfaceElevated = Color(0xFFFFFFFF)
val LightOnBackground = Color(0xFF171724)
val LightOnSurface = Color(0xFF1E1E2E)
val LightOnSurfaceMuted = Color(0xFF5E5E78)
val LightError = Color(0xFFB3261E)
val LightDivider = Color(0xFFD8D8E6)

// Cores de destaque escolhíveis (usadas como primária do tema).
// Cada uma traz a cor principal, a variante (container) e a secundária.
data class AccentColors(val primary: Color, val primaryVariant: Color, val secondary: Color)

val AccentViolet = AccentColors(
    primary = Color(0xFF8B5CF6),
    primaryVariant = Color(0xFF7C3AED),
    secondary = Color(0xFFEC4899),
)
val AccentPink = AccentColors(
    primary = Color(0xFFEC4899),
    primaryVariant = Color(0xFFDB2777),
    secondary = Color(0xFF8B5CF6),
)
val AccentTeal = AccentColors(
    primary = Color(0xFF14B8A6),
    primaryVariant = Color(0xFF0D9488),
    secondary = Color(0xFF8B5CF6),
)
val AccentAmber = AccentColors(
    primary = Color(0xFFF59E0B),
    primaryVariant = Color(0xFFD97706),
    secondary = Color(0xFFEC4899),
)
