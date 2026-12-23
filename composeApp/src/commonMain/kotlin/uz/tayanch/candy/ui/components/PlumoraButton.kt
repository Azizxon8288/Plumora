package uz.tayanch.candy.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import uz.tayanch.candy.audio.withClickSound
import uz.tayanch.candy.ui.theme.ButtonPalette
import uz.tayanch.candy.ui.theme.UiConfig
import kotlin.math.max
import kotlin.math.min

enum class PlumoraButtonStyle {
    /** Raised teal: the main action of a screen or dialog. */
    Primary,

    /** Raised ivory with a teal rim: the other choice next to a primary button. */
    Secondary,

    /** Raised gold: an extra the player may take, such as a rewarded ad. */
    Accent,

    /** Text only: navigation and minor actions in headers. */
    Text,
}

/**
 * The game's button. The raised styles have a gradient face on a darker base; a press pushes
 * the face down onto the base and shrinks the button a little. The press is read in the draw
 * and layer phases, so the animation redraws the button without recomposing it.
 */
@Composable
fun PlumoraButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PlumoraButtonStyle = PlumoraButtonStyle.Primary,
    enabled: Boolean = true,
    leadingIcon: (@Composable (contentColor: Color) -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val onClickWithSound = withClickSound(onClick)
    val pressed by interactionSource.collectIsPressedAsState()
    val press = animateFloatAsState(targetValue = if (pressed) 1f else 0f, label = "buttonPress")
    val pressScale = Modifier.graphicsLayer {
        val scale = UiConfig.ButtonRestScale + (UiConfig.ButtonPressedScale - UiConfig.ButtonRestScale) * press.value
        scaleX = scale
        scaleY = scale
    }

    if (style == PlumoraButtonStyle.Text) {
        TextButton(
            onClick = onClickWithSound,
            modifier = modifier
                .heightIn(min = UiConfig.ButtonMinHeight)
                .then(pressScale),
            enabled = enabled,
            shape = MaterialTheme.shapes.large,
            interactionSource = interactionSource,
        ) {
            Text(text = text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        }
        return
    }

    val colors = buttonColors(style, enabled)
    val textStyle = MaterialTheme.typography.titleMedium.let { base ->
        if (colors.textShadow == null) {
            base
        } else {
            base.copy(shadow = Shadow(colors.textShadow, Offset(0f, UiConfig.ButtonTextShadowOffset)))
        }
    }
    Box(
        modifier = modifier
            .heightIn(min = UiConfig.ButtonMinHeight)
            .then(pressScale)
            .raisedFace(colors, press)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClickWithSound,
            )
            .padding(UiConfig.ButtonContentPadding)
            .padding(bottom = UiConfig.ButtonEdgeHeight),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.graphicsLayer { translationY = UiConfig.ButtonEdgeHeight.toPx() * press.value },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(UiConfig.PanelSpacing),
        ) {
            leadingIcon?.invoke(colors.content)
            Text(text = text, style = textStyle, color = colors.content, textAlign = TextAlign.Center)
        }
    }
}

/**
 * The base, then the face on top of it, moved down by [press] (0 at rest, 1 pressed) so that a
 * pressed face covers the base. Brushes and strokes are made once per size.
 */
private fun Modifier.raisedFace(colors: ButtonColors, press: State<Float>): Modifier = drawWithCache {
    val edge = UiConfig.ButtonEdgeHeight.toPx()
    val radius = min(UiConfig.CornerLarge.toPx(), size.height / 2)
    val faceSize = Size(size.width, size.height - edge)
    val face = Brush.verticalGradient(listOf(colors.top, colors.bottom), endY = faceSize.height)
    val inset = UiConfig.ButtonShineInset.toPx()
    val shineSize = Size(size.width - 2 * inset, faceSize.height * UiConfig.ButtonShineShare)
    val shine = Brush.verticalGradient(listOf(ButtonPalette.Shine, Color.Transparent), startY = inset, endY = inset + shineSize.height)
    val shineCorner = CornerRadius(max(radius - inset, 0f))
    val borderWidth = UiConfig.ButtonBorderWidth.toPx()
    val border = Stroke(borderWidth)
    val borderTopLeft = Offset(borderWidth / 2, borderWidth / 2)
    val borderSize = Size(faceSize.width - borderWidth, faceSize.height - borderWidth)
    val borderCorner = CornerRadius(max(radius - borderWidth / 2, 0f))
    onDrawBehind {
        drawRoundRect(colors.edge, cornerRadius = CornerRadius(radius))
        translate(top = edge * press.value) {
            drawRoundRect(face, size = faceSize, cornerRadius = CornerRadius(radius))
            drawRoundRect(shine, topLeft = Offset(inset, inset), size = shineSize, cornerRadius = shineCorner)
            if (colors.border != null) {
                drawRoundRect(colors.border, borderTopLeft, borderSize, borderCorner, style = border)
            }
        }
    }
}

@Immutable
private class ButtonColors(
    val top: Color,
    val bottom: Color,
    val edge: Color,
    val content: Color,
    val border: Color? = null,
    val textShadow: Color? = null,
)

private val PrimaryColors = ButtonColors(
    top = ButtonPalette.PrimaryTop,
    bottom = ButtonPalette.PrimaryBottom,
    edge = ButtonPalette.PrimaryEdge,
    content = ButtonPalette.PrimaryContent,
    textShadow = ButtonPalette.PrimaryTextShadow,
)

private val SecondaryColors = ButtonColors(
    top = ButtonPalette.SecondaryTop,
    bottom = ButtonPalette.SecondaryBottom,
    edge = ButtonPalette.SecondaryEdge,
    content = ButtonPalette.SecondaryContent,
    border = ButtonPalette.SecondaryBorder,
)

private val AccentColors = ButtonColors(
    top = ButtonPalette.AccentTop,
    bottom = ButtonPalette.AccentBottom,
    edge = ButtonPalette.AccentEdge,
    content = ButtonPalette.AccentContent,
    textShadow = ButtonPalette.AccentTextShadow,
)

private val DisabledColors = ButtonColors(
    top = ButtonPalette.DisabledTop,
    bottom = ButtonPalette.DisabledBottom,
    edge = ButtonPalette.DisabledEdge,
    content = ButtonPalette.DisabledContent,
)

private fun buttonColors(style: PlumoraButtonStyle, enabled: Boolean): ButtonColors = when {
    !enabled -> DisabledColors
    style == PlumoraButtonStyle.Secondary -> SecondaryColors
    style == PlumoraButtonStyle.Accent -> AccentColors
    else -> PrimaryColors
}
