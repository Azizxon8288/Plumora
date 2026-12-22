package uz.tayanch.candy.ui.splash

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import uz.tayanch.candy.engine.PieceType
import uz.tayanch.candy.engine.Special
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.resources.app_name
import uz.tayanch.candy.resources.splash_tagline
import uz.tayanch.candy.ui.components.ScreenContainer
import uz.tayanch.candy.ui.game.board.VectorPieceRenderer
import uz.tayanch.candy.ui.theme.UiConfig
import kotlin.math.roundToInt

/**
 * Shows the plum of the app icon and the game's name for [UiConfig.SplashDurationMillis], then
 * calls [onFinished] once.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val currentOnFinished by rememberUpdatedState(onFinished)
    LaunchedEffect(Unit) {
        delay(UiConfig.SplashDurationMillis)
        currentOnFinished()
    }

    val pieces = remember { VectorPieceRenderer() }
    ScreenContainer {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Canvas(Modifier.size(UiConfig.SplashPieceSize)) {
                with(pieces) { drawPiece(PieceType.PLUM, Special.NONE, Offset.Zero, size.minDimension.roundToInt(), alpha = 1f) }
            }
            Spacer(Modifier.height(UiConfig.ItemSpacing))
            Text(
                text = stringResource(Res.string.app_name),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(UiConfig.ItemSpacing))
            Text(
                text = stringResource(Res.string.splash_tagline),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}
