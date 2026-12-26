package io.github.shiaho777.logsleuth.app.ui.navigation

import ui.feice.mochi.basic.MochiSurface
import ui.feice.mochi.basic.MochiTabItem
import ui.feice.mochi.navigation.MochiNavigationRail
import ui.feice.mochi.navigation.MochiNavigationRailDefaults
import ui.feice.mochi.navigation.MochiNavigationRailStyle
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Column
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shiaho777.logsleuth.app.ui.guide.tourTarget
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthMark
import io.github.shiaho777.logsleuth.app.ui.theme.sleuthGroupBackground
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthMotion
import ui.feice.mochi.basic.MochiHorizontalDivider
import kotlinx.collections.immutable.toImmutableList
import androidx.compose.foundation.layout.width

@Composable
internal fun InstrumentNavigation(
    destinations: List<TopLevelDestination>,
    currentRoute: String?,
    onSelect: (TopLevelDestination) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val selectedIndex = destinations.indexOfFirst { it.route == currentRoute }
    var lastSelectedIndex by rememberSaveable { mutableIntStateOf(0) }
    if (selectedIndex >= 0) SideEffect { lastSelectedIndex = selectedIndex }
    val indicatorIndex = if (selectedIndex >= 0) selectedIndex else lastSelectedIndex
    AnimatedVisibility(
        visible = destinations.any { it.route == currentRoute },
        enter = SleuthMotion.expand(Alignment.Bottom),
        exit = SleuthMotion.collapse(Alignment.Bottom),
    ) {
        Box(
            Modifier.fillMaxWidth().background(sleuthGroupBackground())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            PrimaryTabRow(
                selectedTabIndex = indicatorIndex,
                modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().tourTarget("navBar"),
                containerColor = sleuthGroupBackground(),
                contentColor = colors.primary,
                indicator = {
                    TabRowDefaults.PrimaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(indicatorIndex),
                        width = 24.dp,
                        height = 3.dp,
                    )
                },
                divider = { MochiHorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.45f)) },
            ) {
                destinations.forEach { destination ->
                    val selected = destination.route == currentRoute
                    Tab(
                        selected = selected,
                        onClick = {
                            if (!selected) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onSelect(destination)
                        },
                        modifier = Modifier.heightIn(min = 64.dp),
                        selectedContentColor = colors.primary,
                        unselectedContentColor = colors.onSurfaceVariant,
                    ) {
                        Icon(if (selected) destination.icon else destination.unselectedIcon, null, Modifier.size(24.dp))
                        Spacer(Modifier.height(6.dp))
                        Text(
                            stringResource(destination.labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun InstrumentRail(
    destinations: List<TopLevelDestination>,
    currentRoute: String?,
    onSelect: (TopLevelDestination) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val items = destinations.map { destination ->
        MochiTabItem(
            label = stringResource(destination.labelRes),
            icon = destination.unselectedIcon,
            selectedIcon = destination.icon,
        )
    }.toImmutableList()
    val selectedIndex = destinations.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)
    MochiSurface(
        modifier = Modifier.width(MochiNavigationRailDefaults.Width).fillMaxHeight().tourTarget("navBar"),
        shape = RectangleShape,
        color = sleuthGroupBackground(),
        contentColor = colors.onSurface,
    ) {
        Column(
            modifier = Modifier.fillMaxHeight()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SleuthMark(Modifier.padding(top = 12.dp, bottom = 4.dp))
            MochiNavigationRail(
                items = items,
                selectedIndex = selectedIndex,
                onSelect = { index -> destinations.getOrNull(index)?.let(onSelect) },
                preset = MochiNavigationRailDefaults.TilePreset,
                modifier = Modifier.weight(1f),
                colors = MochiNavigationRailDefaults.colors(
                    solidSelected = true,
                    style = MochiNavigationRailStyle.Docked,
                    container = Color.Transparent,
                ),
            )
        }
    }
}
