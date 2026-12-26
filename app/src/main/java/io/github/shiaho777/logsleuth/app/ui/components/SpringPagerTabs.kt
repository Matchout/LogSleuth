package io.github.shiaho777.logsleuth.app.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthMotion
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import ui.feice.mochi.basic.MochiTabBarDefaults
import ui.feice.mochi.basic.MochiTabRow
import ui.feice.mochi.theme.MochiTheme

@Composable
internal fun SpringPagerTabs(
    pager: PagerState,
    labels: List<String>,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp)) {
        val measurer = rememberTextMeasurer()
        val style = MochiTheme.textStyles.labelLarge
        val cellWidth = with(LocalDensity.current) { (maxWidth / labels.size - 8.dp).roundToPx() }
        val scrollable = remember(labels, style, measurer, cellWidth) {
            labels.any { measurer.measure(it, style, softWrap = false).size.width > cellWidth }
        }
        MochiTabRow(
            tabs = remember(labels) { labels.toImmutableList() },
            selectedIndex = pager.currentPage,
            onSelect = { index ->
                if (pager.targetPage != index) {
                    scope.launch { pager.animateScrollToPage(index, animationSpec = SleuthMotion.spatial()) }
                }
            },
            scrollable = scrollable,
            colors = MochiTabBarDefaults.colors(
                selectedContent = colors.primary,
                content = colors.onSurfaceVariant,
                indicator = colors.primary,
            ),
        )
    }
}
