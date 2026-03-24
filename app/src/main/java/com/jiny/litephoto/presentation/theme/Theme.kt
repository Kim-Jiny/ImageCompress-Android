package com.jiny.litephoto.presentation.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = SpeedMain0,
    onPrimary = White,
    primaryContainer = SpeedMain3,
    onPrimaryContainer = SpeedMain0,
    secondary = SpeedMain1,
    onSecondary = White,
    secondaryContainer = SpeedMain2,
    onSecondaryContainer = SpeedMain0,
    tertiary = MainColor,
    onTertiary = SpeedMain0,
    background = White,
    onBackground = Black,
    surface = White,
    onSurface = Black,
    surfaceVariant = SpeedMain4,
    onSurfaceVariant = MediumGray,
    outline = MediumGray,
    error = ErrorRed,
    onError = White
)

private val DarkColorScheme = darkColorScheme(
    primary = SpeedMain2,
    onPrimary = Black,
    primaryContainer = SpeedMain0,
    onPrimaryContainer = SpeedMain3,
    secondary = SpeedMain1,
    onSecondary = Black,
    secondaryContainer = SpeedMain0,
    onSecondaryContainer = SpeedMain3,
    tertiary = MainColor,
    onTertiary = Black,
    background = DarkGray,
    onBackground = White,
    surface = DarkGray,
    onSurface = White,
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = MediumGray,
    outline = MediumGray,
    error = ErrorRed,
    onError = White
)

@Composable
fun LitePhotoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
