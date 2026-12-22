package uz.tayanch.candy.di

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import uz.tayanch.candy.ads.AdService
import uz.tayanch.candy.ads.AdsManager
import uz.tayanch.candy.ads.SdkAdsManager
import uz.tayanch.candy.audio.GameAudio
import uz.tayanch.candy.data.level.LevelRepository
import uz.tayanch.candy.data.progress.ProgressRepository
import uz.tayanch.candy.data.settings.SettingsRepository
import uz.tayanch.candy.ui.game.GameViewModel
import uz.tayanch.candy.ui.map.MapViewModel
import uz.tayanch.candy.ui.settings.SettingsViewModel

private val dataModule = module {
    singleOf(::SettingsRepository)
    singleOf(::ProgressRepository)
    single { LevelRepository() }
    singleOf(::GameAudio)
    // The SDK's callbacks and the ad state live on the main thread, for the whole process.
    single<AdsManager> { SdkAdsManager(get(), CoroutineScope(SupervisorJob() + Dispatchers.Main)) }
    singleOf(::AdService)
}

private val uiModule = module {
    viewModelOf(::SettingsViewModel)
    viewModelOf(::MapViewModel)
    viewModel { (levelNumber: Int) -> GameViewModel(levelNumber, get(), get(), get(), get(), get()) }
}

/**
 * Starts dependency injection once per process. Each platform passes a module with its own
 * implementations: file paths, the clock, and the bridges to native SDKs (audio, ads).
 */
internal fun initKoin(platformModule: Module) {
    startKoin {
        modules(platformModule, dataModule, uiModule)
    }
}
