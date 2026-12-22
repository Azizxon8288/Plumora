package uz.tayanch.candy.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes

/** Soft, rounded corners everywhere: the garden has no sharp edges. */
internal val PlumoraShapes = Shapes(
    extraSmall = RoundedCornerShape(UiConfig.CornerExtraSmall),
    small = RoundedCornerShape(UiConfig.CornerSmall),
    medium = RoundedCornerShape(UiConfig.CornerMedium),
    large = RoundedCornerShape(UiConfig.CornerLarge),
    extraLarge = RoundedCornerShape(UiConfig.CornerExtraLarge),
)
