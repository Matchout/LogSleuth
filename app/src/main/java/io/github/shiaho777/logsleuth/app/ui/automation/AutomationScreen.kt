package io.github.shiaho777.logsleuth.app.ui.automation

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import io.github.shiaho777.logsleuth.app.core.automation.AutomationRule
import io.github.shiaho777.logsleuth.app.ui.components.SleuthIconButton
import io.github.shiaho777.logsleuth.app.ui.components.SleuthLinkRow
import io.github.shiaho777.logsleuth.app.ui.components.SleuthMessageDialog
import io.github.shiaho777.logsleuth.app.ui.components.SleuthPrimaryButton
import io.github.shiaho777.logsleuth.app.ui.components.SleuthSwitch
import io.github.shiaho777.logsleuth.app.ui.settings.SettingsLink
import io.github.shiaho777.logsleuth.app.ui.settings.SettingsPanel
import io.github.shiaho777.logsleuth.app.ui.settings.SettingsTopBar
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthIcon
import ui.feice.mochi.basic.MochiButtonDefaults
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiFloatingActionButton
import ui.feice.mochi.basic.Text
import ui.feice.mochi.effect.overscroll.MochiScrollDefaults
import ui.feice.mochi.effect.scroll.mochiScrollIndicator
import ui.feice.mochi.list.MochiListCard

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
                    SleuthIcon(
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
                flingBehavior = MochiScrollDefaults.flingBehavior(),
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

    SleuthMessageDialog(
        visible = showSetup,
        title = stringResource(R.string.settings_automation_setup),
        message = stringResource(R.string.automation_intro),
        onDismiss = { showSetup = false },
    )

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
        SleuthLinkRow(
            title = name,
            subtitle = listOfNotNull(rule.targetPackage, rule.query.takeIf { it.isNotBlank() }, rule.packageName)
                .joinToString(" · "),
            onClick = onEdit,
            chevron = true,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.automation_enable_rule), modifier = Modifier.weight(1f))
            SleuthSwitch(
                checked = rule.enabled,
                onCheckedChange = onEnabled,
                modifier = Modifier.semantics { contentDescription = toggleLabel },
            )
            SleuthIconButton(onClick = onDelete, tooltip = stringResource(R.string.delete)) {
                SleuthIcon(
                    Icons.Outlined.Delete,
                    stringResource(R.string.delete),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
