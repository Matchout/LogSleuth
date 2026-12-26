package io.github.shiaho777.logsleuth.app.ui.components

import ui.feice.mochi.basic.MochiSurface
import ui.feice.mochi.basic.MochiItem
import ui.feice.mochi.basic.MochiDropdownDefaults
import ui.feice.mochi.basic.MochiDropdown
import kotlinx.collections.immutable.toImmutableList
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import io.github.shiaho777.logsleuth.app.R
import io.github.shiaho777.logsleuth.app.core.apps.AppChoice
import io.github.shiaho777.logsleuth.app.core.filter.LogFilter
import io.github.shiaho777.logsleuth.app.core.filter.CompiledFilter
import io.github.shiaho777.logsleuth.app.core.filter.andAbove
import io.github.shiaho777.logsleuth.app.core.logcat.LogLevel
import io.github.shiaho777.logsleuth.app.ui.guide.LocalTourController
import io.github.shiaho777.logsleuth.app.ui.guide.tourTarget
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthMotion
import io.github.shiaho777.logsleuth.app.ui.theme.sleuthCardColor
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiChip
import ui.feice.mochi.basic.MochiDialogTextField
import ui.feice.mochi.basic.MochiIconButton
import ui.feice.mochi.basic.MochiRemovableChip
import ui.feice.mochi.basic.MochiTextField
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.basic.MochiDialogAction
import ui.feice.mochi.basic.MochiDialogActionRole
import ui.feice.mochi.basic.MochiSwitch
import androidx.compose.foundation.layout.Spacer

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FilterBar(
    filter: LogFilter,
    regexInvalid: Boolean,
    apps: List<AppChoice>,
    presets: List<LogFilter>,
    onFilterChange: (LogFilter) -> Unit,
    onSavePreset: (String) -> Unit,
    onApplyPreset: (LogFilter) -> Unit,
    onDisableRule: ((LogFilter) -> Unit)? = null,
    onManageFilters: (() -> Unit)? = null,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showAppPicker by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    fun editFilter(updated: LogFilter) {
        if (updated != filter) onFilterChange(updated.copy(id = 0, name = ""))
    }

    // Tour hooks: let the guided tour expand the detail row itself.
    val tour = LocalTourController.current
    DisposableEffect(Unit) {
        var expandedByTour = false
        tour.actions["filterExpand"] = {
            if (!expanded) { expanded = true; expandedByTour = true }
        }
        tour.actions["filterCollapse"] = {
            if (expandedByTour) expanded = false
        }
        onDispose {
            tour.actions.remove("filterExpand")
            tour.actions.remove("filterCollapse")
        }
    }

    val selectedPackage = filter.packageName
    val appLabel = remember(apps, selectedPackage) {
        apps.firstOrNull { it.packageName == selectedPackage }?.label ?: selectedPackage
    }
    val colors = MaterialTheme.colorScheme
    val cardColor = sleuthCardColor()
    val container by animateColorAsState(
        if (expanded) cardColor else Color.Transparent,
        animationSpec = SleuthMotion.fastEffectsSpec(), label = "filterContainer",
    )
    val regexErrors = remember(filter.useRegex, filter.query, filter.tagQuery, filter.excludeQuery) {
        listOf(filter.query, filter.tagQuery, filter.excludeQuery).map { filter.useRegex && CompiledFilter.isInvalidRegex(it) }
    }
    val activeRules = remember(presets) { presets.filter { it.enabled && it.hasConstraint } }
    BoxWithConstraints(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        val formHeight = if (constraints.hasBoundedHeight) {
            (maxHeight * 0.58f).coerceIn(88.dp, 340.dp)
        } else {
            340.dp
        }
        MochiSurface(color = container, shape = MochiRoundedRectangle(26.dp), modifier = Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth()
                    .padding(vertical = if (expanded) 8.dp else 0.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LevelDropdown(filter = filter, onChange = ::editFilter)
                        MochiChip(
                            label = appLabel ?: stringResource(R.string.app_filter_all),
                            selected = selectedPackage != null,
                            onClick = { showAppPicker = true },
                            modifier = Modifier.widthIn(max = 140.dp),
                            colors = sleuthChipColors(),
                        )
                        if (onManageFilters != null) {
                            MochiChip(
                                label = stringResource(R.string.filter_manage),
                                selected = presets.any { it.enabled },
                                onClick = onManageFilters,
                                colors = sleuthChipColors(),
                            )
                        }
                    }
                    val expandLabel = stringResource(R.string.filter_expand)
                    val expandState = stringResource(if (expanded) R.string.filter_state_expanded else R.string.filter_state_collapsed)
                    MochiIconButton(
                        onClick = {
                            haptic.performHapticFeedback(if (!expanded) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                            expanded = !expanded
                            if (expanded) return@MochiIconButton
                            focus.clearFocus()
                            keyboard?.hide()
                        },
                        style = MochiButtonStyle.Text,
                        size = 48.dp,
                        modifier = Modifier.semantics {
                            contentDescription = expandLabel
                            stateDescription = expandState
                        },
                    ) {
                        val chevron = animateFloatAsState(
                            targetValue = if (expanded) 180f else 0f,
                            animationSpec = SleuthMotion.fastSpatialSpec(),
                            label = "chevron",
                        )
                        Icon(
                            Icons.Default.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.graphicsLayer { rotationZ = chevron.value },
                            tint = if (expanded) colors.primary else colors.onSurfaceVariant,
                        )
                    }
                }

                val fields = if (expanded) emptyList() else listOf(
                    FilterSummaryField(R.string.filter_include_short, filter.query) { editFilter(filter.copy(query = "")) },
                    FilterSummaryField(R.string.filter_tag, filter.tagQuery) { editFilter(filter.copy(tagQuery = "")) },
                    FilterSummaryField(R.string.filter_exclude, filter.excludeQuery) { editFilter(filter.copy(excludeQuery = "")) },
                    FilterSummaryField(R.string.filter_pid, filter.pid) { editFilter(filter.copy(pid = "")) },
                    FilterSummaryField(R.string.filter_tid, filter.tid) { editFilter(filter.copy(tid = "")) },
                    FilterSummaryField(R.string.filter_uid, filter.uid) { editFilter(filter.copy(uid = "")) },
                ).filter { it.value.isNotBlank() }
                AnimatedVisibility(
                    visible = fields.isNotEmpty() || (!expanded && regexInvalid) || presets.isNotEmpty(),
                    enter = SleuthMotion.expand(), exit = SleuthMotion.collapse(),
                ) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!expanded && regexInvalid) {
                            item(key = "invalid") {
                                SleuthTextButton(onClick = { expanded = true }) {
                                    Text(stringResource(R.string.filter_regex_invalid), color = colors.error)
                                }
                            }
                        }
                        items(fields, key = { "field/${it.label}" }) { field ->
                            FilterSummaryChip(field, Modifier.animateItem(
                                fadeInSpec = SleuthMotion.fastEffectsSpec(), placementSpec = SleuthMotion.fastSpatialSpec(),
                                fadeOutSpec = SleuthMotion.fastEffectsSpec(),
                            ))
                        }
                        if (onDisableRule != null) {
                            items(activeRules, key = { "rule/${it.id}" }) { rule ->
                                val kind = stringResource(if (rule.including) R.string.filter_including else R.string.filter_excluding)
                                MochiRemovableChip(
                                    label = stringResource(R.string.filter_rule_chip, kind, rule.name),
                                    onRemove = {
                                        haptic.performHapticFeedback(HapticFeedbackType.ToggleOff)
                                        onDisableRule(rule)
                                    },
                                    removeDescription = stringResource(R.string.filter_rule_off, rule.name),
                                    modifier = Modifier.widthIn(max = 220.dp),
                                )
                            }
                        }
                        items(presets, key = { "preset/${it.id}" }) { preset ->
                            MochiChip(
                                label = preset.name,
                                selected = preset.id != 0L && preset.id == filter.id,
                                onClick = {
                                    if (preset.id != filter.id) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                    onApplyPreset(preset)
                                },
                                modifier = Modifier.widthIn(max = 150.dp),
                                colors = sleuthChipColors(),
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = expanded,
                    enter = SleuthMotion.expand(),
                    exit = SleuthMotion.collapse(),
                ) {
                    Column(
                        Modifier.fillMaxWidth().heightIn(max = formHeight)
                            .tourTarget("filterFields")
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterTextField(
                            value = filter.query,
                            onValueChange = { editFilter(filter.copy(query = it)) },
                            label = stringResource(R.string.filter_query),
                            isError = regexErrors[0],
                            supportingText = if (regexErrors[0]) {
                                stringResource(R.string.filter_regex_invalid)
                            } else if (!filter.useRegex) {
                                stringResource(R.string.filter_query_multi_hint)
                            } else {
                                null
                            },
                        )
                        FilterTextField(
                            value = filter.tagQuery,
                            onValueChange = { editFilter(filter.copy(tagQuery = it)) },
                            label = stringResource(R.string.filter_tag),
                            isError = regexErrors[1],
                            supportingText = if (regexErrors[1]) {
                                stringResource(R.string.filter_regex_invalid)
                            } else if (!filter.useRegex) {
                                stringResource(R.string.filter_tag_empty_hint)
                            } else {
                                null
                            },
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MochiSwitch(
                                checked = filter.tagExact,
                                onCheckedChange = {
                                    haptic.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                                    editFilter(filter.copy(tagExact = it))
                                },
                            )
                            Text(
                                stringResource(R.string.filter_tag_exact),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                        FilterTextField(
                            value = filter.excludeQuery,
                            onValueChange = { editFilter(filter.copy(excludeQuery = it)) },
                            label = stringResource(R.string.filter_exclude),
                            isError = regexErrors[2],
                            supportingText = if (regexErrors[2]) {
                                stringResource(R.string.filter_regex_invalid)
                            } else {
                                null
                            },
                        )
                        // A saved rule with a broken pattern is parked by the
                        // stack; say so here instead of letting the user wonder
                        // why the rule "does nothing".
                        if (regexInvalid) {
                            Text(
                                stringResource(R.string.filter_regex_invalid),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MochiSwitch(
                                checked = filter.useRegex,
                                onCheckedChange = {
                                    haptic.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                                    editFilter(filter.copy(useRegex = it))
                                },
                            )
                            Text(
                                stringResource(R.string.filter_regex),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                            SleuthTextButton(onClick = { showSaveDialog = true }) {
                                Icon(
                                    Icons.Default.Save,
                                    contentDescription = stringResource(R.string.filter_save_preset),
                                )
                                Text(stringResource(R.string.filter_save_preset))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        SavePresetDialog(
            onDismiss = { showSaveDialog = false },
            onSave = { name ->
                onSavePreset(name)
                showSaveDialog = false
            },
        )
    }
    if (showAppPicker) {
        AppPickerDialog(
            apps = apps,
            current = filter.packageName,
            onSelect = { pkg ->
                if (pkg != filter.packageName) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                editFilter(filter.copy(packageName = pkg))
                showAppPicker = false
            },
            onDismiss = { showAppPicker = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EmptyFilterActions(
    hasCurrentFilter: Boolean,
    hasEnabledRules: Boolean,
    onResetFilter: () -> Unit,
    onDisableRules: () -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        if (hasCurrentFilter) {
            SleuthTextButton(onClick = onResetFilter) { Text(stringResource(R.string.filter_clear_active)) }
        }
        if (hasEnabledRules) {
            SleuthTextButton(onClick = onDisableRules) { Text(stringResource(R.string.filter_rules_clear)) }
        }
    }
}

private data class FilterSummaryField(val label: Int, val value: String, val onRemove: () -> Unit)

@Composable
private fun FilterSummaryChip(field: FilterSummaryField, modifier: Modifier = Modifier) {
    val label = stringResource(field.label)
    val clear = stringResource(R.string.filter_clear_field, label, field.value)
    val haptic = LocalHapticFeedback.current
    MochiRemovableChip(
        label = stringResource(R.string.filter_field_value, label, field.value),
        onRemove = {
            haptic.performHapticFeedback(HapticFeedbackType.ToggleOff)
            field.onRemove()
        },
        removeDescription = clear,
        modifier = modifier.widthIn(max = 180.dp),
    )
}

@Composable
private fun LevelDropdown(filter: LogFilter, onChange: (LogFilter) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val selected = filter.effectiveLevels
    val haptic = LocalHapticFeedback.current
    val label = levelSetLabel(selected)
    val cs = MaterialTheme.colorScheme
    val active = !filter.admitsAllLevels
    val items = LogLevel.entries.map { level ->
        MochiItem(
            label = levelName(level),
            icon = { _ -> LevelBadge(level) },
            checked = level in selected,
        )
    }.toImmutableList()

    MochiDropdown(
        expanded = open,
        onExpandedChange = { open = it },
        items = items,
        onItemClick = { index ->
            val level = LogLevel.entries.getOrNull(index) ?: return@MochiDropdown
            val updated = filter.withToggledLevel(level)
            haptic.performHapticFeedback(if (level in updated.effectiveLevels) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
            onChange(updated)
        },
        modifier = modifier,
        selectedIndex = -1,
        menuWidth = 220.dp,
        colors = MochiDropdownDefaults.dropdownColors(
            buttonColor = if (active) {
                cs.primary.copy(alpha = 0.14f).compositeOver(sleuthCardColor())
            } else {
                cs.surfaceContainerHighest
            },
            buttonContentColor = if (active) cs.primary else cs.onSurface,
        ),
        buttonPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        buttonMinHeight = 40.dp,
        buttonCornerRadius = 20.dp,
        buttonContent = {
            Text(label, maxLines = 1)
        },
    )
}

@Composable
private fun levelSetLabel(selected: Set<LogLevel>): String {
    if (selected.size == LogLevel.entries.size) return stringResource(R.string.filter_levels_all)
    val min = selected.minBy { it.priority }
    if (selected == min.andAbove()) return "≥ ${levelName(min)}"
    if (selected.size <= 2) return selected.sortedBy { it.ordinal }.joinToString("+") { it.letter.toString() }
    return stringResource(R.string.filter_levels_partial, selected.size, LogLevel.entries.size)
}

@Composable
internal fun levelName(level: LogLevel): String = when (level) {
    LogLevel.V -> stringResource(R.string.level_verbose)
    LogLevel.D -> stringResource(R.string.level_debug)
    LogLevel.I -> stringResource(R.string.level_info)
    LogLevel.W -> stringResource(R.string.level_warn)
    LogLevel.E -> stringResource(R.string.level_error)
    LogLevel.F -> stringResource(R.string.level_fatal)
    LogLevel.A -> stringResource(R.string.level_assert)
}

@Composable
private fun FilterTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isError: Boolean = false,
    supportingText: String? = null,
) {
    MochiTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = label,
        error = if (isError) supportingText else null,
        supportingText = if (!isError) supportingText else null,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        textStyle = MaterialTheme.typography.bodyMedium,
        colors = sleuthFieldColors(),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
    )
}

@Composable
private fun SavePresetDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    SpringAlertDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.filter_save_preset),
        actions = listOf(
            MochiDialogAction(
                label = stringResource(R.string.cancel),
                role = MochiDialogActionRole.Cancel,
                onClick = onDismiss,
            ),
            MochiDialogAction(
                label = stringResource(R.string.save),
                role = MochiDialogActionRole.Primary,
                enabled = name.isNotBlank(),
                onClick = { if (name.isNotBlank()) onSave(name.trim()) },
            ),
        ),
        content = {
            MochiDialogTextField(
                value = name,
                onValueChange = { name = it },
                placeholder = stringResource(R.string.filter_preset_name),
            )
        },
    )
}

@Composable
internal fun AppPickerDialog(
    apps: List<AppChoice>,
    current: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
    title: String = stringResource(R.string.app_filter_title),
    allowAllApps: Boolean = true,
) {
    var search by rememberSaveable { mutableStateOf("") }
    val shown = remember(apps, search) {
        val query = search.trim()
        if (query.isEmpty()) apps else apps.filter {
            it.label.contains(query, true) || it.packageName.contains(query, true)
        }
    }
    SpringAlertDialog(
        onDismissRequest = onDismiss,
        title = title,
        actions = listOf(
            MochiDialogAction(
                label = stringResource(R.string.close),
                role = MochiDialogActionRole.Cancel,
                onClick = onDismiss,
            ),
        ),
        content = { close ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchField(
                    query = search,
                    label = stringResource(R.string.report_search_apps),
                    onQueryChange = { search = it },
                )
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (allowAllApps) {
                        item(key = "all") {
                            AppPickerRow(stringResource(R.string.app_filter_all), null, current == null) {
                                close { onSelect(null) }
                            }
                        }
                    }
                    if (shown.isEmpty()) {
                        item {
                            Text(
                                stringResource(if (search.isBlank()) R.string.report_no_apps else R.string.report_no_matches),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                    items(shown.size, key = { shown[it].packageName }) { index ->
                        val app = shown[index]
                        AppPickerRow(app.label, app.packageName, current == app.packageName) {
                            close { onSelect(app.packageName) }
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun AppPickerRow(label: String, detail: String?, selected: Boolean, onClick: () -> Unit) {
    MochiListRow(
        title = label,
        subtitle = detail,
        checked = selected,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().clip(MochiRoundedRectangle(16.dp)).background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent),
        colors = MochiListDefaults.colors(
            container = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent,
        ),
    )
}
