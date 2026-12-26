package io.github.shiaho777.logsleuth.app.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Cable
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shiaho777.logsleuth.app.R
import io.github.shiaho777.logsleuth.app.core.logcat.AccessKind
import io.github.shiaho777.logsleuth.app.ui.guide.tourTarget
import io.github.shiaho777.logsleuth.app.ui.theme.InstrumentTopBar
import ui.feice.mochi.basic.MochiSkeleton
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.shape.MochiRoundedRectangle
import io.github.shiaho777.logsleuth.app.ui.theme.InstrumentBackButton

internal enum class SettingsPage(
    val path: String,
    @get:StringRes val title: Int,
    @get:StringRes val summary: Int,
    val icon: ImageVector,
) {
    ACCESS("access", R.string.settings_section_access, R.string.settings_access, Icons.Outlined.Cable),
    STREAM("stream", R.string.settings_section_stream, R.string.settings_stream_summary, Icons.AutoMirrored.Outlined.Article),
    RECORDING("recording", R.string.settings_section_recording, R.string.settings_recording_summary, Icons.Outlined.Videocam),
    CRASHES("crashes", R.string.settings_section_crashes, R.string.settings_crashes_summary, Icons.Outlined.BugReport),
    AUTOMATION("automation", R.string.settings_section_automation, R.string.settings_automation_summary, Icons.Outlined.Tune),
    PREFERENCES("preferences", R.string.settings_section_preferences, R.string.settings_preferences_summary, Icons.Outlined.Settings),
    ABOUT("about", R.string.settings_about, R.string.settings_about_summary, Icons.Outlined.Info),
}

@Composable
internal fun SettingsScreen(
    onOpenPage: (SettingsPage) -> Unit,
    onOpenMcp: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val access by viewModel.access.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshAccess() }

    SettingsScaffold(
        title = stringResource(R.string.settings_title),
        modifier = Modifier.tourTarget("settingsContent"),
    ) {
        SettingsGroup(R.string.settings_group_diagnostics) {
            SettingsPanel {
                SettingsLink(
                    title = stringResource(SettingsPage.ACCESS.title),
                    subtitle = access.kind.label(),
                    icon = SettingsPage.ACCESS.icon,
                    tileColor = MaterialTheme.colorScheme.primary,
                    onClick = { onOpenPage(SettingsPage.ACCESS) },
                    index = 0, count = 4,
                )
                SettingsDivider()
                SettingsPageLink(SettingsPage.STREAM, onOpenPage, 1, 4)
                SettingsDivider()
                SettingsPageLink(SettingsPage.RECORDING, onOpenPage, 2, 4)
                SettingsDivider()
                SettingsPageLink(SettingsPage.CRASHES, onOpenPage, 3, 4)
            }
        }
        SettingsGroup(R.string.settings_group_integrations) {
            SettingsPanel {
                SettingsPageLink(SettingsPage.AUTOMATION, onOpenPage, 0, 2)
                SettingsDivider()
                SettingsLink(
                    title = stringResource(R.string.mcp_title),
                    subtitle = stringResource(R.string.settings_mcp_summary),
                    icon = Icons.Outlined.SmartToy,
                    tileColor = MaterialTheme.colorScheme.tertiary,
                    onClick = onOpenMcp,
                    index = 1, count = 2,
                )
            }
        }
        SettingsGroup(R.string.settings_group_app) {
            SettingsPanel {
                SettingsPageLink(SettingsPage.PREFERENCES, onOpenPage, 0, 2)
                SettingsDivider()
                SettingsPageLink(SettingsPage.ABOUT, onOpenPage, 1, 2)
            }
        }
    }
}

@Composable
private fun SettingsPageLink(page: SettingsPage, onOpenPage: (SettingsPage) -> Unit, index: Int, count: Int) {
    val colors = MaterialTheme.colorScheme
    val tileColor = when (page) {
        SettingsPage.ACCESS -> colors.primary
        SettingsPage.STREAM -> colors.tertiary
        SettingsPage.RECORDING -> colors.secondary
        SettingsPage.CRASHES -> colors.error
        SettingsPage.AUTOMATION -> colors.primary
        SettingsPage.PREFERENCES -> colors.secondary
        SettingsPage.ABOUT -> colors.onSurfaceVariant
    }
    SettingsLink(
        title = stringResource(page.title),
        subtitle = stringResource(page.summary),
        icon = page.icon,
        tileColor = tileColor,
        onClick = { onOpenPage(page) },
        index = index, count = count,
    )
}

@Composable
internal fun SettingsDetailScreen(
    page: SettingsPage,
    onBack: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenAutomation: () -> Unit,
    onOpenWelcome: () -> Unit,
    onOpenGuide: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    SettingsScaffold(title = stringResource(page.title), onBack = onBack) {
        val currentSettings = settings
        if (currentSettings == null) {
            SettingsSkeleton()
        } else {
            when (page) {
                SettingsPage.ACCESS -> AccessSettings(currentSettings, viewModel, onOpenSetup)
                SettingsPage.STREAM -> StreamSettings(currentSettings, viewModel)
                SettingsPage.RECORDING -> RecordingSettings(currentSettings, viewModel)
                SettingsPage.CRASHES -> CrashSettings(currentSettings, viewModel)
                SettingsPage.AUTOMATION -> AutomationSettings(currentSettings, viewModel, onOpenAutomation)
                SettingsPage.PREFERENCES -> AppPreferences(currentSettings, viewModel)
                SettingsPage.ABOUT -> AboutSettings(viewModel, onOpenWelcome, onOpenGuide)
            }
        }
    }
}

@Composable
private fun SettingsSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(MochiListDefaults.SectionSpacing)) {
        repeat(2) {
            Column(verticalArrangement = Arrangement.spacedBy(MochiListDefaults.HeaderGap)) {
                MochiSkeleton(loading = true, shape = MochiRoundedRectangle(8.dp)) {
                    Box(Modifier.padding(start = 4.dp).width(120.dp).height(16.dp))
                }
                MochiSkeleton(
                    loading = true,
                    shape = MochiRoundedRectangle(MochiListDefaults.SectionCorner),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(Modifier.fillMaxWidth().height(172.dp))
                }
            }
        }
    }
}

@Composable
internal fun SettingsScaffold(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val scroll = rememberScrollState()
    Scaffold(
        topBar = {
            InstrumentTopBar(
                title = title,
                navigationIcon = if (onBack != null) ({ InstrumentBackButton(onClick = onBack) }) else null,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .then(modifier)
                .imePadding()
                .verticalScroll(scroll),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.widthIn(max = 580.dp).fillMaxWidth()
                    .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(MochiListDefaults.SectionSpacing),
            ) {
                content()
            }
        }
    }
}

@Composable
internal fun AccessKind.label(): String = stringResource(
    when (this) {
        AccessKind.SHIZUKU -> R.string.settings_access_shizuku
        AccessKind.ROOT -> R.string.settings_access_root
        AccessKind.READ_LOGS -> R.string.settings_access_adb
        AccessKind.REMOTE_ADB -> R.string.settings_access_remote
        AccessKind.NONE -> R.string.no_access_title
    },
)


@Composable
internal fun SettingsTopBar(title: String, onBack: (() -> Unit)?) {
    InstrumentTopBar(
        title = title,
        navigationIcon = if (onBack != null) ({ InstrumentBackButton(onClick = onBack) }) else null,
    )
}
