package uz.tayanch.candy.di

import android.app.Application
import org.koin.dsl.module
import uz.tayanch.candy.ads.AdPlatform
import uz.tayanch.candy.ads.AndroidAdPlatform
import uz.tayanch.candy.ads.AndroidAdUnits
import uz.tayanch.candy.ads.AndroidBannerAds
import uz.tayanch.candy.ads.BannerAds
import uz.tayanch.candy.ads.ForegroundActivity
import uz.tayanch.candy.audio.AndroidAudioPlayer
import uz.tayanch.candy.audio.AndroidHaptics
import uz.tayanch.candy.audio.AudioPlayer
import uz.tayanch.candy.audio.Haptics
import uz.tayanch.candy.data.progress.AndroidClock
import uz.tayanch.candy.data.progress.Clock
import uz.tayanch.candy.data.settings.createPreferencesDataStore

/** Called once from the Android Application class, with the ad unit IDs of the build. */
fun startDependencies(application: Application, adUnits: AndroidAdUnits) {
    val appContext = application.applicationContext
    val activities = ForegroundActivity().also(application::registerActivityLifecycleCallbacks)
    initKoin(
        module {
            single<AdPlatform> { AndroidAdPlatform(appContext, adUnits, activities) }
            single<BannerAds> { AndroidBannerAds(adUnits.banner) }
            single<Clock> { AndroidClock() }
            single { createPreferencesDataStore(appContext.filesDir.absolutePath) }
            single<AudioPlayer> { AndroidAudioPlayer(appContext) }
            single<Haptics> { AndroidHaptics(appContext) }
        },
    )
}
