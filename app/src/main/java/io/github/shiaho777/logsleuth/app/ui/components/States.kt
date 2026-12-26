package io.github.shiaho777.logsleuth.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.shiaho777.logsleuth.app.R
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthGraphic
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiEmptyState
import ui.feice.mochi.basic.MochiEmptyStateDefaults

@Composable
private fun CenteredState(
    @DrawableRes graphic: Int,
    text: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    MochiEmptyState(
        title = text,
        modifier = modifier.fillMaxSize(),
        message = null,
        icon = {
            SleuthGraphic(
                graphic,
                Modifier.size(MochiEmptyStateDefaults.IconSize),
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        action = action,
    )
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
        modifier = modifier,
    ) {
        MochiButton(onClick = onOpenSetup, style = MochiButtonStyle.Filled) {
            Text(stringResource(R.string.no_access_action), color = MaterialTheme.colorScheme.onPrimary)
        }
    }
}
