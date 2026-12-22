package uz.tayanch.candy.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import uz.tayanch.candy.ui.theme.UiConfig

/**
 * The game's dialog: a rounded card with a title, a message, optional [content] and one or
 * two buttons. Back and a tap outside the card call [onDismiss]; the [dismissText] button
 * calls [onDismissClick], which is [onDismiss] unless the button does something else.
 * Without [dismissText] only the confirm button is shown. When the text does not fit (a
 * small screen, large system text) the part above the buttons scrolls; the buttons stay.
 */
@Composable
fun PlumoraDialog(
    title: String,
    message: String?,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String? = null,
    onDismissClick: () -> Unit = onDismiss,
    confirmEnabled: Boolean = true,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .widthIn(max = UiConfig.DialogMaxWidth)
                .fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = UiConfig.DialogShadowElevation,
        ) {
            Column(
                modifier = Modifier.padding(UiConfig.DialogPadding),
                verticalArrangement = Arrangement.spacedBy(UiConfig.ItemSpacing),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(UiConfig.ItemSpacing),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (message != null) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    content?.invoke(this)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = UiConfig.ItemSpacing),
                    horizontalArrangement = Arrangement.spacedBy(UiConfig.ItemSpacing),
                ) {
                    if (dismissText != null) {
                        PlumoraButton(
                            text = dismissText,
                            onClick = onDismissClick,
                            style = PlumoraButtonStyle.Secondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    PlumoraButton(
                        text = confirmText,
                        onClick = onConfirm,
                        enabled = confirmEnabled,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
