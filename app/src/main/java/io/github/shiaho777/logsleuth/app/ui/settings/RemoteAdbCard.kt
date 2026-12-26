package io.github.shiaho777.logsleuth.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shiaho777.logsleuth.app.R
import io.github.shiaho777.logsleuth.app.core.remoteadb.RemoteAdbManager.Status
import io.github.shiaho777.logsleuth.app.ui.components.SleuthOutlinedButton
import io.github.shiaho777.logsleuth.app.ui.components.SleuthPrimaryButton
import io.github.shiaho777.logsleuth.app.ui.components.SleuthTonalButton
import io.github.shiaho777.logsleuth.app.ui.components.sleuthFieldColors
import ui.feice.mochi.basic.MochiButtonGroup
import ui.feice.mochi.basic.MochiIntField
import ui.feice.mochi.basic.MochiListTextFieldDefaults
import ui.feice.mochi.basic.MochiListTextFieldRow
import ui.feice.mochi.basic.MochiWavyProgressRing
import ui.feice.mochi.basic.Text
import ui.feice.mochi.theme.MochiTheme

@Composable
internal fun RemoteAdbCard(
    host: String,
    port: Int,
    onSave: (String, Int) -> Unit,
    viewModel: SettingsViewModel,
) {
    val remote by viewModel.remoteState.collectAsStateWithLifecycle()
    val hostLabel = stringResource(R.string.remote_host)
    val portLabel = stringResource(R.string.remote_port)
    var hostDraft by rememberSaveable(host) { mutableStateOf(host) }
    var portValue by rememberSaveable(port) { mutableIntStateOf(port) }
    val candidateHost = hostDraft.trim()
    val hasChanges = candidateHost != host || portValue != port
    val canTest = !hasChanges && remote.host == host && remote.port == port && host.isNotBlank()
    val isConnecting = remote.status == Status.CONNECTING
    val statusText = when (remote.status) {
        Status.IDLE -> stringResource(R.string.remote_status_idle)
        Status.CONNECTING -> stringResource(R.string.remote_status_connecting)
        Status.READY -> stringResource(R.string.remote_status_ready)
        Status.FAILED -> stringResource(R.string.remote_status_failed, remote.detail.orEmpty())
    }

    SettingsPanel {
        Column(Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SettingsStatus(
                    text = statusText,
                    icon = when (remote.status) {
                        Status.IDLE -> Icons.Outlined.LinkOff
                        Status.CONNECTING -> Icons.Outlined.Sync
                        Status.READY -> Icons.Outlined.CheckCircle
                        Status.FAILED -> Icons.Outlined.ErrorOutline
                    },
                    tone = when (remote.status) {
                        Status.READY -> SettingsStatusTone.ACTIVE
                        Status.FAILED -> SettingsStatusTone.ERROR
                        else -> SettingsStatusTone.NEUTRAL
                    },
                )
                Text(
                    stringResource(R.string.remote_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MochiListTextFieldRow(
                value = hostDraft,
                onValueChange = { hostDraft = it },
                modifier = Modifier.semantics { contentDescription = hostLabel },
                label = hostLabel,
                placeholder = hostLabel,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
            SettingsDivider()
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    portLabel,
                    modifier = Modifier.width(MochiListTextFieldDefaults.LabelWidth),
                    style = MochiTheme.textStyles.body,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                MochiIntField(
                    value = portValue,
                    onValueChange = { portValue = it },
                    valueRange = 1..65535,
                    placeholder = portLabel,
                    rangeError = stringResource(R.string.settings_remote_port_invalid),
                    colors = sleuthFieldColors(),
                    modifier = Modifier.weight(1f).semantics { contentDescription = portLabel },
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MochiButtonGroup(
                    modifier = Modifier.fillMaxWidth(),
                    spacing = 8.dp,
                ) {
                    SleuthTonalButton(
                        onClick = { onSave(candidateHost, portValue) },
                        enabled = hasChanges,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.save))
                    }
                    SleuthPrimaryButton(
                        onClick = viewModel::testRemoteConnection,
                        enabled = canTest && !isConnecting,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (isConnecting) MochiWavyProgressRing(progress = null, size = 24.dp, strokeWidth = 2.dp, amplitude = 1.dp)
                        Text(stringResource(if (isConnecting) R.string.remote_connecting else R.string.remote_test))
                    }
                }
                if (remote.status == Status.READY) {
                    SleuthOutlinedButton(onClick = viewModel::disconnectRemote, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.remote_disconnect))
                    }
                }
                if (remote.status == Status.FAILED) {
                    Text(
                        stringResource(R.string.remote_allow_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
