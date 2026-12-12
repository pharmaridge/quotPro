// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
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
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.local.AppThemeMode

val LocalDarkTheme = compositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDeep,
    secondary = BrassGold,
    onSecondary = Color(0xFF241700),
    secondaryContainer = BrassSoft,
    onSecondaryContainer = Color(0xFF3E2900),
    tertiary = Terracotta,
    onTertiary = Color.White,
    tertiaryContainer = TerracottaSoft,
    onTertiaryContainer = Color(0xFF5A1B0C),
    background = LimestoneBg,
    onBackground = SlateInk,
    surface = PaperWhite,
    onSurface = SlateInk,
    surfaceVariant = WarmSurfaceVariant,
    surfaceContainerLowest = PaperWhite,
    surfaceContainerLow = PaperWhite,
    surfaceContainer = WarmSurfaceContainer,
    surfaceContainerHigh = WarmSurfaceVariant,
    surfaceContainerHighest = Color(0xFFE0DDD2),
    onSurfaceVariant = SlateMuted,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder.copy(alpha = 0.72f),
    error = Terracotta,
    onError = Color.White,
    errorContainer = TerracottaSoft,
    onErrorContainer = Color(0xFF5A1B0C)
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldBright,
    onPrimary = Color(0xFF003824),
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = EmeraldSoft,
    secondary = BrassDark,
    onSecondary = Color(0xFF382600),
    secondaryContainer = BrassContainerDark,
    onSecondaryContainer = BrassSoft,
    tertiary = Color(0xFFFFB4A1),
    onTertiary = Color(0xFF5C1909),
    tertiaryContainer = Color(0xFF5C1909),
    onTertiaryContainer = Color(0xFFFFDAD2),
    background = ObsidianBg,
    onBackground = IvoryText,
    surface = CharcoalSurface,
    onSurface = IvoryText,
    surfaceVariant = CharcoalElevated,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = CharcoalElevated,
    surfaceContainerHigh = CharcoalHighest,
    surfaceContainerHighest = Color(0xFF2C423A),
    onSurfaceVariant = SageMutedText,
    outline = DarkHairline,
    outlineVariant = DarkHairline.copy(alpha = 0.8f),
    error = Color(0xFFFF8A75),
    onError = Color(0xFF5C1909),
    errorContainer = Color(0xFF5C1909),
    onErrorContainer = Color(0xFFFFDAD2)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun QuoteRidgeTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    darkTheme: Boolean = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    },
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
