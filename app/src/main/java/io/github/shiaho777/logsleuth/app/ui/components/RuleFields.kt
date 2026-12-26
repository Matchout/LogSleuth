package io.github.shiaho777.logsleuth.app.ui.components

import ui.feice.mochi.list.MochiListSectionHeader
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.shiaho777.logsleuth.app.R
import ui.feice.mochi.basic.MochiIntField
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.basic.MochiTextField
import ui.feice.mochi.list.MochiListCard

@Composable
internal fun RuleSection(@StringRes title: Int, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MochiListSectionHeader(
            text = stringResource(title),
            modifier = Modifier.semantics { heading() },
        )
        MochiListCard(showDividers = false) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
internal fun RuleToggle(@StringRes label: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(label), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Box(Modifier.clearAndSetSemantics {}) {
            MochiSwitch(checked = checked, onCheckedChange = null)
        }
    }
}

@Composable
internal fun RuleField(
    value: String,
    @StringRes label: Int,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    invalid: Boolean = false,
    @StringRes support: Int? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    clearButton: Boolean = true,
) {
    val text = stringResource(label)
    val errorText = if (invalid) stringResource(R.string.filter_regex_invalid) else null
    MochiTextField(
        value = value,
        onValueChange = onChange,
        placeholder = text,
        error = errorText,
        supportingText = if (!invalid && support != null) stringResource(support) else null,
        clearButton = clearButton,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, keyboardType = keyboardType),
        textStyle = MaterialTheme.typography.bodyMedium,
        colors = sleuthFieldColors(),
        modifier = modifier.fillMaxWidth().semantics { contentDescription = text },
    )
}

@Composable
internal fun RuleIntField(
    value: Int,
    @StringRes label: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    range: IntRange = 0..99999,
    @StringRes support: Int? = null,
) {
    val text = stringResource(label)
    MochiIntField(
        value = value,
        onValueChange = onChange,
        valueRange = range,
        placeholder = text,
        supportingText = support?.let { stringResource(it) },
        modifier = modifier.fillMaxWidth().semantics { contentDescription = text },
        colors = sleuthFieldColors(),
    )
}
