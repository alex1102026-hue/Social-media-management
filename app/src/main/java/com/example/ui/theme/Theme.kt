package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val PostmasterDarkColorScheme = darkColorScheme(
    primary = VioletPurple,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2E1A5C),
    onPrimaryContainer = Color(0xFFDDD6FE),
    secondary = ElectricBlue,
    onSecondary = Color(0xFF041321),
    secondaryContainer = Color(0xFF0C2A47),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = IndigoAccent,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF1F2456),
    onTertiaryContainer = Color(0xFFE0E7FF),
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = DeepNavySurface,
    onSurface = TextPrimary,
    surfaceVariant = CardNavy,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = DeepNavySurface,
    surfaceContainer = CardNavy,
    surfaceContainerHigh = CardNavyElevated,
    surfaceContainerHighest = Color(0xFF202D54),
    outline = GlassBorder,
    outlineVariant = Color(0xFF1E2A4D),
    error = StatusDanger,
    onError = Color.White,
    errorContainer = Color(0xFF3E151B),
    onErrorContainer = Color(0xFFFECACA),
)

val PostmasterShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = PostmasterDarkColorScheme,
        typography = Typography,
        shapes = PostmasterShapes,
        content = content
    )
}
