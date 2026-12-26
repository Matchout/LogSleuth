package io.github.shiaho777.logsleuth.app.ui.settings

import ui.feice.mochi.shape.MochiRoundedRectangle
import ui.feice.mochi.basic.MochiLogView
import ui.feice.mochi.basic.MochiLogViewDefaults
import ui.feice.mochi.basic.MochiSurface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import io.github.shiaho777.logsleuth.app.ui.components.sleuthChipColors
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.shiaho777.logsleuth.app.R
import io.github.shiaho777.logsleuth.app.ui.components.LocalAppIconCache
import ui.feice.mochi.basic.MochiChip
import ui.feice.mochi.basic.MochiChipGroup
import ui.feice.mochi.basic.MochiTipPopover
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListIconTile
import ui.feice.mochi.list.MochiListLeadingStyle
import ui.feice.mochi.list.MochiListRow
import kotlinx.collections.immutable.persistentListOf
import io.github.shiaho777.logsleuth.app.core.logcat.AccessPolicy
import io.github.shiaho777.logsleuth.app.core.logcat.DateTimePatterns
import io.github.shiaho777.logsleuth.app.core.logcat.LogLevel
import io.github.shiaho777.logsleuth.app.core.logcat.LogcatEntry
import io.github.shiaho777.logsleuth.app.core.logcat.VisibleColumns
import io.github.shiaho777.logsleuth.app.core.logcat.formatVisible
import io.github.shiaho777.logsleuth.app.core.root.RootStatus
import io.github.shiaho777.logsleuth.app.data.prefs.Settings
import kotlin.math.roundToInt
import ui.feice.mochi.basic.MochiTextField
import io.github.shiaho777.logsleuth.app.ui.components.SleuthTextButton
import ui.feice.mochi.basic.MochiCheckbox
import io.github.shiaho777.logsleuth.app.ui.components.sleuthFieldColors

private val accessModes = listOf(
    AccessPolicy.AUTO to R.string.access_mode_auto,
    AccessPolicy.SHIZUKU to R.string.access_mode_shizuku,
    AccessPolicy.ROOT to R.string.access_mode_root,
    AccessPolicy.ADB to R.string.access_mode_adb,
    AccessPolicy.REMOTE to R.string.access_mode_remote,
)

private val timeFormats = listOf(
    "time" to R.string.time_format_clock,
    "datetime" to R.string.time_format_datetime,
    "epoch" to R.string.time_format_epoch,
)

@Composable
internal fun AccessSettings(settings: Settings, viewModel: SettingsViewModel, onOpenSetup: () -> Unit) {
    val access by viewModel.access.collectAsStateWithLifecycle()
    val rootStatus by viewModel.rootStatus.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshAccess() }

    SettingsGroup(R.string.settings_access) {
        SettingsPanel {
            SettingsStatus(
                text = access.kind.label(),
                icon = if (access.granted) Icons.Outlined.CheckCircle else Icons.Outlined.LinkOff,
                modifier = Modifier.padding(12.dp),
                tone = if (access.granted) SettingsStatusTone.ACTIVE else SettingsStatusTone.NEUTRAL,
            )
            SettingsLink(
                title = stringResource(R.string.settings_access_open),
                icon = SettingsPage.ACCESS.icon,
                onClick = onOpenSetup,
            )
            SettingsDivider()
            SettingsChoice(
                title = stringResource(R.string.settings_access_mode),
                selected = settings.accessPreference,
                choices = accessModes,
                onSelect = { viewModel.setAccessPreference(it) },
                description = stringResource(R.string.settings_access_mode_desc),
                icon = Icons.Outlined.Tune,
            )
            SettingsDivider()
            val rootDetail = when {
                !settings.rootEnabled -> R.string.settings_root_desc
                rootStatus == RootStatus.READY -> R.string.setup_root_ready
                rootStatus == RootStatus.CHECKING -> R.string.setup_root_checking
                rootStatus == RootStatus.DENIED -> R.string.setup_root_denied
                else -> R.string.settings_root_desc
            }
            SettingsSwitch(
                title = stringResource(R.string.settings_root),
                subtitle = stringResource(rootDetail),
                checked = settings.rootEnabled,
                onCheckedChange = viewModel::setRootEnabled,
            )
        }
    }
    SettingsGroup(R.string.remote_title) {
        RemoteAdbCard(
            host = settings.remoteAdbHost,
            port = settings.remoteAdbPort,
            onSave = viewModel::setRemoteAdb,
            viewModel = viewModel,
        )
    }
}

@Composable
internal fun StreamSettings(settings: Settings, viewModel: SettingsViewModel) {
    SettingsGroup(R.string.settings_group_log_appearance) {
        SettingsPanel {
            LogAppearancePreview(settings)
            SettingsSlider(
                title = stringResource(R.string.settings_log_text_size),
                value = settings.logTextScale,
                range = 0.75f..1.50f,
                onCommit = { viewModel.setLogTextScale(it) },
            ) { stringResource(R.string.settings_percent_value, (it * 100).roundToInt()) }
            SettingsDivider()
            SettingsSwitch(
                title = stringResource(R.string.settings_logs_expanded),
                checked = settings.logsExpanded,
                onCheckedChange = viewModel::setLogsExpanded,
            )
        }
    }
    SettingsGroup(R.string.settings_columns) {
        SettingsPanel {
            MochiChipGroup(
                modifier = Modifier.fillMaxWidth(),
                wrap = true,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                spacing = 8.dp,
            ) {
                LogColumnChip(R.string.settings_col_date, settings.showLogDate, viewModel::setShowLogDate)
                LogColumnChip(R.string.settings_col_time, settings.showLogTime, viewModel::setShowLogTime)
                LogColumnChip(R.string.settings_col_tag, settings.showLogTag, viewModel::setShowLogTag)
                LogColumnChip(R.string.settings_col_package, settings.showLogPackage, viewModel::setShowLogPackage)
                LogColumnChip(R.string.settings_col_uid, settings.showLogUid, viewModel::setShowLogUid)
                LogColumnChip(R.string.settings_col_pid, settings.showLogPid, viewModel::setShowLogPid)
                LogColumnChip(R.string.settings_col_tid, settings.showLogTid, viewModel::setShowLogTid)
            }
        }
    }
    SettingsGroup(R.string.settings_group_timestamps) {
        SettingsPanel {
            SettingsChoice(
                title = stringResource(R.string.settings_time_format),
                selected = settings.logTimeFormat,
                choices = timeFormats,
                onSelect = { viewModel.setLogTimeFormat(it) },
            )
            val showDatePattern = settings.showLogDate
            val showTimePattern = settings.showLogTime && settings.logTimeFormat == "time"
            if (showDatePattern || showTimePattern) {
                SettingsDivider()
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (showDatePattern) {
                        TimestampPatternField(
                            settings.datePattern,
                            R.string.settings_date_pattern,
                            viewModel::setDatePattern,
                        )
                    }
                    if (showTimePattern) {
                        TimestampPatternField(
                            settings.timePattern,
                            R.string.settings_time_pattern,
                            viewModel::setTimePattern,
                        )
                    }
                }
            }
        }
    }
    SettingsGroup(R.string.settings_group_stream_capture) {
        SettingsPanel {
            SettingsSlider(
                title = stringResource(R.string.settings_buffer_size),
                value = settings.bufferSize.toFloat(),
                range = 1_000f..200_000f,
                increment = 1_000f,
                onCommit = { viewModel.setBufferSize(it.roundToInt()) },
            ) { stringResource(R.string.settings_buffer_size_value, it.roundToInt()) }
            SettingsDivider()
            SettingsSwitch(
                title = stringResource(R.string.settings_live_only),
                subtitle = stringResource(R.string.settings_live_only_desc),
                checked = settings.liveOnlyOnStart,
                onCheckedChange = viewModel::setLiveOnlyOnStart,
            )
        }
    }
    SettingsGroup(R.string.settings_group_search) {
        SettingsPanel {
            SettingsSwitch(
                title = stringResource(R.string.settings_search_case),
                checked = settings.searchCaseSensitive,
                onCheckedChange = viewModel::setSearchCaseSensitive,
            )
        }
    }
}

@Composable
private fun LogAppearancePreview(settings: Settings) {
    val sample = stringResource(R.string.settings_log_preview_message)
    val appName = stringResource(R.string.app_name)
    val preview = remember(settings, sample, appName) {
        formatVisible(
            entry = LogcatEntry(
                timestampMillis = 1_795_864_853_127L,
                pid = 4201,
                tid = 4280,
                uid = 10234,
                level = LogLevel.I,
                tag = "LogcatEngine",
                message = sample,
                raw = "",
            ),
            columns = VisibleColumns(
                showDate = settings.showLogDate,
                showTime = settings.showLogTime,
                showUid = settings.showLogUid,
                showPid = settings.showLogPid,
                showTid = settings.showLogTid,
                showTag = settings.showLogTag,
                showPackage = settings.showLogPackage,
                datePattern = settings.datePattern,
                timePattern = settings.timePattern,
                timeFormat = settings.logTimeFormat,
            ),
            appLabel = appName,
        )
    }
    MochiSurface(
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 12.dp, end = 12.dp),
        shape = MochiRoundedRectangle(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                stringResource(R.string.settings_log_preview),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MochiLogView(
                lines = remember(preview) { persistentListOf(preview) },
                followTail = false,
                textStyle = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = (12 * settings.logTextScale).sp,
                    lineHeight = (17 * settings.logTextScale).sp,
                ),
                colors = MochiLogViewDefaults.colors(
                    container = Color.Transparent,
                    content = MaterialTheme.colorScheme.onSurface,
                ),
                shape = MochiRoundedRectangle(12.dp),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TimestampPatternField(pattern: String, @StringRes label: Int, onChange: (String) -> Unit) {
    val invalid = remember(pattern) { pattern.isNotBlank() && !DateTimePatterns.isValid(pattern) }
    val labelText = stringResource(label)
    val helpTitle = stringResource(R.string.settings_pattern_help_title)
    var helpVisible by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                labelText,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            MochiTipPopover(
                title = helpTitle,
                visible = helpVisible,
                onVisibleChange = { helpVisible = it },
                message = stringResource(R.string.settings_pattern_help_text),
                icon = {
                    Icon(
                        Icons.Outlined.Info,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                },
                size = 32.dp,
            ) {
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = helpTitle,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        MochiTextField(
            value = pattern,
            onValueChange = onChange,
            placeholder = labelText,
            error = if (invalid) stringResource(R.string.settings_invalid_pattern) else null,
            textStyle = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = labelText },
            colors = sleuthFieldColors(),
        )
    }
}

@Composable
private fun LogColumnChip(label: Int, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    MochiChip(
        label = stringResource(label),
        selected = checked,
        onClick = { onCheckedChange(!checked) },
        showCheck = true,
        colors = sleuthChipColors(),
    )
}

@Composable
internal fun RecordingSettings(settings: Settings, viewModel: SettingsViewModel) {
    val context = LocalContext.current
    var overlayAllowed by remember(context) { mutableStateOf(viewModel.canDrawOverlays()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        overlayAllowed = viewModel.canDrawOverlays()
    }

    SettingsGroup(R.string.settings_recording_limits) {
        SettingsPanel {
            SettingsSlider(
                title = stringResource(R.string.settings_recording_max),
                value = settings.recordingMaxMb.toFloat(),
                range = 8f..512f,
                increment = 8f,
                onCommit = { viewModel.setRecordingMaxMb(it.roundToInt()) },
            ) { stringResource(R.string.settings_recording_max_value, it.roundToInt()) }
            SettingsDivider()
            SettingsSlider(
                title = stringResource(R.string.settings_recording_hours),
                value = settings.recordingMaxHours.toFloat(),
                range = 0f..24f,
                increment = 1f,
                onCommit = { viewModel.setRecordingMaxHours(it.roundToInt()) },
            ) { hours ->
                if (hours == 0f) stringResource(R.string.settings_recording_hours_unlimited)
                else stringResource(R.string.settings_recording_hours_value, hours.roundToInt())
            }
        }
    }
    SettingsGroup(R.string.settings_group_recording_controls) {
        SettingsPanel {
            SettingsSwitch(
                title = stringResource(R.string.settings_bubble),
                subtitle = stringResource(R.string.settings_bubble_desc),
                checked = settings.bubbleEnabled && overlayAllowed,
                onCheckedChange = { enabled ->
                    if (!viewModel.setBubbleEnabled(enabled)) {
                        context.startActivity(viewModel.overlaySettingsIntent())
                    }
                },
            )
        }
    }
    SettingsGroup(R.string.settings_group_export) {
        SettingsPanel {
            SettingsSwitch(
                title = stringResource(R.string.settings_include_device_zip),
                checked = settings.includeDeviceInfoInZip,
                onCheckedChange = viewModel::setIncludeDeviceInfoInZip,
            )
            SettingsDivider()
            SettingsSwitch(
                title = stringResource(R.string.settings_include_app_zip),
                checked = settings.includeAppInfoInZip,
                onCheckedChange = viewModel::setIncludeAppInfoInZip,
            )
        }
    }
}

@Composable
internal fun CrashSettings(settings: Settings, viewModel: SettingsViewModel) {
    val context = LocalContext.current
    val notificationManager = remember(context) { NotificationManagerCompat.from(context) }
    var notificationsAllowed by remember(notificationManager) {
        mutableStateOf(notificationManager.areNotificationsEnabled())
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notificationsAllowed = notificationManager.areNotificationsEnabled()
    }
    val requestNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notificationsAllowed = notificationManager.areNotificationsEnabled()
    }
    val openNotificationSettings = {
        context.startActivity(
            Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName),
        )
    }
    val crashNotifications = settings.crashNotifications && notificationsAllowed
    val iconCache = LocalAppIconCache.current

    SettingsGroup(R.string.settings_group_crash_alerts) {
        SettingsPanel {
            SettingsSwitch(
                title = stringResource(R.string.settings_crash_notifications),
                checked = crashNotifications,
                onCheckedChange = { enabled ->
                    viewModel.setCrashNotifications(enabled)
                    if (enabled && !notificationsAllowed) {
                        if (Build.VERSION.SDK_INT >= 33 &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                            PackageManager.PERMISSION_GRANTED
                        ) {
                            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            openNotificationSettings()
                        }
                    }
                },
            )
            if (!notificationsAllowed) {
                SettingsStatus(
                    text = stringResource(R.string.settings_notifications_permission_desc),
                    icon = Icons.Outlined.NotificationsOff,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                SettingsLink(
                    title = stringResource(R.string.settings_system_notifications),
                    onClick = openNotificationSettings,
                )
            }
            SettingsDivider()
            SettingsSwitch(
                title = stringResource(R.string.settings_separate_channels),
                subtitle = stringResource(R.string.settings_separate_channels_desc),
                checked = settings.separateCrashChannels,
                onCheckedChange = viewModel::setSeparateCrashChannels,
            )
        }
    }
    SettingsGroup(R.string.settings_group_crash_policy) {
        SettingsPanel {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.settings_crash_type),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CrashPolicyColumnHeading(stringResource(R.string.settings_crash_save))
                CrashPolicyColumnHeading(stringResource(R.string.settings_crash_notify))
            }
            CrashPolicyRow(
                R.string.settings_crash_java, R.string.settings_collect_java, R.string.settings_notify_java,
                settings.collectJava, settings.notifyJava, crashNotifications,
                viewModel::setCollectJava, viewModel::setNotifyJava,
            )
            SettingsDivider()
            CrashPolicyRow(
                R.string.settings_crash_native, R.string.settings_collect_native, R.string.settings_notify_native,
                settings.collectNative, settings.notifyNative, crashNotifications,
                viewModel::setCollectNative, viewModel::setNotifyNative,
            )
            SettingsDivider()
            CrashPolicyRow(
                R.string.settings_crash_anr, R.string.settings_collect_anr, R.string.settings_notify_anr,
                settings.collectAnr, settings.notifyAnr, crashNotifications,
                viewModel::setCollectAnr, viewModel::setNotifyAnr,
            )
        }
    }
    SettingsGroup(R.string.settings_group_crash_behavior) {
        SettingsPanel {
            SettingsSwitch(
                title = stringResource(R.string.settings_watch_boot),
                subtitle = stringResource(R.string.settings_watch_boot_desc),
                checked = settings.watchOnBoot,
                onCheckedChange = viewModel::setWatchOnBoot,
            )
            if (settings.watchOnBoot && settings.watchBlockedAt > 0L) {
                SettingsStatus(
                    text = stringResource(R.string.settings_watch_blocked),
                    icon = Icons.Outlined.ErrorOutline,
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    tone = SettingsStatusTone.ERROR,
                )
            }
            SettingsDivider()
            SettingsSwitch(
                title = stringResource(R.string.settings_open_crashes_startup),
                checked = settings.openCrashesOnStartup,
                onCheckedChange = viewModel::setOpenCrashesOnStartup,
            )
        }
    }
    SettingsGroup(R.string.settings_crash_blacklist) {
        SettingsPanel {
            if (settings.crashBlacklist.isEmpty()) {
                MochiListRow(
                    title = stringResource(R.string.settings_crash_blacklist_empty),
                    colors = MochiListDefaults.colors(
                        content = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            } else {
                Text(
                    stringResource(R.string.settings_crash_blacklist_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 4.dp),
                )
                settings.crashBlacklist.sorted().forEachIndexed { index, packageName ->
                    if (index > 0) SettingsDivider()
                    val icon = iconCache?.iconForPackage(packageName)
                    MochiListRow(
                        title = packageName,
                        leading = {
                            MochiListIconTile(
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                contentColor = MaterialTheme.colorScheme.primary,
                                size = MochiListDefaults.LeadingSize,
                            ) {
                                if (icon != null) {
                                    Image(
                                        bitmap = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(MochiListDefaults.LeadingSize)
                                            .clip(MochiRoundedRectangle(MochiListDefaults.LeadingCorner)),
                                    )
                                } else {
                                    Text(
                                        packageName.firstOrNull()?.uppercase() ?: "?",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        },
                        leadingStyle = MochiListLeadingStyle.Tile,
                        trailing = {
                            SleuthTextButton(onClick = { viewModel.unignorePackage(packageName) }) {
                                Text(stringResource(R.string.crash_unignore))
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CrashPolicyColumnHeading(title: String) {
    Text(
        title,
        modifier = Modifier.width(68.dp),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun CrashPolicyRow(
    label: Int,
    saveLabel: Int,
    notifyLabel: Int,
    save: Boolean,
    notify: Boolean,
    notifyEnabled: Boolean,
    onSave: (Boolean) -> Unit,
    onNotify: (Boolean) -> Unit,
) {
    val saveDescription = stringResource(saveLabel)
    val notifyDescription = stringResource(notifyLabel)
    MochiListRow(
        title = stringResource(label),
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(68.dp), contentAlignment = Alignment.Center) {
                    MochiCheckbox(
                        checked = save,
                        onCheckedChange = onSave,
                        modifier = Modifier.semantics { contentDescription = saveDescription },
                    )
                }
                Box(Modifier.width(68.dp), contentAlignment = Alignment.Center) {
                    MochiCheckbox(
                        checked = notify,
                        onCheckedChange = onNotify,
                        enabled = notifyEnabled,
                        modifier = Modifier.semantics { contentDescription = notifyDescription },
                    )
                }
            }
        },
    )
}
