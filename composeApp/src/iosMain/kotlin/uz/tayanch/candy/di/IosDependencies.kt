package uz.tayanch.candy.di

import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.dsl.module
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask
import uz.tayanch.candy.ads.AdPlatform
import uz.tayanch.candy.ads.BannerAds
import uz.tayanch.candy.ads.IosBannerAds
import uz.tayanch.candy.ads.IosBannerFactory
import uz.tayanch.candy.audio.AudioPlayer
import uz.tayanch.candy.audio.Haptics
import uz.tayanch.candy.data.progress.Clock
import uz.tayanch.candy.data.progress.IosClock
import uz.tayanch.candy.data.settings.createPreferencesDataStore

/**
 * Called once from Swift when the iOS app starts (iOSApp.init), with the services written in
 * Swift on top of Apple's and Google's frameworks.
 */
fun startDependencies(
    audioPlayer: AudioPlayer,
    haptics: Haptics,
    adPlatform: AdPlatform,
    bannerFactory: IosBannerFactory,
) {
    initKoin(
        module {
            single<Clock> { IosClock() }
            single { createPreferencesDataStore(documentsDirectoryPath()) }
            single<AudioPlayer> { audioPlayer }
            single<Haptics> { haptics }
            single<AdPlatform> { adPlatform }
            single<BannerAds> { IosBannerAds(bannerFactory) }
        },
    )
}

@OptIn(ExperimentalForeignApi::class)
private fun documentsDirectoryPath(): String {
    val url = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    return requireNotNull(url?.path) { "iOS documents directory is unavailable" }
}
