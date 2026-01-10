package com.musicplayer.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Esquema de colores MODO OSCURO ("Electric Night")
 */
private val DarkColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = TextWhite,
    primaryContainer = ElectricViolet.copy(alpha = 0.2f),
    onPrimaryContainer = TextWhite,
    
    secondary = NeonEmerald,
    onSecondary = DeepSpaceBlack,
    secondaryContainer = NeonEmerald.copy(alpha = 0.2f),
    
    tertiary = HotPink,
    
    background = DeepSpaceBlack,
    onBackground = TextWhite,
    
    surface = DarkSurface,
    onSurface = TextWhite,
    
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = TextGray,
    
    error = HotPink
)

/**
 * Esquema de colores MODO CLARO ("Clean Day")
 */
private val LightColorScheme = lightColorScheme(
    primary = ElectricViolet,
    onPrimary = Color.White,
    primaryContainer = ElectricViolet.copy(alpha = 0.1f),
    
    secondary = NeonEmerald,
    onSecondary = Color.White,
    
    background = LightBackground,
    onBackground = TextBlack,
    
    surface = LightSurface,
    onSurface = TextBlack,
    
    surfaceVariant = Color(0xFFE1E2E6),
    onSurfaceVariant = TextDarkGray,
    
    error = HotPink
)

/**
 * Tema principal de la aplicación
 * Aplica los nuevos colores de la paleta "Electric Sunset"
 */
@Composable
fun MusicPlayerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // Barra de estado del mismo color que el fondo para mayor inmersión
            window.statusBarColor = colorScheme.background.toArgb()
            // Iconos oscuros si el tema es claro, claros si el tema es oscuro
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
