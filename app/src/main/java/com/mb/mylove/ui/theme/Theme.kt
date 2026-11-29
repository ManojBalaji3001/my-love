package com.mb.mylove.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.mb.mylove.data.prefs.ThemeMode

// Placeholder palette until the visual identity is designed. Everything reads colours from
// MaterialTheme, so replacing these two schemes restyles the whole app.
private val LightColors = lightColorScheme(
    primary = Color(0xFFB4264F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9DF),
    onPrimaryContainer = Color(0xFF3F0016),
    secondary = Color(0xFF75565B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFD9DF),
    onSecondaryContainer = Color(0xFF2B1519),
    tertiary = Color(0xFF7A5732),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDCBC),
    onTertiaryContainer = Color(0xFF2B1700),
    background = Color(0xFFFFF8F6),
    onBackground = Color(0xFF22191B),
    surface = Color(0xFFFFF8F6),
    onSurface = Color(0xFF22191B),
    surfaceVariant = Color(0xFFF3DDE0),
    onSurfaceVariant = Color(0xFF524345),
    outline = Color(0xFF847375),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB1C1),
    onPrimary = Color(0xFF660027),
    primaryContainer = Color(0xFF900B3A),
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = Color(0xFFE4BDC2),
    onSecondary = Color(0xFF43292D),
    secondaryContainer = Color(0xFF5B3F43),
    onSecondaryContainer = Color(0xFFFFD9DF),
    tertiary = Color(0xFFEBBE90),
    onTertiary = Color(0xFF452B08),
    tertiaryContainer = Color(0xFF5F411C),
    onTertiaryContainer = Color(0xFFFFDCBC),
    background = Color(0xFF1A1113),
    onBackground = Color(0xFFF0DEE0),
    surface = Color(0xFF1A1113),
    onSurface = Color(0xFFF0DEE0),
    surfaceVariant = Color(0xFF524345),
    onSurfaceVariant = Color(0xFFD6C2C4),
    outline = Color(0xFF9F8C8F),
)

@Composable
fun MyLoveTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}
