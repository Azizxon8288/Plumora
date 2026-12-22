package uz.tayanch.candy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import org.koin.compose.koinInject
import uz.tayanch.candy.ads.AdsManager
import uz.tayanch.candy.audio.AudioInterruption
import uz.tayanch.candy.audio.GameAudio
import uz.tayanch.candy.audio.LocalGameAudio
import uz.tayanch.candy.data.settings.SettingsRepository
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.ui.navigation.PlumoraNavHost
import uz.tayanch.candy.ui.theme.PlumoraTheme

/**
 * Root composable shared by Android (MainActivity) and iOS (MainViewController). It loads the
 * sounds once, keeps them in step with the settings, silences them while the app is in the
 * background, and starts the ads (consent first).
 */
@Composable
fun App() {
    val audio = koinInject<GameAudio>()
    val settings = koinInject<SettingsRepository>()
    val ads = koinInject<AdsManager>()
    LaunchedEffect(audio) {
        audio.load(Res::getUri)
        settings.settings.collect(audio::applySettings)
    }
    // Consent first, then the SDK and the ads; none of it holds the game up.
    LaunchedEffect(ads) { ads.initialize() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { audio.interrupt(AudioInterruption.BACKGROUND) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        audio.endInterruption(AudioInterruption.BACKGROUND)
        // Ads that gave up loading while the app was away try again.
        ads.preload()
    }

    CompositionLocalProvider(LocalGameAudio provides audio) {
        PlumoraTheme {
            PlumoraNavHost()
        }
    }
}
