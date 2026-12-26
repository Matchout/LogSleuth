package io.github.shiaho777.logsleuth.app.ui.setup

import ui.feice.mochi.basic.MochiSurface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthGraphic
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthMark
import io.github.shiaho777.logsleuth.app.ui.theme.sleuthCardColor
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListIconTile
import ui.feice.mochi.list.MochiListLeadingStyle
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.basic.MochiMorphIndicator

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
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()),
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
            val onPrimary = MaterialTheme.colorScheme.onPrimary
            MochiSurface(
                shape = MochiRoundedRectangle(26.dp),
                color = sleuthCardColor(),
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            stringResource(R.string.welcome_sample_preview),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.headlineLarge,
                        )
                        MochiListIconTile(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                            contentColor = MaterialTheme.colorScheme.primary,
                            size = 96.dp,
                            cornerRadius = 28.dp,
                        ) {
                            SleuthGraphic(
                                R.drawable.sleuth_welcome,
                                Modifier.size(60.dp),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    MochiButton(
                        onClick = viewModel::openExample,
                        enabled = !state.opening,
                        style = MochiButtonStyle.Filled,
                        modifier = Modifier.fillMaxWidth(),
                        minHeight = 52.dp,
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Article, null, Modifier.size(20.dp), tint = onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.welcome_example), color = onPrimary, style = MaterialTheme.typography.labelLarge)
                    }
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
                    icon = Icons.Outlined.FiberManualRecord,
                    label = stringResource(R.string.welcome_capture),
                    enabled = !state.opening,
                    tileColor = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenSetup,
                )
            }
            if (state.opening) {
                MochiMorphIndicator(Modifier.align(Alignment.CenterHorizontally))
                Text(
                    stringResource(R.string.welcome_opening),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium,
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
    onClick: () -> Unit,
) {
    MochiListRow(
        title = label,
        onClick = onClick,
        enabled = enabled,
        leading = {
            MochiListIconTile(
                containerColor = tileColor.copy(alpha = 0.16f),
                contentColor = tileColor,
                size = MochiListDefaults.LeadingSize,
            ) {
                Icon(icon, null, Modifier.size(17.dp), tint = tileColor)
            }
        },
        chevron = true,
        leadingStyle = MochiListLeadingStyle.Tile,
    )
}
