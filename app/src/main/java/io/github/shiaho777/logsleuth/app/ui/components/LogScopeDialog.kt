package io.github.shiaho777.logsleuth.app.ui.components

import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.basic.MochiSurface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import io.github.shiaho777.logsleuth.app.R
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthMotion
import io.github.shiaho777.logsleuth.app.ui.theme.instrumentSurface
import io.github.shiaho777.logsleuth.app.core.apps.AppLogGroup
import io.github.shiaho777.logsleuth.app.core.logcat.LogLevel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import ui.feice.mochi.basic.MochiButtonGroup
import ui.feice.mochi.basic.MochiEmptyState
import ui.feice.mochi.basic.MochiSegmentedControl
import ui.feice.mochi.basic.MochiSegmentedDefaults
import ui.feice.mochi.basic.MochiSkeleton
import ui.feice.mochi.basic.MochiTriStateCheckbox
import ui.feice.mochi.chart.MochiChartDefaults
import ui.feice.mochi.chart.MochiChartPoint
import ui.feice.mochi.chart.MochiSectorChart
import ui.feice.mochi.effect.content.MochiCounterText
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListIconTile
import ui.feice.mochi.list.MochiListLeadingStyle
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListStatusChip
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import androidx.compose.ui.semantics.contentDescription
import kotlin.math.roundToInt

/**
 * Shared "pick a scope" dialog used by both the clear and save-to-session
 * actions: either everything, or a checked subset of apps.
 *
 * Layout: a mode switch (All / Per app) on top; in per-app mode the body
 * splits into the app list (left, sorted by line count) and a metrics
 * panel for the focused app (right). [onConfirm] receives null for All,
 * or the set of selected uids (null uid = the unattributed bucket).
 */
@Composable
fun LogScopeDialog(
    title: String,
    icon: ImageVector,
    confirmLabel: String,
    confirmTint: Color,
    groups: List<AppLogGroup>?,
    onDismiss: () -> Unit,
    onConfirm: (Set<Int?>?) -> Unit,
    // Opens straight into the per-app two-column view — used by the tour
    // to demo the rich layout instead of the plain "All" mode.
    initialPerApp: Boolean = false,
    // Non-null while this dialog IS the tour beat: a banner pinned under
    // the title, since the overlay's card/scrim sits in the activity
    // window behind this Dialog and can't show tour chrome itself.
    tourCaption: String? = null,
) {
    var perApp by remember { mutableStateOf(initialPerApp) }
    var selected by remember { mutableStateOf(setOf<Int?>()) }
    var focusedUid by remember { mutableStateOf<Int?>(null) }
    val focused = groups?.let { list ->
        if (focusedUid == null) list.firstOrNull() else list.firstOrNull { it.uid == focusedUid } ?: list.firstOrNull()
    }
    val totalLines = remember(groups) { groups?.sumOf { it.total } }
    val selectedCount = remember(groups, selected) {
        groups?.filter { it.uid in selected }?.sumOf { it.total } ?: 0
    }
    val allState = when {
        groups.isNullOrEmpty() || selected.isEmpty() -> ToggleableState.Off
        groups.all { it.uid in selected } -> ToggleableState.On
        else -> ToggleableState.Indeterminate
    }
    val toggleAll = {
        selected = if (allState == ToggleableState.On) {
            emptySet()
        } else {
            groups?.map { it.uid }?.toSet() ?: emptySet()
        }
    }
    val screenHeightDp = LocalConfiguration.current.screenHeightDp

    SpringDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) { close ->
        BoxWithConstraints(
            Modifier.padding(horizontal = 16.dp).widthIn(max = 600.dp).fillMaxWidth().instrumentSurface(),
        ) {
            val listHeight = (screenHeightDp * 0.52f).coerceIn(96f, 280f).dp
            val stackMetrics = maxWidth < 440.dp && screenHeightDp >= 480
            Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null, tint = confirmTint)
                    Spacer(Modifier.width(10.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium)
                }

                if (tourCaption != null) {
                    Spacer(Modifier.height(10.dp))
                    MochiSurface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MochiRoundedRectangle(12.dp),
                    ) {
                        Text(
                            text = tourCaption,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                val modeLabels = listOf(
                    stringResource(R.string.scope_every_app),
                    stringResource(R.string.scope_per_app),
                )
                MochiSegmentedControl(
                    selectedIndex = if (perApp) 1 else 0,
                    onSelect = { perApp = it == 1 },
                    items = remember(modeLabels) { modeLabels.toPersistentList() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = sleuthSegmentedColors(),
                    behavior = MochiSegmentedDefaults.behavior(height = 40.dp, pressScale = 1.05f),
                )

                if (!perApp) {
                    Text(
                        if (totalLines == null) stringResource(R.string.scope_loading)
                        else stringResource(R.string.scope_lines, totalLines),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }

                AnimatedVisibility(
                    visible = perApp,
                    enter = SleuthMotion.expand(),
                    exit = SleuthMotion.collapse(),
                ) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        when {
                            groups == null -> MochiSkeleton(
                                loading = true,
                                shape = MochiRoundedRectangle(14.dp),
                                modifier = Modifier.fillMaxWidth().height(listHeight),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().height(listHeight),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    repeat(3) {
                                        Box(Modifier.fillMaxWidth().height(52.dp))
                                    }
                                }
                            }
                            groups.isEmpty() -> MochiEmptyState(
                                title = stringResource(R.string.scope_empty),
                                modifier = Modifier.fillMaxWidth().height(listHeight),
                            )
                            else -> {
                                val toggle: (Int?) -> Unit = { uid ->
                                    focusedUid = uid
                                    selected = if (uid in selected) selected - uid else selected + uid
                                }
                                if (stackMetrics) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        ScopeAppList(
                                            groups,
                                            selected,
                                            focused?.uid,
                                            allState,
                                            toggleAll,
                                            toggle,
                                            Modifier.height(listHeight * 0.6f),
                                        )
                                        focused?.let { MetricsPane(it) }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.height(listHeight),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        ScopeAppList(
                                            groups,
                                            selected,
                                            focused?.uid,
                                            allState,
                                            toggleAll,
                                            toggle,
                                            Modifier.weight(1.1f),
                                        )
                                        focused?.let {
                                            MetricsPane(it, Modifier.weight(0.9f).verticalScroll(rememberScrollState()))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                MochiButtonGroup(
                    modifier = Modifier.fillMaxWidth(),
                    spacing = 10.dp,
                ) {
                    Spacer(Modifier.weight(1f))
                    SleuthTextButton(onClick = { close(onDismiss) }) {
                        Text(stringResource(R.string.cancel))
                    }
                    SleuthPrimaryButton(
                        containerColor = confirmTint,
                        contentColor = contentColorFor(confirmTint),
                        enabled = if (perApp) {
                            selected.isNotEmpty()
                        } else {
                            (totalLines ?: 0) > 0
                        },
                        onClick = {
                            val scope = if (perApp) selected.toSet() else null
                            close { onConfirm(scope) }
                        },
                    ) {
                        Text(
                            text = if (perApp) {
                                stringResource(R.string.scope_confirm_count, confirmLabel, selectedCount)
                            } else {
                                confirmLabel
                            },
                        )
                    }
                }
            }
        }
    }
}

private val CountValueFormatter: (Float) -> String = { it.roundToInt().toString() }

@Composable
private fun ScopeAppList(
    groups: List<AppLogGroup>,
    selected: Set<Int?>,
    focusedUid: Int?,
    allState: ToggleableState,
    onToggleAll: () -> Unit,
    onToggle: (Int?) -> Unit,
    modifier: Modifier,
) {
    MochiSurface(
        modifier = modifier.fillMaxWidth(),
        shape = MochiRoundedRectangle(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        LazyColumn(Modifier.fillMaxWidth().padding(4.dp)) {
            item(key = "select-all") {
                MochiListRow(
                    title = stringResource(R.string.select_all),
                    onClick = onToggleAll,
                    trailing = {
                        MochiTriStateCheckbox(state = allState, onClick = null)
                    },
                    toggleableState = allState,
                    role = Role.Checkbox,
                )
            }
            items(groups, key = { it.uid ?: -1 }) { group ->
                AppScopeRow(
                    group = group,
                    checked = group.uid in selected,
                    focused = group.uid == focusedUid,
                    onClick = { onToggle(group.uid) },
                )
            }
        }
    }
}

@Composable
private fun AppScopeRow(
    group: AppLogGroup,
    checked: Boolean,
    focused: Boolean,
    onClick: () -> Unit,
) {
    val bg = if (focused) {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
    } else {
        Color.Transparent
    }
    MochiListRow(
        title = group.label,
        subtitle = stringResource(R.string.scope_lines, group.total),
        leading = { AppBadge(group.packageName, group.label) },
        leadingStyle = MochiListLeadingStyle.Tile,
        leadingSize = 28.dp,
        checked = checked,
        selected = focused,
        toggleableState = ToggleableState(checked),
        role = Role.Checkbox,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .clip(MochiRoundedRectangle(14.dp))
            .background(bg),
    )
}

/** App icon when the uid resolved to a package; a letter tile otherwise. */
@Composable
private fun AppBadge(packageName: String?, label: String) {
    val context = LocalContext.current
    val icon: ImageBitmap? = remember(packageName) {
        packageName?.let {
            runCatching {
                context.packageManager.getApplicationIcon(it).toBitmap().asImageBitmap()
            }.getOrNull()
        }
    }
    if (icon != null) {
        MochiListIconTile(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.primary,
            size = 28.dp,
        ) {
            androidx.compose.foundation.Image(
                bitmap = icon,
                contentDescription = null,
                modifier = Modifier.size(28.dp).clip(MochiRoundedRectangle(MochiListDefaults.LeadingCorner)),
            )
        }
    } else {
        MochiListIconTile(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            size = 28.dp,
        ) {
            Text(
                label.firstOrNull()?.uppercase() ?: "?",
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

/** Right-hand metrics for the focused app: totals, level mix, time span. */
@Composable
private fun MetricsPane(group: AppLogGroup, modifier: Modifier = Modifier) {
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
    MochiSurface(
        modifier = modifier.fillMaxWidth(),
        shape = MochiRoundedRectangle(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                group.label,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            group.packageName?.let { name ->
                if (name != group.label) {
                    Text(
                        name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val levelColors = LogLevel.entries.map { levelColor(it) }
            val activeLevels = remember(group) {
                LogLevel.entries.filter { group.levelCounts[it.ordinal] > 0 }
            }
            if (activeLevels.isNotEmpty()) {
                val points = remember(group, levelColors) {
                    activeLevels.map { level ->
                        MochiChartPoint(
                            label = level.letter.toString(),
                            value = group.levelCounts[level.ordinal].toFloat(),
                            color = levelColors[level.ordinal],
                        )
                    }.toImmutableList()
                }
                MochiSectorChart(
                    points = points,
                    modifier = Modifier.fillMaxWidth().height(140.dp),
                    innerRadiusRatio = 0.66f,
                    valueFormatter = CountValueFormatter,
                    behavior = MochiChartDefaults.behavior(keepSelection = true, animate = false),
                ) { selected ->
                    val level = selected?.let { activeLevels.getOrNull(it) }
                    val count = level?.let { group.levelCounts[it.ordinal] } ?: group.total
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        MochiCounterText(
                            value = count.toLong(),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = level?.let { levelName(it) } ?: stringResource(R.string.filter_levels),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MochiListStatusChip(
                    text = stringResource(R.string.scope_lines, group.total),
                    containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
                if (group.errors > 0) {
                    MochiListStatusChip(
                        text = stringResource(R.string.scope_errors, group.errors),
                        containerColor = levelColor(LogLevel.E).copy(alpha = 0.16f),
                        contentColor = levelColor(LogLevel.E),
                    )
                }
                if (group.warns > 0) {
                    MochiListStatusChip(
                        text = stringResource(R.string.scope_warns, group.warns),
                        containerColor = levelColor(LogLevel.W).copy(alpha = 0.16f),
                        contentColor = levelColor(LogLevel.W),
                    )
                }
            }
            Text(
                "${timeFmt.format(Date(group.firstMillis))} – ${timeFmt.format(Date(group.lastMillis))}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
