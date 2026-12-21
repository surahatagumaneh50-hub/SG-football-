package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val SgDarkColorScheme = darkColorScheme(
    primary = SgPrimaryBlue,
    onPrimary = Color(0xFF001423),
    primaryContainer = SgAccentBlue,
    onPrimaryContainer = SgTextMain,
    secondary = SgSecondaryBlue,
    onSecondary = Color(0xFF001E2E),
    secondaryContainer = SgBgSecondary,
    onSecondaryContainer = SgTextMain,
    tertiary = SgSuccessGreen,
    onTertiary = Color(0xFF00210E),
    error = SgLiveRed,
    onError = SgTextMain,
    background = SgBgMain,
    onBackground = SgTextMain,
    surface = SgBgSecondary,
    onSurface = SgTextMain,
    surfaceVariant = SgCard,
    onSurfaceVariant = SgTextSecondary,
    outline = SgBorder,
    outlineVariant = SgCardElevated
)

private val SgLightColorScheme = lightColorScheme(
    primary = SgAccentBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5EFFF),
    onPrimaryContainer = Color(0xFF001E38),
    secondary = SgPrimaryBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6F4FF),
    onSecondaryContainer = SgLightTextMain,
    tertiary = Color(0xFF009B4D),
    onTertiary = Color.White,
    error = SgLiveRed,
    onError = Color.White,
    background = SgLightBgMain,
    onBackground = SgLightTextMain,
    surface = SgLightBgSecondary,
    onSurface = SgLightTextMain,
    surfaceVariant = SgLightCard,
    onSurfaceVariant = SgLightTextSecondary,
    outline = SgLightBorder,
    outlineVariant = Color(0xFFE8EEF6)
)

val SgShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SgFootballTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SgDarkColorScheme else SgLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        androidx.compose.runtime.LaunchedEffect(darkTheme) {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SgTypography,
        shapes = SgShapes,
        content = content
    )
}
