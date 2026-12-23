package uz.tayanch.candy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import uz.tayanch.candy.ui.theme.DialogPalette
import uz.tayanch.candy.ui.theme.UiConfig
import uz.tayanch.candy.ui.theme.withFontScaleAtMost

/**
 * A small framed tile of a dialog: a [label] over a [value], with an optional [icon] before the
 * value. A screen reader reads the tile as one sentence, [description].
 */
@Composable
fun StatTile(
    label: String,
    value: String,
    description: String,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .background(DialogPalette.Tile, MaterialTheme.shapes.medium)
            .border(UiConfig.TileBorderWidth, DialogPalette.TileBorder, MaterialTheme.shapes.medium)
            .padding(UiConfig.TilePadding)
            .clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(UiConfig.SmallSpacing, Alignment.CenterVertically),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(UiConfig.SmallSpacing),
        ) {
            icon?.invoke()
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.withFontScaleAtMost(),
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
        }
    }
}

/** Tiles side by side, sharing the width and the height of the tallest one. */
@Composable
fun StatTileRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(UiConfig.PanelSpacing),
        content = content,
    )
}

/** A red pill with white text, for good news such as a new best score. */
@Composable
fun NewsBadge(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onTertiary,
        textAlign = TextAlign.Center,
        modifier = modifier
            .background(MaterialTheme.colorScheme.tertiary, MaterialTheme.shapes.large)
            .padding(UiConfig.BadgePadding),
    )
}
