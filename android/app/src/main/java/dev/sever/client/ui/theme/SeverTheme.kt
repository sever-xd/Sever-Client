package dev.sever.client.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SeverColors = darkColorScheme(
    primary = Color(0xFFF04452),
    onPrimary = Color.White,
    background = Color(0xFF0D0D0F),
    surface = Color(0xFF17171A),
    onSurface = Color(0xFFF4F4F6),
    secondary = Color(0xFFB7A2A5),
)

@Composable
fun SeverTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = SeverColors, content = content)
}
