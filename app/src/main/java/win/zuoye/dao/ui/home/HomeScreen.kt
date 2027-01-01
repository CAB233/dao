package win.zuoye.dao.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.collections.immutable.ImmutableList
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import win.zuoye.dao.R
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.Scheme
import win.zuoye.dao.data.UiStyle
import win.zuoye.dao.data.Ymd
import win.zuoye.dao.data.defaultGroup
import win.zuoye.dao.domain.Roster
import win.zuoye.dao.ui.ShiftPalette
import win.zuoye.dao.ui.StatusCardPalette
import win.zuoye.dao.ui.components.CornerFab
import win.zuoye.dao.ui.components.localizedTimeRangeText
import win.zuoye.dao.ui.scheme.DefaultGroupDialog
import win.zuoye.dao.ui.theme.BindMainBarAction
import win.zuoye.dao.ui.theme.LocalMainBottomBarHostsTrailingAction
import win.zuoye.dao.ui.theme.LocalMainBottomBarPadding
import win.zuoye.dao.ui.theme.LocalMainBottomBarTrailingActions
import win.zuoye.dao.ui.theme.LocalMainTopBarTitleAlpha
import win.zuoye.dao.ui.theme.LocalMainWideScreen
import win.zuoye.dao.ui.theme.LocalTopAppBarCenterObstructionStart
import win.zuoye.dao.ui.theme.LocalTopBarStartInset
import win.zuoye.dao.ui.theme.LocalUiStyle
import win.zuoye.dao.ui.theme.MiuixSymbolIcon
import win.zuoye.dao.ui.theme.SummaryPaneMaxWidth
import win.zuoye.dao.ui.theme.TwoPaneBreakpoint
import win.zuoye.dao.ui.theme.optionalLayerBackdrop
import win.zuoye.dao.ui.theme.plusBottom
import win.zuoye.dao.ui.theme.rememberOverscrollTopBarSync
import win.zuoye.dao.ui.theme.rememberPageLayerBackdrop
import win.zuoye.dao.ui.theme.topBarStartInset

@Composable
fun HomeScreen(
    doc: PlanDocument,
    onSharePlan: () -> Unit,
    onOpenPlan: () -> Unit,
    onDefaultGroupChange: (Long, Long) -> Unit,
) {
    if (LocalUiStyle.current == UiStyle.COUI) {
        CouiHomeScreen(
            doc = doc,
            onSharePlan = onSharePlan,
            onOpenPlan = onOpenPlan,
            onDefaultGroupChange = onDefaultGroupChange,
        )
        return
    }
    val state = rememberHomeCalendarState(doc)
    val scrollBehavior = MiuixScrollBehavior()
    val onOverscroll = rememberOverscrollTopBarSync(scrollBehavior)
    val isAtTop by remember {
        derivedStateOf { state.scrollState.value == 0 && state.summaryScrollState.value == 0 }
    }
    val localBackdrop = rememberPageLayerBackdrop()
    val isWide = LocalMainWideScreen.current
    val titleAlpha = LocalMainTopBarTitleAlpha.current
    val topBarStartInset = LocalTopBarStartInset.current
    val bottomBarPadding = LocalMainBottomBarPadding.current
    val bottomBarHostsTrailingAction = LocalMainBottomBarHostsTrailingAction.current

    BindMainBarAction(
        action = LocalMainBottomBarTrailingActions.current?.homeToday,
        visible = state.showTodayAction,
        onClick = state.onTodayClick,
    )

    Scaffold(
        popupHost = {},
        topBar = {
            GlassTopAppBar(
                title = stringResource(R.string.app_name),
                largeTitle = stringResource(R.string.app_name),
                expandable = !isWide,
                isContentScrolled = !isAtTop,
                progressiveBlur = localBackdrop != null,
                backdrop = localBackdrop,
                scrollBehavior = scrollBehavior,
                titleAlpha = titleAlpha,
                centerObstructionStart = LocalTopAppBarCenterObstructionStart.current,
                contentModifier = Modifier.topBarStartInset(topBarStartInset),
                actions = {
                    GlassIconButton(onClick = onSharePlan) {
                        MiuixSymbolIcon(
                            symbol = MiuixIcons.Symbol.Share,
                            contentDescription = stringResource(R.string.share_plan_description),
                            modifier = Modifier.size(28.dp),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            if (!bottomBarHostsTrailingAction) {
                CornerFab(
                    visible = state.showTodayAction && isAtTop,
                    backdrop = localBackdrop,
                    extraBottomPadding = bottomBarPadding,
                    onClick = state.onTodayClick,
                ) {
                    Text(
                        stringResource(R.string.today_short),
                        style = MiuixTheme.textStyles.title3,
                        color = MiuixTheme.colorScheme.onPrimary,
                        maxLines = 1,
                    )
                }
            }
        },
    ) { padding ->
        val contentPadding = padding.plusBottom(bottomBarPadding)
        val layoutDirection = LocalLayoutDirection.current
        BoxWithConstraints(
            Modifier.fillMaxSize()
                .optionalLayerBackdrop(localBackdrop)
                .consumeWindowInsets(padding),
        ) {
            val calendarPane: @Composable (Modifier) -> Unit = { modifier ->
                HomeCalendarPane(
                    doc = doc,
                    state = state,
                    onOpenPlan = onOpenPlan,
                    onDefaultGroupChange = onDefaultGroupChange,
                    modifier = modifier,
                )
            }
            val summaryPane: @Composable (Modifier) -> Unit = { modifier ->
                HomeSummaryPane(
                    doc = doc,
                    roster = state.roster,
                    today = state.today,
                    date = state.scheduleDate,
                    weekdays = state.strings.weekdays,
                    showHolidays = state.showHolidays,
                    modifier = modifier,
                )
            }
            if (maxWidth >= TwoPaneBreakpoint) {
                Row(
                    Modifier.fillMaxSize()
                        .topBarStartInset(topBarStartInset)
                        .padding(
                            start = contentPadding.calculateStartPadding(layoutDirection) + 8.dp,
                            end = contentPadding.calculateEndPadding(layoutDirection) + 8.dp,
                        ),
                ) {
                    calendarPane(
                        Modifier.weight(1.45f)
                            .overScrollVertical(onOffsetChanged = onOverscroll)
                            .scrollEndHaptic()
                            .nestedScroll(scrollBehavior.nestedScrollConnection)
                            .verticalScroll(state.scrollState, overscrollEffect = null)
                            .padding(
                                top = contentPadding.calculateTopPadding(),
                                bottom = contentPadding.calculateBottomPadding(),
                            ),
                    )
                    summaryPane(
                        Modifier.weight(1f)
                            .widthIn(max = SummaryPaneMaxWidth)
                            .overScrollVertical(onOffsetChanged = onOverscroll)
                            .scrollEndHaptic()
                            .nestedScroll(scrollBehavior.nestedScrollConnection)
                            .verticalScroll(state.summaryScrollState, overscrollEffect = null)
                            .padding(
                                top = contentPadding.calculateTopPadding(),
                                bottom = contentPadding.calculateBottomPadding(),
                            ),
                    )
                }
            } else {
                Column(
                    Modifier.fillMaxSize()
                        .topBarStartInset(topBarStartInset)
                        .overScrollVertical(onOffsetChanged = onOverscroll)
                        .scrollEndHaptic()
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .verticalScroll(state.scrollState, overscrollEffect = null)
                        .padding(contentPadding),
                ) {
                    calendarPane(Modifier)
                    summaryPane(Modifier)
                }
            }
        }
    }
}

@Composable
private fun HomeCalendarPane(
    doc: PlanDocument,
    state: HomeCalendarState,
    onOpenPlan: () -> Unit,
    onDefaultGroupChange: (Long, Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MiuixTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    // MiuixTheme 会保留同一个 Colors 实例并更新内部字段，不能只用对象身份作为缓存键。
    val gridColors =
        remember(
            colorScheme.onSurface,
            colorScheme.primary,
            colorScheme.onPrimary,
            colorScheme.onSurfaceVariantSummary,
            isDark,
        ) {
            GridColors(
                onSurface = colorScheme.onSurface,
                primary = colorScheme.primary,
                onPrimary = colorScheme.onPrimary,
                onSurfaceVariantSummary = colorScheme.onSurfaceVariantSummary,
                isDark = isDark,
            )
        }

    Column(modifier) {
        RosterStatusCard(
            doc = doc,
            roster = state.roster,
            today = state.today,
            onClick = onOpenPlan,
            onDefaultGroupChange = onDefaultGroupChange,
        )
        Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp)) {
                Text(
                    text = monthTitle(state.viewYear, state.viewMonth, state.today.year),
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.Bold,
                    modifier =
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                )
                MonthPager(
                    pagerState = state.pagerState,
                    roster = state.roster,
                    measurer = state.textMeasurer,
                    today = state.today,
                    weekStartDay = state.weekStartDay,
                    strings = state.strings,
                    showHolidays = state.showHolidays,
                    showLunar = state.showLunar,
                    selected = state.selectedDate,
                    onDayClick = state.onDayClick,
                    colors = gridColors,
                    baseTextStyle = MiuixTheme.textStyles.main,
                    weekdayTextStyle = MiuixTheme.textStyles.footnote1,
                ) { slot, reserveShiftSlot, cellText, cellMeasurer, isActive, onClick, cellModifier
                    ->
                    CalendarCell(
                        slot = slot,
                        reserveShiftSlot = reserveShiftSlot,
                        text = cellText,
                        measurer = cellMeasurer,
                        isActive = isActive,
                        onClick = onClick,
                        modifier = cellModifier,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeSummaryPane(
    doc: PlanDocument,
    roster: Roster,
    today: Ymd,
    date: Ymd,
    weekdays: ImmutableList<String>,
    showHolidays: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        GroupsScheduleCard(
            doc = doc,
            roster = roster,
            today = today,
            date = date,
            weekdays = weekdays,
            showHolidays = showHolidays,
        )
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun GroupsScheduleCard(
    doc: PlanDocument,
    roster: Roster,
    today: Ymd,
    date: Ymd,
    weekdays: ImmutableList<String>,
    showHolidays: Boolean,
) {
    val meta = rememberScheduleCardMeta(doc, date, showHolidays)
    Card(
        modifier =
            Modifier.fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(top = 12.dp, bottom = 12.dp),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = scheduleCardTitle(date = date, today = today, weekdays = weekdays),
                style = MiuixTheme.textStyles.main,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(12.dp))
            meta.holiday?.let {
                Text(
                    holidaySubtitle(it),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(12.dp))
            }
            GroupScheduleRows(doc = doc, roster = roster, epochDay = date.epochDay)
            if (meta.isOverride) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.shift_override),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun GroupScheduleRows(
    doc: PlanDocument,
    roster: Roster,
    epochDay: Long,
) {
    val scheme = doc.activeScheme()
    val groups = scheme?.groups.orEmpty()
    if (groups.isEmpty()) {
        Text(
            stringResource(if (scheme == null) R.string.no_plan else R.string.no_group),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        return
    }

    groups.forEachIndexed { index, group ->
        if (index > 0) Spacer(Modifier.height(12.dp))
        val template = roster.templateFor(epochDay, group.anchorEpochDay)
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(10.dp)
                    .squircleBackground(
                        color =
                            template?.let { ShiftPalette.color(it.colorArgb) }
                                ?: MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        cornerRadius = 5.dp,
                    ),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                group.name,
                modifier = Modifier.weight(1f),
                style = MiuixTheme.textStyles.body1,
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    template?.name ?: stringResource(R.string.no_schedule),
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.Medium,
                )
                Text(
                    text =
                        template?.localizedTimeRangeText()
                            ?: stringResource(R.string.unassigned_shift),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

/** 当前倒班状态卡片；点击快速选择默认班组，未配置方案或班组时跳转配置。 */
@Composable
private fun RosterStatusCard(
    doc: PlanDocument,
    roster: Roster,
    today: Ymd,
    onClick: () -> Unit,
    onDefaultGroupChange: (Long, Long) -> Unit,
) {
    val currentMinute = rememberCurrentMinute()
    val activeScheme = doc.activeScheme()
    var showDefaultGroupDialog by remember(activeScheme?.id) { mutableStateOf(false) }
    // 保留打开时的方案，供弹窗关闭动画继续显示，并固定本次选择对应的方案 id。
    var shownScheme by remember { mutableStateOf<Scheme?>(null) }
    // 排班推导只依赖方案与日期，避免每分钟刷新时重算
    val (todayShift, previousShift) =
        remember(roster, today) {
            roster.resolve(today.epochDay) to roster.resolve(today.epochDay - 1)
        }
    val status = resolveRosterStatus(todayShift, previousShift, currentMinute)
    val currentGroupName = activeScheme?.defaultGroup()?.name
    val cycleDay = roster.cycleDay(today.epochDay)
    val hasActiveScheme = activeScheme != null
    val isDarkCard = MiuixTheme.colorScheme.background.luminance() < 0.5f
    val tone = StatusCardPalette.tone(active = hasActiveScheme, dark = isDarkCard)
    Card(
        modifier =
            Modifier.fillMaxWidth().padding(start = 12.dp, top = 4.dp, end = 12.dp, bottom = 12.dp),
        colors = CardDefaults.defaultColors(color = tone.background),
        pressFeedbackType = PressFeedbackType.Tilt,
        showIndication = true,
        holdDownState = showDefaultGroupDialog,
        onClick = {
            if (activeScheme?.groups?.isNotEmpty() == true) {
                shownScheme = activeScheme
                showDefaultGroupDialog = true
            } else {
                onClick()
            }
        },
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier.matchParentSize().offset(x = 52.dp, y = 32.dp),
                contentAlignment = Alignment.BottomEnd,
            ) {
                Icon(
                    imageVector =
                        if (hasActiveScheme) {
                            Icons.Rounded.CheckCircleOutline
                        } else {
                            Icons.Rounded.ErrorOutline
                        },
                    contentDescription = null,
                    modifier = Modifier.size(170.dp),
                    tint = tone.icon,
                )
            }

            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(
                    text =
                        stringResource(
                            when {
                                !hasActiveScheme -> R.string.status_no_config
                                status == RosterStatus.ON_SHIFT -> R.string.on_shift
                                status == RosterStatus.RESTING -> R.string.on_rest
                                else -> R.string.off_work
                            },
                        ),
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text =
                        cycleDay?.let {
                            stringResource(R.string.cycle_progress, it, roster.cycleLength)
                        } ?: stringResource(R.string.status_no_config_hint),
                    style = MiuixTheme.textStyles.body2,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = currentGroupName ?: stringResource(R.string.no_group),
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }

    shownScheme?.let { scheme ->
        DefaultGroupDialog(
            groups = scheme.groups,
            currentId = scheme.defaultGroupId,
            show = showDefaultGroupDialog,
            onSelect = { groupId ->
                onDefaultGroupChange(scheme.id, groupId)
                showDefaultGroupDialog = false
            },
            onDismiss = { showDefaultGroupDialog = false },
        )
    }
}

@Composable
private fun CalendarCell(
    slot: DaySlot,
    reserveShiftSlot: Boolean,
    text: CellTextStyles,
    measurer: TextMeasurer,
    isActive: Boolean,
    onClick: (Ymd) -> Unit,
    modifier: Modifier = Modifier,
) {
    val measured = rememberMeasuredCellText(slot, reserveShiftSlot, text, measurer, isActive)

    Box(
        modifier
            .padding(CALENDAR_CELL_PADDING)
            .aspectRatio(CELL_ASPECT_RATIO)
            .squircleClip(CELL_RADIUS)
            .drawMeasuredCellText(measured, measurer)
            .clickable(onClick = { onClick(slot.date) }),
        contentAlignment = Alignment.Center,
    ) {
        // 法定节假日角标：颜色预乘淡化系数，避免离屏 alpha 图层
        slot.holiday?.let { holiday ->
            val badge = rememberHolidayBadgeColors(holiday.isMakeupWorkday, slot.fade)
            Box(
                Modifier.align(Alignment.TopEnd)
                    .padding(2.dp)
                    .squircleBackground(color = badge.background, cornerRadius = 3.dp)
                    .padding(horizontal = 2.5.dp, vertical = 0.5.dp),
            ) {
                Text(
                    stringResource(
                        if (holiday.isMakeupWorkday) R.string.holiday_work_badge
                        else R.string.holiday_rest_badge,
                    ),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = badge.content,
                    maxLines = 1,
                )
            }
        }
    }
}
