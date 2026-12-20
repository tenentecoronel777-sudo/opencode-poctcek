package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode(val id: String, val label: String) {
    SYSTEM("system", "Sistema"),
    LIGHT("light", "Claro"),
    DARK("dark", "AMOLED");

    companion object {
        fun fromId(id: String): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

enum class LayoutDensity(val id: String, val label: String, val subtitle: String) {
    COMFORTABLE("comfortable", "Confortável", "Bolhas amplas e espaçadas"),
    COMPACT("compact", "Compacto", "Mais mensagens na tela"),
    TERMINAL("terminal", "Terminal", "Estilo console monospace");

    companion object {
        fun fromId(id: String): LayoutDensity = entries.firstOrNull { it.id == id } ?: COMFORTABLE
    }
}

data class ExtraColors(
    val isDark: Boolean,
    val statusOnline: Color,
    val statusWarn: Color,
    val codeBackground: Color,
    val codeHeader: Color
)

val LocalExtraColors = staticCompositionLocalOf {
    ExtraColors(
        isDark = true,
        statusOnline = StatusOnlineDark,
        statusWarn = StatusWarnDark,
        codeBackground = CodeBgDark,
        codeHeader = CodeHeaderDark
    )
}

val LocalLayoutDensity = staticCompositionLocalOf { LayoutDensity.COMFORTABLE }

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun OpenCodePocketTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.VIOLET,
    fontScale: Float = 1f,
    layoutDensity: LayoutDensity = LayoutDensity.COMFORTABLE,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accentPreset.darkPrimary,
            onPrimary = Color(0xFF0E0B16),
            primaryContainer = accentPreset.darkContainer,
            onPrimaryContainer = accentPreset.darkOnContainer,
            secondary = accentPreset.darkPrimary.copy(alpha = 0.85f),
            onSecondary = Color(0xFF0E0B16),
            secondaryContainer = AmoledSurfaceContainerHigh,
            onSecondaryContainer = AmoledOnBackground,
            background = AmoledBackground,
            onBackground = AmoledOnBackground,
            surface = AmoledSurface,
            onSurface = AmoledOnBackground,
            surfaceVariant = AmoledSurfaceVariant,
            onSurfaceVariant = AmoledOnSurfaceVariant,
            surfaceContainerLowest = AmoledBackground,
            surfaceContainerLow = AmoledSurface,
            surfaceContainer = AmoledSurfaceContainer,
            surfaceContainerHigh = AmoledSurfaceContainerHigh,
            surfaceContainerHighest = Color(0xFF282834),
            outline = AmoledOutline,
            outlineVariant = AmoledOutlineVariant,
            error = StatusErrorDark,
            onError = Color(0xFF2A0505)
        )
    } else {
        lightColorScheme(
            primary = accentPreset.lightPrimary,
            onPrimary = Color.White,
            primaryContainer = accentPreset.lightContainer,
            onPrimaryContainer = accentPreset.lightOnContainer,
            secondary = accentPreset.lightPrimary.copy(alpha = 0.85f),
            onSecondary = Color.White,
            secondaryContainer = PaperSurfaceVariant,
            onSecondaryContainer = PaperOnBackground,
            background = PaperBackground,
            onBackground = PaperOnBackground,
            surface = PaperSurface,
            onSurface = PaperOnBackground,
            surfaceVariant = PaperSurfaceVariant,
            onSurfaceVariant = PaperOnSurfaceVariant,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = PaperSurface,
            surfaceContainer = PaperSurfaceContainer,
            surfaceContainerHigh = PaperSurfaceContainerHigh,
            surfaceContainerHighest = Color(0xFFDDD8CC),
            outline = PaperOutline,
            outlineVariant = PaperOutlineVariant,
            error = StatusErrorLight,
            onError = Color.White
        )
    }

    val extraColors = ExtraColors(
        isDark = darkTheme,
        statusOnline = if (darkTheme) StatusOnlineDark else StatusOnlineLight,
        statusWarn = if (darkTheme) StatusWarnDark else StatusWarnLight,
        codeBackground = if (darkTheme) CodeBgDark else CodeBgLight,
        codeHeader = if (darkTheme) CodeHeaderDark else CodeHeaderLight
    )

    CompositionLocalProvider(
        LocalExtraColors provides extraColors,
        LocalLayoutDensity provides layoutDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildAppTypography(fontScale),
            shapes = AppShapes,
            content = content
        )
    }
}
