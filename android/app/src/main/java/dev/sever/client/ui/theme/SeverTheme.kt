package dev.sever.client.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.*
import dev.sever.client.R

private val manrope = FontFamily(Font(R.font.manrope400), Font(R.font.manrope600,FontWeight.SemiBold),
    Font(R.font.manrope700,FontWeight.Bold))
private val type = Typography().let { t ->
    Typography(
        bodyLarge = t.bodyLarge.copy(fontFamily = manrope),
        bodyMedium = t.bodyMedium.copy(fontFamily = manrope),
        bodySmall = t.bodySmall.copy(fontFamily = manrope),
        labelLarge = t.labelLarge.copy(fontFamily = manrope,fontWeight = FontWeight.SemiBold),
        labelMedium = t.labelMedium.copy(fontFamily = manrope),
        labelSmall = t.labelSmall.copy(fontFamily = manrope),
        titleLarge = t.titleLarge.copy(fontFamily = manrope,fontWeight = FontWeight.Bold),
        titleMedium = t.titleMedium.copy(fontFamily = manrope,fontWeight = FontWeight.Bold),
        titleSmall = t.titleSmall.copy(fontFamily = manrope),
        headlineSmall = t.headlineSmall.copy(fontFamily = manrope)
    )
}
private val palette = darkColorScheme(
    primary = Color(0xFFC1C8FF), onPrimary = Color(0xFF131A40),
    primaryContainer = Color(0xFF374782), onPrimaryContainer = Color.White,
    secondary = Color(0xFFDABFFF), secondaryContainer = Color(0xFF404976),
    onSecondaryContainer = Color.White, background = Color(0xFF090C19),
    surface = Color(0xFF141A32), surfaceVariant = Color(0xFF252C49),
    surfaceContainer = Color(0xFF191E37), surfaceContainerHighest = Color(0xFF252A48),
    onSurface = Color(0xFFF6F6FF), onSurfaceVariant = Color(0xFFCDD2E9),
    outline = Color(0xFF818BAF)
)

@Composable
fun SeverTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = palette, typography = type) {
        Surface(color = palette.background, contentColor = palette.onSurface) { content() }
    }
}
