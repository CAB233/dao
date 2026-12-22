package win.zuoye.dao.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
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
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.preference.ArrowPreference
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
import win.zuoye.dao.ui.theme.ContentMaxWidth
import win.zuoye.dao.ui.theme.LocalMainBottomBarPadding
import win.zuoye.dao.ui.theme.LocalPageBackdrop
import win.zuoye.dao.ui.theme.LocalTopAppBarCenterObstructionStart
import win.zuoye.dao.ui.theme.LocalTopBarStartInset
import win.zuoye.dao.ui.theme.LocalUiStyle
import win.zuoye.dao.ui.theme.isCouiSupported
import win.zuoye.dao.ui.theme.optionalLayerBackdrop
import win.zuoye.dao.ui.theme.rememberPageLayerBackdrop
import win.zuoye.dao.ui.theme.topBarStartInset
import win.zuoye.dao.update.UpdateDownloadState
import win.zuoye.dao.update.UpdateInfo

private val SettingsCardModifier =
    Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp)

@Immutable
internal data class SettingsOptions(
    val versionName: String,
    val showUiStyle: Boolean,
    val themeModeOptions: List<String>,
    val selectedThemeModeIndex: Int,
    val uiStyleOptions: List<String>,
    val selectedUiStyleIndex: Int,
    val weekdayOptions: List<String>,
    val selectedWeekStartDay: Int,
    val calendarViewOptions: List<String>,
    val selectedCalendarViewIndex: Int,
    val updateChannelOptions: List<String>,
    val selectedUpdateChannelIndex: Int,
)

@Composable
internal fun rememberSettingsOptions(doc: PlanDocument): SettingsOptions {
    val context = LocalContext.current
    val versionName = remember(context) { context.appVersionName() }
    val showUiStyle = remember { isCouiSupported() }
    val themeModeArray = stringArrayResource(R.array.theme_mode_options)
    val uiStyleArray = stringArrayResource(R.array.ui_style_options)
    val weekdayArray = stringArrayResource(R.array.weekday_full)
    val calendarViewArray = stringArrayResource(R.array.calendar_view_options)
    val updateChannelArray = stringArrayResource(R.array.update_channel_options)

    val themeModeOptions = remember(themeModeArray) { themeModeArray.toList() }
    val uiStyleOptions = remember(uiStyleArray) { uiStyleArray.toList() }
    val weekdayOptions = remember(weekdayArray) { weekdayArray.toList() }
    val calendarViewOptions = remember(calendarViewArray) { calendarViewArray.toList() }
    val updateChannelOptions = remember(updateChannelArray) { updateChannelArray.toList() }

    return SettingsOptions(
        versionName = versionName,
        showUiStyle = showUiStyle,
        themeModeOptions = themeModeOptions,
        selectedThemeModeIndex = ThemeMode.entries.indexOf(doc.themeMode).coerceAtLeast(0),
        uiStyleOptions = uiStyleOptions,
        selectedUiStyleIndex = UiStyle.entries.indexOf(doc.uiStyle).coerceAtLeast(0),
        weekdayOptions = weekdayOptions,
        selectedWeekStartDay = doc.weekStartDay.coerceIn(0, weekdayOptions.lastIndex),
        calendarViewOptions = calendarViewOptions,
        selectedCalendarViewIndex =
            CalendarViewMode.entries.indexOf(doc.calendarViewMode).coerceAtLeast(0),
        updateChannelOptions = updateChannelOptions,
        selectedUpdateChannelIndex =
            UpdateChannel.entries.indexOf(doc.updateChannel).coerceAtLeast(0),
    )
}

@Composable
internal fun UpdateDownloadState.Running.progressSummary(): String =
    progress?.let { stringResource(R.string.update_notification_downloading_progress, it) }
        ?: stringResource(R.string.update_notification_downloading)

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

    val options = rememberSettingsOptions(doc)
    val scrollBehavior = MiuixScrollBehavior()
    val localBackdrop = rememberPageLayerBackdrop()
    val pageBackdrop = LocalPageBackdrop.current
    val topBarStartInset = LocalTopBarStartInset.current
    val bottomBarPadding = LocalMainBottomBarPadding.current

    Scaffold(
        popupHost = {},
        topBar = {
            GlassTopAppBar(
                title = stringResource(R.string.nav_settings),
                progressiveBlur = true,
                backdrop = localBackdrop,
                scrollBehavior = scrollBehavior,
                centerObstructionStart = LocalTopAppBarCenterObstructionStart.current,
                contentModifier = Modifier.topBarStartInset(topBarStartInset),
            )
        },
        contentWindowInsets =
            WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        val contentPadding =
            PaddingValues(
                start = padding.calculateStartPadding(layoutDirection),
                top = padding.calculateTopPadding(),
                end = padding.calculateEndPadding(layoutDirection),
                bottom = padding.calculateBottomPadding() + bottomBarPadding,
            )
        Box(Modifier.fillMaxSize().optionalLayerBackdrop(localBackdrop)) {
            LazyColumn(
                modifier =
                    Modifier.topBarStartInset(topBarStartInset)
                        .widthIn(max = ContentMaxWidth)
                        .fillMaxSize()
                        .align(Alignment.TopCenter)
                        .consumeWindowInsets(padding)
                        .overScrollVertical()
                        .scrollEndHaptic()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = contentPadding,
                overscrollEffect = null,
            ) {
                item { Spacer(Modifier.height(12.dp)) }

                item { SmallTitle(text = stringResource(R.string.settings_section_appearance)) }
                item {
                    Card(SettingsCardModifier) {
                        GlassDropdownPreference(
                            title = stringResource(R.string.settings_theme_mode),
                            summary = stringResource(R.string.settings_theme_mode_summary),
                            backdrop = pageBackdrop,
                            startAction = { SettingsIcon(Icons.Rounded.Palette) },
                            items = options.themeModeOptions,
                            selectedIndex = options.selectedThemeModeIndex,
                            onSelectedIndexChange = { index ->
                                ThemeMode.entries.getOrNull(index)?.let(onThemeModeChange)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (options.showUiStyle) {
                            GlassDropdownPreference(
                                title = stringResource(R.string.settings_ui_style),
                                summary = stringResource(R.string.settings_ui_style_summary),
                                backdrop = pageBackdrop,
                                startAction = { SettingsIcon(Icons.Rounded.Style) },
                                items = options.uiStyleOptions,
                                selectedIndex = options.selectedUiStyleIndex,
                                onSelectedIndexChange = { index ->
                                    UiStyle.entries.getOrNull(index)?.let(onUiStyleChange)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        GlassDropdownPreference(
                            title = stringResource(R.string.settings_week_start),
                            summary = stringResource(R.string.settings_week_start_summary),
                            backdrop = pageBackdrop,
                            startAction = { SettingsIcon(Icons.Rounded.CalendarViewWeek) },
                            items = options.weekdayOptions,
                            selectedIndex = options.selectedWeekStartDay,
                            onSelectedIndexChange = onWeekStartDayChange,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        GlassDropdownPreference(
                            title = stringResource(R.string.settings_calendar_view),
                            summary = stringResource(R.string.settings_calendar_view_summary),
                            backdrop = pageBackdrop,
                            startAction = { SettingsIcon(Icons.Rounded.Celebration) },
                            items = options.calendarViewOptions,
                            selectedIndex = options.selectedCalendarViewIndex,
                            onSelectedIndexChange = { index ->
                                CalendarViewMode.entries
                                    .getOrNull(index)
                                    ?.let(onCalendarViewModeChange)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                item { SmallTitle(text = stringResource(R.string.settings_section_update)) }
                if (download !is UpdateDownloadState.Idle) {
                    item {
                        Card(SettingsCardModifier) {
                            when (download) {
                                is UpdateDownloadState.Running ->
                                    BasicComponent(
                                        title =
                                            stringResource(
                                                R.string.update_notification_downloading_title,
                                            ),
                                        summary = download.progressSummary(),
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
                        Card(SettingsCardModifier) {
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
                    Card(SettingsCardModifier) {
                        SwitchPreference(
                            checked = doc.checkUpdatesOnLaunch,
                            onCheckedChange = onCheckUpdatesOnLaunchChange,
                            title = stringResource(R.string.settings_check_updates),
                            summary = stringResource(R.string.settings_check_updates_summary),
                            startAction = { SettingsIcon(Icons.Rounded.Autorenew) },
                        )
                        GlassDropdownPreference(
                            title = stringResource(R.string.settings_update_channel),
                            summary = stringResource(R.string.settings_update_channel_summary),
                            backdrop = pageBackdrop,
                            startAction = { SettingsIcon(Icons.Rounded.Cloud) },
                            items = options.updateChannelOptions,
                            selectedIndex = options.selectedUpdateChannelIndex,
                            onSelectedIndexChange = { index ->
                                UpdateChannel.entries.getOrNull(index)?.let(onUpdateChannelChange)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                item { SmallTitle(text = stringResource(R.string.settings_section_other)) }
                item {
                    Card(SettingsCardModifier) {
                        ArrowPreference(
                            title = stringResource(R.string.settings_about),
                            summary = stringResource(R.string.version_text, options.versionName),
                            startAction = { SettingsIcon(Icons.Rounded.Info) },
                            onClick = onOpenAbout,
                        )
                    }
                }

                // 宽屏下 bottomBarPadding 为 0，保留 navigationBarsPadding() 避让手势条。
                item { Spacer(Modifier.height(24.dp).navigationBarsPadding()) }
            }
        }
    }
}
