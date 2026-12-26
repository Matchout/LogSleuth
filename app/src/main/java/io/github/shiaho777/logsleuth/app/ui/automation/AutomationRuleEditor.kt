package io.github.shiaho777.logsleuth.app.ui.automation

import ui.feice.mochi.basic.MochiSheetHeader
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shiaho777.logsleuth.app.R
import io.github.shiaho777.logsleuth.app.core.apps.AppChoice
import io.github.shiaho777.logsleuth.app.core.automation.AutomationRule
import io.github.shiaho777.logsleuth.app.core.filter.CompiledFilter
import io.github.shiaho777.logsleuth.app.ui.components.AppPickerDialog
import io.github.shiaho777.logsleuth.app.ui.components.RuleField
import io.github.shiaho777.logsleuth.app.ui.components.RuleIntField
import io.github.shiaho777.logsleuth.app.ui.components.RuleSection
import io.github.shiaho777.logsleuth.app.ui.components.RuleToggle
import io.github.shiaho777.logsleuth.app.ui.components.SpringBottomSheet
import io.github.shiaho777.logsleuth.app.ui.settings.SettingsLink
import io.github.shiaho777.logsleuth.app.ui.components.SleuthPrimaryButton
import io.github.shiaho777.logsleuth.app.ui.components.SleuthTextButton
import ui.feice.mochi.basic.MochiButtonGroup
import ui.feice.mochi.basic.MochiHorizontalDivider

@Composable
internal fun AutomationRuleEditor(
    draft: AutomationRule,
    onChange: (AutomationRule) -> Unit,
    sourceApps: List<AppChoice>,
    targetApps: List<AppChoice>,
    onSave: (AutomationRule) -> Unit,
    onDismiss: () -> Unit,
) {
    var showSourcePicker by rememberSaveable { mutableStateOf(false) }
    var showTargetPicker by rememberSaveable { mutableStateOf(false) }

    val regexBad = draft.useRegex && CompiledFilter.isInvalidRegex(draft.query)
    val canSave = draft.name.isNotBlank() && draft.targetPackage.isNotBlank() && !regexBad

    SpringBottomSheet(onDismissRequest = onDismiss, skipPartiallyExpanded = true) { close ->
        MochiSheetHeader(
            title = stringResource(if (draft.id == 0L) R.string.automation_add else R.string.automation_edit),
        )
        Column(
            Modifier.weight(1f, fill = false).fillMaxWidth().heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            RuleField(draft.name, R.string.automation_name, { onChange(draft.copy(name = it)) })
            RuleSection(R.string.automation_match) {
                SettingsLink(
                    title = stringResource(R.string.automation_source),
                    subtitle = sourceApps.firstOrNull { it.packageName == draft.packageName }?.label
                        ?: draft.packageName ?: stringResource(R.string.app_filter_all),
                    onClick = { showSourcePicker = true },
                )
                RuleField(draft.query, R.string.filter_query, { onChange(draft.copy(query = it)) }, invalid = regexBad)
                RuleToggle(R.string.filter_regex, draft.useRegex) { onChange(draft.copy(useRegex = it)) }
                RuleField(draft.tagQuery, R.string.filter_tag, { onChange(draft.copy(tagQuery = it)) })
            }
            RuleSection(R.string.automation_delivery) {
                SettingsLink(
                    title = stringResource(R.string.automation_receiver),
                    subtitle = targetApps.firstOrNull { it.packageName == draft.targetPackage }?.label
                        ?: draft.targetPackage.ifBlank { stringResource(R.string.automation_target_pick) },
                    onClick = { showTargetPicker = true },
                )
                Text(
                    stringResource(R.string.automation_target_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                RuleField(draft.action, R.string.automation_action, { onChange(draft.copy(action = it)) })
                RuleIntField(
                    value = draft.cooldownSeconds,
                    label = R.string.automation_cooldown,
                    onChange = { onChange(draft.copy(cooldownSeconds = it)) },
                    support = R.string.automation_cooldown_hint,
                )
            }
        }
        MochiHorizontalDivider()
        MochiButtonGroup(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            spacing = 8.dp,
        ) {
            Spacer(Modifier.weight(1f))
            SleuthTextButton(onClick = { close(onDismiss) }) { Text(stringResource(R.string.cancel)) }
            SleuthPrimaryButton(enabled = canSave, onClick = { close { onSave(draft) } }) {
                Text(stringResource(R.string.save))
            }
        }
    }

    if (showSourcePicker) {
        AppPickerDialog(
            apps = sourceApps,
            title = stringResource(R.string.automation_source),
            current = draft.packageName,
            onSelect = { pkg ->
                onChange(draft.copy(packageName = pkg))
                showSourcePicker = false
            },
            onDismiss = { showSourcePicker = false },
        )
    }
    if (showTargetPicker) {
        AppPickerDialog(
            apps = targetApps,
            title = stringResource(R.string.automation_receiver),
            allowAllApps = false,
            current = draft.targetPackage.takeIf { it.isNotBlank() },
            onSelect = { pkg ->
                if (pkg != null) onChange(draft.copy(targetPackage = pkg))
                showTargetPicker = false
            },
            onDismiss = { showTargetPicker = false },
        )
    }
}
