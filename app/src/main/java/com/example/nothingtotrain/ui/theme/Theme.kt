package com.example.nothingtotrain.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val TechColorScheme = darkColorScheme(
    primary = AmberPrimary,
    onPrimary = Color.Black,
    primaryContainer = AmberPrimary,
    onPrimaryContainer = Color.Black,
    secondary = CyanAccent,
    onSecondary = Color.Black,
    secondaryContainer = BgSurfaceRaised,
    onSecondaryContainer = CyanAccent,
    tertiary = GreenSuccess,
    onTertiary = Color.Black,
    tertiaryContainer = BgSurfaceRaised,
    onTertiaryContainer = GreenSuccess,
    error = RedDanger,
    onError = Color.Black,
    background = BgDeep,
    onBackground = TextPrimary,
    surface = BgSurface,
    onSurface = TextPrimary,
    surfaceVariant = BgSurfaceRaised,
    onSurfaceVariant = TextSecondary,
    outline = BorderSubtle,
    outlineVariant = BorderStrong
)

/**
 * The reference design is a single always-dark "HUD" brand identity rather than an
 * adaptive Material app, so this ignores system dark/light mode and dynamic color.
 */
@Composable
fun NothingToTrainTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        val context = LocalContext.current
        SideEffect {
            val window = (context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = false
            insetsController.isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = TechColorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}
