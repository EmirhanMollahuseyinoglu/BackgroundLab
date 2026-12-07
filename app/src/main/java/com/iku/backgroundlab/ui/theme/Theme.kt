package com.iku.backgroundlab.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Indigo600,
    onPrimary = Color.White,
    primaryContainer = Indigo100,
    onPrimaryContainer = Indigo950,
    secondary = Teal600,
    onSecondary = Color.White,
    secondaryContainer = Teal100,
    onSecondaryContainer = Teal950,
    tertiary = Amber600,
    onTertiary = Color.White,
    tertiaryContainer = Amber100,
    onTertiaryContainer = Amber950,
    background = Slate50,
    onBackground = Slate900,
    surface = Slate50,
    onSurface = Slate900,
    surfaceVariant = Slate200,
    onSurfaceVariant = Slate600,
    surfaceContainerLow = Color.White,        // kartların rengi
    surfaceContainerHighest = Slate200,       // ilerleme çubuğu arka planı vs.
    outline = Slate300,
    outlineVariant = Slate200
)

private val DarkColors = darkColorScheme(
    primary = Indigo300,
    onPrimary = Indigo950,
    primaryContainer = Indigo800,
    onPrimaryContainer = Indigo100,
    secondary = Teal300,
    onSecondary = Teal950,
    secondaryContainer = Teal800,
    onSecondaryContainer = Teal100,
    tertiary = Amber300,
    onTertiary = Amber950,
    tertiaryContainer = Amber800,
    onTertiaryContainer = Amber100,
    background = Slate900,
    onBackground = Slate200,
    surface = Slate900,
    onSurface = Slate200,
    surfaceVariant = Slate700,
    onSurfaceVariant = Slate300,
    surfaceContainerLow = Slate800,
    surfaceContainerHighest = Slate700,
    outline = Slate600,
    outlineVariant = Slate700
)

// Telefonun duvar kağıdına göre renk (dynamic color) kullanmıyoruz,
// uygulama her cihazda aynı görünsün.
@Composable
fun BackgroundLabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content
    )
}
