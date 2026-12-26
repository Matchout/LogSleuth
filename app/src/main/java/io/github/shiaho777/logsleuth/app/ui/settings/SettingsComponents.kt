package io.github.shiaho777.logsleuth.app.ui.settings

import ui.feice.mochi.list.MochiListSectionHeader
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.collections.immutable.toPersistentList
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListIconTile
import ui.feice.mochi.list.MochiListPickerRow
import ui.feice.mochi.list.MochiListSliderRow
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import ui.feice.mochi.basic.MochiHorizontalDivider
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.list.MochiListLeadingStyle
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.theme.MochiTheme

@Composable
internal fun SettingsGroup(@StringRes title: Int, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MochiListSectionHeader(
            text = stringResource(title),
            modifier = Modifier.semantics { heading() },
        )
        content()
    }
}

@Composable
internal fun SettingsPanel(content: @Composable () -> Unit) {
    MochiListCard(showDividers = false, content = content)
}

@Composable
internal fun SettingsDivider() {
    MochiHorizontalDivider(
        modifier = Modifier.padding(start = 16.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    )
}

@Composable
internal fun SettingsLink(
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    icon: ImageVector? = null,
    trailingIcon: ImageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
    destructive: Boolean = false,
    tileColor: Color? = null,
    index: Int = 0,
    count: Int = 1,
) {
    val colors = MaterialTheme.colorScheme
    val hasChevron = trailingIcon == Icons.AutoMirrored.Filled.KeyboardArrowRight
    MochiListRow(
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        leading = icon?.let { image ->
            {
                if (tileColor != null) {
                    MochiListIconTile(
                        containerColor = tileColor.copy(alpha = 0.16f),
                        contentColor = tileColor,
                        size = MochiListDefaults.LeadingSize,
                    ) {
                        Icon(image, null, Modifier.size(17.dp), tint = tileColor)
                    }
                } else {
                    Icon(image, null, Modifier.size(22.dp), tint = if (destructive) colors.error else colors.primary)
                }
            }
        },
        trailing = if (hasChevron) null else {
            { Icon(trailingIcon, null, Modifier.size(20.dp), tint = colors.onSurfaceVariant) }
        },
        chevron = hasChevron && !destructive,
        destructive = destructive,
        leadingStyle = if (tileColor != null) MochiListLeadingStyle.Tile else MochiListLeadingStyle.Symbol,
    )
}

@Composable
internal fun SettingsSwitch(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
) {
    val listColors = MochiListDefaults.colors()
    val rowModifier = Modifier
        .fillMaxWidth()
        .clip(MochiRoundedRectangle(MochiListDefaults.SectionCorner))
        .clickable(role = Role.Switch) { onCheckedChange(!checked) }
        .semantics(mergeDescendants = true) { toggleableState = ToggleableState(checked) }
        .padding(horizontal = MochiListDefaults.RowPadding, vertical = MochiListDefaults.RowVerticalPadding)
    Row(
        modifier = rowModifier.heightIn(min = MochiListDefaults.RowMinHeight),
        horizontalArrangement = Arrangement.spacedBy(MochiListDefaults.SymbolGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MochiListDefaults.SupportingTextGap)) {
            Text(title, style = MochiTheme.textStyles.body, color = listColors.content)
            if (subtitle != null) {
                Text(subtitle, style = MochiTheme.textStyles.subhead, color = listColors.secondary)
            }
        }
        Box(Modifier.clearAndSetSemantics {}) {
            MochiSwitch(checked = checked, onCheckedChange = null)
        }
    }
}

@Composable
internal fun SettingsChoice(
    title: String,
    selected: String,
    choices: List<Pair<String, Int>>,
    onSelect: (String) -> Unit,
    description: String? = null,
    icon: ImageVector? = null,
) {
    val listColors = MochiListDefaults.colors()
    val selectedIndex = choices.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    val options = choices.map { stringResource(it.second) }.toPersistentList()
    Column(modifier = Modifier.fillMaxWidth()) {
        MochiListPickerRow(
            title = title,
            options = options,
            selectedIndex = selectedIndex,
            onSelect = { index -> choices.getOrNull(index)?.let { onSelect(it.first) } },
            leading = icon?.let { image ->
                {
                    Icon(image, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                }
            },
            leadingStyle = MochiListLeadingStyle.Symbol,
            modifier = Modifier.fillMaxWidth(),
        )
        if (description != null) {
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = listColors.secondary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            )
        }
    }
}

@Composable
internal fun SettingsSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onCommit: (Float) -> Unit,
    increment: Float? = null,
    valueLabel: @Composable (Float) -> String,
) {
    var draft by remember(value) { mutableStateOf(value) }
    MochiListSliderRow(
        value = draft,
        onValueChange = { next ->
            draft = if (increment == null) next else (next / increment).roundToInt() * increment
        },
        valueRange = range,
        onValueChangeFinished = { onCommit(draft) },
        title = title,
        valueText = valueLabel(draft),
        modifier = Modifier.fillMaxWidth(),
    )
}


internal enum class SettingsStatusTone { NEUTRAL, ACTIVE, ERROR }

@Composable
internal fun SettingsStatus(
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tone: SettingsStatusTone = SettingsStatusTone.NEUTRAL,
) {
    val colors = MaterialTheme.colorScheme
    val foreground = when (tone) {
        SettingsStatusTone.NEUTRAL -> colors.onSurfaceVariant
        SettingsStatusTone.ACTIVE -> colors.primary
        SettingsStatusTone.ERROR -> colors.error
    }
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 4.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = foreground)
        Text(text, style = MaterialTheme.typography.titleSmall, color = foreground)
    }
}
