package io.github.shiaho777.logsleuth.app.ui.filters

import androidx.compose.foundation.layout.Box
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.effect.scroll.mochiScrollIndicator
import ui.feice.mochi.basic.rememberMochiToastState
import io.github.shiaho777.logsleuth.app.ui.components.sleuthChipColors
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shiaho777.logsleuth.app.R
import ui.feice.mochi.basic.MochiDialogAction
import ui.feice.mochi.basic.MochiDialogActionRole
import ui.feice.mochi.basic.MochiFloatingActionButton
import ui.feice.mochi.basic.MochiButtonDefaults
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiChip
import ui.feice.mochi.basic.MochiSwitch
import io.github.shiaho777.logsleuth.app.core.filter.LogFilter
import io.github.shiaho777.logsleuth.app.core.logcat.LogLevel
import io.github.shiaho777.logsleuth.app.ui.components.EmptyState
import io.github.shiaho777.logsleuth.app.ui.components.SpringAlertDialog
import io.github.shiaho777.logsleuth.app.ui.theme.InstrumentTopBar
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import io.github.shiaho777.logsleuth.app.ui.theme.InstrumentBarIconButton
import io.github.shiaho777.logsleuth.app.ui.theme.InstrumentBackButton
import io.github.shiaho777.logsleuth.app.ui.components.SleuthIconButton
import io.github.shiaho777.logsleuth.app.ui.components.SleuthPrimaryButton
import io.github.shiaho777.logsleuth.app.ui.components.SleuthToastHost

@Composable
fun FiltersScreen(
    onBack: () -> Unit,
    viewModel: FiltersViewModel = hiltViewModel(),
) {
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<LogFilter?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showHelp by rememberSaveable { mutableStateOf(false) }
    val toast = rememberMochiToastState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val exportFailed = stringResource(R.string.save_failed)
    val importFailed = stringResource(R.string.filter_import_failed)
    val importOk = stringResource(R.string.filter_import_ok)
    val addPreset = {
        editing = null
        showEditor = true
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri: Uri? ->
        if (uri != null) {
            val text = viewModel.exportText()
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(text) }
                        ?: error("Cannot open preset export")
                    }.isSuccess
                }
                if (!saved) toast.show(exportFailed)
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                val count = text?.let { viewModel.importText(it) }
                toast.show(if (count == null) importFailed else importOk.format(count))
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            InstrumentTopBar(
                title = stringResource(R.string.filters_title),
                navigationIcon = { InstrumentBackButton(onClick = onBack) },
                actions = {
                    InstrumentBarIconButton(
                        onClick = { showHelp = true },
                        tooltip = stringResource(R.string.filter_rules_help),
                    ) {
                        Icon(Icons.Outlined.Info, stringResource(R.string.filter_rules_help), tint = MaterialTheme.colorScheme.onSurface)
                    }
                    InstrumentBarIconButton(
                        onClick = { importLauncher.launch(arrayOf("text/plain", "text/*")) },
                        tooltip = stringResource(R.string.filter_import),
                    ) {
                        Icon(Icons.Outlined.FileOpen, stringResource(R.string.filter_import), tint = MaterialTheme.colorScheme.onSurface)
                    }
                    InstrumentBarIconButton(
                        onClick = {
                            val stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm").format(LocalDateTime.now())
                            exportLauncher.launch("logsleuth-filters-$stamp.txt")
                        },
                        tooltip = stringResource(R.string.filter_export),
                    ) {
                        Icon(Icons.Outlined.FileDownload, stringResource(R.string.filter_export), tint = MaterialTheme.colorScheme.onSurface)
                    }
                },
            )
        },
        floatingActionButton = {
            MochiFloatingActionButton(
                onClick = addPreset,
                colors = MochiButtonDefaults.colors(MochiButtonStyle.Filled),
            ) {
                Icon(Icons.Outlined.Add, stringResource(R.string.filter_add), tint = MaterialTheme.colorScheme.onPrimary)
            }
        },
    ) { padding ->
        val content = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
        if (presets.isEmpty()) {
            EmptyState(text = stringResource(R.string.filters_empty), modifier = content) {
                SleuthPrimaryButton(onClick = addPreset) { Text(stringResource(R.string.filter_add)) }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = content.wrapContentSize(Alignment.TopCenter).widthIn(max = 700.dp).fillMaxSize()
                    .mochiScrollIndicator(listState, interactive = false),
                contentPadding = PaddingValues(start = 16.dp, top = 6.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(presets, key = { it.id }) { preset ->
                    PresetCard(
                        preset = preset,
                        modifier = Modifier.animateItem(),
                        onEdit = {
                            editing = preset
                            showEditor = true
                        },
                        onEnabled = { viewModel.setEnabled(preset, it) },
                        onChangeKind = { viewModel.setIncluding(preset, !preset.including) },
                        onDelete = { viewModel.delete(preset) },
                    )
                }
            }
        }
    }
        SleuthToastHost(toast)
    }

    if (showHelp) {
        SpringAlertDialog(
            onDismissRequest = { showHelp = false },
            title = stringResource(R.string.filter_rules_help),
            message = stringResource(R.string.filter_stack_hint),
            actions = listOf(
                MochiDialogAction(
                    label = stringResource(R.string.close),
                    role = MochiDialogActionRole.Primary,
                    onClick = { showHelp = false },
                ),
            ),
        )
    }

    if (showEditor) {
        FilterEditorDialog(
            initial = editing,
            apps = apps,
            onDismiss = { showEditor = false },
            onSave = { filter ->
                viewModel.save(filter)
                showEditor = false
            },
        )
    }
}

@Composable
private fun PresetCard(
    preset: LogFilter,
    modifier: Modifier,
    onEdit: () -> Unit,
    onEnabled: (Boolean) -> Unit,
    onChangeKind: () -> Unit,
    onDelete: () -> Unit,
) {
    val switchLabel = stringResource(R.string.filter_toggle_named, preset.name)
    val editLabel = stringResource(R.string.filter_edit)
    MochiListCard(modifier = modifier.fillMaxWidth()) {
        MochiListRow(
            title = preset.name,
            subtitle = presetSummary(preset),
            onClick = onEdit,
            chevron = true,
            modifier = Modifier.semantics { contentDescription = editLabel },
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MochiChip(
                label = stringResource(if (preset.including) R.string.filter_including else R.string.filter_excluding),
                selected = preset.including,
                onClick = onChangeKind,
                modifier = Modifier.heightIn(min = 48.dp),
                colors = sleuthChipColors(),
            )
            Spacer(Modifier.weight(1f))
            MochiSwitch(
                checked = preset.enabled,
                onCheckedChange = onEnabled,
                modifier = Modifier.semantics { contentDescription = switchLabel },
            )
            SleuthIconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun presetSummary(preset: LogFilter): String {
    val levels = preset.effectiveLevels
    val fields = listOf(
        R.string.filter_include_short to preset.query,
        R.string.filter_tag to preset.tagQuery,
        R.string.filter_exclude to preset.excludeQuery,
        R.string.filter_pid to preset.pid,
        R.string.filter_tid to preset.tid,
        R.string.filter_uid to preset.uid,
    ).filter { (_, value) -> value.isNotBlank() }
    val parts = mutableListOf(
        if (levels.size == LogLevel.entries.size) {
            stringResource(R.string.filter_levels_all)
        } else {
            levels.sortedBy { it.ordinal }.joinToString("+") { it.letter.toString() }
        },
    )
    fields.forEach { (title, value) ->
        parts += stringResource(R.string.filter_field_value, stringResource(title), value)
    }
    preset.packageName?.let { parts += it }
    if (preset.useRegex) parts += stringResource(R.string.filter_regex)
    return parts.joinToString("  ·  ")
}
