package uz.tayanch.candy.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import org.jetbrains.compose.resources.stringResource
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.resources.ad_not_ready
import uz.tayanch.candy.ui.theme.UiConfig

/**
 * The player's own choice to watch a rewarded ad: a gold button with a video sign. Until an
 * ad is loaded the button is disabled and says why; while an ad is on its way it waits.
 */
@Composable
fun RewardedAdButton(
    text: String,
    ready: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(UiConfig.PanelSpacing),
    ) {
        PlumoraButton(
            text = text,
            onClick = onClick,
            style = PlumoraButtonStyle.Accent,
            enabled = ready && !busy,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { color -> VideoIcon(color, Modifier.size(UiConfig.ButtonIconSize)) },
        )
        if (!ready) {
            Text(
                text = stringResource(Res.string.ad_not_ready),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}
