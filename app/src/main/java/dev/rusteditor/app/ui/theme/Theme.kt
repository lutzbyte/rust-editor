package dev.rusteditor.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = RustOrange,
    onPrimary = Color.White,
    background = RustBackground,
    onBackground = RustTextPrimary,
    surface = RustSurface,
    onSurface = RustTextPrimary,
    surfaceVariant = RustSurfaceVariant,
    onSurfaceVariant = RustTextSecondary,
    outline = RustSurfaceVariant,
    error = RustError
)

private val LightColors = lightColorScheme(
    primary = RustOrange,
    onPrimary = Color.White,
    background = RustLightBackground,
    onBackground = RustLightTextPrimary,
    surface = RustLightSurface,
    onSurface = RustLightTextPrimary,
    surfaceVariant = RustLightSurfaceVariant,
    onSurfaceVariant = RustLightTextSecondary,
    outline = RustLightSurfaceVariant,
    error = RustError
)

/** Dark adalah tema utama. Pemilihan Light/Dark dari Settings datang di Phase 8. */
@Composable
fun RustEditorTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = RustTypography,
        content = content
    )
}