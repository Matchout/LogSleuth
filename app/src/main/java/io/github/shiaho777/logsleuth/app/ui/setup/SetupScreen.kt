package io.github.shiaho777.logsleuth.app.ui.setup

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Cable
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shiaho777.logsleuth.app.R
import io.github.shiaho777.logsleuth.app.core.root.RootStatus
import io.github.shiaho777.logsleuth.app.core.shizuku.ShizukuStatus
import io.github.shiaho777.logsleuth.app.data.prefs.AppLocales
import io.github.shiaho777.logsleuth.app.ui.components.SetupLanguageMenu
import io.github.shiaho777.logsleuth.app.ui.components.SleuthLinkRow
import io.github.shiaho777.logsleuth.app.ui.components.SleuthOutlinedButton
import io.github.shiaho777.logsleuth.app.ui.components.SleuthPrimaryButton
import io.github.shiaho777.logsleuth.app.ui.components.SleuthToastHost
import io.github.shiaho777.logsleuth.app.ui.components.SleuthTonalButton
import io.github.shiaho777.logsleuth.app.ui.components.sleuthScroll
import io.github.shiaho777.logsleuth.app.ui.theme.InstrumentBackButton
import io.github.shiaho777.logsleuth.app.ui.theme.InstrumentTopBar
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthGraphic
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthIcon
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthMotion
import io.github.shiaho777.logsleuth.app.ui.theme.isNarrowWindow
import io.github.shiaho777.logsleuth.app.ui.theme.sleuthCardColor
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import ui.feice.mochi.basic.MochiHorizontalDivider
import ui.feice.mochi.basic.MochiLogView
import ui.feice.mochi.basic.MochiLogViewDefaults
import ui.feice.mochi.basic.MochiSurface
import ui.feice.mochi.basic.Text
import ui.feice.mochi.basic.rememberMochiToastState
import ui.feice.mochi.effect.content.MochiMorphIcon
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.list.MochiListIconTile
import ui.feice.mochi.list.MochiListLeadingStyle
import ui.feice.mochi.list.MochiListSectionHeader
import ui.feice.mochi.list.MochiListStatusChip
import ui.feice.mochi.shape.MochiRoundedRectangle

private enum class SetupMethod {
    SHIZUKU, ADB, ROOT, COLLAPSED
}

private enum class MethodState {
    INACTIVE, WAITING, READY, DENIED
}

@Composable
fun SetupScreen(
    onDone: () -> Unit,
    onBack: () -> Unit,
    viewModel: SetupViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toast = rememberMochiToastState()
    val scope = rememberCoroutineScope()
    var preferredMethod by rememberSaveable { mutableStateOf<SetupMethod?>(null) }
    val expandedMethod = preferredMethod ?: when {
        state.shizukuStatus == ShizukuStatus.READY -> SetupMethod.SHIZUKU
        state.rootStatus == RootStatus.READY -> SetupMethod.ROOT
        state.readLogsGranted -> SetupMethod.ADB
        else -> SetupMethod.SHIZUKU
    }
    fun toggleMethod(method: SetupMethod) {
        preferredMethod = if (expandedMethod == method) SetupMethod.COLLAPSED else method
    }

    var finishing by remember { mutableStateOf(false) }
    val finish = {
        if (!finishing) {
            finishing = true
            viewModel.markSetupCompleted()
            onDone()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
    LaunchedEffect(state.granted, settings?.setupCompleted) {
        if (state.granted && settings?.setupCompleted == false) finish()
    }

    val shizukuOpenFailed = stringResource(R.string.setup_shizuku_open_failed)
    val adbMissing = stringResource(R.string.setup_adb_missing)
    val adbFound = stringResource(R.string.setup_adb_granted)
    val copied = stringResource(R.string.setup_command_copied)
    fun openShizuku(intent: Intent?) {
        val opened = if (intent == null) {
            false
        } else {
            try {
                context.startActivity(intent)
                true
            } catch (_: ActivityNotFoundException) {
                false
            } catch (_: SecurityException) {
                false
            }
        }
        if (!opened) {
            viewModel.refresh()
            scope.launch { toast.show(shizukuOpenFailed) }
        }
    }

    Box(Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            InstrumentTopBar(
                title = stringResource(R.string.setup_title),
                navigationIcon = { InstrumentBackButton(onClick = onBack) },
                actions = {
                    SetupLanguageMenu(current = settings?.language ?: AppLocales.SYSTEM) { tag ->
                        viewModel.setLanguage(tag)
                        AppLocales.applyFromUi(context, tag)
                    }
                },
            )
        },
        bottomBar = {
            MochiSurface(shape = androidx.compose.ui.graphics.RectangleShape, color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    MochiHorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    val action = Modifier.widthIn(max = 560.dp).fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp).heightIn(min = 48.dp)
                    if (state.granted) {
                        SleuthPrimaryButton(onClick = finish, modifier = action, enabled = !finishing) {
                            Text(stringResource(R.string.setup_continue))
                        }
                    } else {
                        SleuthOutlinedButton(onClick = finish, modifier = action, enabled = !finishing) {
                            Text(stringResource(R.string.setup_skip))
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
                .sleuthScroll(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()
                    .padding(start = 16.dp, top = 6.dp, end = 16.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SetupSummary(
                    granted = state.granted,
                    showAdbPrompt = expandedMethod != SetupMethod.ADB && state.readLogsGranted &&
                        state.shizukuStatus != ShizukuStatus.READY && state.rootStatus != RootStatus.READY &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                )
                MochiListSectionHeader(
                    text = stringResource(R.string.setup_method_heading),
                    modifier = Modifier.padding(start = 4.dp, top = 6.dp).semantics { heading() },
                )

                val shizukuReady = state.shizukuStatus == ShizukuStatus.READY
                MethodCard(
                    title = R.string.setup_shizuku_title,
                    icon = Icons.Outlined.Cable,
                    status = when (state.shizukuStatus) {
                        ShizukuStatus.NOT_INSTALLED -> R.string.setup_shizuku_not_installed
                        ShizukuStatus.NOT_RUNNING -> R.string.setup_shizuku_not_running
                        ShizukuStatus.PERMISSION_REQUIRED -> R.string.setup_shizuku_needs_permission
                        ShizukuStatus.READY -> R.string.setup_shizuku_ready
                    },
                    state = if (shizukuReady) MethodState.READY else MethodState.INACTIVE,
                    expanded = expandedMethod == SetupMethod.SHIZUKU,
                    onToggle = { toggleMethod(SetupMethod.SHIZUKU) },
                ) {
                    MethodDescription(
                        when (state.shizukuStatus) {
                            ShizukuStatus.NOT_INSTALLED, ShizukuStatus.READY -> R.string.setup_shizuku_desc
                            ShizukuStatus.NOT_RUNNING -> R.string.setup_shizuku_start_hint
                            ShizukuStatus.PERMISSION_REQUIRED -> R.string.setup_shizuku_permission_hint
                        },
                    )
                    when (state.shizukuStatus) {
                        ShizukuStatus.NOT_INSTALLED -> SleuthTonalButton(onClick = {
                            openShizuku(Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/")))
                        }) { Text(stringResource(R.string.setup_get_shizuku)) }

                        ShizukuStatus.NOT_RUNNING -> SleuthTonalButton(onClick = {
                            openShizuku(context.packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api"))
                        }) { Text(stringResource(R.string.setup_open_shizuku)) }

                        ShizukuStatus.PERMISSION_REQUIRED -> SleuthTonalButton(onClick = viewModel::requestShizukuPermission) {
                            Text(stringResource(R.string.setup_grant_shizuku))
                        }

                        ShizukuStatus.READY -> Unit
                    }
                }

                MethodCard(
                    title = R.string.setup_adb_title,
                    icon = Icons.Outlined.Terminal,
                    status = if (state.readLogsGranted) R.string.setup_adb_granted else R.string.setup_adb_ungranted,
                    state = if (state.readLogsGranted) MethodState.READY else MethodState.INACTIVE,
                    expanded = expandedMethod == SetupMethod.ADB,
                    onToggle = { toggleMethod(SetupMethod.ADB) },
                ) {
                    MethodDescription(R.string.setup_adb_desc)
                    MochiLogView(
                        lines = remember(viewModel.adbCommand) { persistentListOf(viewModel.adbCommand) },
                        followTail = false,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        colors = MochiLogViewDefaults.colors(
                            container = MaterialTheme.colorScheme.surfaceContainerHigh,
                            content = MaterialTheme.colorScheme.onSurface,
                        ),
                        shape = MochiRoundedRectangle(16.dp),
                        contentPadding = PaddingValues(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        MethodDescription(R.string.setup_adb_prompt_hint)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SleuthTonalButton(onClick = {
                            viewModel.copyAdbCommand()
                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                                scope.launch { toast.show(copied) }
                            }
                        }) {
                            SleuthIcon(Icons.Outlined.ContentCopy, null, Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(stringResource(R.string.setup_copy_command))
                        }
                        SleuthOutlinedButton(onClick = {
                            val found = viewModel.refresh()
                            scope.launch { toast.show(if (found) adbFound else adbMissing) }
                        }) {
                            SleuthIcon(Icons.Outlined.Refresh, null, Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(stringResource(R.string.setup_recheck))
                        }
                    }
                }

                MethodCard(
                    title = R.string.setup_root_title,
                    icon = Icons.Outlined.Security,
                    status = when (state.rootStatus) {
                        RootStatus.UNKNOWN -> R.string.setup_root_unknown
                        RootStatus.CHECKING -> R.string.setup_root_checking
                        RootStatus.READY -> R.string.setup_root_ready
                        RootStatus.DENIED -> R.string.setup_root_denied
                    },
                    state = when (state.rootStatus) {
                        RootStatus.UNKNOWN -> MethodState.INACTIVE
                        RootStatus.CHECKING -> MethodState.WAITING
                        RootStatus.READY -> MethodState.READY
                        RootStatus.DENIED -> MethodState.DENIED
                    },
                    expanded = expandedMethod == SetupMethod.ROOT,
                    onToggle = { toggleMethod(SetupMethod.ROOT) },
                ) {
                    MethodDescription(
                        if (state.rootStatus == RootStatus.DENIED) R.string.setup_root_retry_hint else R.string.setup_root_desc,
                    )
                    if (state.rootStatus == RootStatus.UNKNOWN || state.rootStatus == RootStatus.DENIED) {
                        SleuthTonalButton(onClick = viewModel::requestRoot) {
                            Text(stringResource(R.string.setup_root_grant))
                        }
                    }
                }
            }
        }
    }
        SleuthToastHost(toast)
    }
}

@Composable
private fun SetupSummary(granted: Boolean, showAdbPrompt: Boolean) {
    val colors = MaterialTheme.colorScheme
    MochiSurface(
        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = MochiRoundedRectangle(26.dp),
        color = sleuthCardColor(),
        contentColor = colors.onSurface,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MochiListIconTile(
                containerColor = colors.primary.copy(alpha = 0.12f),
                contentColor = colors.primary,
                size = 44.dp,
                cornerRadius = 14.dp,
            ) {
                if (granted) {
                    SleuthIcon(Icons.Filled.CheckCircle, null, Modifier.size(24.dp), tint = colors.primary)
                } else {
                    SleuthGraphic(R.drawable.sleuth_access, Modifier.size(28.dp))
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    stringResource(if (granted) R.string.setup_access_ready else R.string.setup_choose_method),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (!granted) {
                    Text(stringResource(R.string.setup_choose_method_desc), style = MaterialTheme.typography.bodyMedium)
                } else if (showAdbPrompt) {
                    Text(stringResource(R.string.setup_adb_prompt_hint), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun MethodCard(
    @StringRes title: Int,
    icon: ImageVector,
    @StringRes status: Int,
    state: MethodState,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val narrow = isNarrowWindow()
    val statusColor = when (state) {
        MethodState.READY -> colors.primary
        MethodState.DENIED -> colors.error
        else -> colors.onSurfaceVariant
    }
    val statusIcon = when (state) {
        MethodState.READY -> Icons.Filled.CheckCircle
        MethodState.DENIED -> Icons.Outlined.ErrorOutline
        MethodState.WAITING -> Icons.Outlined.Schedule
        MethodState.INACTIVE -> null
    }
    val expandState = stringResource(if (expanded) R.string.filter_state_expanded else R.string.filter_state_collapsed)

    MochiListCard(
        modifier = Modifier.fillMaxWidth(),
        showDividers = false,
        animateHeight = false,
    ) {
        Column(Modifier.fillMaxWidth()) {
            SleuthLinkRow(
                title = stringResource(title),
                status = {
                    MochiListStatusChip(
                        text = stringResource(status),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        icon = statusIcon?.let { image ->
                            { tint -> SleuthIcon(image, null, Modifier.size(14.dp), tint = tint) }
                        },
                        containerColor = statusColor.copy(alpha = 0.12f),
                        contentColor = statusColor,
                    )
                },
                leading = if (narrow) null else ({
                    MochiListIconTile(
                        containerColor = colors.primary.copy(alpha = if (expanded) 0.16f else 0.08f),
                        contentColor = colors.primary,
                        size = 34.dp,
                        cornerRadius = 10.dp,
                    ) {
                        SleuthIcon(icon, null, Modifier.size(19.dp), tint = colors.primary)
                    }
                }),
                leadingStyle = MochiListLeadingStyle.Tile,
                leadingSize = 34.dp,
                trailing = {
                    MochiMorphIcon(
                        if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                        size = 22.dp,
                        tint = colors.onSurfaceVariant,
                    )
                },
                onClick = onToggle,
                modifier = Modifier.semantics { stateDescription = expandState },
            )
            AnimatedVisibility(visible = expanded, enter = SleuthMotion.expand(), exit = SleuthMotion.collapse()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MochiHorizontalDivider(thickness = 0.5.dp, color = colors.outlineVariant)
                    content()
                }
            }
        }
    }
}

@Composable
private fun MethodDescription(@StringRes label: Int) {
    Text(
        stringResource(label),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
