package io.github.shiaho777.logsleuth.app.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ui.feice.mochi.basic.MochiSearchBar

@Composable
internal fun SearchInputBar(
    query: String,
    label: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onSubmit: (() -> Unit)? = null,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    SearchField(
        query = query,
        label = label,
        onQueryChange = onQueryChange,
        modifier = modifier.fillMaxWidth().padding(top = 6.dp),
        focusRequester = focus,
        onSubmit = onSubmit,
        onCancel = {
            keyboard?.hide()
            onClose()
        },
    )
}

@Composable
internal fun SearchField(
    query: String,
    label: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onSubmit: (() -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
) {
    MochiSearchBar(
        query = query,
        onQueryChange = onQueryChange,
        modifier = modifier.fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .semantics { contentDescription = label },
        placeholder = label,
        onSearch = { _: String -> onSubmit?.invoke() },
        onCancel = onCancel ?: {},
    )
}
