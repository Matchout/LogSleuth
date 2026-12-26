package io.github.shiaho777.logsleuth.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.shiaho777.logsleuth.app.R
import io.github.shiaho777.logsleuth.app.data.prefs.AppLocales
import kotlinx.collections.immutable.toImmutableList
import ui.feice.mochi.basic.MochiIconDropdown
import ui.feice.mochi.basic.MochiItem

internal val appLanguageOptions = listOf(
    AppLocales.SYSTEM to R.string.language_system,
    AppLocales.EN to R.string.language_english,
    AppLocales.ZH_CN to R.string.language_simplified_chinese,
)

@Composable
internal fun SetupLanguageMenu(current: String, onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val items = appLanguageOptions.map { MochiItem(label = stringResource(it.second)) }.toImmutableList()
    MochiIconDropdown(
        expanded = open,
        onExpandedChange = { open = it },
        items = items,
        selectedIndex = appLanguageOptions.indexOfFirst { it.first == current }.coerceAtLeast(0),
        onItemClick = { index ->
            val tag = appLanguageOptions[index].first
            if (tag != current) onSelect(tag)
        },
    ) {
        Icon(
            Icons.Outlined.Language,
            stringResource(R.string.settings_language),
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}
