package uz.tayanch.candy.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import uz.tayanch.candy.ads.AdsManager
import uz.tayanch.candy.data.settings.GameSettings
import uz.tayanch.candy.data.settings.SettingsRepository

sealed interface SettingsIntent {
    data class SetMusicEnabled(val enabled: Boolean) : SettingsIntent
    data class SetEffectsEnabled(val enabled: Boolean) : SettingsIntent
    data class SetVibrationEnabled(val enabled: Boolean) : SettingsIntent
    data class SetReduceEffects(val enabled: Boolean) : SettingsIntent

    /** Opens the consent form, where the player changes their choice about ads. */
    data object OpenPrivacyOptions : SettingsIntent
}

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val ads: AdsManager,
) : ViewModel() {

    /** `null` until the stored values are read, so switches never flash a wrong default. */
    val settings: StateFlow<GameSettings?> = repository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, initialValue = null)

    /** The consent rules ask for the privacy settings button. */
    val privacyOptionsRequired: StateFlow<Boolean> = ads.isPrivacyOptionsRequired

    fun onIntent(intent: SettingsIntent) {
        if (intent == SettingsIntent.OpenPrivacyOptions) {
            ads.showPrivacyOptions()
            return
        }
        viewModelScope.launch {
            when (intent) {
                is SettingsIntent.SetMusicEnabled -> repository.setMusicEnabled(intent.enabled)
                is SettingsIntent.SetEffectsEnabled -> repository.setEffectsEnabled(intent.enabled)
                is SettingsIntent.SetVibrationEnabled -> repository.setVibrationEnabled(intent.enabled)
                is SettingsIntent.SetReduceEffects -> repository.setReduceEffects(intent.enabled)
                SettingsIntent.OpenPrivacyOptions -> Unit
            }
        }
    }
}
