package io.github.shiaho777.logsleuth.app.ui.stream

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import io.github.shiaho777.logsleuth.app.R
import io.github.shiaho777.logsleuth.app.core.apps.AppLogGroup
import io.github.shiaho777.logsleuth.app.core.filter.LogFilter
import io.github.shiaho777.logsleuth.app.core.logcat.LogcatEngine
import io.github.shiaho777.logsleuth.app.core.logcat.LogcatEntry
import io.github.shiaho777.logsleuth.app.core.logcat.formatVisible
import io.github.shiaho777.logsleuth.app.core.text.ClipboardGuard
import io.github.shiaho777.logsleuth.app.ui.components.EmptyFilterActions
import io.github.shiaho777.logsleuth.app.ui.components.EmptyState
import io.github.shiaho777.logsleuth.app.ui.components.FilterBar
import io.github.shiaho777.logsleuth.app.ui.components.LocalAppIconCache
import io.github.shiaho777.logsleuth.app.ui.components.LocalLogRowPrefs
import io.github.shiaho777.logsleuth.app.ui.components.LogEntryDetail
import io.github.shiaho777.logsleuth.app.ui.components.LogRow
import io.github.shiaho777.logsleuth.app.ui.components.LogScopeDialog
import io.github.shiaho777.logsleuth.app.ui.components.NoAccessState
import io.github.shiaho777.logsleuth.app.ui.components.SearchBarTransition
import io.github.shiaho777.logsleuth.app.ui.components.SleuthTextButton
import io.github.shiaho777.logsleuth.app.ui.components.SleuthToastHost
import io.github.shiaho777.logsleuth.app.ui.filters.FilterEditorDialog
import io.github.shiaho777.logsleuth.app.ui.guide.LocalTourController
import io.github.shiaho777.logsleuth.app.ui.guide.tourTarget
import io.github.shiaho777.logsleuth.app.ui.navigation.Routes
import io.github.shiaho777.logsleuth.app.ui.theme.SleuthMotion
import io.github.shiaho777.logsleuth.app.ui.theme.instrumentSurface
import kotlinx.coroutines.launch
import ui.feice.mochi.basic.MochiToastState
import ui.feice.mochi.basic.Text
import ui.feice.mochi.basic.rememberMochiToastState
import ui.feice.mochi.effect.overscroll.MochiScrollDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamScreen(
    onNavigate: (String) -> Unit,
    viewModel: StreamViewModel = hiltViewModel(),
) {
    // The navigation entry leaves RESUMED before exit and resumes after enter.
    LifecycleResumeEffect(viewModel) {
        viewModel.setScreenResumed(true)
        onPauseOrDispose { viewModel.setScreenResumed(false) }
    }
    val ui by viewModel.ui.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED)
    val recordingActive by viewModel.recordingActive.collectAsStateWithLifecycle(minActiveState = Lifecycle.State.RESUMED)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val toast = rememberMochiToastState()
    val haptic = LocalHapticFeedback.current
    val context = androidx.compose.ui.platform.LocalContext.current

    // Tail-follow pin — standard chat-log semantics:
    //   · at the newest line, new logs stick to the bottom of the screen;
    //   · any move toward older lines releases it. The rows on screen then
    //     stay put — including across ring-buffer trims, which delete a
    //     prefix and would otherwise slide that same index onto newer lines;
    //   · scrolling back to the end, or the ↓ FAB, follows again.
    // A finger delta releases before layout catches up. The scroll position
    // is the backstop: head eviction does not move firstVisibleItemIndex,
    // so it cannot look like a user pull.
    var followTail by remember { mutableStateOf(true) }
    var touching by remember { mutableStateOf(false) }
    var pullAccum by remember { mutableFloatStateOf(0f) }
    var parkedSeq by remember { mutableLongStateOf(-1L) }
    var parkedOffset by remember { mutableIntStateOf(0) }
    val touchSlop = LocalViewConfiguration.current.touchSlop

    // Range selection (long-press + drag): seq bounds of the selected span.
    var selAnchor by remember { mutableStateOf(-1L) }
    var selEnd by remember { mutableStateOf(-1L) }
    var extendedCopyText by remember { mutableStateOf<String?>(null) }
    // "Create a filter from this line" opens the editor prefilled, so the
    // user can drop fields before saving instead of getting a fixed rule.
    var filterDraft by remember { mutableStateOf<LogFilter?>(null) }
    var detailEntry by remember { mutableStateOf<LogcatEntry?>(null) }
    val selecting = selAnchor >= 0L
    val selectingNow by rememberUpdatedState(selecting)
    LaunchedEffect(ui.remoteEndpoint) {
        selAnchor = -1L
        selEnd = -1L
        parkedSeq = -1L
        followTail = true
    }

    fun parkAt(index: Int, offset: Int) {
        viewModel.entries.getOrNull(index)?.let { parkedSeq = it.seq }
        parkedOffset = offset
        followTail = false
    }

    LaunchedEffect(listState) {
        var prevIdx = listState.firstVisibleItemIndex
        var prevOff = listState.firstVisibleItemScrollOffset
        snapshotFlow {
            Triple(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
                touching,
            )
        }.collect { (idx, off, fingerDown) ->
            val towardOlder = idx < prevIdx || (idx == prevIdx && off < prevOff)
            if (fingerDown && towardOlder && !selectingNow) parkAt(idx, off)
            if (!followTail) {
                viewModel.entries.getOrNull(idx)?.let { parkedSeq = it.seq }
                parkedOffset = off
            }
            prevIdx = idx
            prevOff = off
        }
    }

    // Settled on the newest line: follow again. Re-arming while the last
    // couple of rows were merely still visible used to pull the reader
    // back into the stream.
    LaunchedEffect(listState) {
        snapshotFlow {
            !touching &&
                !listState.isScrollInProgress &&
                !listState.canScrollForward &&
                viewModel.entries.isNotEmpty()
        }.collect { atTail ->
            if (atTail && !selectingNow) followTail = true
        }
    }

    val clipboard = LocalClipboardManager.current
    val copiedMsg = stringResource(R.string.copied)
    val copyTooLargeSavedMsg = stringResource(R.string.copy_too_large_saved)
    val saveFailedMsg = stringResource(R.string.save_failed)
    val filterSavedMsg = stringResource(R.string.filter_saved_from_line)
    LaunchedEffect(ui.filterNotice) {
        if (ui.filterNotice > 0) toast.show(filterSavedMsg)
    }

    // Clear / save scope picker — one shared dialog, two actions.
    var scopeDialog by remember { mutableStateOf<ScopeAction?>(null) }
    var scopeGroups by remember { mutableStateOf<List<AppLogGroup>?>(null) }
    // Tour demo opens the picker straight into per-app mode.
    var scopeStartPerApp by remember { mutableStateOf(false) }
    // True while the picker on screen was opened by the tour — dismiss or
    // confirm then means "done looking" and moves the beat forward, and
    // confirm never mutates the buffer during the demo. Cleared on every
    // close path so a later user-opened dialog behaves normally.
    var scopeByTour by remember { mutableStateOf(false) }
    LaunchedEffect(ui.remoteEndpoint) {
        scopeDialog = null
        scopeGroups = null
    }
    LaunchedEffect(scopeDialog) {
        scopeGroups = if (scopeDialog == null) null else viewModel.appGroups()
    }

    // Coach-mark hooks: the tour overlay fires these to demo features
    // live — pause for real, open the search bar, pop the scope dialog,
    // nudge the list so the jump FABs appear. Each "off" action only
    // undoes what its "on" partner actually did, so pre-existing user
    // state (e.g. already paused) is preserved.
    val tour = LocalTourController.current
    DisposableEffect(Unit) {
        var pausedByTour = false
        var searchByTour = false
        tour.actions["pauseOn"] = {
            if (!viewModel.ui.value.paused) {
                viewModel.setPaused(true)
                pausedByTour = true
            }
        }
        tour.actions["pauseOff"] = {
            if (pausedByTour) viewModel.setPaused(false)
        }
        tour.canSelectLogs = { viewModel.entries.size > 4 && !selectingNow }
        tour.canJumpLogs = { listState.canScrollBackward && !selectingNow }
        var selectedByTour = false
        var peekedByTour = false
        tour.actions["searchOpen"] = {
            if (!viewModel.ui.value.searching) {
                viewModel.setSearching(true)
                // Type a real query so hits and the jump buttons light up —
                // "logsleuth" always matches our own lines in the buffer.
                viewModel.setSearchQuery("logsleuth")
                searchByTour = true
            }
        }
        tour.actions["searchClose"] = {
            if (searchByTour) {
                viewModel.setSearchQuery("")
                viewModel.setSearching(false)
            }
        }
        tour.actions["scopeOpenPerApp"] = {
            if (scopeDialog == null) {
                scopeStartPerApp = true
                scopeDialog = ScopeAction.CLEAR
                scopeByTour = true
            }
        }
        tour.actions["scopeClose"] = {
            if (scopeByTour) {
                scopeByTour = false
                scopeDialog = null
                scopeStartPerApp = false
            }
        }
        tour.actions["selectDemo"] = {
            val visible = viewModel.entries
            if (visible.size > 4 && !selectingNow) {
                val i = (listState.firstVisibleItemIndex + 1)
                    .coerceIn(0, visible.size - 3)
                selAnchor = visible[i].seq
                selEnd = visible[i + 2].seq
                selectedByTour = true
            }
        }
        tour.actions["selectOff"] = {
            if (selectedByTour) {
                selAnchor = -1L
                selEnd = -1L
            }
        }
        tour.actions["fabPeek"] = {
            if (followTail && listState.canScrollBackward) {
                followTail = false
                peekedByTour = true
                val distance = listState.layoutInfo.viewportSize.height * 0.75f
                scope.launch { listState.animateScrollBy(-distance, animationSpec = SleuthMotion.spatial()) }
            }
        }
        tour.actions["fabBack"] = {
            if (peekedByTour) {
                followTail = true
                scope.launch {
                    listState.scrollToItem(
                        viewModel.entries.lastIndex.coerceAtLeast(0),
                    )
                }
            }
        }
        // Skip at ANY step must undo whatever the tour turned on —
        // per-step leave actions only fire for the step being left.
        tour.actions["leave.stream"] = {
            if (pausedByTour) viewModel.setPaused(false)
            if (searchByTour) {
                viewModel.setSearchQuery("")
                viewModel.setSearching(false)
            }
            if (scopeByTour) {
                scopeByTour = false
                scopeDialog = null
                scopeStartPerApp = false
            }
            if (selectedByTour) {
                selAnchor = -1L
                selEnd = -1L
            }
            if (peekedByTour) followTail = true
        }
        onDispose {
            tour.canSelectLogs = { false }
            tour.canJumpLogs = { false }
            listOf(
                "pauseOn", "pauseOff", "searchOpen", "searchClose",
                "scopeOpenPerApp", "scopeClose", "selectDemo", "selectOff",
                "fabPeek", "fabBack", "leave.stream",
            ).forEach { tour.actions.remove(it) }
        }
    }

    LaunchedEffect(Unit) {
        val initial = viewModel.recordingState.value
        var previous = initial.isRecording to initial.paused
        viewModel.recordingState.collect { r ->
            val current = r.isRecording to r.paused
            if (current != previous) {
                when {
                    current.first && !previous.first -> haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    current.first && current.second != previous.second -> haptic.performHapticFeedback(
                        if (current.second) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff,
                    )
                }
                previous = current
            }
        }
    }
    LaunchedEffect(ui.finishedCapture?.session?.id) {
        if (ui.finishedCapture != null) haptic.performHapticFeedback(HapticFeedbackType.Confirm)
    }

    val startRecordingFailed = stringResource(R.string.recording_start_failed)
    val stopRecordingFailed = stringResource(R.string.report_stop_failed)
    BackHandler(enabled = ui.searching) { viewModel.setSearching(false) }

    // Back first dismisses an active selection.
    BackHandler(enabled = selecting) {
        selAnchor = -1L
        selEnd = -1L
    }

    Box(Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            SearchBarTransition(ui.searching) { searching ->
                if (searching) {
                    Box(Modifier.tourTarget("searchBar")) {
                        SearchTopBar(
                            query = ui.searchQuery,
                            hits = ui.searchHits.size,
                            hitIndex = ui.searchHitIndex,
                            pending = ui.searchPending,
                            caseSensitive = ui.searchCaseSensitive,
                            onQueryChange = viewModel::setSearchQuery,
                            onCaseSensitiveChange = {
                                haptic.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                                viewModel.setSearchCaseSensitive(it)
                            },
                            onPrev = {
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                viewModel.nextSearchHit(-1)
                            },
                            onNext = {
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                viewModel.nextSearchHit(1)
                            },
                            onClose = { viewModel.setSearching(false) },
                        )
                    }
                } else {
                    StreamTopBar(
                        bubbleEnabled = ui.bubbleEnabled,
                        onSearch = { viewModel.setSearching(true) },
                        onBubbleToggle = {
                            if (viewModel.toggleBubble()) {
                                haptic.performHapticFeedback(if (ui.bubbleEnabled) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                            } else {
                                context.startActivity(viewModel.overlaySettingsIntent())
                            }
                        },
                        onClear = { scopeDialog = ScopeAction.CLEAR },
                        onRestart = viewModel::restartLogging,
                    )
                }
            }
        },
        floatingActionButton = {
            JumpFabs(
                listState = listState,
                entries = viewModel.entries,
                followTail = followTail,
                selecting = selecting,
                onJumpTop = {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    parkAt(0, 0)
                    scope.launch { listState.scrollToItem(0) }
                },
                onJumpBottom = {
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    followTail = true
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding(),
        ) {
            if (ui.access?.granted == true || tour.active || ui.paused || ui.access?.remoteFallback == true) {
                StreamCapturePanel(
                    state = ui.engineState,
                    access = ui.access,
                    adbHeld = ui.adbHeld,
                    showActions = !ui.searching && (ui.access?.granted == true || tour.active),
                    paused = ui.paused,
                    pausedIncoming = ui.pausedIncoming,
                    recording = recordingActive,
                    onPauseToggle = {
                        haptic.performHapticFeedback(if (ui.paused) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                        viewModel.setPaused(!ui.paused)
                    },
                    onStartRecording = {
                        if (!viewModel.startRecording()) {
                            haptic.performHapticFeedback(HapticFeedbackType.Reject)
                            scope.launch { toast.show(startRecordingFailed) }
                        }
                    },
                    onSave = {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        scopeDialog = ScopeAction.SAVE
                    },
                )
            }
            // Recording status banner — appears with a slide-down animation.
            // It owns the recording progress flow so progress ticks never
            // recompose the filter bar, list, or top bars.
            RecordingBannerHost(
                recordingState = viewModel.recordingState,
                onPause = viewModel::toggleRecordingPause,
                onStop = {
                    if (!viewModel.stopRecording()) {
                        haptic.performHapticFeedback(HapticFeedbackType.Reject)
                        scope.launch { toast.show(stopRecordingFailed) }
                    }
                },
            )

            Box(Modifier.tourTarget("filterBar")) {
                FilterBar(
                    filter = ui.filter,
                    regexInvalid = ui.regexInvalid,
                    apps = ui.apps,
                    presets = ui.presets,
                    onFilterChange = viewModel::setFilter,
                    onSavePreset = viewModel::savePreset,
                    onApplyPreset = viewModel::applyPreset,
                    onDisableRule = { viewModel.setRuleEnabled(it, false) },
                    onManageFilters = { onNavigate(Routes.FILTERS) },
                )
            }

            StreamListPane(
                ui = ui,
                entries = viewModel.entries,
                listState = listState,
                followTail = followTail,
                touching = touching,
                selecting = selecting,
                parkedSeq = parkedSeq,
                parkedOffset = parkedOffset,
                onParkedSeq = { parkedSeq = it },
                onParkedOffset = { parkedOffset = it },
                selAnchor = selAnchor,
                selEnd = selEnd,
                onSelectStart = { seq -> selAnchor = seq; selEnd = seq },
                onSelectExtend = { seq -> selEnd = seq },
                onSelectAll = { first, last ->
                    selAnchor = first
                    selEnd = last
                },
                onClearSelection = {
                    selAnchor = -1L
                    selEnd = -1L
                },
                onScrubTo = { index ->
                    // Grabbing the rail leaves the tail first, otherwise the pin
                    // would snap the list back to the newest line.
                    parkAt(index, 0)
                    listState.requestScrollToItem(index)
                },
                onExtendedCopy = { extendedCopyText = it },
                onSaveSelection = { selected ->
                    selAnchor = -1L
                    selEnd = -1L
                    if (selected.isNotEmpty()) {
                        viewModel.saveSelection(selected) { result ->
                            result.onFailure { scope.launch { toast.show(saveFailedMsg) } }
                        }
                    }
                },
                onCopy = { text ->
                    selAnchor = -1L
                    selEnd = -1L
                    if (text.isNotEmpty()) {
                        clipboard.setText(AnnotatedString(text))
                        scope.launch { toast.show(copiedMsg) }
                    }
                },
                onCopyTooLarge = { selected ->
                    // The clipboard is a ~1 MiB Binder transaction; a
                    // full-buffer select-all would crash the app. Keep the
                    // lines as a session instead.
                    selAnchor = -1L
                    selEnd = -1L
                    viewModel.saveSelection(selected) { result ->
                        scope.launch {
                            toast.show(
                                if (result.isSuccess) copyTooLargeSavedMsg else saveFailedMsg,
                            )
                        }
                    }
                },
                onOpenDetail = { detailEntry = it },
                onOpenSetup = { onNavigate(Routes.SETUP) },
                onDisableRules = viewModel::disableEnabledRules,
                onResetFilter = { viewModel.setFilter(LogFilter.DEFAULT) },
                onRestartLogging = viewModel::restartLogging,
                rulesActive = ui.presets.any { it.enabled },
                toast = toast,
                onUserTouch = { down ->
                    touching = down
                    if (!down) pullAccum = 0f
                },
                onUserDrag = { dy ->
                    // Finger sliding down moves toward older lines.
                    // Upward jitter must not wipe the accumulated
                    // pull, or a real scroll never releases the pin.
                    if (dy > 0f) pullAccum += dy
                    if (pullAccum > touchSlop && !selecting) {
                        pullAccum = 0f
                        parkAt(
                            listState.firstVisibleItemIndex,
                            listState.firstVisibleItemScrollOffset,
                        )
                    }
                },
            )
        }
    }
        SleuthToastHost(toast)
    }

    val selectedSearchHit = ui.searchHits.getOrNull(ui.searchHitIndex)
    LaunchedEffect(selectedSearchHit) {
        val rowId = selectedSearchHit ?: return@LaunchedEffect
        val target = viewModel.entries.binarySearchBy(rowId) { it.seq }
        if (target < 0) return@LaunchedEffect
        parkAt(target, 0)
        listState.scrollToItem(target)
    }

    // Shared scope picker — clear or save, all or a checked app subset.
    scopeDialog?.let { action ->
        LogScopeDialog(
            title = stringResource(
                if (action == ScopeAction.CLEAR) {
                    R.string.clear_logs_title
                } else {
                    R.string.save_session_title
                },
            ),
            icon = if (action == ScopeAction.CLEAR) {
                Icons.Default.Clear
            } else {
                Icons.Default.Save
            },
            confirmLabel = stringResource(
                if (action == ScopeAction.CLEAR) R.string.clear else R.string.save,
            ),
            confirmTint = if (action == ScopeAction.CLEAR) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.primary
            },
            groups = scopeGroups,
            initialPerApp = scopeStartPerApp,
            // Step 10 hides the overlay card, and this Dialog's own window
            // covers the scrim anyway — the only place tour chrome can
            // show is inside the demo dialog itself.
            tourCaption = if (scopeByTour) {
                stringResource(
                    R.string.tour_scope_demo_caption,
                    tour.stepIndex + 1,
                    tour.stepCount,
                )
            } else {
                null
            },
            onDismiss = {
                // A tour-opened demo dialog that the user closes counts
                // as "next step" — the dialog window eats the tap that
                // dismissed it, so without this nudge the beat looks dead.
                if (scopeByTour) tour.fire("nextStep")
                scopeByTour = false
                scopeDialog = null
                scopeStartPerApp = false
            },
            onConfirm = { uids ->
                val tourDemo = scopeByTour
                scopeByTour = false
                if (tourDemo) {
                    // Demo mode: closing the picker advances the tour;
                    // it must never actually wipe or save the buffer.
                    tour.fire("nextStep")
                } else if (action == ScopeAction.CLEAR) {
                    if (uids == null) viewModel.clear() else viewModel.clearApps(uids)
                } else {
                    viewModel.saveToSession(uids) { result ->
                        result.onFailure { scope.launch { toast.show(saveFailedMsg) } }
                    }
                }
                scopeDialog = null
                scopeStartPerApp = false
            },
        )
    }

    // Recording finished → offer to share immediately.
    val shareFailedMsg = stringResource(R.string.share_failed)
    ui.finishedCapture?.let { finished ->
        RecordingSavedSheet(
            session = finished.session,
            backfill = finished.backfill,
            isSnapshot = finished.isSnapshot,
            onOpenSession = {
                viewModel.dismissFinishedSession()
                onNavigate(Routes.sessionDetail(finished.session.id))
            },
            onShare = { format ->
                viewModel.shareFinishedSession(format) { result ->
                    result.onFailure { scope.launch { toast.show(shareFailedMsg) } }
                }
            },
            onDismiss = viewModel::dismissFinishedSession,
        )
    }

    detailEntry?.let { entry ->
        LogEntryDetail(
            entry = entry,
            onDismiss = { detailEntry = null },
            onMakeFilter = { filterDraft = viewModel.draftFilterFromLine(it) },
        )
    }

    filterDraft?.let { draft ->
        FilterEditorDialog(
            initial = draft,
            apps = ui.apps,
            onDismiss = { filterDraft = null },
            onSave = { filter ->
                viewModel.saveFilter(filter)
                filterDraft = null
            },
        )
    }

    extendedCopyText?.let { text ->
        ExtendedCopySheet(text, onDismiss = { extendedCopyText = null })
    }
}

/** Which top-bar action opened the shared scope picker. */
private enum class ScopeAction { CLEAR, SAVE }

/**
 * The log list and the chrome that has to move with it. Reading [entries]
 * here keeps a new line from recomposing the top bar and the filter bar.
 */
@Composable
private fun StreamListPane(
    ui: StreamUiState,
    entries: List<UiLogEntry>,
    listState: LazyListState,
    followTail: Boolean,
    touching: Boolean,
    selecting: Boolean,
    parkedSeq: Long,
    parkedOffset: Int,
    onParkedSeq: (Long) -> Unit,
    onParkedOffset: (Int) -> Unit,
    selAnchor: Long,
    selEnd: Long,
    onSelectStart: (Long) -> Unit,
    onSelectExtend: (Long) -> Unit,
    onSelectAll: (Long, Long) -> Unit,
    onClearSelection: () -> Unit,
    onScrubTo: (Int) -> Unit,
    onExtendedCopy: (String) -> Unit,
    onSaveSelection: (List<io.github.shiaho777.logsleuth.app.core.logcat.LogcatEntry>) -> Unit,
    onCopy: (String) -> Unit,
    onCopyTooLarge: (List<io.github.shiaho777.logsleuth.app.core.logcat.LogcatEntry>) -> Unit,
    onOpenDetail: (LogcatEntry) -> Unit,
    onOpenSetup: () -> Unit,
    onDisableRules: () -> Unit,
    onResetFilter: () -> Unit,
    onRestartLogging: () -> Unit,
    rulesActive: Boolean,
    toast: MochiToastState,
    onUserTouch: (Boolean) -> Unit,
    onUserDrag: (Float) -> Unit,
) {
    // Pinned tail sticks to the newest line in the same layout pass.
    // While a finger is down the pin lets go, so a pull is not fighting
    // a scroll request. Once the reader has left the tail, keep the parked
    // line on screen: trimming the ring buffer deletes a prefix and the
    // same index would otherwise show newer lines. Kept in its own child so
    // buffer appends don't recompose the pane around the list.
    StreamTailPin(
        entries = entries,
        listState = listState,
        followTail = followTail,
        touching = touching,
        paused = ui.paused,
        selecting = selecting,
        parkedSeq = parkedSeq,
        parkedOffset = parkedOffset,
        onParkedSeq = onParkedSeq,
        onParkedOffset = onParkedOffset,
    )
    val hasEntries by remember {
        derivedStateOf { entries.isNotEmpty() }
    }

    val selLo = minOf(selAnchor, selEnd)
    val selHi = maxOf(selAnchor, selEnd)
    val rowPrefs = LocalLogRowPrefs.current
    val iconCache = LocalAppIconCache.current
    fun selectedText(selection: List<UiLogEntry>): String =
        selection.joinToString("\n") { row ->
            val entry = row.entry
            val remote = entry.remoteEndpoint != null
            formatVisible(
                entry,
                rowPrefs.visibleColumns(),
                appLabel = if (remote) entry.remotePackage else iconCache?.labelFor(entry.uid),
                packageName = if (remote) entry.remotePackage else iconCache?.packageFor(entry.uid),
            )
        }
    Column(
        Modifier.fillMaxSize().padding(start = 12.dp, top = 3.dp, end = 12.dp, bottom = 6.dp)
            .instrumentSurface(),
    ) {
        Box(Modifier.fillMaxWidth().weight(1f)) {
            when {
                ui.access?.granted != true -> NoAccessState(onOpenSetup = onOpenSetup)
                !hasEntries -> EmptyState(
                    text = when {
                        ui.adbHeld -> stringResource(R.string.stream_adb_needs_foreground)
                        ui.engineState == LogcatEngine.State.ERROR && ui.lastError != null ->
                            stringResource(R.string.stream_error_detail, ui.lastError!!)
                        ui.engineState == LogcatEngine.State.STARTING ->
                            stringResource(R.string.empty_logs_waiting)
                        ui.filteredOut -> stringResource(R.string.empty_logs_filtered)
                        else -> stringResource(R.string.empty_logs)
                    },
                    action = when {
                        ui.filteredOut && (ui.filter.hasConstraint || rulesActive) -> {
                            { EmptyFilterActions(ui.filter.hasConstraint, rulesActive, onResetFilter, onDisableRules) }
                        }
                        // The engine reconnects on its own; a wedged stream needs
                        // a manual kick that keeps the resume stamp, so the ring
                        // buffer is not dumped a second time.
                        ui.engineState == LogcatEngine.State.ERROR && !ui.adbHeld -> {
                            {
                                SleuthTextButton(onClick = onRestartLogging) {
                                    Text(stringResource(R.string.restart_logging))
                                }
                            }
                        }
                        else -> null
                    },
                )
                else -> LogList(
                    entries = entries,
                    listState = listState,
                    searchQuery = ui.searchQuery,
                    currentHit = ui.searchHits.getOrNull(ui.searchHitIndex),
                    selAnchor = selAnchor,
                    selEnd = selEnd,
                    onSelectStart = onSelectStart,
                    onSelectExtend = onSelectExtend,
                    onOpenDetail = onOpenDetail,
                    toast = toast,
                    onUserTouch = onUserTouch,
                    onUserDrag = onUserDrag,
                )
            }

            LogScrollRail(
                entries = entries,
                listState = listState,
                onScrubTo = onScrubTo,
                modifier = Modifier.align(Alignment.CenterEnd),
            )

        }
        SelectionBar(
            visible = selecting,
            count = if (selecting) selectedRangeCount(entries, selLo, selHi) else 0,
            onSelectAll = {
                val first = entries.firstOrNull()?.seq ?: return@SelectionBar
                val last = entries.lastOrNull()?.seq ?: return@SelectionBar
                onSelectAll(first, last)
            },
            onExtendedCopy = {
                onExtendedCopy(selectedText(entries.filter { it.seq in selLo..selHi }))
            },
            onSave = {
                onSaveSelection(
                    entries.filter { it.seq in selLo..selHi }.map { it.entry },
                )
            },
            onCopy = {
                val selected = entries.filter { it.seq in selLo..selHi }
                val text = selectedText(selected)
                if (ClipboardGuard.fits(text)) onCopy(text) else onCopyTooLarge(selected.map { it.entry })
            },
            onClear = onClearSelection,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 4.dp, vertical = 2.dp)
                .tourTarget("selectionBar"),
        )
        if (!selecting) StreamFooterHost(entries)
    }
}

@Composable
private fun StreamTailPin(
    entries: List<UiLogEntry>,
    listState: LazyListState,
    followTail: Boolean,
    touching: Boolean,
    paused: Boolean,
    selecting: Boolean,
    parkedSeq: Long,
    parkedOffset: Int,
    onParkedSeq: (Long) -> Unit,
    onParkedOffset: (Int) -> Unit,
) {
    if (!followTail && !touching && !listState.isScrollInProgress && parkedSeq >= 0L) {
        val idx = parkedIndex(entries, parkedSeq)
        if (
            idx >= 0 &&
            (listState.firstVisibleItemIndex != idx ||
                listState.firstVisibleItemScrollOffset != parkedOffset)
        ) {
            SideEffect {
                val kept = entries.getOrNull(idx)?.seq ?: return@SideEffect
                if (kept != parkedSeq) {
                    onParkedSeq(kept)
                    onParkedOffset(0)
                }
                listState.requestScrollToItem(idx, parkedOffset)
            }
        }
    }
    if (followTail && !touching && !paused && !selecting && entries.isNotEmpty()) {
        // A full ring keeps its size while its tail changes. Re-pin only
        // for a new tail or when returning to follow mode.
        val tail = entries.last()
        val index = entries.lastIndex
        val pinned = androidx.compose.runtime.remember(listState) { longArrayOf(-1L, -1L) }
        if (pinned[0] != tail.seq || pinned[1] != index.toLong()) {
            SideEffect {
                listState.requestScrollToItem(index)
                pinned[0] = tail.seq
                pinned[1] = index.toLong()
            }
        }
    }
}

@Composable
private fun LogList(
    entries: List<UiLogEntry>,
    listState: LazyListState,
    searchQuery: String,
    currentHit: Long?,
    toast: MochiToastState,
    selAnchor: Long,
    selEnd: Long,
    onSelectStart: (Long) -> Unit,
    onSelectExtend: (Long) -> Unit,
    onOpenDetail: (LogcatEntry) -> Unit,
    onUserTouch: (Boolean) -> Unit = {},
    onUserDrag: (Float) -> Unit = {},
) {
    val currentEntries by rememberUpdatedState(entries)
    // Read through State: pointerInput keeps the first lambda instance, so
    // selection state must be dereferenced fresh, not captured by value.
    val selectingState by rememberUpdatedState(selAnchor >= 0L)
    val haptic = LocalHapticFeedback.current
    val lo = minOf(selAnchor, selEnd)
    val hi = maxOf(selAnchor, selEnd)
    LazyColumn(
        flingBehavior = MochiScrollDefaults.flingBehavior(),
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(end = RailWidth)
            // Passive touch tracking for tail-follow release: Initial pass +
            // requireUnconsumed=false, so it never eats events and can't
            // break scrolling or the drag-select gesture below.
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onUserTouch(true)
                    while (currentEvent.changes.any { it.pressed }) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        // Report the raw finger delta. Head eviction moves
                        // the list under a held finger and is not a pull.
                        val dy = event.changes
                            .sumOf { (it.position.y - it.previousPosition.y).toDouble() }
                            .toFloat()
                        if (dy != 0f) onUserDrag(dy)
                    }
                    onUserTouch(false)
                }
            }
            .logDragSelect(
                listState = listState,
                isSelecting = { selectingState },
                seqAt = { currentEntries.getOrNull(it)?.seq },
                onSelectExtend = onSelectExtend,
            ),
        // No inter-item spacing: gaps between rows are dead zones for the
        // long-press that starts a selection — every Y must land on a row.
    ) {
        items(
            count = entries.size,
            key = { index -> entries[index].seq },
            // Every row is the same composable family; telling the lazy list
            // lets a recycled slot be reused without re-inflating structure.
            contentType = { "log" },
        ) { index ->
            val uiEntry = entries[index]
            // No per-row placement or fade. The viewport pins to the newest
            // line; a spring on top of that is what opened the empty gap.
            LogRow(
                entry = uiEntry.entry,
                highlight = searchQuery.takeIf { it.isNotBlank() },
                isCurrentHit = currentHit == uiEntry.seq,
                isSelected = uiEntry.seq in lo..hi,
                toast = toast,
                onClick = if (selAnchor >= 0L) {
                    { onSelectExtend(uiEntry.seq) }
                } else {
                    null
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelectStart(uiEntry.seq)
                },
                onOpenDetail = onOpenDetail,
            )
        }
    }
}

internal fun selectedRangeCount(entries: List<UiLogEntry>, first: Long, last: Long): Int {
    if (first < 0 || last < 0) return 0
    val lower = entries.binarySearchBy(minOf(first, last)) { it.seq }
    val upper = entries.binarySearchBy(maxOf(first, last)) { it.seq }
    val start = if (lower >= 0) lower else -lower - 1
    val end = if (upper >= 0) upper + 1 else -upper - 1
    return end - start
}
