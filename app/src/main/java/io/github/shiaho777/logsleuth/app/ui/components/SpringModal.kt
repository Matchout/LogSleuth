package io.github.shiaho777.logsleuth.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import io.github.shiaho777.logsleuth.app.R
import io.github.shiaho777.logsleuth.app.ui.theme.sleuthCardColor
import kotlinx.collections.immutable.persistentListOf
import ui.feice.mochi.anim.MochiMotionTokens
import ui.feice.mochi.anim.mochiReduceMotion
import ui.feice.mochi.basic.MochiDialog
import ui.feice.mochi.basic.MochiDialogAction
import ui.feice.mochi.basic.MochiDialogActionRole
import ui.feice.mochi.basic.MochiDialogDefaults
import ui.feice.mochi.basic.MochiDialogTextField
import ui.feice.mochi.basic.MochiSheet
import ui.feice.mochi.basic.MochiSheetDetent
import ui.feice.mochi.basic.MochiSheetPresentation
import ui.feice.mochi.basic.MochiSurface
import ui.feice.mochi.basic.rememberMochiSheetState
import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.theme.MochiDefaults

internal typealias CloseWithMotion = (() -> Unit) -> Unit

private class ModalExitState {
    var action: (() -> Unit)? = null
        private set
    var closing by mutableStateOf(false)
        private set
    private var completed = false

    fun request(next: (() -> Unit)?): Boolean {
        if (closing || completed) return false
        action = next
        closing = true
        return true
    }

    fun finish(onDismiss: () -> Unit) {
        if (completed) return
        completed = true
        (action ?: onDismiss)()
    }
}

@Composable
internal fun sleuthDialogColors() = MochiDialogDefaults.colors(
    container = MaterialTheme.colorScheme.surfaceContainerHigh,
    button = MaterialTheme.colorScheme.surfaceContainerHighest,
)

@Composable
internal fun SleuthMessageDialog(
    visible: Boolean,
    title: String,
    message: String,
    onDismiss: () -> Unit,
) {
    MochiDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = title,
        message = message,
        colors = sleuthDialogColors(),
        actions = persistentListOf(
            MochiDialogAction(stringResource(R.string.close), role = MochiDialogActionRole.Primary),
        ),
    )
}

@Composable
internal fun SleuthNameDialog(
    visible: Boolean,
    title: String,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    confirmLabel: String = title,
) {
    MochiDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = title,
        colors = sleuthDialogColors(),
        actions = persistentListOf(
            MochiDialogAction(stringResource(R.string.cancel), role = MochiDialogActionRole.Cancel),
            MochiDialogAction(
                label = confirmLabel,
                role = MochiDialogActionRole.Primary,
                enabled = value.isNotBlank(),
                onClick = { onConfirm(value) },
            ),
        ),
    ) {
        MochiDialogTextField(value = value, onValueChange = onValueChange, placeholder = placeholder)
    }
}

@Composable
internal fun SpringDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    endPaneTitle: String? = null,
    content: @Composable (CloseWithMotion) -> Unit,
) {
    val exit = remember { ModalExitState() }
    SpringDialogWindow(exit, onDismissRequest, properties, endPaneTitle) {
        content { action -> exit.request(action) }
    }
}

@Composable
private fun SpringDialogWindow(
    exit: ModalExitState,
    onDismiss: () -> Unit,
    properties: DialogProperties,
    endPaneTitle: String? = null,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    val visible = !exit.closing
    val reduced = mochiReduceMotion()
    val currentDismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(visible, reduced) {
        val target = if (visible) 1f else 0f
        if (reduced) progress.snapTo(target)
        else progress.animateTo(target, if (visible) MochiMotionTokens.Pop else MochiMotionTokens.Settle)
        if (!visible) exit.finish(currentDismiss)
    }

    Dialog(onDismissRequest = { exit.request(null) }, properties = properties) {
        SpringDialogDim(progress.asState())
        if (endPaneTitle != null) {
            val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1
            BoxWithConstraints(Modifier.fillMaxSize().clipToBounds(), contentAlignment = Alignment.CenterEnd) {
                Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null) { exit.request(null) })
                MochiSurface(
                    modifier = Modifier.width((maxWidth * 0.58f).coerceIn(360.dp, 560.dp)).fillMaxHeight()
                        .graphicsLayer { translationX = direction * size.width * (1f - progress.value) },
                    shape = MochiRoundedRectangle(28.dp).copy(topEnd = CornerSize(0.dp), bottomEnd = CornerSize(0.dp)),
                    color = sleuthCardColor(),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Box(Modifier.semantics { paneTitle = endPaneTitle }) { content() }
                }
            }
        } else {
            Box(
                Modifier.graphicsLayer {
                    alpha = progress.value
                    scaleX = 0.94f + 0.06f * progress.value
                    scaleY = scaleX
                },
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SpringDialogDim(dim: State<Float>) {
    val window = (LocalView.current.parent as DialogWindowProvider).window
    val originalDim = remember(window) { window.attributes.dimAmount }
    SideEffect { window.setWindowAnimations(0) }
    LaunchedEffect(window, dim) {
        snapshotFlow { dim.value.coerceIn(0f, 1f) }.collect { progress ->
            window.setDimAmount(originalDim * progress)
        }
    }
}

@Composable
internal fun SpringBottomSheet(
    onDismissRequest: () -> Unit,
    skipPartiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.(CloseWithMotion) -> Unit,
) {
    val detents = remember(skipPartiallyExpanded) {
        if (skipPartiallyExpanded) listOf(MochiSheetDetent.Large) else listOf(MochiSheetDetent.Medium, MochiSheetDetent.Large)
    }
    val state = rememberMochiSheetState(
        detents = detents,
        initial = if (skipPartiallyExpanded) MochiSheetDetent.Large else MochiSheetDetent.Medium,
    )
    val exit = remember { ModalExitState() }
    val currentDismiss by rememberUpdatedState(onDismissRequest)
    LaunchedEffect(state) { state.show() }
    MochiSheet(
        state = state,
        liftCenteredOnIme = true,
        onDismiss = { exit.finish(currentDismiss) },
        color = MochiDefaults.sheetBackground(),
        grabber = true,
        hideNavigationBar = false,
        presentation = MochiSheetPresentation.Adaptive,
        content = {
            Column(Modifier.fillMaxWidth().padding(top = 22.dp)) {
                content { action ->
                    if (exit.request(action)) state.hide()
                }
            }
        },
    )
}
