package uz.tayanch.candy.ui.game

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import uz.tayanch.candy.data.tutorial.TutorialStep
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.resources.tutorial_bomb
import uz.tayanch.candy.resources.tutorial_combine
import uz.tayanch.candy.resources.tutorial_launch
import uz.tayanch.candy.resources.tutorial_match
import uz.tayanch.candy.resources.tutorial_rainbow
import uz.tayanch.candy.resources.tutorial_rocket
import uz.tayanch.candy.ui.theme.UiConfig

/** What the current tutorial lesson asks for, under the board where the boosters usually are. */
@Composable
fun TutorialCard(step: TutorialStep, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(UiConfig.CardBorderWidth, MaterialTheme.colorScheme.secondary),
        shadowElevation = UiConfig.PanelShadowElevation,
        // Screen readers read the new lesson aloud when it changes.
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Text(
            text = stringResource(tutorialText(step)),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(UiConfig.PanelPadding),
        )
    }
}

private fun tutorialText(step: TutorialStep): StringResource = when (step) {
    TutorialStep.MATCH -> Res.string.tutorial_match
    TutorialStep.ROCKET -> Res.string.tutorial_rocket
    TutorialStep.BOMB -> Res.string.tutorial_bomb
    TutorialStep.RAINBOW -> Res.string.tutorial_rainbow
    TutorialStep.LAUNCH -> Res.string.tutorial_launch
    TutorialStep.COMBINE -> Res.string.tutorial_combine
}
