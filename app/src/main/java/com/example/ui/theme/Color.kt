package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Calm Paper (Light) palette
val PaperBackground = Color(0xFFF6F4EF)
val PaperSurface = Color(0xFFFFFFFF)
val PaperSurfaceVariant = Color(0xFFEDEAE2)
val PaperSurfaceContainer = Color(0xFFF1EEE8)
val PaperSurfaceContainerHigh = Color(0xFFE7E3D9)
val PaperOnBackground = Color(0xFF171614)
val PaperOnSurfaceVariant = Color(0xFF635F56)
val PaperOutline = Color(0xFFD6D1C6)
val PaperOutlineVariant = Color(0xFFE5E0D6)

// AMOLED Void (Dark) palette
val AmoledBackground = Color(0xFF070709)
val AmoledSurface = Color(0xFF111115)
val AmoledSurfaceVariant = Color(0xFF1A1A21)
val AmoledSurfaceContainer = Color(0xFF14141A)
val AmoledSurfaceContainerHigh = Color(0xFF1F1F28)
val AmoledOnBackground = Color(0xFFF3F3F6)
val AmoledOnSurfaceVariant = Color(0xFF9B9AA6)
val AmoledOutline = Color(0xFF2B2B36)
val AmoledOutlineVariant = Color(0xFF1E1E26)

// Status semantic colors
val StatusOnlineDark = Color(0xFF34D399)
val StatusOnlineLight = Color(0xFF059669)
val StatusWarnDark = Color(0xFFFBBF24)
val StatusWarnLight = Color(0xFFD97706)
val StatusErrorDark = Color(0xFFF87171)
val StatusErrorLight = Color(0xFFDC2626)

// Code block terminal surface
val CodeBgDark = Color(0xFF0D0D12)
val CodeBgLight = Color(0xFF1B1A20)
val CodeHeaderDark = Color(0xFF181820)
val CodeHeaderLight = Color(0xFF25242D)

enum class AccentPreset(
    val id: String,
    val label: String,
    val lightPrimary: Color,
    val lightContainer: Color,
    val lightOnContainer: Color,
    val darkPrimary: Color,
    val darkContainer: Color,
    val darkOnContainer: Color
) {
    VIOLET(
        id = "violet",
        label = "Violeta",
        lightPrimary = Color(0xFF6D28D9),
        lightContainer = Color(0xFFEDE9FE),
        lightOnContainer = Color(0xFF3B0764),
        darkPrimary = Color(0xFFA78BFA),
        darkContainer = Color(0xFF2E1B5E),
        darkOnContainer = Color(0xFFEDE9FE)
    ),
    EMERALD(
        id = "emerald",
        label = "Esmeralda",
        lightPrimary = Color(0xFF047857),
        lightContainer = Color(0xFFD1FAE5),
        lightOnContainer = Color(0xFF064E3B),
        darkPrimary = Color(0xFF34D399),
        darkContainer = Color(0xFF0C3B2E),
        darkOnContainer = Color(0xFFD1FAE5)
    ),
    CYAN(
        id = "cyan",
        label = "Ciano",
        lightPrimary = Color(0xFF0E7490),
        lightContainer = Color(0xFFCFFAFE),
        lightOnContainer = Color(0xFF164E63),
        darkPrimary = Color(0xFF22D3EE),
        darkContainer = Color(0xFF0D3642),
        darkOnContainer = Color(0xFFCFFAFE)
    ),
    AMBER(
        id = "amber",
        label = "Âmbar",
        lightPrimary = Color(0xFFB45309),
        lightContainer = Color(0xFFFEF3C7),
        lightOnContainer = Color(0xFF78350F),
        darkPrimary = Color(0xFFFBBF24),
        darkContainer = Color(0xFF422C08),
        darkOnContainer = Color(0xFFFEF3C7)
    );

    companion object {
        fun fromId(id: String): AccentPreset = entries.firstOrNull { it.id == id } ?: VIOLET
    }
}
