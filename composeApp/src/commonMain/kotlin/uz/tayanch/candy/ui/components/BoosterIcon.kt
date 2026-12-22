package uz.tayanch.candy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.StringResource
import uz.tayanch.candy.data.progress.Booster
import uz.tayanch.candy.engine.GameConfig
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.resources.booster_extra_moves
import uz.tayanch.candy.resources.booster_hammer
import uz.tayanch.candy.resources.booster_shuffle

/** The picture of [booster]; extra moves show their count, a sign and digits only. */
@Composable
fun BoosterIcon(booster: Booster, modifier: Modifier = Modifier) {
    when (booster) {
        Booster.HAMMER -> HammerIcon(modifier)
        Booster.SHUFFLE -> ShuffleIcon(modifier)
        Booster.EXTRA_MOVES -> Box(
            modifier = modifier.background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "+${GameConfig.BOOSTER_EXTRA_MOVES}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

fun boosterName(booster: Booster): StringResource = when (booster) {
    Booster.HAMMER -> Res.string.booster_hammer
    Booster.SHUFFLE -> Res.string.booster_shuffle
    Booster.EXTRA_MOVES -> Res.string.booster_extra_moves
}
