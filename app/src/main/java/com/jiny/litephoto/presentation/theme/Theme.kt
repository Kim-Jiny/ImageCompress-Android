package com.jiny.litephoto.presentation.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = Brand,
    onPrimary = White,
    primaryContainer = BrandSoft,
    onPrimaryContainer = Brand,
    secondary = SpeedMain1,
    onSecondary = White,
    secondaryContainer = BrandSoft,
    onSecondaryContainer = Brand,
    tertiary = MainColor,
    onTertiary = Brand,
    background = ScreenLight,
    onBackground = Black,
    surface = CardLight,
    onSurface = Black,
    surfaceVariant = Color(0xFFE9E9EE),
    onSurfaceVariant = MediumGray,
    outline = MediumGray,
    error = ErrorRed,
    onError = White
)

private val DarkColorScheme = darkColorScheme(
    primary = BrandDark,
    onPrimary = Color(0xFF0B2B27),
    primaryContainer = BrandSoftDark,
    onPrimaryContainer = BrandDark,
    secondary = SpeedMain1,
    onSecondary = Black,
    secondaryContainer = BrandSoftDark,
    onSecondaryContainer = BrandDark,
    tertiary = MainColor,
    onTertiary = Black,
    background = Black,
    onBackground = White,
    surface = CardDark,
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
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
