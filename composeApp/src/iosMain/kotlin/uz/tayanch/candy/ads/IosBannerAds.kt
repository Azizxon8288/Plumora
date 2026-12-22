package uz.tayanch.candy.ads

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.UIKitView

/**
 * The anchored adaptive banner of the iOS guide, as wide as the space it gets. Compose's dp is
 * the iOS point, so the banner's size carries over as it is. It joins the layout only once an
 * ad has arrived, so a banner that never loads takes no space.
 */
class IosBannerAds(private val factory: IosBannerFactory) : BannerAds {

    @Composable
    override fun Banner(attempt: Int, onLoaded: () -> Unit, onFailed: () -> Unit, modifier: Modifier) {
        val currentOnLoaded by rememberUpdatedState(onLoaded)
        val currentOnFailed by rememberUpdatedState(onFailed)
        BoxWithConstraints(modifier) {
            val width = maxWidth.value.toDouble()
            var loaded by remember(width) { mutableStateOf(false) }
            val height = remember(width) { factory.adaptiveHeight(width) }
            val banner = remember(width) {
                factory.createBanner(
                    width = width,
                    onLoaded = {
                        loaded = true
                        currentOnLoaded()
                    },
                    onFailed = { currentOnFailed() },
                )
            }
            LaunchedEffect(banner, attempt) { factory.load(banner) }
            if (loaded) {
                UIKitView(
                    factory = { banner },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height.dp),
                )
            }
        }
    }
}
