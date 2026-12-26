package io.github.shiaho777.logsleuth.app.mcp

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.PersistableBundle
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.shiaho777.logsleuth.app.R
import io.github.shiaho777.logsleuth.app.ui.components.SleuthOutlinedButton
import io.github.shiaho777.logsleuth.app.ui.components.SleuthPrimaryButton
import io.github.shiaho777.logsleuth.app.ui.settings.SettingsGroup
import io.github.shiaho777.logsleuth.app.ui.settings.SettingsPanel
import io.github.shiaho777.logsleuth.app.ui.settings.SettingsScaffold
import io.github.shiaho777.logsleuth.app.ui.settings.SettingsStatus
import io.github.shiaho777.logsleuth.app.ui.settings.SettingsStatusTone
import javax.inject.Inject
import ui.feice.mochi.basic.MochiButtonGroup
import ui.feice.mochi.basic.MochiSurface
import ui.feice.mochi.basic.MochiTaskProgressCard
import ui.feice.mochi.basic.Text
import ui.feice.mochi.shape.MochiRoundedRectangle

@HiltViewModel
internal class McpViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val status: McpStatus,
) : ViewModel() {
    val state = status.state
    fun start() {
        try {
            ContextCompat.startForegroundService(context, intent(McpService.ACTION_START))
        } catch (_: IllegalStateException) {
            status.set(McpState(failed = true))
        } catch (_: SecurityException) {
            status.set(McpState(failed = true))
        }
    }

    fun stop() {
        context.startService(intent(McpService.ACTION_STOP))
    }

    private fun intent(action: String) = Intent(context, McpService::class.java).setAction(action)
}

@Composable
internal fun McpScreen(onBack: () -> Unit, viewModel: McpViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val endpoint = state.endpoint
    val context = LocalContext.current
    val title = stringResource(R.string.mcp_title)
    SettingsScaffold(title = title, onBack = onBack) {
        SettingsGroup(R.string.settings_mcp_service) {
            SettingsPanel {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SettingsStatus(
                        text = stringResource(when {
                            state.failed -> R.string.mcp_failed
                            state.starting -> R.string.mcp_starting
                            endpoint != null -> R.string.mcp_running
                            else -> R.string.mcp_off
                        }),
                        icon = when {
                            state.failed -> Icons.Outlined.ErrorOutline
                            state.starting -> Icons.Outlined.Sync
                            endpoint != null -> Icons.Outlined.CheckCircle
                            else -> Icons.Outlined.PowerSettingsNew
                        },
                        tone = when {
                            state.failed -> SettingsStatusTone.ERROR
                            endpoint != null -> SettingsStatusTone.ACTIVE
                            else -> SettingsStatusTone.NEUTRAL
                        },
                    )
                    if (state.starting || state.activeCalls > 0) {
                        MochiTaskProgressCard(
                            title = stringResource(if (state.starting) R.string.mcp_starting else R.string.mcp_running),
                            progress = null,
                            status = if (state.activeCalls > 0) {
                                stringResource(R.string.mcp_active_calls, state.activeCalls)
                            } else {
                                null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Text(
                        stringResource(R.string.mcp_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (endpoint != null) {
                        MochiSurface(
                            shape = MochiRoundedRectangle(14.dp),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                        ) {
                            Text(
                                "127.0.0.1:$MCP_PORT",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                        MochiButtonGroup(modifier = Modifier.fillMaxWidth(), spacing = 10.dp) {
                            SleuthPrimaryButton(
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    val clip = ClipData.newPlainText(title, endpoint)
                                    clip.description.extras = PersistableBundle().apply {
                                        putBoolean("android.content.extra.IS_SENSITIVE", true)
                                    }
                                    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
                                },
                            ) { Text(stringResource(R.string.mcp_copy)) }
                            SleuthOutlinedButton(
                                modifier = Modifier.weight(1f),
                                onClick = viewModel::stop,
                            ) { Text(stringResource(R.string.mcp_stop)) }
                        }
                    } else {
                        SleuthPrimaryButton(
                            onClick = viewModel::start,
                            enabled = !state.starting,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        ) {
                            Text(stringResource(R.string.mcp_start))
                        }
                    }
                }
            }
        }
    }
}
