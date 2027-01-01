package os.student.focus.theme

import kotlinx.serialization.Serializable

@Serializable
data class ThemeSpec(
    val id: String,
    val name: String,
    val builtIn: Boolean = false,
    val dark: Boolean = true,
    val background: Int,
    val surface: Int,
    val surfaceVariant: Int,
    val primaryText: Int,
    val secondaryText: Int,
    val accent: Int,
    val divider: Int,
    val dock: Int,
    val drawer: Int,
    val card: Int,
    val folder: Int,
    val iconTint: Int = 0,
    val monochromeIcons: Boolean = false,
    val overlay: Int,
    val searchBar: Int,
    val widget: Int,
    val navBar: Int,
    val radiusDp: Int = 18,
    val spacingDp: Int = 12,
    val iconSizeDp: Int = 52,
    val iconShape: String = "rounded",
    val gridColumns: Int = 4,
    val gridRows: Int = 5,
    val animationScale: Float = 1f,
    val fontScale: Float = 1f,
)

fun ThemeSpec.rgbChannelsEqual(color: Int): Boolean {
    val r = (color shr 16) and 0xFF
    val g = (color shr 8) and 0xFF
    val b = color and 0xFF
    return r == g && g == b
}
