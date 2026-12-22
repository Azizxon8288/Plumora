package uz.tayanch.candy.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import uz.tayanch.candy.audio.withClickSound
import uz.tayanch.candy.ui.theme.UiConfig

enum class PlumoraButtonStyle {
    /** Filled: the main action of a screen or dialog. */
    Primary,

    /** Outlined: the other choice next to a primary button. */
    Secondary,

    /** Text only: navigation and minor actions in headers. */
    Text,
}

/**
 * The game's button. Every style shares the shape, the minimum height and the press
 * feedback: the button shrinks a little while held. The scale is read in the graphics
 * layer, so the animation redraws the button without recomposing it.
 */
@Composable
fun PlumoraButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PlumoraButtonStyle = PlumoraButtonStyle.Primary,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val onClickWithSound = withClickSound(onClick)
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (pressed) UiConfig.ButtonPressedScale else UiConfig.ButtonRestScale,
        label = "buttonPressScale",
    )
    val buttonModifier = modifier
        .heightIn(min = UiConfig.ButtonMinHeight)
        .graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        }
    val shape = MaterialTheme.shapes.large
    val label: @Composable RowScope.() -> Unit = {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
    }

    when (style) {
        PlumoraButtonStyle.Primary -> Button(
            onClick = onClickWithSound,
            modifier = buttonModifier,
            enabled = enabled,
            shape = shape,
            contentPadding = UiConfig.ButtonContentPadding,
            interactionSource = interactionSource,
            content = label,
        )
        PlumoraButtonStyle.Secondary -> OutlinedButton(
            onClick = onClickWithSound,
            modifier = buttonModifier,
            enabled = enabled,
            shape = shape,
            border = BorderStroke(
                width = UiConfig.ButtonBorderWidth,
                color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            ),
            contentPadding = UiConfig.ButtonContentPadding,
            interactionSource = interactionSource,
            content = label,
        )
        PlumoraButtonStyle.Text -> TextButton(
            onClick = onClickWithSound,
            modifier = buttonModifier,
            enabled = enabled,
            shape = shape,
            interactionSource = interactionSource,
            content = label,
        )
    }
}
