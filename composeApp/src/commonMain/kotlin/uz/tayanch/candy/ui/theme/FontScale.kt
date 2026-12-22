package uz.tayanch.candy.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified

/**
 * This style with the system font scale capped at [max]. For short numbers that must stay
 * inside a fixed shape or a single row (level stones, badges, the game panel, the map bar):
 * past the cap they would be clipped or push their neighbours off the screen. Longer text
 * keeps the full scale and wraps instead.
 */
@Composable
@ReadOnlyComposable
fun TextStyle.withFontScaleAtMost(max: Float = UiConfig.MaxFixedTextScale): TextStyle {
    val scale = LocalDensity.current.fontScale
    if (scale <= max) return this
    val shrink = max / scale
    return copy(fontSize = fontSize.shrunk(shrink), lineHeight = lineHeight.shrunk(shrink))
}

private fun TextUnit.shrunk(factor: Float): TextUnit = if (isSpecified) this * factor else this
