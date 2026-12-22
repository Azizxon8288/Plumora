package uz.tayanch.candy.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import uz.tayanch.candy.audio.LocalGameAudio
import uz.tayanch.candy.audio.SoundEffect
import uz.tayanch.candy.data.settings.GameSettings
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.resources.settings_effects
import uz.tayanch.candy.resources.settings_music
import uz.tayanch.candy.resources.settings_privacy
import uz.tayanch.candy.resources.settings_privacy_policy
import uz.tayanch.candy.resources.settings_reduce_effects
import uz.tayanch.candy.resources.settings_title
import uz.tayanch.candy.resources.settings_vibration
import uz.tayanch.candy.ui.components.PlumoraButton
import uz.tayanch.candy.ui.components.PlumoraButtonStyle
import uz.tayanch.candy.ui.components.ScreenContainer
import uz.tayanch.candy.ui.components.ScreenHeader
import uz.tayanch.candy.ui.theme.UiConfig

@Composable
fun SettingsRoute(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val privacyOptionsRequired by viewModel.privacyOptionsRequired.collectAsStateWithLifecycle()
    SettingsScreen(
        settings = settings,
        privacyOptionsRequired = privacyOptionsRequired,
        onIntent = viewModel::onIntent,
        onBack = onBack,
    )
}

@Composable
fun SettingsScreen(
    settings: GameSettings?,
    privacyOptionsRequired: Boolean,
    onIntent: (SettingsIntent) -> Unit,
    onBack: () -> Unit,
) {
    var showPrivacyPolicy by rememberSaveable { mutableStateOf(false) }
    ScreenContainer {
        // Scrolls when large system text makes the rows taller than a small screen.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(UiConfig.ItemSpacing),
        ) {
            ScreenHeader(
                title = stringResource(Res.string.settings_title),
                onBack = onBack,
            )
            if (settings != null) {
                SettingSwitchRow(
                    label = stringResource(Res.string.settings_music),
                    checked = settings.musicEnabled,
                    onCheckedChange = { onIntent(SettingsIntent.SetMusicEnabled(it)) },
                )
                SettingSwitchRow(
                    label = stringResource(Res.string.settings_effects),
                    checked = settings.effectsEnabled,
                    onCheckedChange = { onIntent(SettingsIntent.SetEffectsEnabled(it)) },
                )
                SettingSwitchRow(
                    label = stringResource(Res.string.settings_vibration),
                    checked = settings.vibrationEnabled,
                    onCheckedChange = { onIntent(SettingsIntent.SetVibrationEnabled(it)) },
                )
                SettingSwitchRow(
                    label = stringResource(Res.string.settings_reduce_effects),
                    checked = settings.reduceEffects,
                    onCheckedChange = { onIntent(SettingsIntent.SetReduceEffects(it)) },
                )
            }
            if (privacyOptionsRequired) {
                PlumoraButton(
                    text = stringResource(Res.string.settings_privacy),
                    onClick = { onIntent(SettingsIntent.OpenPrivacyOptions) },
                    style = PlumoraButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            PlumoraButton(
                text = stringResource(Res.string.settings_privacy_policy),
                onClick = { showPrivacyPolicy = true },
                style = PlumoraButtonStyle.Secondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    if (showPrivacyPolicy) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyPolicy = false })
    }
}

/** The whole row is the touch target; the switch itself only mirrors the state. */
@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val audio = LocalGameAudio.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = UiConfig.SettingRowMinHeight)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = { value ->
                    audio.play(SoundEffect.BUTTON)
                    onCheckedChange(value)
                },
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = null,
        )
    }
}
