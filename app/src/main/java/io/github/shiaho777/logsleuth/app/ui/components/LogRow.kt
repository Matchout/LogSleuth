package io.github.shiaho777.logsleuth.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.shiaho777.logsleuth.app.R
import io.github.shiaho777.logsleuth.app.core.logcat.DateTimePatterns
import io.github.shiaho777.logsleuth.app.core.logcat.LogLevel
import io.github.shiaho777.logsleuth.app.core.logcat.LogcatEntry
import io.github.shiaho777.logsleuth.app.core.logcat.UidNames
import io.github.shiaho777.logsleuth.app.core.logcat.VisibleColumns
import io.github.shiaho777.logsleuth.app.core.logcat.abbreviateTag
import io.github.shiaho777.logsleuth.app.core.logcat.formatLogTime
import io.github.shiaho777.logsleuth.app.core.text.ClipboardGuard
import io.github.shiaho777.logsleuth.app.core.text.matchRanges
import io.github.shiaho777.logsleuth.app.ui.theme.LocalLevelColors
import io.github.shiaho777.logsleuth.app.ui.theme.LocalLogTextScale
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthIcon
import ui.feice.mochi.basic.MochiToastState
import ui.feice.mochi.basic.Text
import ui.feice.mochi.shape.MochiRoundedRectangle

/** Which columns a log row draws, and how the timestamp is written. */
data class LogRowPrefs(
    val showTime: Boolean = true,
    val showDate: Boolean = false,
    val showUid: Boolean = false,
    val showPid: Boolean = true,
    val showTid: Boolean = true,
    val showTag: Boolean = true,
    val showPackage: Boolean = true,
    /** "time" | "datetime" | "epoch" */
    val timeFormat: String = "time",
    val datePattern: String = DateTimePatterns.DATE_PRESET,
    val timePattern: String = DateTimePatterns.TIME_PRESET,
    /** Draw the whole message instead of clamping the row to 8 lines. */
    val logsExpanded: Boolean = false,
    /** Search highlight matches case. Off keeps the previous ignore-case hit. */
    val searchCaseSensitive: Boolean = false,
) {
    fun visibleColumns(): VisibleColumns = VisibleColumns(
        showDate = showDate,
        showTime = showTime,
        showUid = showUid,
        showPid = showPid,
        showTid = showTid,
        showPackage = showPackage,
        showTag = showTag,
        datePattern = datePattern,
        timePattern = timePattern,
        timeFormat = timeFormat,
    )
}

val LocalLogRowPrefs = compositionLocalOf { LogRowPrefs() }

/** Level color for the active theme (see [LocalLevelColors]). */
@Composable
fun levelColor(level: LogLevel): Color {
    val palette = LocalLevelColors.current
    return when (level) {
        LogLevel.V -> palette.V
        LogLevel.D -> palette.D
        LogLevel.I -> palette.I
        LogLevel.W -> palette.W
        LogLevel.E -> palette.E
        LogLevel.F -> palette.F
        LogLevel.A -> palette.A
    }
}

/** Black or white, whichever reads better on [background] — badge letters
 *  must stay legible on the bright dark-theme greens and oranges too. */
fun onColorFor(background: Color): Color =
    if (background.luminance() > 0.4f) Color.Black else Color.White

@Composable
fun LogRow(
    entry: LogcatEntry,
    onOpenDetail: (LogcatEntry) -> Unit,
    toast: MochiToastState,
    modifier: Modifier = Modifier,
    highlight: String? = null,
    isCurrentHit: Boolean = false,
    isSelected: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val copiedMessage = stringResource(R.string.copied)

    fun copyRaw() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        copyGuarded(entry.raw, clipboard, toast, context, copiedMessage)
    }

    val detailLabel = stringResource(R.string.entry_detail)
    val copyLabel = stringResource(R.string.copy_raw)
    val selectLabel = stringResource(R.string.a11y_extend_selection)
    val selecting = onClick != null

    LogRowContent(
        entry = entry,
        highlight = highlight,
        isCurrentHit = isCurrentHit,
        isSelected = isSelected,
        modifier = modifier.clip(MaterialTheme.shapes.small)
            .combinedClickable(
                onClick = { if (onClick != null) onClick() else onOpenDetail(entry) },
                onLongClick = {
                    if (onLongClick != null) onLongClick() else copyRaw()
                },
            )
            .semantics {
                if (selecting) {
                    selected = isSelected
                    onClick(label = selectLabel) { onClick!!.invoke(); true }
                } else {
                    onClick(label = detailLabel) { onOpenDetail(entry); true }
                    customActions = listOf(
                        CustomAccessibilityAction(copyLabel) { copyRaw(); true },
                    )
                }
            },
    )
}

@Composable
internal fun LogRowContent(
    entry: LogcatEntry,
    modifier: Modifier = Modifier,
    highlight: String? = null,
    isCurrentHit: Boolean = false,
    isSelected: Boolean = false,
    previewApp: String? = null,
) {
    val scale = LocalLogTextScale.current
    val prefs = LocalLogRowPrefs.current
    // Formatting a stamp per recomposition was measurable on hot streams;
    // the entry is immutable, so only a prefs change can change the text.
    val dateText = if (!prefs.showDate) null else remember(entry, prefs.datePattern) {
        DateTimePatterns.format(
            entry.timestampMillis,
            prefs.datePattern,
            DateTimePatterns.DATE_PRESET,
        )
    }
    val timeText = if (!prefs.showTime) null else remember(entry, prefs.timeFormat, prefs.timePattern) {
        formatLogTime(entry, prefs.timeFormat, prefs.timePattern)
    }
    val levelTint = levelColor(entry.level)
    val isError = entry.level.priority >= LogLevel.E.priority

    val highlightStyle = highlightStyle()
    val ignoreCase = !prefs.searchCaseSensitive
    // The list shows the abbreviated tag; the detail keeps the full one.
    // Highlight ranges are computed on the same string that is drawn.
    val displayTag = remember(entry.tag) { abbreviateTag(entry.tag) }
    val tagText = remember(displayTag, highlight, highlightStyle, ignoreCase) {
        highlighted(displayTag, highlight, highlightStyle, ignoreCase)
    }
    val messageText = remember(entry.message, highlight, highlightStyle, ignoreCase) {
        highlighted(entry.message, highlight, highlightStyle, ignoreCase)
    }

    val rowBg = when {
        isSelected -> MaterialTheme.colorScheme.secondaryContainer
        isCurrentHit -> MaterialTheme.colorScheme.tertiaryContainer
        isError -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
        else -> Color.Transparent
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(rowBg)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        val cache = LocalAppIconCache.current
        val local = entry.remoteEndpoint == null
        val icon = if (local && prefs.showPackage && previewApp == null) cache?.iconFor(entry.uid) else null
        val app = when {
            !prefs.showPackage -> null
            previewApp != null -> previewApp
            local -> cache?.labelFor(entry.uid)
            else -> entry.remotePackage
        }
        val metadata = remember(entry, prefs, dateText, timeText) {
            buildList {
                dateText?.let { add(it) }
                timeText?.let { add(it) }
                if (prefs.showUid) add(entry.uid?.let { UidNames.wellKnownName(it) ?: it.toString() } ?: "-")
                when {
                    prefs.showPid && prefs.showTid -> add("${entry.pid}-${entry.tid}")
                    prefs.showPid -> add(entry.pid.toString())
                    prefs.showTid -> add(entry.tid.toString())
                }
            }.joinToString("  ")
        }
        val showTag = prefs.showTag && tagText.isNotEmpty()
        val metaStyle = logMetaStyle(scale)
        val inline = scale <= 0.9f && !prefs.showDate && !prefs.showUid && app == null && metadata.length <= 25
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (isSelected) {
                SleuthIcon(Icons.Default.Check, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
            }
            LevelBadge(entry.level)
            if (showTag) {
                BasicText(
                    text = tagText,
                    style = metaStyle.copy(color = levelTint, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            if (inline && metadata.isNotEmpty()) {
                Text(metadata, style = metaStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (icon != null) {
                Image(icon, null, Modifier.size(14.dp).clip(MochiRoundedRectangle(4.dp)))
            }
            if (!app.isNullOrBlank()) {
                Text(
                    text = app,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (showTag) Modifier.weight(1f, fill = false) else Modifier.weight(1f),
                )
            }
        }
        if (!inline && metadata.isNotEmpty()) {
            Text(
                text = metadata,
                style = metaStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val messageColor = when {
            isSelected -> MaterialTheme.colorScheme.onSecondaryContainer
            isCurrentHit -> MaterialTheme.colorScheme.onTertiaryContainer
            isError -> MaterialTheme.colorScheme.onErrorContainer
            else -> MaterialTheme.colorScheme.onSurface
        }
        BasicText(
            text = messageText,
            style = logMessageStyle(scale).copy(color = messageColor),
            maxLines = if (prefs.logsExpanded) Int.MAX_VALUE else 8,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Clipboard writes are Binder transactions (~1 MiB process-wide). A glued
 * fatal block can exceed that; copy the head and say it was truncated
 * instead of crashing with TransactionTooLargeException.
 */
internal fun copyGuarded(
    text: String,
    clipboard: androidx.compose.ui.platform.ClipboardManager,
    toast: MochiToastState,
    context: android.content.Context,
    copiedMessage: String,
) {
    if (ClipboardGuard.fits(text)) {
        clipboard.setText(AnnotatedString(text))
        toast.show(copiedMessage)
    } else {
        clipboard.setText(AnnotatedString(text.take(ClipboardGuard.MAX_CLIPBOARD_CHARS)))
        toast.show(context.getString(R.string.copy_truncated))
    }
}

@Composable
private fun logMetaStyle(scale: Float) = MaterialTheme.typography.bodySmall.copy(
    fontFamily = FontFamily.Monospace,
    letterSpacing = 0.sp,
    fontSize = 11.sp * scale,
    lineHeight = 13.sp * scale,
)

@Composable
internal fun logMessageStyle(scale: Float) = MaterialTheme.typography.bodySmall.copy(
    fontFamily = FontFamily.Monospace,
    letterSpacing = 0.sp,
    fontSize = 12.5.sp * scale,
    lineHeight = 16.sp * scale,
)

@Composable
fun LevelBadge(level: LogLevel) {
    val tint = levelColor(level)
    Box(
        modifier = Modifier
            .sizeIn(minWidth = 16.dp, minHeight = 16.dp)
            .clip(MochiRoundedRectangle(4.dp))
            .background(tint),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = level.letter.toString(),
            color = onColorFor(tint),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

/** Search-hit highlight derived from the theme's tertiary container pair, so
 *  it stays legible on both the plain surface and error-tinted rows, in light
 *  and dark. */
@Composable
private fun highlightStyle() = SpanStyle(
    background = MaterialTheme.colorScheme.tertiary,
    color = MaterialTheme.colorScheme.onTertiary,
    fontWeight = FontWeight.Bold,
)

private fun highlighted(
    text: String,
    query: String?,
    style: SpanStyle,
    ignoreCase: Boolean,
): AnnotatedString {
    if (query.isNullOrBlank()) return AnnotatedString(text)
    val ranges = matchRanges(text, query, ignoreCase)
    if (ranges.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        var cursor = 0
        for (range in ranges) {
            if (range.first > cursor) append(text.substring(cursor, range.first))
            withStyle(style) { append(text.substring(range.first, range.last + 1)) }
            cursor = range.last + 1
        }
        if (cursor < text.length) append(text.substring(cursor))
    }
}
