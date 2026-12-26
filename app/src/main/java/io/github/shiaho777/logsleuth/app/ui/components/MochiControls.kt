package io.github.shiaho777.logsleuth.app.ui.components

import ui.feice.mochi.basic.MochiToastState
import ui.feice.mochi.basic.MochiToastHost
import ui.feice.mochi.basic.MochiChipColors
import ui.feice.mochi.basic.MochiChipDefaults
import ui.feice.mochi.basic.MochiSegmentedColors
import ui.feice.mochi.basic.MochiSegmentedDefaults
import ui.feice.mochi.basic.MochiTextFieldColors
import ui.feice.mochi.basic.MochiTextFieldDefaults
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonColors
import ui.feice.mochi.basic.MochiButtonDefaults
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiIconButton
import ui.feice.mochi.basic.MochiTooltip

@Composable
private fun sleuthButtonColors(
    style: MochiButtonStyle,
    enabled: Boolean,
    containerColor: Color?,
    contentColor: Color?,
): Pair<MochiButtonColors, Color> {
    val cs = MaterialTheme.colorScheme
    val base = when (style) {
        MochiButtonStyle.Filled -> MochiButtonDefaults.colors(style).copy(
            container = containerColor ?: cs.primary,
            content = contentColor ?: cs.onPrimary,
            glow = Color.Transparent,
        )
        MochiButtonStyle.Tonal -> MochiButtonDefaults.colors(style).copy(
            container = containerColor ?: cs.primary.copy(alpha = 0.12f),
            content = contentColor ?: cs.primary,
            glow = Color.Transparent,
        )
        MochiButtonStyle.Outlined -> MochiButtonDefaults.colors(style).copy(
            container = containerColor ?: Color.Transparent,
            content = contentColor ?: cs.onSurface,
            outline = if (containerColor != null) Color.Transparent else cs.outlineVariant,
            glow = Color.Transparent,
        )
        else -> MochiButtonDefaults.colors(MochiButtonStyle.Text).copy(
            container = Color.Transparent,
            content = contentColor ?: cs.primary,
            pressedContainer = (contentColor ?: cs.primary).copy(alpha = 0.10f),
            glow = Color.Transparent,
        )
    }
    val palette = base.copy(
        disabledContainer = when {
            style == MochiButtonStyle.Filled -> cs.onSurface.copy(alpha = 0.10f)
            style == MochiButtonStyle.Tonal -> cs.onSurface.copy(alpha = 0.08f)
            else -> Color.Transparent
        },
        disabledContent = cs.onSurface.copy(alpha = 0.38f),
    )
    val resolved = if (enabled) palette.content else palette.disabledContent
    return palette to resolved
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
    val (palette, resolvedContent) = sleuthButtonColors(style, enabled, containerColor, contentColor)
    MochiButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        style = style,
        colors = palette,
        minHeight = minHeight,
        contentPadding = contentPadding,
    ) {
        CompositionLocalProvider(LocalContentColor provides resolvedContent) {
            content()
        }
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
        container = if (tonal) cs.primary.copy(alpha = 0.10f) else Color.Transparent,
        content = cs.onSurfaceVariant,
        pressedContainer = cs.primary.copy(alpha = 0.10f),
        glow = Color.Transparent,
        disabledContainer = Color.Transparent,
        disabledContent = cs.onSurfaceVariant.copy(alpha = 0.4f),
    )
    val contentColor = if (enabled) colors.content else colors.disabledContent
    val button: @Composable (Modifier) -> Unit = { buttonModifier ->
        MochiIconButton(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled,
            style = MochiButtonStyle.Text,
            colors = colors,
            size = 48.dp,
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) { content() }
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
    val colors = MochiButtonDefaults.colors(MochiButtonStyle.Text).copy(
        container = if (checked) cs.primary.copy(alpha = 0.12f) else Color.Transparent,
        content = if (checked) cs.primary else cs.onSurfaceVariant,
        pressedContainer = cs.primary.copy(alpha = 0.08f),
        glow = Color.Transparent,
        disabledContainer = Color.Transparent,
        disabledContent = cs.onSurfaceVariant.copy(alpha = 0.4f),
    )
    val contentColor = if (enabled) colors.content else colors.disabledContent
    val button: @Composable (Modifier) -> Unit = { buttonModifier ->
        MochiIconButton(
            onClick = { onCheckedChange(!checked) },
            modifier = buttonModifier.semantics { toggleableState = ToggleableState(checked) },
            enabled = enabled,
            style = MochiButtonStyle.Text,
            colors = colors,
            size = 48.dp,
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) { content() }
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
        container = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
    )

@Composable
internal fun sleuthChipColors(): MochiChipColors {
    val cs = MaterialTheme.colorScheme
    return MochiChipDefaults.colors().copy(
        container = cs.onSurface.copy(alpha = 0.08f),
        content = cs.onSurface,
        selectedContainer = cs.primary.copy(alpha = 0.14f),
        selectedContent = cs.primary,
    )
}

@Composable
internal fun sleuthSegmentedColors(): MochiSegmentedColors {
    val defaults = MochiSegmentedDefaults.colors()
    val cs = MaterialTheme.colorScheme
    val dark = cs.surface.luminance() < 0.5f
    return defaults.copy(
        thumb = if (dark) cs.onSurface.copy(alpha = 0.24f) else defaults.thumb,
    )
}

@Composable
internal fun SleuthToastHost(
    state: MochiToastState,
    modifier: Modifier = Modifier,
) {
    MochiToastHost(state = state, modifier = modifier)
}
