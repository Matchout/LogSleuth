package io.github.shiaho777.logsleuth.app.ui.theme

import ui.feice.mochi.basic.MochiSurface
import androidx.compose.ui.graphics.RectangleShape
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.shiaho777.logsleuth.app.R
import ui.feice.mochi.basic.MochiHorizontalDivider
import ui.feice.mochi.shape.MochiRoundedRectangle
import androidx.compose.ui.semantics.contentDescription
import ui.feice.mochi.basic.MochiButtonDefaults
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiIconButton
import ui.feice.mochi.basic.MochiTooltip
import ui.feice.mochi.theme.MochiDefaults

@Composable
internal fun sleuthGroupBackground(): Color = MochiDefaults.groupedBackground()

@Composable
internal fun sleuthCardColor(): Color = MaterialTheme.colorScheme.run {
    if (surface.luminance() > 0.5f) surfaceContainerLowest else surfaceContainer
}

@Composable
internal fun Modifier.instrumentSurface(): Modifier =
    clip(MochiRoundedRectangle(26.dp)).background(sleuthCardColor())

@Composable
internal fun InstrumentPanel(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    MochiSurface(
        modifier = modifier,
        shape = MochiRoundedRectangle(26.dp),
        color = sleuthCardColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        content = content,
    )
}

@Composable
internal fun InstrumentCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    MochiSurface(
        onClick = onClick,
        modifier = modifier,
        shape = MochiRoundedRectangle(26.dp),
        color = sleuthCardColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
internal fun SleuthGraphic(
    @DrawableRes resource: Int,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    Image(
        painter = painterResource(resource),
        contentDescription = null,
        modifier = modifier,
        colorFilter = ColorFilter.tint(tint),
    )
}

@Composable
internal fun SleuthMark(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.ic_launcher_foreground),
        contentDescription = null,
        modifier = modifier.size(40.dp)
            .clip(MochiRoundedRectangle(12.dp))
            .background(Color(0xFF18322D)),
    )
}

@Composable
internal fun InstrumentTopBar(
    title: String,
    subtitle: String? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    MochiSurface(modifier = Modifier.fillMaxWidth(), shape = RectangleShape, color = sleuthGroupBackground(), contentColor = MaterialTheme.colorScheme.onSurface) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 64.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (navigationIcon != null) {
                    navigationIcon()
                }
                Column(
                    modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    androidx.compose.material3.Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                    if (subtitle != null) {
                        androidx.compose.material3.Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                }
                if (actions != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions,
                    )
                }
            }
            MochiHorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            )
        }
    }
}

@Composable
internal fun InstrumentTopBar(
    title: @Composable () -> Unit,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    MochiSurface(modifier = Modifier.fillMaxWidth(), shape = RectangleShape, color = sleuthGroupBackground(), contentColor = MaterialTheme.colorScheme.onSurface) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { title() }
                navigationIcon()
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    actions()
                }
            }
            MochiHorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            )
        }
    }
}

@Composable
internal fun InstrumentBarIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tooltip: String? = null,
    content: @Composable () -> Unit,
) {
    val button: @Composable (Modifier) -> Unit = { buttonModifier ->
        MochiIconButton(
            onClick = onClick,
            modifier = buttonModifier,
            enabled = enabled,
            style = MochiButtonStyle.Tonal,
            colors = MochiButtonDefaults.barColors(),
            size = 48.dp,
            content = content,
        )
    }
    if (tooltip != null) {
        MochiTooltip(text = tooltip, modifier = modifier) { button(Modifier) }
    } else {
        button(modifier)
    }
}

@Composable
internal fun InstrumentBackButton(onClick: () -> Unit) {
    InstrumentBarIconButton(onClick = onClick) {
        androidx.compose.material3.Icon(
            imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = androidx.compose.ui.res.stringResource(R.string.navigate_back),
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp),
        )
    }
}
