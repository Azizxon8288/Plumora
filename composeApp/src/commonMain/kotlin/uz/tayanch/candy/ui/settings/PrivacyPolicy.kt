package uz.tayanch.candy.ui.settings

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import uz.tayanch.candy.resources.Res
import uz.tayanch.candy.resources.action_close
import uz.tayanch.candy.resources.privacy_policy_ads_body
import uz.tayanch.candy.resources.privacy_policy_ads_title
import uz.tayanch.candy.resources.privacy_policy_changes_body
import uz.tayanch.candy.resources.privacy_policy_changes_title
import uz.tayanch.candy.resources.privacy_policy_children_body
import uz.tayanch.candy.resources.privacy_policy_children_title
import uz.tayanch.candy.resources.privacy_policy_choices_body
import uz.tayanch.candy.resources.privacy_policy_choices_title
import uz.tayanch.candy.resources.privacy_policy_contact_body
import uz.tayanch.candy.resources.privacy_policy_contact_title
import uz.tayanch.candy.resources.privacy_policy_device_body
import uz.tayanch.candy.resources.privacy_policy_device_title
import uz.tayanch.candy.resources.privacy_policy_intro
import uz.tayanch.candy.resources.privacy_policy_retention_body
import uz.tayanch.candy.resources.privacy_policy_retention_title
import uz.tayanch.candy.resources.privacy_policy_title
import uz.tayanch.candy.resources.privacy_policy_updated
import uz.tayanch.candy.ui.components.PlumoraDialog

/**
 * The privacy policy's sections, in reading order. The same strings make the web page for the
 * stores (tools/store/privacy_page.py reads this list), so the two never differ.
 */
internal val privacyPolicySections: List<Pair<StringResource, StringResource>> = listOf(
    Res.string.privacy_policy_device_title to Res.string.privacy_policy_device_body,
    Res.string.privacy_policy_ads_title to Res.string.privacy_policy_ads_body,
    Res.string.privacy_policy_choices_title to Res.string.privacy_policy_choices_body,
    Res.string.privacy_policy_children_title to Res.string.privacy_policy_children_body,
    Res.string.privacy_policy_retention_title to Res.string.privacy_policy_retention_body,
    Res.string.privacy_policy_changes_title to Res.string.privacy_policy_changes_body,
    Res.string.privacy_policy_contact_title to Res.string.privacy_policy_contact_body,
)

/** The privacy policy inside the app, as Google Play asks; the text scrolls in the dialog. */
@Composable
fun PrivacyPolicyDialog(onDismiss: () -> Unit) {
    PlumoraDialog(
        title = stringResource(Res.string.privacy_policy_title),
        message = stringResource(Res.string.privacy_policy_updated),
        confirmText = stringResource(Res.string.action_close),
        onConfirm = onDismiss,
        onDismiss = onDismiss,
    ) {
        Text(text = stringResource(Res.string.privacy_policy_intro), style = MaterialTheme.typography.bodyMedium)
        privacyPolicySections.forEach { (title, body) ->
            Text(text = stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(text = stringResource(body), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
