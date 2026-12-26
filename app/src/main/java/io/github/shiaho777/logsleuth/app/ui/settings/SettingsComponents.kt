package io.github.shiaho777.logsleuth.app.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import io.github.shiaho777.logsleuth.app.ui.components.SleuthLinkRow
import io.github.shiaho777.logsleuth.app.ui.components.sleuthMenuBehavior
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthIcon
import kotlin.math.roundToInt
import kotlinx.collections.immutable.toPersistentList
import ui.feice.mochi.basic.MochiDropdown
import ui.feice.mochi.basic.MochiHorizontalDivider
import ui.feice.mochi.basic.MochiItem
import ui.feice.mochi.basic.MochiSlider
import ui.feice.mochi.basic.Text
import ui.feice.mochi.effect.content.MochiBlurText
import ui.feice.mochi.effect.content.MochiCounterText
import ui.feice.mochi.effect.content.MochiMorphIcon
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListIconTile
import ui.feice.mochi.list.MochiListLeadingStyle
import ui.feice.mochi.list.MochiListPickerRow
import ui.feice.mochi.list.MochiListSectionHeader
import ui.feice.mochi.utils.MochiHapticProfile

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
) {
    val colors = MaterialTheme.colorScheme
    val hasChevron = trailingIcon == Icons.AutoMirrored.Filled.KeyboardArrowRight
    SleuthLinkRow(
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
                        SleuthIcon(image, null, Modifier.size(17.dp), tint = tileColor)
                    }
                } else {
                    SleuthIcon(image, null, Modifier.size(22.dp), tint = if (destructive) colors.error else colors.primary)
                }
            }
        },
        trailing = if (hasChevron) null else {
            { SleuthIcon(trailingIcon, null, Modifier.size(20.dp), tint = colors.onSurfaceVariant) }
        },
        chevron = hasChevron && !destructive,
        destructive = destructive,
        leadingStyle = if (tileColor != null) MochiListLeadingStyle.Tile else MochiListLeadingStyle.Symbol,
    )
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
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val measure = rememberTextMeasurer()
            val labelWidth = measure.measure(title, MaterialTheme.typography.bodyLarge, softWrap = false).size.width
            val valueWidth = measure.measure(options[selectedIndex], MaterialTheme.typography.bodyMedium, softWrap = false).size.width
            val insets = if (icon == null) 92.dp else 128.dp
            val narrow = with(LocalDensity.current) { (labelWidth + valueWidth).toDp() + insets > maxWidth }
            if (narrow) {
                var expanded by remember { mutableStateOf(false) }
                Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(title, style = MaterialTheme.typography.bodyLarge)
                    MochiDropdown(
                        expanded = expanded,
                        onExpandedChange = { expanded = it },
                        items = remember(options) { options.map { MochiItem(it) }.toPersistentList() },
                        selectedIndex = selectedIndex,
                        onItemClick = { index -> onSelect(choices[index].first) },
                        behavior = sleuthMenuBehavior,
                        buttonMinHeight = 48.dp,
                    ) {
                        Text(options[selectedIndex], modifier = Modifier.weight(1f))
                        SleuthIcon(Icons.Outlined.UnfoldMore, null, Modifier.size(18.dp))
                    }
                }
            } else {
                MochiListPickerRow(
                    title = title,
                    options = options,
                    selectedIndex = selectedIndex,
                    onSelect = { index -> choices.getOrNull(index)?.let { onSelect(it.first) } },
                    leading = icon?.let { image ->
                        {
                            SleuthIcon(image, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                    },
                    leadingStyle = MochiListLeadingStyle.Symbol,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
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
    onPreview: (Float) -> Unit = {},
    valueLabel: @Composable (Float) -> String,
) {
    var draft by remember(value) { mutableStateOf(value) }
    val label = valueLabel(draft)
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            MochiCounterText(
                value = ((draft - range.start) / (increment ?: 0.01f)).roundToInt().toLong(),
                format = { label },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        MochiSlider(
            value = draft,
            onValueChange = { next ->
                draft = next
                onPreview(draft)
            },
            valueRange = range,
            steps = increment?.let { ((range.endInclusive - range.start) / it).roundToInt() - 1 } ?: 0,
            hapticProfile = MochiHapticProfile.Rich,
            onValueChangeFinished = { onCommit(draft) },
            modifier = Modifier.fillMaxWidth().semantics {
                contentDescription = title
                stateDescription = label
            },
        )
    }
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
        MochiMorphIcon(icon, size = 20.dp, tint = foreground)
        MochiBlurText(text, style = MaterialTheme.typography.titleSmall, color = foreground)
    }
}
