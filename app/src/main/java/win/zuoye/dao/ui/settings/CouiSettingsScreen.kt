package win.zuoye.dao.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.CalendarDays
import com.composables.icons.lucide.CircleArrowDown
import com.composables.icons.lucide.CircleArrowUp
import com.composables.icons.lucide.CircleCheck
import com.composables.icons.lucide.Cloud
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Palette
import com.composables.icons.lucide.PartyPopper
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.RotateCw
import com.composables.icons.lucide.SunMoon
import com.itos.coui.button.Button
import com.itos.coui.button.CouiButtonStyle
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Divider
import com.itos.coui.layout.Group
import com.itos.coui.layout.Item
import com.itos.coui.layout.Scaffold
import com.itos.coui.scroll.rememberCouiOverscrollEffect
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.LargeTopAppBar
import win.zuoye.dao.R
import win.zuoye.dao.data.CalendarViewMode
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.ThemeMode
import win.zuoye.dao.data.UiStyle
import win.zuoye.dao.data.UpdateChannel
import win.zuoye.dao.ui.coui.CouiGroupPosition
import win.zuoye.dao.ui.coui.CouiLeadingIcon
import win.zuoye.dao.ui.coui.CouiMenuItemRow
import win.zuoye.dao.ui.coui.CouiNavigationItemRow
import win.zuoye.dao.ui.coui.CouiSwitchItem
import win.zuoye.dao.ui.coui.CouiTopBarTitle
import win.zuoye.dao.ui.coui.LocalCouiBottomBarPadding
import win.zuoye.dao.ui.coui.couiIconDividerIndent
import win.zuoye.dao.ui.coui.couiItemContentPadding
import win.zuoye.dao.ui.coui.plusBottom
import win.zuoye.dao.ui.theme.ContentMaxWidth
import win.zuoye.dao.update.UpdateDownloadState
import win.zuoye.dao.update.UpdateInfo

@Composable
internal fun CouiSettingsScreen(
    doc: PlanDocument,
    updateInfo: UpdateInfo?,
    download: UpdateDownloadState,
    onInstallDownloaded: (String) -> Unit,
    onOpenAbout: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onUiStyleChange: (UiStyle) -> Unit,
    onWeekStartDayChange: (Int) -> Unit,
    onCalendarViewModeChange: (CalendarViewMode) -> Unit,
    onCheckUpdatesOnLaunchChange: (Boolean) -> Unit,
    onUpdateChannelChange: (UpdateChannel) -> Unit,
) {
    val options = rememberSettingsOptions(doc)
    val colors = CouiPageDefaults.themeColors()
    val listState = rememberLazyListState()
    val scrollBehavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior(listState)
    val density = LocalDensity.current
    val overscrollEffect = rememberCouiOverscrollEffect()
    val bottomBarPadding = LocalCouiBottomBarPadding.current

    val showDownloadGroup = download !is UpdateDownloadState.Idle
    val showUpdateAvailableGroup = updateInfo != null
    val updateSectionTitle = stringResource(R.string.settings_section_update)

    Scaffold(
        modifier =
            Modifier.fillMaxSize()
                .clipToBounds()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = colors.background,
        topBar = {
            LargeTopAppBar(
                title = { CouiTopBarTitle(stringResource(R.string.nav_settings)) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { insets ->
        val contentPadding =
            remember(scrollBehavior.state, insets, density) {
                    scrollBehavior.state.contentPadding(insets, density)
                }
                .plusBottom(bottomBarPadding)
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                modifier =
                    Modifier.widthIn(max = ContentMaxWidth)
                        .fillMaxSize()
                        .align(Alignment.TopCenter)
                        .consumeWindowInsets(insets),
                state = listState,
                contentPadding = contentPadding,
                overscrollEffect = overscrollEffect,
            ) {
                item(key = "appearance") {
                    Group(
                        title = stringResource(R.string.settings_section_appearance),
                        colors = colors,
                    ) {
                        CouiMenuItemRow(
                            title = stringResource(R.string.settings_theme_mode),
                            summary = stringResource(R.string.settings_theme_mode_summary),
                            icon = { CouiLeadingIcon(Lucide.SunMoon) },
                            items = options.themeModeOptions,
                            selectedIndex = options.selectedThemeModeIndex,
                            onSelectedIndexChange = { index ->
                                ThemeMode.entries.getOrNull(index)?.let(onThemeModeChange)
                            },
                            position = CouiGroupPosition.First,
                        )
                        Divider(startIndent = couiIconDividerIndent)
                        if (options.showUiStyle) {
                            CouiMenuItemRow(
                                title = stringResource(R.string.settings_ui_style),
                                summary = stringResource(R.string.settings_ui_style_summary),
                                icon = { CouiLeadingIcon(Lucide.Palette) },
                                items = options.uiStyleOptions,
                                selectedIndex = options.selectedUiStyleIndex,
                                onSelectedIndexChange = { index ->
                                    UiStyle.entries.getOrNull(index)?.let(onUiStyleChange)
                                },
                                position = CouiGroupPosition.Middle,
                            )
                            Divider(startIndent = couiIconDividerIndent)
                        }
                        CouiMenuItemRow(
                            title = stringResource(R.string.settings_week_start),
                            summary = stringResource(R.string.settings_week_start_summary),
                            icon = { CouiLeadingIcon(Lucide.CalendarDays) },
                            items = options.weekdayOptions,
                            selectedIndex = options.selectedWeekStartDay,
                            onSelectedIndexChange = onWeekStartDayChange,
                            position = CouiGroupPosition.Middle,
                        )
                        Divider(startIndent = couiIconDividerIndent)
                        CouiMenuItemRow(
                            title = stringResource(R.string.settings_calendar_view),
                            summary = stringResource(R.string.settings_calendar_view_summary),
                            icon = { CouiLeadingIcon(Lucide.PartyPopper) },
                            items = options.calendarViewOptions,
                            selectedIndex = options.selectedCalendarViewIndex,
                            onSelectedIndexChange = { index ->
                                CalendarViewMode.entries
                                    .getOrNull(index)
                                    ?.let(onCalendarViewModeChange)
                            },
                            position = CouiGroupPosition.Last,
                        )
                    }
                }

                if (showDownloadGroup) {
                    item(key = "update_download") {
                        Group(title = updateSectionTitle, colors = colors) {
                            when (download) {
                                is UpdateDownloadState.Running -> {
                                    val downloadingSummary = download.progressSummary()
                                    Item(
                                        icon = { CouiLeadingIcon(Lucide.CircleArrowDown) },
                                        summary = {
                                            Text(
                                                text = downloadingSummary,
                                                kind = CouiTextKind.ItemSummary,
                                                color = colors.summary,
                                            )
                                        },
                                        contentPadding =
                                            couiItemContentPadding(CouiGroupPosition.Single),
                                    ) {
                                        Text(
                                            text =
                                                stringResource(
                                                    R.string.update_notification_downloading_title,
                                                ),
                                            kind = CouiTextKind.ItemTitle,
                                            color = colors.title,
                                        )
                                    }
                                }
                                is UpdateDownloadState.Succeeded -> {
                                    CouiNavigationItemRow(
                                        title =
                                            stringResource(
                                                R.string.update_notification_complete_title,
                                            ),
                                        summary = stringResource(R.string.update_install_action),
                                        icon = { CouiLeadingIcon(Lucide.CircleCheck) },
                                        onClick = { onInstallDownloaded(download.apkPath) },
                                        position = CouiGroupPosition.Single,
                                    )
                                }
                                UpdateDownloadState.Failed -> {
                                    CouiNavigationItemRow(
                                        title =
                                            stringResource(
                                                R.string.update_notification_failed_title,
                                            ),
                                        summary = stringResource(R.string.update_download_failed),
                                        icon = { CouiLeadingIcon(Lucide.RotateCw) },
                                        onClick = onDownloadUpdate,
                                        position = CouiGroupPosition.Single,
                                    )
                                }
                                UpdateDownloadState.Idle -> {}
                            }
                        }
                    }
                }

                if (showUpdateAvailableGroup) {
                    item(key = "update_available") {
                        Group(
                            title = if (!showDownloadGroup) updateSectionTitle else null,
                            colors = colors,
                        ) {
                            Item(
                                icon = { CouiLeadingIcon(Lucide.CircleArrowUp) },
                                summary = {
                                    Text(
                                        text =
                                            stringResource(
                                                R.string.settings_update_available_summary,
                                                updateInfo.versionName,
                                            ),
                                        kind = CouiTextKind.ItemSummary,
                                        color = colors.summary,
                                    )
                                },
                                trailing = {
                                    Button(
                                        onClick = onDownloadUpdate,
                                        style = CouiButtonStyle.Primary,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_download),
                                            kind = CouiTextKind.Button,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                },
                                contentPadding = couiItemContentPadding(CouiGroupPosition.Single),
                            ) {
                                Text(
                                    text = stringResource(R.string.update_available_title),
                                    kind = CouiTextKind.ItemTitle,
                                    color = colors.title,
                                )
                            }
                        }
                    }
                }

                item(key = "update_preferences") {
                    Group(
                        title =
                            if (!showDownloadGroup && !showUpdateAvailableGroup) {
                                updateSectionTitle
                            } else {
                                null
                            },
                        colors = colors,
                    ) {
                        CouiSwitchItem(
                            title = stringResource(R.string.settings_check_updates),
                            summary = stringResource(R.string.settings_check_updates_summary),
                            icon = { CouiLeadingIcon(Lucide.RefreshCw) },
                            checked = doc.checkUpdatesOnLaunch,
                            onCheckedChange = onCheckUpdatesOnLaunchChange,
                            position = CouiGroupPosition.First,
                        )
                        Divider(startIndent = couiIconDividerIndent)
                        CouiMenuItemRow(
                            title = stringResource(R.string.settings_update_channel),
                            summary = stringResource(R.string.settings_update_channel_summary),
                            icon = { CouiLeadingIcon(Lucide.Cloud) },
                            items = options.updateChannelOptions,
                            selectedIndex = options.selectedUpdateChannelIndex,
                            onSelectedIndexChange = { index ->
                                UpdateChannel.entries.getOrNull(index)?.let(onUpdateChannelChange)
                            },
                            position = CouiGroupPosition.Last,
                        )
                    }
                }

                item(key = "other") {
                    Group(
                        title = stringResource(R.string.settings_section_other),
                        colors = colors,
                    ) {
                        CouiNavigationItemRow(
                            title = stringResource(R.string.settings_about),
                            summary = stringResource(R.string.version_text, options.versionName),
                            icon = { CouiLeadingIcon(Lucide.Info) },
                            onClick = onOpenAbout,
                            position = CouiGroupPosition.Single,
                        )
                    }
                }

                item(key = "bottom_spacer") { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}
