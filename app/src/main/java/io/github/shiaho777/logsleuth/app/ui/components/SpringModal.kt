package io.github.shiaho777.logsleuth.app.ui.components

import ui.feice.mochi.basic.MochiSurface
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import io.github.shiaho777.logsleuth.app.ui.theme.sleuthCardColor
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ui.feice.mochi.anim.MochiMotionTokens
import ui.feice.mochi.anim.mochiReduceMotion
import ui.feice.mochi.basic.MochiDialog
import ui.feice.mochi.basic.MochiDialogAction
import ui.feice.mochi.basic.MochiSheet
import ui.feice.mochi.basic.MochiSheetDetent
import ui.feice.mochi.basic.MochiSheetPresentation
import ui.feice.mochi.basic.rememberMochiSheetState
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
internal fun SpringAlertDialog(
    onDismissRequest: () -> Unit,
    title: String,
    actions: List<MochiDialogAction>,
    message: String? = null,
    content: (@Composable ColumnScope.(CloseWithMotion) -> Unit)? = null,
) {
    var visible by remember { mutableStateOf(true) }
    val reduceMotion = mochiReduceMotion()
    val scope = rememberCoroutineScope()
    val exit = remember { ModalExitState() }
    val currentDismiss by rememberUpdatedState(onDismissRequest)
    fun runClose(action: (() -> Unit)?) {
        if (exit.request(action)) {
            visible = false
            scope.launch {
                delay(if (reduceMotion) 0L else 340L)
                exit.finish(currentDismiss)
            }
        }
    }
    val close: CloseWithMotion = { action -> runClose(action) }
    val currentClose by rememberUpdatedState(close)
    val mochiActions = remember(actions) {
        actions.map { action ->
            MochiDialogAction(
                label = action.label,
                role = action.role,
                enabled = action.enabled,
                holdToConfirm = action.holdToConfirm,
                onClick = { currentClose(action.onClick) },
            )
        }.toImmutableList()
    }
    MochiDialog(
        visible = visible,
        onDismissRequest = { runClose(null) },
        title = title,
        message = message,
        actions = mochiActions,
        dismissOnOutsideTap = false,
        content = content?.let { body -> { body(close) } },
    )
}

@Composable
internal fun SpringDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    showAtEnd: Boolean = false,
    content: @Composable (CloseWithMotion) -> Unit,
) {
    val exit = remember { ModalExitState() }
    SpringDialogWindow(exit, onDismissRequest, properties, showAtEnd) {
        content { action -> exit.request(action) }
    }
}

@Composable
private fun SpringDialogWindow(
    exit: ModalExitState,
    onDismiss: () -> Unit,
    properties: DialogProperties,
    showAtEnd: Boolean = false,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    val visible = !exit.closing
    LaunchedEffect(visible) {
        progress.animateTo(if (visible) 1f else 0f, MochiMotionTokens.Pop)
        if (!visible) exit.finish(onDismiss)
    }

    val dialogTitle = stringResource(androidx.compose.material3.R.string.m3c_dialog)
    Dialog(onDismissRequest = { exit.request(null) }, properties = properties) {
        SpringDialogDim(progress.asState())
        if (showAtEnd) {
            val direction = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1
            BoxWithConstraints(Modifier.fillMaxSize().clipToBounds(), contentAlignment = Alignment.CenterEnd) {
                Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null) { exit.request(null) })
                MochiSurface(
                    modifier = Modifier.width((maxWidth * 0.58f).coerceIn(360.dp, 560.dp)).fillMaxHeight()
                        .graphicsLayer { translationX = direction * size.width * (1f - progress.value) },
                    shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp),
                    color = sleuthCardColor(),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Box(Modifier.semantics { paneTitle = dialogTitle }) { content() }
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
