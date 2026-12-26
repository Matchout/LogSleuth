package io.github.shiaho777.logsleuth.app.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.shiaho777.logsleuth.app.ui.guide.tourTarget
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthMotion
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import ui.feice.mochi.basic.MochiTabBar
import ui.feice.mochi.basic.MochiTabBarDefaults
import ui.feice.mochi.basic.MochiTabItem
import ui.feice.mochi.navigation.MochiNavigationRail
import ui.feice.mochi.navigation.MochiNavigationRailDefaults
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.utils.MochiHapticProfile

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun InstrumentNavigation(
    destinations: List<TopLevelDestination>,
    currentRoute: String,
    rail: Boolean,
    onSelect: (TopLevelDestination) -> Unit,
) {
    val selectedIndex = destinations.indexOfFirst { it.route == currentRoute }
    var lastSelectedIndex by remember { mutableIntStateOf(0) }
    if (selectedIndex >= 0) SideEffect { lastSelectedIndex = selectedIndex }
    val indicatorIndex = if (selectedIndex >= 0) selectedIndex else lastSelectedIndex
    val visible = selectedIndex >= 0 && (rail || !WindowInsets.isImeVisible)
    AnimatedVisibility(
        visible = visible,
        enter = if (rail) SleuthMotion.expandRail() else SleuthMotion.expand(Alignment.Bottom),
        exit = if (rail) SleuthMotion.collapseRail() else SleuthMotion.collapse(Alignment.Bottom),
    ) {
        val items = tabItems(destinations)
        val select: (Int) -> Unit = { index -> destinations.getOrNull(index)?.let(onSelect) }
        if (rail) {
            InstrumentRail(items, indicatorIndex, visible, select)
        } else {
            InstrumentTabBar(items, indicatorIndex, visible, select)
        }
    }
}

@Composable
private fun InstrumentTabBar(
    items: ImmutableList<MochiTabItem>,
    selectedIndex: Int,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(
        Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        val style = MochiTheme.textStyles.footnote.copy(fontWeight = FontWeight.SemiBold)
        val available = maxWidth - 8.dp
        val standard = MochiTabBarDefaults.behavior(hapticProfile = MochiHapticProfile.Rich)
        val labelWidth = widestLabel(items, style.copy(fontSize = 10.sp)) + 6.dp
        val behavior = if (labelWidth <= minOf(standard.itemWidth, available / items.size)) {
            standard
        } else {
            val inlineWidth = widestLabel(items, style.copy(fontSize = 13.sp)) + 6.dp
            MochiTabBarDefaults.iconOnlyBehavior(
                selectedLabelOnly = available - inlineWidth >= 48.dp * items.size,
                hapticProfile = MochiHapticProfile.Rich,
            )
        }
        MochiTabBar(
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            items = items,
            modifier = Modifier.tourTarget("navBar"),
            enabled = enabled,
            colors = MochiTabBarDefaults.colors(
                indicator = colors.secondaryContainer,
                selectedContent = colors.onSecondaryContainer,
                content = colors.onSurfaceVariant,
            ),
            behavior = behavior,
            windowInsets = WindowInsets(0, 0, 0, 0),
            material = null,
            backdrop = null,
        )
    }
}

@Composable
private fun widestLabel(items: ImmutableList<MochiTabItem>, style: TextStyle): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(items, style, measurer, density) {
        with(density) {
            items.maxOf { measurer.measure(it.label, style, softWrap = false).size.width }.toDp()
        }
    }
}

@Composable
private fun tabItems(destinations: List<TopLevelDestination>): ImmutableList<MochiTabItem> =
    destinations.map { destination ->
        MochiTabItem(
            label = stringResource(destination.labelRes),
            icon = destination.unselectedIcon,
            selectedIcon = destination.icon,
        )
    }.toImmutableList()

@Composable
private fun InstrumentRail(
    items: ImmutableList<MochiTabItem>,
    selectedIndex: Int,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
) {
    val preset = MochiNavigationRailDefaults.FloatingPreset
    val colors = MaterialTheme.colorScheme
    val palette = MochiTabBarDefaults.colors()
    val compactHeight = MochiDefaults.isCompactHeight()
    val behavior = if (compactHeight) {
        MochiTabBarDefaults.iconOnlyBehavior(hapticProfile = MochiHapticProfile.Rich)
    } else {
        preset.behavior.copy(hapticProfile = MochiHapticProfile.Rich)
    }
    val labelWidth = if (compactHeight) 0.dp else widestLabel(items, MochiTheme.textStyles.labelMedium)
    val width = maxOf(MochiNavigationRailDefaults.Width, labelWidth + MochiNavigationRailDefaults.Padding * 2 + 12.dp)
    MochiNavigationRail(
        items = items,
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        enabled = enabled,
        preset = preset.copy(behavior = behavior),
        colors = palette.copy(
            indicator = colors.primary.copy(alpha = 0.16f).compositeOver(palette.container),
            selectedContent = colors.primary,
        ),
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
            .width(width)
            .tourTarget("navBar"),
    )
}
