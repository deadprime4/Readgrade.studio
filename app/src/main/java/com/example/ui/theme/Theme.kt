package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.model.ThemeMode

private val EditorialLightColorScheme = lightColorScheme(
    primary = CraftCobalt,
    onPrimary = Color.White,
    primaryContainer = CraftCobaltTint,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = CraftTeal,
    onSecondary = Color.White,
    secondaryContainer = CraftTealTint,
    onSecondaryContainer = Color(0xFF134E4A),
    tertiary = CraftMarigold,
    onTertiary = Color.White,
    tertiaryContainer = CraftMarigoldTint,
    onTertiaryContainer = Color(0xFF78350F),
    error = CraftCrimson,
    onError = Color.White,
    errorContainer = CraftCrimsonTint,
    onErrorContainer = Color(0xFF881337),
    background = PaperBg,
    onBackground = PaperInkPrimary,
    surface = PaperSurface,
    onSurface = PaperInkPrimary,
    surfaceVariant = PaperSubtleSurface,
    onSurfaceVariant = PaperInkSecondary,
    outline = PaperHairline,
    outlineVariant = Color(0xFFEDE8DF),
)

private val ObsidianDarkColorScheme = darkColorScheme(
    primary = DarkEmerald,
    onPrimary = Color(0xFF042419),
    primaryContainer = DarkEmeraldWash,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = DarkViolet,
    onSecondary = Color(0xFF1B0E3E),
    secondaryContainer = DarkVioletWash,
    onSecondaryContainer = Color(0xFFDDD6FE),
    tertiary = DarkMarigold,
    onTertiary = Color(0xFF2B1C03),
    tertiaryContainer = DarkMarigoldWash,
    onTertiaryContainer = Color(0xFFFDE68A),
    error = DarkCrimson,
    onError = Color(0xFF3E0A0E),
    errorContainer = DarkCrimsonWash,
    onErrorContainer = Color(0xFFFECACA),
    background = ObsidianBg,
    onBackground = ObsidianInkPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianInkPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = ObsidianInkSecondary,
    outline = ObsidianHairline,
    outlineVariant = Color(0xFF1C2333),
)

val StudySprintShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

@Composable
fun StudySprintTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) ObsidianDarkColorScheme else EditorialLightColorScheme
    val extendedColors = if (isDark) DarkStudyExtendedColors else LightStudyExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(LocalStudyColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StudySprintTypography,
            shapes = StudySprintShapes,
            content = content,
        )
    }
}
