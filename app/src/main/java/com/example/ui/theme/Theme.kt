// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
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

private val OceanBlueLightScheme = lightColorScheme(
    primary = Color(0xFF0F4C81),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E6F7),
    onPrimaryContainer = Color(0xFF0B355B),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF1FC),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFF0F766E),
    onTertiary = Color.White,
    background = Color(0xFFF4F7FB),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE5ECF4),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFBFD),
    surfaceContainer = Color(0xFFEFF4F9),
    surfaceContainerHigh = Color(0xFFE5ECF4),
    surfaceContainerHighest = Color(0xFFD9E3EE),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFC6D4E4),
    outlineVariant = Color(0xFFD6E1ED),
    error = Terracotta,
    onError = Color.White
)

private val MidnightNavyDarkScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF082447),
    primaryContainer = Color(0xFF173A69),
    onPrimaryContainer = Color(0xFFDCEBFF),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF072B40),
    secondaryContainer = Color(0xFF103E59),
    onSecondaryContainer = Color(0xFFC9ECFC),
    tertiary = Color(0xFF5EEAD4),
    onTertiary = Color(0xFF042F2E),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFEFF4FC),
    surface = Color(0xFF121C2E),
    onSurface = Color(0xFFEFF4FC),
    surfaceVariant = Color(0xFF1B2840),
    surfaceContainerLowest = Color(0xFF080E1A),
    surfaceContainerLow = Color(0xFF10192A),
    surfaceContainer = Color(0xFF162135),
    surfaceContainerHigh = Color(0xFF1E2D47),
    surfaceContainerHighest = Color(0xFF283A5A),
    onSurfaceVariant = Color(0xFFA9B9D1),
    outline = Color(0xFF2D405F),
    outlineVariant = Color(0xFF24344E),
    error = Color(0xFFFF8A75),
    onError = Color(0xFF5C1909)
)

private val WarmSandLightScheme = lightColorScheme(
    primary = Color(0xFF9A3412),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFDE4D8),
    onPrimaryContainer = Color(0xFF682008),
    secondary = Color(0xFFC27803),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFEF0D1),
    onSecondaryContainer = Color(0xFF5F3A00),
    tertiary = Color(0xFF5C5346),
    onTertiary = Color.White,
    background = Color(0xFFFAF6F2),
    onBackground = Color(0xFF231812),
    surface = Color.White,
    onSurface = Color(0xFF231812),
    surfaceVariant = Color(0xFFF0E6DC),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFDFBF8),
    surfaceContainer = Color(0xFFF5EFE8),
    surfaceContainerHigh = Color(0xFFEBE1D6),
    surfaceContainerHighest = Color(0xFFE2D5C8),
    onSurfaceVariant = Color(0xFF665045),
    outline = Color(0xFFD7C6B8),
    outlineVariant = Color(0xFFE3D5C9),
    error = Color(0xFFB91C1C),
    onError = Color.White
)

private val ForestDuskDarkScheme = darkColorScheme(
    primary = Color(0xFFD9A648),
    onPrimary = Color(0xFF332300),
    primaryContainer = Color(0xFF4C3608),
    onPrimaryContainer = Color(0xFFFBE7BA),
    secondary = Color(0xFF72C99A),
    onSecondary = Color(0xFF0A321F),
    secondaryContainer = Color(0xFF17452E),
    onSecondaryContainer = Color(0xFFCFF3DF),
    tertiary = Color(0xFFC4B5A0),
    onTertiary = Color(0xFF2B241A),
    background = Color(0xFF0E1712),
    onBackground = Color(0xFFF2EFE8),
    surface = Color(0xFF15221B),
    onSurface = Color(0xFFF2EFE8),
    surfaceVariant = Color(0xFF1E2F26),
    surfaceContainerLowest = Color(0xFF0A110D),
    surfaceContainerLow = Color(0xFF131E18),
    surfaceContainer = Color(0xFF1A2820),
    surfaceContainerHigh = Color(0xFF22342A),
    surfaceContainerHighest = Color(0xFF2C4236),
    onSurfaceVariant = Color(0xFFB5C4BA),
    outline = Color(0xFF33473B),
    outlineVariant = Color(0xFF27372E),
    error = Color(0xFFFF8A75),
    onError = Color(0xFF5C1909)
)

private val RoyalGraphiteLightScheme = lightColorScheme(
    primary = Color(0xFF3730A3),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E0FB),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF1FC),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFF7C3AED),
    onTertiary = Color.White,
    background = Color(0xFFF5F5FB),
    onBackground = Color(0xFF18182F),
    surface = Color.White,
    onSurface = Color(0xFF18182F),
    surfaceVariant = Color(0xFFE9E9F5),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAF9FE),
    surfaceContainer = Color(0xFFF0EFFA),
    surfaceContainerHigh = Color(0xFFE6E5F4),
    surfaceContainerHighest = Color(0xFFDCDCF0),
    onSurfaceVariant = Color(0xFF4F4F73),
    outline = Color(0xFFCBCBE2),
    outlineVariant = Color(0xFFDCDCEE),
    error = Color(0xFFB91C1C),
    onError = Color.White
)

private val AmberCharcoalDarkScheme = darkColorScheme(
    primary = Color(0xFFF59E0B),
    onPrimary = Color(0xFF382200),
    primaryContainer = Color(0xFF523302),
    onPrimaryContainer = Color(0xFFFEF0C7),
    secondary = Color(0xFFD4D4D8),
    onSecondary = Color(0xFF1F1F23),
    secondaryContainer = Color(0xFF2D2D33),
    onSecondaryContainer = Color(0xFFF4F4F5),
    tertiary = Color(0xFFFB923C),
    onTertiary = Color(0xFF3D1900),
    background = Color(0xFF141416),
    onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF1C1C20),
    onSurface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFF27272C),
    surfaceContainerLowest = Color(0xFF0E0E10),
    surfaceContainerLow = Color(0xFF18181B),
    surfaceContainer = Color(0xFF202025),
    surfaceContainerHigh = Color(0xFF2A2A30),
    surfaceContainerHighest = Color(0xFF36363E),
    onSurfaceVariant = Color(0xFFA8A8B3),
    outline = Color(0xFF3F3F46),
    outlineVariant = Color(0xFF2F2F35),
    error = Color(0xFFFF8A75),
    onError = Color(0xFF5C1909)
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
    darkTheme: Boolean = themeMode.isDarkPalette(isSystemInDarkTheme()),
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.SYSTEM -> if (darkTheme) DarkColorScheme else LightColorScheme
        AppThemeMode.LIGHT -> LightColorScheme
        AppThemeMode.DARK -> DarkColorScheme
        AppThemeMode.OCEAN_BLUE -> OceanBlueLightScheme
        AppThemeMode.MIDNIGHT_NAVY -> MidnightNavyDarkScheme
        AppThemeMode.WARM_SAND -> WarmSandLightScheme
        AppThemeMode.FOREST_DUSK -> ForestDuskDarkScheme
        AppThemeMode.ROYAL_GRAPHITE -> RoyalGraphiteLightScheme
        AppThemeMode.AMBER_CHARCOAL -> AmberCharcoalDarkScheme
    }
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
