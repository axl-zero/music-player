package com.musicplayer.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val KodaDarkColorScheme = darkColorScheme(
    primary = KodaCyan,
    onPrimary = Color(0xFF04131A),
    // Colores opacos pre-mezclados sobre obsidiana (evita bug de alpha en NavigationBar M3 1.1.x)
    primaryContainer = Color(0xFF0E2C36),
    onPrimaryContainer = KodaTextLight,
    secondary = KodaEmerald,
    onSecondary = Color(0xFF041A0E),
    secondaryContainer = Color(0xFF0E2D20),
    onSecondaryContainer = KodaTextLight,
    tertiary = KodaCoral,
    onTertiary = Color(0xFF22050B),
    background = KodaBgDark,
    onBackground = KodaTextLight,
    surface = KodaSurfaceDark,
    onSurface = KodaTextLight,
    surfaceVariant = KodaSurfaceVarDark,
    onSurfaceVariant = KodaTextMutedDark,
    outline = KodaOutlineDark,
    outlineVariant = Color(0xFF1F2739),
    error = KodaCoral,
    onError = Color(0xFF22050B)
)

private val KodaLightColorScheme = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF082F49),
    secondary = Color(0xFF059669),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF022C22),
    tertiary = Color(0xFFE11D48),
    onTertiary = Color.White,
    background = KodaBgLight,
    onBackground = KodaTextDark,
    surface = KodaSurfaceLight,
    onSurface = KodaTextDark,
    surfaceVariant = KodaSurfaceVarLight,
    onSurfaceVariant = KodaTextMutedLight,
    outline = KodaOutlineLight,
    outlineVariant = KodaOutlineLight.copy(alpha = 0.7f),
    error = Color(0xFFE11D48),
    onError = Color.White
)

@Composable
fun MusicPlayerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Koda OLED es el look firma; Material You opcional
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> KodaDarkColorScheme
        else -> KodaLightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.surface.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
