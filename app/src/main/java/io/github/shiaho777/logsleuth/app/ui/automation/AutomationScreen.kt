package io.github.shiaho777.logsleuth.app.ui.automation

import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.effect.scroll.mochiScrollIndicator
import ui.feice.mochi.basic.MochiButtonDefaults
import ui.feice.mochi.basic.MochiFloatingActionButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shiaho777.logsleuth.app.R
import ui.feice.mochi.basic.MochiDialogAction
import ui.feice.mochi.basic.MochiDialogActionRole
import io.github.shiaho777.logsleuth.app.core.automation.AutomationRule
import io.github.shiaho777.logsleuth.app.ui.components.SpringAlertDialog
import io.github.shiaho777.logsleuth.app.ui.settings.SettingsLink
import io.github.shiaho777.logsleuth.app.ui.settings.SettingsPanel
import io.github.shiaho777.logsleuth.app.ui.settings.SettingsTopBar
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiIconButton
import ui.feice.mochi.basic.MochiSwitch
import io.github.shiaho777.logsleuth.app.ui.components.SleuthPrimaryButton

@Composable
fun AutomationScreen(
    onBack: () -> Unit,
    viewModel: AutomationViewModel = hiltViewModel(),
) {
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val sourceApps by viewModel.sourceApps.collectAsStateWithLifecycle()
    val draft = viewModel.draft
    val listState = rememberLazyListState()
    var showSetup by rememberSaveable { mutableStateOf(false) }
    val addRule = {
        viewModel.edit(AutomationRule())
    }

    Scaffold(
        topBar = { SettingsTopBar(stringResource(R.string.automation_title), onBack) },
        floatingActionButton = {
            if (rules.isNotEmpty()) {
                MochiFloatingActionButton(
                    onClick = addRule,
                    colors = MochiButtonDefaults.colors(MochiButtonStyle.Filled),
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = stringResource(R.string.automation_add),
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.widthIn(max = 580.dp).fillMaxSize().mochiScrollIndicator(listState, interactive = false),
                contentPadding = PaddingValues(
                    start = 16.dp, top = 6.dp, end = 16.dp, bottom = if (rules.isEmpty()) 24.dp else 88.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    SettingsPanel {
                        SettingsLink(
                            title = stringResource(R.string.settings_automation_setup),
                            icon = Icons.AutoMirrored.Outlined.HelpOutline,
                            onClick = { showSetup = true },
                        )
                    }
                }
                if (rules.isEmpty()) {
                    item {
                        SettingsPanel {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    stringResource(R.string.automation_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                SleuthPrimaryButton(onClick = addRule) {
                                    Text(stringResource(R.string.automation_add))
                                }
                            }
                        }
                    }
                }
                items(rules, key = { it.id }) { rule ->
                    AutomationRuleRow(
                        rule = rule,
                        onEdit = { viewModel.edit(rule) },
                        onEnabled = { viewModel.setEnabled(rule, it) },
                        onDelete = { viewModel.delete(rule) },
                    )
                }
            }
        }
    }

    if (showSetup) {
        SpringAlertDialog(
            onDismissRequest = { showSetup = false },
            title = stringResource(R.string.settings_automation_setup),
            message = stringResource(R.string.automation_intro),
            actions = listOf(
                MochiDialogAction(
                    label = stringResource(R.string.close),
                    role = MochiDialogActionRole.Primary,
                    onClick = { showSetup = false },
                ),
            ),
        )
    }

    if (draft != null) {
        AutomationRuleEditor(
            draft = draft,
            onChange = viewModel::edit,
            sourceApps = sourceApps,
            targetApps = apps,
            onSave = { rule ->
                viewModel.save(rule)
                viewModel.edit(null)
            },
            onDismiss = { viewModel.edit(null) },
        )
    }
}

@Composable
private fun AutomationRuleRow(
    rule: AutomationRule,
    onEdit: () -> Unit,
    onEnabled: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val name = rule.name.ifBlank { stringResource(R.string.automation_unnamed) }
    val toggleLabel = stringResource(R.string.settings_automation_rule_enabled, name)
    MochiListCard(modifier = Modifier.fillMaxWidth()) {
        MochiListRow(
            title = name,
            subtitle = listOfNotNull(rule.targetPackage, rule.query.takeIf { it.isNotBlank() }, rule.packageName)
                .joinToString(" · "),
            onClick = onEdit,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(Modifier.semantics { contentDescription = toggleLabel }) {
                        MochiSwitch(checked = rule.enabled, onCheckedChange = onEnabled)
                    }
                    MochiIconButton(onClick = onDelete, style = MochiButtonStyle.Text, size = 48.dp) {
                        Icon(
                            Icons.Outlined.Delete,
                            stringResource(R.string.delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
        )
    }
}
