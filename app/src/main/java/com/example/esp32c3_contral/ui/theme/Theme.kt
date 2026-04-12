package com.example.esp32c3_contral.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = LeafGreenDark,
    secondary = FreshMintDark,
    tertiary = FreshMint,
    background = MistSurfaceDark,
    surface = MossSurfaceDark,
    surfaceVariant = Color(0xFF243629),
    onPrimary = ForestInk,
    onSecondary = ForestInkDark,
    onBackground = ForestInkDark,
    onSurface = ForestInkDark,
    onSurfaceVariant = Color(0xFFB8CDBB)
)

private val LightColorScheme = lightColorScheme(
    primary = LeafGreen,
    secondary = FreshMint,
    tertiary = Color(0xFF5F8E68),
    background = MistSurface,
    surface = Color.White,
    surfaceVariant = MossSurface,
    onPrimary = Color.White,
    onSecondary = ForestInk,
    onBackground = ForestInk,
    onSurface = ForestInk,
    onSurfaceVariant = Color(0xFF516854)
)

@Composable
fun ESP32C3_contralTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) {
        DarkColorScheme
    } else {
        LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
