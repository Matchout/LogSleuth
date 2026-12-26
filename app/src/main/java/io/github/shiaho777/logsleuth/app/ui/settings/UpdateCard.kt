package io.github.shiaho777.logsleuth.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shiaho777.logsleuth.app.R
import io.github.shiaho777.logsleuth.app.core.update.DlStatus
import io.github.shiaho777.logsleuth.app.core.update.ReleaseInfo
import io.github.shiaho777.logsleuth.app.core.update.UpdateUiState
import io.github.shiaho777.logsleuth.app.ui.components.SleuthIconButton
import io.github.shiaho777.logsleuth.app.ui.components.SleuthPrimaryButton
import io.github.shiaho777.logsleuth.app.ui.components.SleuthTextButton
import io.github.shiaho777.logsleuth.app.ui.components.SleuthTonalButton
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthIcon
import java.util.Locale
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiHorizontalDivider
import ui.feice.mochi.basic.MochiIconButton
import ui.feice.mochi.basic.MochiTaskProgressCard
import ui.feice.mochi.basic.MochiWavyProgressRing
import ui.feice.mochi.basic.Text
import ui.feice.mochi.effect.content.mochiAnimateHeight
import ui.feice.mochi.effect.glow.mochiPressIndication
import ui.feice.mochi.list.MochiListDisclosure
import ui.feice.mochi.list.MochiListRow

@Composable
internal fun UpdateCard(
    state: UpdateUiState,
    onCheck: () -> Unit,
    onDownload: (ReleaseInfo) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
    onOpenRelease: (ReleaseInfo) -> Unit,
) {
    SettingsPanel {
        Column(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CheckButton(state.checking, onCheck)

                state.checkError?.let { err ->
                    Text(
                        stringResource(R.string.update_failed, err),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (!state.checking && state.checkError == null && state.latest != null) {
                    if (state.updateAvailable) {
                        UpdateAvailableBody(
                            state.latest!!, state, onDownload,
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SleuthIcon(
                                Icons.Filled.CheckCircle, null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                stringResource(R.string.update_up_to_date),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // One shared download block — covers update downloads, history-row
                // downloads, and transfers restored after a restart.
                state.dlRelease?.takeIf { state.dlStatus != DlStatus.NONE }?.let { r ->
                    DownloadBlock(r, state, onPause, onResume, onCancel, onInstall)
                }
            }

            if (state.releases.isNotEmpty()) {
                MochiHorizontalDivider()
                VersionHistory(state.releases, state.dlRelease?.tag, onDownload, onOpenRelease)
            }
        }
    }
}

@Composable
private fun CheckButton(checking: Boolean, onCheck: () -> Unit) {
    SleuthTonalButton(onClick = onCheck, enabled = !checking) {
        if (checking) {
            MochiWavyProgressRing(progress = null, size = 24.dp, strokeWidth = 2.dp, amplitude = 1.dp)
            Spacer(Modifier.width(8.dp))
        }
        Text(stringResource(if (checking) R.string.update_checking else R.string.update_check))
    }
}

/** Update-available panel: release meta, notes, and the download trigger. */
@Composable
private fun UpdateAvailableBody(
    release: ReleaseInfo,
    state: UpdateUiState,
    onDownload: (ReleaseInfo) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.update_available, release.tag),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        release.apkName?.let {
            Text(
                "$it · ${formatBytes(release.apkSize)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (release.notes.isNotBlank()) {
            var expanded by remember { mutableStateOf(false) }
            Text(
                release.notes.trim(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.mochiAnimateHeight()
                    .clickable(interactionSource = null, indication = mochiPressIndication()) { expanded = !expanded },
            )
        }

        val transferring = state.dlRelease?.tag == release.tag &&
            state.dlStatus != DlStatus.NONE && state.dlStatus != DlStatus.FAILED
        when {
            // Progress and pause/cancel live in the shared block below.
            transferring -> Unit
            release.apkUrl == null -> Text(
                stringResource(R.string.update_no_apk),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> SleuthPrimaryButton(onClick = { onDownload(release) }, Modifier.fillMaxWidth()) {
                SleuthIcon(Icons.Filled.Download, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.update_download))
            }
        }
    }
}

/** Progress card + pause/resume/cancel/install controls. */
@Composable
private fun DownloadBlock(
    release: ReleaseInfo,
    state: UpdateUiState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
) {
    val progress = if (state.dlTotalBytes > 0) {
        (state.dlDoneBytes.toFloat() / state.dlTotalBytes).coerceIn(0f, 1f)
    } else {
        null
    }
    val detail = if (state.dlStatus == DlStatus.RUNNING) {
        "${formatBytes(state.dlBps)}/s"
    } else {
        statusLabel(state.dlStatus)
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        MochiTaskProgressCard(
            title = release.apkName ?: release.tag,
            progress = progress,
            status = stringResource(
                R.string.update_progress,
                formatBytes(state.dlDoneBytes),
                formatBytes(state.dlTotalBytes),
                detail,
            ),
            action = {
                when (state.dlStatus) {
                    DlStatus.RUNNING -> MochiIconButton(
                        onClick = onPause,
                        style = MochiButtonStyle.Text,
                    ) {
                        SleuthIcon(
                            Icons.Filled.Pause,
                            contentDescription = stringResource(R.string.update_pause),
                        )
                    }
                    DlStatus.PAUSED, DlStatus.FAILED -> MochiIconButton(
                        onClick = onResume,
                        style = MochiButtonStyle.Text,
                    ) {
                        SleuthIcon(
                            Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.update_resume),
                        )
                    }
                    DlStatus.DONE -> SleuthPrimaryButton(
                        onClick = onInstall,
                        minHeight = 36.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(stringResource(R.string.update_install, release.tag), maxLines = 1)
                    }
                    DlStatus.NONE -> Unit
                }
            },
        )
        state.dlError?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        SleuthTextButton(onClick = onCancel) {
            Text(
                stringResource(R.string.update_cancel),
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun VersionHistory(
    releases: List<ReleaseInfo>,
    downloadingTag: String?,
    onDownload: (ReleaseInfo) -> Unit,
    onOpenRelease: (ReleaseInfo) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    MochiListDisclosure(
        title = stringResource(R.string.update_history),
        expanded = open,
        onExpandedChange = { open = it },
    ) {
        releases.forEachIndexed { index, r ->
            if (index > 0) SettingsDivider()
            val subtitle = listOfNotNull(
                r.publishedAt.takeIf { it.isNotBlank() },
                r.apkName?.let { "$it · ${formatBytes(r.apkSize)}" },
            ).joinToString(" · ").ifBlank { null }
            MochiListRow(
                title = r.tag,
                subtitle = subtitle,
                onClick = { onOpenRelease(r) },
                trailing = if (r.apkUrl != null && r.tag != downloadingTag) {
                    {
                        SleuthIconButton(onClick = { onDownload(r) }) {
                            SleuthIcon(
                                Icons.Filled.Download,
                                contentDescription = stringResource(R.string.update_download),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                } else {
                    null
                },
            )
        }
    }
}

@Composable
private fun statusLabel(status: DlStatus): String = stringResource(
    when (status) {
        DlStatus.PAUSED -> R.string.update_status_paused
        DlStatus.DONE -> R.string.update_status_done
        DlStatus.FAILED -> R.string.update_status_failed
        else -> R.string.update_status_paused
    },
)

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1L shl 30 -> String.format(Locale.US, "%.1f GB", bytes / 1073741824.0)
    bytes >= 1L shl 20 -> String.format(Locale.US, "%.1f MB", bytes / 1048576.0)
    bytes >= 1L shl 10 -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    else -> "$bytes B"
}
