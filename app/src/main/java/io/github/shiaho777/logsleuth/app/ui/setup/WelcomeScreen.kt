package io.github.shiaho777.logsleuth.app.ui.setup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shiaho777.logsleuth.app.R
import io.github.shiaho777.logsleuth.app.core.importer.LogImporter
import io.github.shiaho777.logsleuth.app.ui.components.SleuthLinkRow
import io.github.shiaho777.logsleuth.app.ui.components.SleuthPrimaryButton
import io.github.shiaho777.logsleuth.app.ui.components.sleuthScroll
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthGraphic
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthIcon
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthMark
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthMotion
import ui.feice.mochi.basic.MochiSurface
import ui.feice.mochi.basic.MochiWavyProgressBar
import ui.feice.mochi.basic.Text
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListIconTile
import ui.feice.mochi.list.MochiListLeadingStyle
import ui.feice.mochi.list.MochiListSection

@Composable
fun WelcomeScreen(
    onOpenSession: (Long) -> Unit,
    onOpenSetup: () -> Unit,
    onOpenSessions: () -> Unit,
    viewModel: WelcomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.import(uri)
    }
    LaunchedEffect(state.openedSessionId) {
        val id = state.openedSessionId ?: return@LaunchedEffect
        viewModel.clearResult()
        onOpenSession(id)
    }

    Box(
        Modifier.fillMaxSize().statusBarsPadding().sleuthScroll(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SleuthMark(Modifier.size(30.dp))
                Text(
                    stringResource(R.string.app_name),
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            val colors = MaterialTheme.colorScheme
            MochiSurface(
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.primaryContainer,
                contentColor = colors.onPrimaryContainer,
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SleuthGraphic(R.drawable.sleuth_welcome, Modifier.size(56.dp), tint = colors.onPrimaryContainer)
                    Text(
                        stringResource(R.string.welcome_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.onPrimaryContainer,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        stringResource(R.string.welcome_description),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onPrimaryContainer,
                    )
                    SleuthPrimaryButton(
                        onClick = onOpenSetup,
                        enabled = !state.opening,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        minHeight = 52.dp,
                    ) {
                        SleuthIcon(Icons.Outlined.FiberManualRecord, null, Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.welcome_capture), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            AnimatedVisibility(visible = state.opening, enter = SleuthMotion.expand(), exit = SleuthMotion.collapse()) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MochiWavyProgressBar(progress = null, modifier = Modifier.fillMaxWidth())
                    Text(
                        stringResource(R.string.welcome_opening),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            MochiListSection {
                WelcomeAction(
                    icon = Icons.Outlined.FolderOpen,
                    label = stringResource(R.string.welcome_import),
                    enabled = !state.opening,
                    tileColor = MaterialTheme.colorScheme.primary,
                    onClick = { importLauncher.launch(LogImporter.documentTypes()) },
                )
                WelcomeAction(
                    icon = Icons.Outlined.History,
                    label = stringResource(R.string.welcome_saved_sessions),
                    enabled = !state.opening,
                    tileColor = MaterialTheme.colorScheme.tertiary,
                    onClick = onOpenSessions,
                )
            }
            MochiListSection {
                WelcomeAction(
                    icon = Icons.AutoMirrored.Outlined.Article,
                    label = stringResource(R.string.welcome_example),
                    subtitle = stringResource(R.string.welcome_sample_preview),
                    enabled = !state.opening,
                    tileColor = colors.secondary,
                    onClick = viewModel::openExample,
                )
            }
            state.error?.let {
                Text(stringResource(it), Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}


@Composable
private fun WelcomeAction(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    tileColor: Color,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    SleuthLinkRow(
        title = label,
        subtitle = subtitle,
        onClick = onClick,
        enabled = enabled,
        leading = {
            MochiListIconTile(
                containerColor = tileColor.copy(alpha = 0.16f),
                contentColor = tileColor,
                size = MochiListDefaults.LeadingSize,
            ) {
                SleuthIcon(icon, null, Modifier.size(17.dp), tint = tileColor)
            }
        },
        chevron = true,
        leadingStyle = MochiListLeadingStyle.Tile,
    )
}
