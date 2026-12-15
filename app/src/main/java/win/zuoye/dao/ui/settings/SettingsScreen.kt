package win.zuoye.dao.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Update
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import win.zuoye.dao.R
import win.zuoye.dao.data.CalendarViewMode
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.ThemeMode
import win.zuoye.dao.data.UiStyle
import win.zuoye.dao.data.UpdateChannel
import win.zuoye.dao.ui.about.appVersionName
import win.zuoye.dao.ui.theme.LocalUiStyle
import win.zuoye.dao.ui.theme.isCouiSupported
import win.zuoye.dao.update.UpdateDownloadState
import win.zuoye.dao.update.UpdateInfo

@Composable
private fun SettingsIcon(imageVector: ImageVector) {
    Icon(
        imageVector = imageVector,
        contentDescription = null,
        modifier = Modifier.padding(end = 6.dp).size(24.dp),
        tint = MiuixTheme.colorScheme.onBackground,
    )
}

@Composable
fun SettingsScreen(
    doc: PlanDocument,
    updateInfo: UpdateInfo?,
    download: UpdateDownloadState,
    onInstallDownloaded: (String) -> Unit,
    onOpenAbout: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onUiStyleChange: (UiStyle) -> Unit = {},
    onWeekStartDayChange: (Int) -> Unit,
    onCalendarViewModeChange: (CalendarViewMode) -> Unit,
    onCheckUpdatesOnLaunchChange: (Boolean) -> Unit,
    onUpdateChannelChange: (UpdateChannel) -> Unit,
) {
    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiSettingsScreen(
            doc = doc,
            updateInfo = updateInfo,
            download = download,
            onInstallDownloaded = onInstallDownloaded,
            onOpenAbout = onOpenAbout,
            onDownloadUpdate = onDownloadUpdate,
            onThemeModeChange = onThemeModeChange,
            onUiStyleChange = onUiStyleChange,
            onWeekStartDayChange = onWeekStartDayChange,
            onCalendarViewModeChange = onCalendarViewModeChange,
            onCheckUpdatesOnLaunchChange = onCheckUpdatesOnLaunchChange,
            onUpdateChannelChange = onUpdateChannelChange,
        )
        return
    }

    val context = LocalContext.current
    val versionName = remember(context) { context.appVersionName() }
    val showUiStyle = remember { isCouiSupported() }
    val themeModeOptions = stringArrayResource(R.array.theme_mode_options)
    val themeModes = ThemeMode.entries
    val uiStyleOptions = stringArrayResource(R.array.ui_style_options)
    val uiStyles = UiStyle.entries
    val weekdays = stringArrayResource(R.array.weekday_full)
    val weekStartDay = doc.weekStartDay.coerceIn(0, weekdays.lastIndex)
    val calendarViewOptions = stringArrayResource(R.array.calendar_view_options)
    val calendarViewModes = CalendarViewMode.entries
    val updateChannelOptions = stringArrayResource(R.array.update_channel_options)
    val updateChannels = UpdateChannel.entries

    val scrollBehavior = MiuixScrollBehavior()

    Scaffold(
        topBar = {
            TopAppBar(
                title = stringResource(R.string.nav_settings),
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets =
            WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                modifier =
                    Modifier.widthIn(max = 720.dp)
                        .fillMaxSize()
                        .align(Alignment.TopCenter)
                        .consumeWindowInsets(padding)
                        .overScrollVertical()
                        .scrollEndHaptic()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = padding,
                overscrollEffect = null,
            ) {
                item { Spacer(Modifier.height(12.dp)) }

                item { SmallTitle(text = stringResource(R.string.settings_section_appearance)) }
                item {
                    Card(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        OverlayDropdownPreference(
                            title = stringResource(R.string.settings_theme_mode),
                            summary = stringResource(R.string.settings_theme_mode_summary),
                            startAction = { SettingsIcon(Icons.Rounded.Palette) },
                            items = themeModeOptions.toList(),
                            selectedIndex = themeModes.indexOf(doc.themeMode).coerceAtLeast(0),
                            onSelectedIndexChange = { index ->
                                themeModes.getOrNull(index)?.let(onThemeModeChange)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (showUiStyle) {
                            OverlayDropdownPreference(
                                title = stringResource(R.string.settings_ui_style),
                                summary = stringResource(R.string.settings_ui_style_summary),
                                startAction = { SettingsIcon(Icons.Rounded.Style) },
                                items = uiStyleOptions.toList(),
                                selectedIndex = uiStyles.indexOf(doc.uiStyle).coerceAtLeast(0),
                                onSelectedIndexChange = { index ->
                                    uiStyles.getOrNull(index)?.let(onUiStyleChange)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        OverlayDropdownPreference(
                            title = stringResource(R.string.settings_week_start),
                            summary = stringResource(R.string.settings_week_start_summary),
                            startAction = { SettingsIcon(Icons.Rounded.CalendarViewWeek) },
                            items = weekdays.toList(),
                            selectedIndex = weekStartDay,
                            onSelectedIndexChange = onWeekStartDayChange,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OverlayDropdownPreference(
                            title = stringResource(R.string.settings_calendar_view),
                            summary = stringResource(R.string.settings_calendar_view_summary),
                            startAction = { SettingsIcon(Icons.Rounded.Celebration) },
                            items = calendarViewOptions.toList(),
                            selectedIndex = calendarViewModes.indexOf(doc.calendarViewMode),
                            onSelectedIndexChange = { index ->
                                calendarViewModes.getOrNull(index)?.let(onCalendarViewModeChange)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                item { SmallTitle(text = stringResource(R.string.settings_section_update)) }
                if (download !is UpdateDownloadState.Idle) {
                    item {
                        Card(
                            Modifier.fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            when (download) {
                                is UpdateDownloadState.Running ->
                                    BasicComponent(
                                        title =
                                            stringResource(
                                                R.string.update_notification_downloading_title,
                                            ),
                                        summary =
                                            download.progress?.let {
                                                stringResource(
                                                    R.string
                                                        .update_notification_downloading_progress,
                                                    it,
                                                )
                                            }
                                                ?: stringResource(
                                                    R.string.update_notification_downloading,
                                                ),
                                        startAction = { SettingsIcon(Icons.Rounded.Downloading) },
                                    )
                                is UpdateDownloadState.Succeeded ->
                                    ArrowPreference(
                                        title =
                                            stringResource(
                                                R.string.update_notification_complete_title,
                                            ),
                                        summary = stringResource(R.string.update_install_action),
                                        startAction = { SettingsIcon(Icons.Rounded.DownloadDone) },
                                        onClick = { onInstallDownloaded(download.apkPath) },
                                    )
                                UpdateDownloadState.Failed ->
                                    ArrowPreference(
                                        title =
                                            stringResource(
                                                R.string.update_notification_failed_title,
                                            ),
                                        summary = stringResource(R.string.update_download_failed),
                                        startAction = { SettingsIcon(Icons.Rounded.Refresh) },
                                        onClick = onDownloadUpdate,
                                    )
                                UpdateDownloadState.Idle -> {}
                            }
                        }
                    }
                }
                if (updateInfo != null) {
                    item {
                        Card(
                            Modifier.fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            BasicComponent(
                                title = stringResource(R.string.update_available_title),
                                summary =
                                    stringResource(
                                        R.string.settings_update_available_summary,
                                        updateInfo.versionName,
                                    ),
                                startAction = { SettingsIcon(Icons.Rounded.Update) },
                                endActions = {
                                    TextButton(
                                        text = stringResource(R.string.action_download),
                                        onClick = onDownloadUpdate,
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                    )
                                },
                            )
                        }
                    }
                }
                item {
                    Card(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        SwitchPreference(
                            checked = doc.checkUpdatesOnLaunch,
                            onCheckedChange = onCheckUpdatesOnLaunchChange,
                            title = stringResource(R.string.settings_check_updates),
                            summary = stringResource(R.string.settings_check_updates_summary),
                            startAction = { SettingsIcon(Icons.Rounded.Autorenew) },
                        )
                        OverlayDropdownPreference(
                            title = stringResource(R.string.settings_update_channel),
                            summary = stringResource(R.string.settings_update_channel_summary),
                            startAction = { SettingsIcon(Icons.Rounded.Cloud) },
                            items = updateChannelOptions.toList(),
                            selectedIndex = updateChannels.indexOf(doc.updateChannel),
                            onSelectedIndexChange = { index ->
                                updateChannels.getOrNull(index)?.let(onUpdateChannelChange)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                item { SmallTitle(text = stringResource(R.string.settings_section_other)) }
                item {
                    Card(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp),
                    ) {
                        ArrowPreference(
                            title = stringResource(R.string.settings_about),
                            summary = stringResource(R.string.version_text, versionName),
                            startAction = { SettingsIcon(Icons.Rounded.Info) },
                            onClick = onOpenAbout,
                        )
                    }
                }

                item { Spacer(Modifier.height(24.dp).navigationBarsPadding()) }
            }
        }
    }
}
