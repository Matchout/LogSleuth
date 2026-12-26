package io.github.shiaho777.logsleuth.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shiaho777.logsleuth.app.R
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthGraphic
import ui.feice.mochi.basic.MochiEmptyState
import ui.feice.mochi.basic.MochiEmptyStateDefaults
import ui.feice.mochi.basic.Text

@Composable
private fun CenteredState(
    @DrawableRes graphic: Int,
    text: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val room = maxHeight / LocalDensity.current.fontScale
        Box(Modifier.fillMaxWidth().sleuthScroll().heightIn(min = maxHeight), contentAlignment = Alignment.Center) {
            MochiEmptyState(
                title = text,
                message = message.takeIf { room >= 230.dp },
                icon = if (room < 300.dp) null else {
                    {
                        SleuthGraphic(
                            graphic,
                            Modifier.size(MochiEmptyStateDefaults.IconSize),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                action = action,
            )
        }
    }
}

@Composable
fun EmptyState(
    text: String,
    modifier: Modifier = Modifier,
    @DrawableRes graphic: Int = R.drawable.sleuth_search,
    action: (@Composable () -> Unit)? = null,
) {
    CenteredState(
        graphic = graphic,
        text = text,
        modifier = modifier,
        action = action,
    )
}

@Composable
fun NoAccessState(onOpenSetup: () -> Unit, modifier: Modifier = Modifier) {
    CenteredState(
        graphic = R.drawable.sleuth_access,
        text = stringResource(R.string.no_access_title),
        message = stringResource(R.string.no_access_explanation),
        modifier = modifier,
    ) {
        SleuthPrimaryButton(onClick = onOpenSetup) {
            Text(stringResource(R.string.no_access_action), color = MaterialTheme.colorScheme.onPrimary)
        }
    }
}
