package io.github.shiaho777.logsleuth.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthIcon
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthMotion
import kotlinx.collections.immutable.ImmutableList
import ui.feice.mochi.basic.MochiAlign
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonColors
import ui.feice.mochi.basic.MochiButtonDefaults
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiChipColors
import ui.feice.mochi.basic.MochiChipDefaults
import ui.feice.mochi.basic.MochiDropdownDefaults
import ui.feice.mochi.basic.MochiIconButton
import ui.feice.mochi.basic.MochiIconDropdown
import ui.feice.mochi.basic.MochiItem
import ui.feice.mochi.basic.MochiPressStyle
import ui.feice.mochi.basic.MochiSegmentedColors
import ui.feice.mochi.basic.MochiSegmentedDefaults
import ui.feice.mochi.basic.MochiSurface
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.basic.MochiSwitchDefaults
import ui.feice.mochi.basic.MochiTextFieldColors
import ui.feice.mochi.basic.MochiTextFieldDefaults
import ui.feice.mochi.basic.MochiToastHost
import ui.feice.mochi.basic.MochiToastState
import ui.feice.mochi.basic.MochiTooltip
import ui.feice.mochi.basic.Text
import ui.feice.mochi.effect.overscroll.MochiScrollDefaults
import ui.feice.mochi.effect.scroll.mochiScrollIndicator
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListLeadingStyle
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.utils.MochiHapticProfile
import ui.feice.mochi.utils.rememberMochiHaptics

@Composable
internal fun SleuthSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val thumb by animateColorAsState(
        if (checked) colors.onPrimary else colors.onSurfaceVariant,
        SleuthMotion.fastEffectsSpec(),
        label = "switchThumb",
    )
    MochiSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        colors = MochiSwitchDefaults.colors(thumb = thumb),
        hapticProfile = MochiHapticProfile.Rich,
    )
}

@Composable
internal fun SleuthLinkRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    leadingStyle: MochiListLeadingStyle = MochiListLeadingStyle.Symbol,
    leadingSize: Dp = MochiListDefaults.LeadingSize,
    trailing: (@Composable () -> Unit)? = null,
    chevron: Boolean = false,
    status: (@Composable () -> Unit)? = null,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val insets = MochiListDefaults.RowPadding * 2 + when {
            leading == null -> 0.dp
            leadingStyle == MochiListLeadingStyle.Symbol -> MochiListDefaults.SymbolWidth + MochiListDefaults.SymbolGap
            else -> leadingSize + MochiListDefaults.LeadingGap
        } + if (chevron || trailing != null) 32.dp else 0.dp
        val width = with(LocalDensity.current) { (maxWidth - insets).roundToPx().coerceAtLeast(1) }
        val measure = rememberTextMeasurer()
        val styles = MochiTheme.textStyles
        val wrap = measure.measure(title, styles.body, softWrap = false).size.width > width ||
            (subtitle != null && measure.measure(subtitle, styles.bodySmall, constraints = Constraints(maxWidth = width)).lineCount > 2)
        if (!wrap) {
            MochiListRow(
                title = title,
                subtitle = subtitle,
                onClick = onClick,
                enabled = enabled,
                destructive = destructive,
                leading = leading,
                leadingStyle = leadingStyle,
                leadingSize = leadingSize,
                trailing = trailing,
                chevron = chevron,
                status = status,
            )
        } else {
            val colors = MaterialTheme.colorScheme
            MochiSurface(shape = RectangleShape, color = Color.Transparent, enabled = enabled, onClick = onClick) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = MochiListDefaults.RowMinHeight)
                        .padding(horizontal = MochiListDefaults.RowPadding, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    leading?.invoke()
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(title, style = styles.body, color = if (destructive) colors.error else colors.onSurface)
                        if (subtitle != null) Text(subtitle, style = styles.bodySmall, color = colors.onSurfaceVariant)
                        status?.invoke()
                    }
                    trailing?.invoke()
                    if (chevron) SleuthIcon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
internal fun SleuthSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    compact: Boolean = false,
) {
    val haptics = rememberMochiHaptics(MochiHapticProfile.Rich)
    Column(
        modifier = modifier.fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch) {
                haptics.confirm()
                onCheckedChange(it)
            }
            .heightIn(min = if (compact) 48.dp else 56.dp)
            .then(if (compact) Modifier else Modifier.padding(horizontal = 16.dp, vertical = 6.dp)),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Box(Modifier.clearAndSetSemantics {}) {
                SleuthSwitch(checked, onCheckedChange)
            }
        }
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun sleuthButtonColors(
    style: MochiButtonStyle,
    containerColor: Color?,
    contentColor: Color?,
): MochiButtonColors {
    val cs = MaterialTheme.colorScheme
    val base = when (style) {
        MochiButtonStyle.Filled -> MochiButtonDefaults.colors(style).copy(
            container = containerColor ?: cs.primary,
            content = contentColor ?: cs.onPrimary,
        )
        MochiButtonStyle.Tonal -> MochiButtonDefaults.colors(style).copy(
            container = containerColor ?: cs.secondaryContainer,
            content = contentColor ?: cs.onSecondaryContainer,
        )
        MochiButtonStyle.Outlined -> MochiButtonDefaults.colors(style).copy(
            container = containerColor ?: Color.Transparent,
            content = contentColor ?: cs.onSurface,
            outline = if (containerColor != null) Color.Transparent else cs.outline,
        )
        else -> MochiButtonDefaults.colors(MochiButtonStyle.Text).copy(
            container = Color.Transparent,
            content = contentColor ?: cs.primary,
            pressedContainer = (contentColor ?: cs.primary).copy(alpha = 0.10f),
        )
    }
    return base.copy(
        disabledContainer = when {
            style == MochiButtonStyle.Filled -> cs.onSurface.copy(alpha = 0.10f)
            style == MochiButtonStyle.Tonal -> cs.onSurface.copy(alpha = 0.08f)
            else -> Color.Transparent
        },
        disabledContent = cs.onSurface.copy(alpha = 0.38f),
    )
}

@Composable
private fun MochiSlotButton(
    onClick: () -> Unit,
    style: MochiButtonStyle,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = 48.dp,
    containerColor: Color? = null,
    contentColor: Color? = null,
    contentPadding: PaddingValues = MochiButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    MochiButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        style = style,
        colors = sleuthButtonColors(style, containerColor, contentColor),
        minHeight = minHeight,
        contentPadding = contentPadding,
    ) {
        content()
    }
}

@Composable
internal fun SleuthPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = 48.dp,
    containerColor: Color? = null,
    contentColor: Color? = null,
    contentPadding: PaddingValues = MochiButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) = MochiSlotButton(onClick, MochiButtonStyle.Filled, modifier, enabled, minHeight, containerColor, contentColor, contentPadding, content)

@Composable
internal fun SleuthTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = 48.dp,
    contentPadding: PaddingValues = MochiButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) = MochiSlotButton(onClick, MochiButtonStyle.Tonal, modifier, enabled, minHeight, null, null, contentPadding, content)

@Composable
internal fun SleuthOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = 48.dp,
    contentPadding: PaddingValues = MochiButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) = MochiSlotButton(onClick, MochiButtonStyle.Outlined, modifier, enabled, minHeight, null, null, contentPadding, content)

@Composable
internal fun SleuthTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = 48.dp,
    contentPadding: PaddingValues = MochiButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) = MochiSlotButton(onClick, MochiButtonStyle.Text, modifier, enabled, minHeight, null, null, contentPadding, content)

@Composable
internal fun SleuthIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tonal: Boolean = false,
    tooltip: String? = null,
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val colors = MochiButtonDefaults.colors(MochiButtonStyle.Text).copy(
        container = if (tonal) cs.secondaryContainer else Color.Transparent,
        content = if (tonal) cs.onSecondaryContainer else cs.onSurfaceVariant,
        pressedContainer = cs.primary.copy(alpha = 0.10f),
        disabledContainer = Color.Transparent,
        disabledContent = cs.onSurfaceVariant.copy(alpha = 0.4f),
    )
    val button: @Composable (Modifier) -> Unit = { buttonModifier ->
        MochiIconButton(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled,
            style = MochiButtonStyle.Text,
            colors = colors,
            size = 48.dp,
        ) {
            content()
        }
    }
    if (tooltip != null) {
        MochiTooltip(text = tooltip, modifier = modifier) { button(Modifier) }
    } else {
        button(modifier)
    }
}

@Composable
internal fun SleuthToggleIconButton(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tooltip: String? = null,
    content: @Composable () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val background by animateColorAsState(
        if (checked) cs.secondaryContainer else Color.Transparent, SleuthMotion.fastEffectsSpec(), label = "toggleBackground",
    )
    val foreground by animateColorAsState(
        if (checked) cs.onSecondaryContainer else cs.onSurfaceVariant, SleuthMotion.fastEffectsSpec(), label = "toggleContent",
    )
    val colors = MochiButtonDefaults.colors(MochiButtonStyle.Text).copy(
        container = background,
        content = foreground,
        pressedContainer = cs.primary.copy(alpha = 0.08f),
        disabledContainer = Color.Transparent,
        disabledContent = cs.onSurfaceVariant.copy(alpha = 0.4f),
    )
    val button: @Composable (Modifier) -> Unit = { buttonModifier ->
        MochiIconButton(
            onClick = { onCheckedChange(!checked) },
            modifier = buttonModifier.semantics { toggleableState = ToggleableState(checked) },
            enabled = enabled,
            style = MochiButtonStyle.Text,
            colors = colors,
            size = 48.dp,
        ) {
            content()
        }
    }
    if (tooltip != null) {
        MochiTooltip(text = tooltip, modifier = modifier) { button(Modifier) }
    } else {
        button(modifier)
    }
}

@Composable
internal fun SleuthTonalIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) = SleuthIconButton(onClick = onClick, modifier = modifier, enabled = enabled, tonal = true, content = content)

@Composable
internal fun sleuthFieldColors(): MochiTextFieldColors =
    MochiTextFieldDefaults.colors(
        container = MaterialTheme.colorScheme.surfaceContainerHighest,
    )

@Composable
internal fun sleuthChipColors(): MochiChipColors {
    val cs = MaterialTheme.colorScheme
    return MochiChipDefaults.colors().copy(
        container = cs.surfaceContainerHighest,
        content = cs.onSurfaceVariant,
        selectedContainer = cs.secondaryContainer,
        selectedContent = cs.onSecondaryContainer,
    )
}

@Composable
internal fun sleuthSegmentedColors(): MochiSegmentedColors {
    val cs = MaterialTheme.colorScheme
    return MochiSegmentedDefaults.colors(
        track = cs.surfaceContainerHigh,
        thumb = cs.primary,
        selectedContent = cs.onPrimary,
        content = cs.onSurfaceVariant,
    )
}

internal val sleuthSegmentedBehavior = MochiSegmentedDefaults.behavior(
    height = 48.dp,
    segmentPadding = 6.dp,
    hapticProfile = MochiHapticProfile.Rich,
)

@Composable
internal fun Modifier.sleuthScroll(): Modifier {
    val scroll = rememberScrollState()
    return this.mochiScrollIndicator(scroll, color = MaterialTheme.colorScheme.primary).verticalScroll(scroll, flingBehavior = MochiScrollDefaults.flingBehavior())
}

@Composable
internal fun SleuthToastHost(
    state: MochiToastState,
    modifier: Modifier = Modifier,
) {
    MochiToastHost(state = state, modifier = modifier)
}

internal val sleuthMenuBehavior = MochiDropdownDefaults.behavior(
    pressStyle = MochiPressStyle.Shrink,
    hapticProfile = MochiHapticProfile.Rich,
    dismissDelayMillis = 100,
)

@Composable
internal fun SleuthIconMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    items: ImmutableList<MochiItem>,
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedIndex: Int = -1,
    icon: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    MochiIconDropdown(
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        items = items,
        onItemClick = onItemClick,
        modifier = modifier,
        selectedIndex = selectedIndex,
        size = 48.dp,
        behavior = sleuthMenuBehavior.copy(align = MochiAlign.End),
        colors = MochiDropdownDefaults.iconDropdownColors(
            buttonColor = if (expanded) colors.secondaryContainer else Color.Transparent,
            panelColor = colors.surfaceContainerHigh,
        ),
        icon = icon,
    )
}
