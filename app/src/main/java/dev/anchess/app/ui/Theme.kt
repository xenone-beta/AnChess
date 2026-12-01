package dev.anchess.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

class BoardColors(val light: Color, val dark: Color, val lastMove: Color, val select: Color, val check: Color)

object BoardThemes {
    val ALL = listOf(
        BoardColors(Color(0xFFEEEED2), Color(0xFF769656), Color(0x66F6F669), Color(0x88F6F669), Color(0xCCE53935)),
        BoardColors(Color(0xFFF0D9B5), Color(0xFFB58863), Color(0x66F2E24A), Color(0x88F2E24A), Color(0xCCE53935)),
        BoardColors(Color(0xFFDEE3E6), Color(0xFF8CA2AD), Color(0x66FFD54F), Color(0x88FFD54F), Color(0xCCE53935)),
        BoardColors(Color(0xFFE8EAED), Color(0xFF6B7A8F), Color(0x66FFB74D), Color(0x88FFB74D), Color(0xCCE53935)),
    )
    fun get(i: Int) = ALL[i.coerceIn(0, ALL.lastIndex)]
}

private val Dark = darkColorScheme(
    primary = Color(0xFF81B64C),
    onPrimary = Color(0xFF0F1A06),
    primaryContainer = Color(0xFF2E4A17),
    onPrimaryContainer = Color(0xFFD6F2B6),
    secondary = Color(0xFFB6C4A5),
    secondaryContainer = Color(0xFF3A4430),
    onSecondaryContainer = Color(0xFFDCE8CD),
    tertiary = Color(0xFFE8B04B),
    background = Color(0xFF262421),
    onBackground = Color(0xFFEDEDE8),
    surface = Color(0xFF262421),
    onSurface = Color(0xFFEDEDE8),
    surfaceVariant = Color(0xFF34312E),
    onSurfaceVariant = Color(0xFFC3C0B8),
    surfaceContainer = Color(0xFF2F2D2A),
    surfaceContainerLow = Color(0xFF2B2926),
    surfaceContainerHigh = Color(0xFF383532),
    surfaceContainerHighest = Color(0xFF413E3A),
    outline = Color(0xFF6E6A63),
    error = Color(0xFFE5675F),
)

private val Light = lightColorScheme(
    primary = Color(0xFF4E7D23),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F2B6),
    onPrimaryContainer = Color(0xFF16300A),
    secondary = Color(0xFF59634B),
    secondaryContainer = Color(0xFFDCE8CD),
    onSecondaryContainer = Color(0xFF171F0E),
    tertiary = Color(0xFF8C6200),
    background = Color(0xFFF6F5F1),
    onBackground = Color(0xFF1C1B18),
    surface = Color(0xFFF6F5F1),
    onSurface = Color(0xFF1C1B18),
    surfaceVariant = Color(0xFFE5E3DA),
    onSurfaceVariant = Color(0xFF47453F),
    surfaceContainer = Color(0xFFECEAE3),
    surfaceContainerLow = Color(0xFFF0EEE8),
    surfaceContainerHigh = Color(0xFFE6E3DB),
    surfaceContainerHighest = Color(0xFFDFDCD3),
    outline = Color(0xFF7A776E),
    error = Color(0xFFB3261E),
)

@Composable
fun AnChessTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
}
