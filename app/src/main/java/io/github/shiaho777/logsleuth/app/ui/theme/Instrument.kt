package io.github.shiaho777.logsleuth.app.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.shiaho777.logsleuth.app.R
import io.github.shiaho777.logsleuth.app.ui.components.SleuthIconButton
import ui.feice.mochi.basic.MochiButtonDefaults
import ui.feice.mochi.basic.MochiSurface
import ui.feice.mochi.basic.Text
import ui.feice.mochi.effect.content.MochiBlurText
import ui.feice.mochi.navigation.MochiBackButton
import ui.feice.mochi.navigation.MochiTitleBar
import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.theme.LocalContentColor
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme

@Composable
internal fun sleuthGroupBackground(): Color = MochiDefaults.groupedBackground()

@Composable
internal fun sleuthCardColor(): Color = MochiDefaults.groupedContainer()

@Composable
internal fun Modifier.instrumentSurface(): Modifier =
    clip(MaterialTheme.shapes.large).background(sleuthCardColor())

@Composable
internal fun InstrumentPanel(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    MochiSurface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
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
        shape = MaterialTheme.shapes.large,
        color = sleuthCardColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
internal fun SleuthIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    Image(
        imageVector = imageVector,
        contentDescription = contentDescription,
        modifier = modifier.size(24.dp),
        colorFilter = if (tint.isSpecified) ColorFilter.tint(tint) else null,
    )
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
internal fun isNarrowWindow(): Boolean {
    val density = LocalDensity.current
    val width = LocalWindowInfo.current.containerSize.width
    return with(density) { width.toDp() < 384.dp * fontScale.coerceAtLeast(1f) }
}

@Composable
internal fun fitsMochiTitle(title: String): Boolean {
    val density = LocalDensity.current
    val width = LocalWindowInfo.current.containerSize.width
    val inset = with(density) { (64.dp + MochiButtonDefaults.BarHorizontalPadding).roundToPx() * 2 }
    val measurer = rememberTextMeasurer()
    return measurer.measure(title, MochiTheme.textStyles.navTitle, softWrap = false).size.width <= width - inset
}

@Composable
internal fun InstrumentTopBar(
    title: String,
    subtitle: String? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    if (actions == null && subtitle == null && fitsMochiTitle(title)) {
        MochiTitleBar(
            title = title,
            navigationIcon = navigationIcon,
            barHeight = 64.dp,
            modifier = Modifier.semantics { heading() },
        )
        return
    }
    InstrumentTopBar(
        title = {
            Column(Modifier.semantics { heading() }) {
                val hasTools = navigationIcon != null && actions != null
                MochiBlurText(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = when {
                        hasTools -> MaterialTheme.typography.titleMedium
                        navigationIcon != null -> MaterialTheme.typography.titleLarge
                        else -> MaterialTheme.typography.headlineSmall
                    },
                    maxLines = if (subtitle == null) 2 else 1,
                    minFontScale = 0.9f,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        navigationIcon = navigationIcon,
        actions = actions,
    )
}

@Composable
internal fun InstrumentTopBar(
    title: @Composable () -> Unit,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
) {
    MochiSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RectangleShape,
        color = sleuthGroupBackground(),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 64.dp)
                .padding(start = if (navigationIcon == null) 16.dp else 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            navigationIcon?.invoke()
            Box(
                Modifier.weight(1f).padding(start = if (navigationIcon == null) 0.dp else 4.dp, end = 6.dp),
                contentAlignment = Alignment.CenterStart,
            ) { title() }
            actions?.invoke(this)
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
) = SleuthIconButton(
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    tooltip = tooltip,
    content = content,
)

@Composable
internal fun InstrumentBackButton(onClick: () -> Unit) {
    MochiBackButton(modifier = Modifier.size(48.dp), onClick = onClick)
}
