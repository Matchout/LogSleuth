package io.github.shiaho777.logsleuth.app.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.shiaho777.logsleuth.app.R
import ui.feice.mochi.basic.MochiDialogAction
import ui.feice.mochi.basic.MochiDialogActionRole
import io.github.shiaho777.logsleuth.app.ui.components.SpringAlertDialog

@Composable
internal fun ResetSettingsRow(onReset: () -> Unit) {
    var confirm by rememberSaveable { mutableStateOf(false) }

    SettingsLink(
        title = stringResource(R.string.settings_reset_action),
        icon = Icons.Outlined.Restore,
        destructive = true,
        onClick = { confirm = true },
    )

    if (confirm) {
        SpringAlertDialog(
            onDismissRequest = { confirm = false },
            title = stringResource(R.string.settings_reset),
            message = stringResource(R.string.settings_reset_confirm),
            actions = listOf(
                MochiDialogAction(
                    label = stringResource(R.string.cancel),
                    role = MochiDialogActionRole.Cancel,
                    onClick = { confirm = false },
                ),
                MochiDialogAction(
                    label = stringResource(R.string.settings_reset_action),
                    role = MochiDialogActionRole.Destructive,
                    onClick = {
                        confirm = false
                        onReset()
                    },
                ),
            ),
        )
    }
}
