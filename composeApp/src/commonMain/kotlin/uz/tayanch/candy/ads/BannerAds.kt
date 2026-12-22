package uz.tayanch.candy.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay

/** The native adaptive banner of each platform, as wide as the space it is given. */
interface BannerAds {

    /**
     * Loads a banner, and loads it again whenever [attempt] changes. Each load ends in
     * [onLoaded] or [onFailed]; the banner takes no space until an ad has loaded.
     */
    @Composable
    fun Banner(attempt: Int, onLoaded: () -> Unit, onFailed: () -> Unit, modifier: Modifier)
}

/** A banner that tries again after a failed load, waiting as [AdRetry] says. */
@Composable
fun AdBanner(banners: BannerAds, modifier: Modifier = Modifier) {
    var attempt by remember { mutableIntStateOf(0) }
    var failures by remember { mutableIntStateOf(0) }
    banners.Banner(
        attempt = attempt,
        onLoaded = { failures = 0 },
        onFailed = { failures++ },
        modifier = modifier,
    )
    LaunchedEffect(failures) {
        val wait = AdRetry.delayAfter(failures) ?: return@LaunchedEffect
        delay(wait)
        attempt++
    }
}
