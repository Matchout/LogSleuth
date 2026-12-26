package io.github.shiaho777.logsleuth.app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.shiaho777.logsleuth.app.R
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthGraphic
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthIcon
import kotlinx.collections.immutable.persistentListOf
import ui.feice.mochi.basic.MochiShareAction
import ui.feice.mochi.basic.MochiSharePreview
import ui.feice.mochi.basic.MochiShareSheet
import ui.feice.mochi.basic.MochiShareSheetDefaults
import ui.feice.mochi.basic.MochiSheetState
import ui.feice.mochi.list.MochiListIconTile

@Composable
internal fun SessionShareSheet(
    state: MochiSheetState,
    title: String,
    lineCount: Long,
    onShareZip: () -> Unit,
    onShareTxt: () -> Unit,
    onSaveTo: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val preview = MochiSharePreview(
        title = title,
        subtitle = stringResource(R.string.lines_count, lineCount),
        thumbnail = {
            MochiListIconTile(
                containerColor = colors.primary.copy(alpha = 0.12f),
                contentColor = colors.primary,
                size = MochiShareSheetDefaults.PreviewThumbnailSize,
                cornerRadius = MochiShareSheetDefaults.PreviewThumbnailCorner,
            ) {
                SleuthGraphic(
                    R.drawable.sleuth_archive,
                    Modifier.size(24.dp),
                    tint = colors.primary,
                )
            }
        },
    )
    val zipLabel = stringResource(R.string.report_share_zip)
    val txtLabel = stringResource(R.string.report_share_txt)
    val saveLabel = stringResource(R.string.save_to)
    MochiShareSheet(
        state = state,
        preview = preview,
        actions = persistentListOf(
            MochiShareAction(
                id = "zip",
                label = zipLabel,
                icon = { tint -> SleuthIcon(Icons.Outlined.FolderZip, contentDescription = null, modifier = Modifier.size(22.dp), tint = tint) },
                onClick = onShareZip,
            ),
            MochiShareAction(
                id = "txt",
                label = txtLabel,
                icon = { tint -> SleuthIcon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(22.dp), tint = tint) },
                onClick = onShareTxt,
            ),
            MochiShareAction(
                id = "save",
                label = saveLabel,
                group = 1,
                icon = { tint -> SleuthIcon(Icons.Outlined.SaveAlt, contentDescription = null, modifier = Modifier.size(22.dp), tint = tint) },
                onClick = onSaveTo,
            ),
        ),
    )
}
