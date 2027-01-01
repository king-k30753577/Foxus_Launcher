package os.student.focus.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import os.student.focus.theme.BuiltInThemes
import os.student.focus.theme.ThemeSpec

val LocalThemeSpec = staticCompositionLocalOf { BuiltInThemes.all.first() }

private fun Int.argb() = Color(this)

fun ThemeSpec.toScheme() = if (dark) {
    darkColorScheme(
        primary = accent.argb(),
        onPrimary = background.argb(),
        background = background.argb(),
        onBackground = primaryText.argb(),
        surface = surface.argb(),
        onSurface = primaryText.argb(),
        surfaceVariant = surfaceVariant.argb(),
        onSurfaceVariant = secondaryText.argb(),
        outline = divider.argb(),
        secondary = accent.argb(),
        onSecondary = background.argb(),
    )
} else {
    lightColorScheme(
        primary = accent.argb(),
        onPrimary = Color(0xFFF7F4EF),
        background = background.argb(),
        onBackground = primaryText.argb(),
        surface = surface.argb(),
        onSurface = primaryText.argb(),
        surfaceVariant = surfaceVariant.argb(),
        onSurfaceVariant = secondaryText.argb(),
        outline = divider.argb(),
        secondary = accent.argb(),
        onSecondary = primaryText.argb(),
    )
}

@Composable
fun FocusTheme(spec: ThemeSpec, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = spec.toScheme(),
        typography = Typography(
            bodyLarge = TextStyle(fontSize = (16f * spec.fontScale).sp),
            titleLarge = TextStyle(fontSize = (22f * spec.fontScale).sp),
        ),
        content = {
            CompositionLocalProvider(LocalThemeSpec provides spec, content = content)
        },
    )
}
