package uz.tayanch.candy.ads

import android.view.View
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

/**
 * The anchored adaptive banner of the Android guide, as wide as the space it gets. It is
 * paused while the screen is not in front, as the guide asks, and destroyed with the screen.
 */
class AndroidBannerAds(private val unitId: String) : BannerAds {

    @Composable
    override fun Banner(attempt: Int, onLoaded: () -> Unit, onFailed: () -> Unit, modifier: Modifier) {
        val currentOnLoaded by rememberUpdatedState(onLoaded)
        val currentOnFailed by rememberUpdatedState(onFailed)
        val context = LocalContext.current
        BoxWithConstraints(modifier) {
            val widthDp = maxWidth.value.toInt()
            val adView = remember(context, widthDp) {
                AdView(context).apply {
                    adUnitId = unitId
                    setAdSize(AdSize.getLargeAnchoredAdaptiveBannerAdSize(context, widthDp))
                    // Hidden until the first ad arrives, so a banner that never loads takes no space.
                    visibility = View.GONE
                    adListener = object : AdListener() {
                        override fun onAdLoaded() {
                            visibility = View.VISIBLE
                            currentOnLoaded()
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) = currentOnFailed()
                    }
                }
            }
            LaunchedEffect(adView, attempt) { adView.loadAd(AdRequest.Builder().build()) }
            LifecycleResumeEffect(adView) {
                adView.resume()
                onPauseOrDispose { adView.pause() }
            }
            DisposableEffect(adView) { onDispose { adView.destroy() } }
            AndroidView(factory = { adView }, modifier = Modifier.fillMaxWidth())
        }
    }
}
