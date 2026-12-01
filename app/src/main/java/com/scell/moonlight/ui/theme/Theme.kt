package com.scell.moonlight.ui.theme

import android.app.Activity
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

private val MoonColorScheme = darkColorScheme(
    primary = MoonAccent,
    onPrimary = OnMoonAccent,
    background = AppBackground,
    onBackground = TextPrimary,
    surface = Surface1,
    onSurface = TextPrimary,
    surfaceVariant = Surface2,
    onSurfaceVariant = TextMuted,
)

/** Light theme and cover-art tint come in Stage 3; Stage 0 is the dark scheme only. */
@Composable
fun MoonlightTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }
    MaterialTheme(colorScheme = MoonColorScheme, typography = Typography) {
        // Bare Text() reads LocalTextStyle, which MaterialTheme does not
        // derive from the typography, so set the tight display tracking once here for every screen.
        ProvideTextStyle(
            value = LocalTextStyle.current.copy(fontFamily = MoonBody, letterSpacing = (-0.2).sp),
            content = content,
        )
    }
}
