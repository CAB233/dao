package win.zuoye.dao.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
import win.zuoye.dao.data.LegalHolidays
import win.zuoye.dao.data.LunarStrings
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.Scheme
import win.zuoye.dao.data.ShiftTemplate
import win.zuoye.dao.data.UiStyle
import win.zuoye.dao.data.Ymd
import win.zuoye.dao.data.defaultGroup
import win.zuoye.dao.data.holidayNameRes
import win.zuoye.dao.data.lunarDate
import win.zuoye.dao.data.lunarLabel
import win.zuoye.dao.data.stringRes
import win.zuoye.dao.domain.ResolvedShift
import win.zuoye.dao.domain.Roster
import win.zuoye.dao.ui.HolidayPalette
import win.zuoye.dao.ui.ShiftPalette
import win.zuoye.dao.ui.StatusCardPalette
import win.zuoye.dao.ui.components.CornerFab
import win.zuoye.dao.ui.components.localizedTimeRangeText
import win.zuoye.dao.ui.faded
import win.zuoye.dao.ui.scheme.DefaultGroupDialog
import win.zuoye.dao.ui.shiftPillBackgroundColor
import win.zuoye.dao.ui.shiftPillTextColor
import win.zuoye.dao.ui.theme.LocalMainBottomBarHostsTrailingAction
import win.zuoye.dao.ui.theme.LocalMainBottomBarPadding
import win.zuoye.dao.ui.theme.LocalMainBottomBarTrailingActions
import win.zuoye.dao.ui.theme.LocalTopAppBarCenterObstructionStart
import win.zuoye.dao.ui.theme.LocalTopBarStartInset
import win.zuoye.dao.ui.theme.LocalUiStyle
import win.zuoye.dao.ui.theme.MiuixSymbolIcon
import win.zuoye.dao.ui.theme.optionalLayerBackdrop
import win.zuoye.dao.ui.theme.rememberPageLayerBackdrop

/** 可浏览的月份范围：2000-01 .. 2100-12 */
internal const val BASE_YEAR = 2000
internal const val MONTH_COUNT = 101 * 12
internal const val OUT_OF_MONTH_FADE = 0.35f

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
    val today = rememberToday()
    val initialPage = (today.year - BASE_YEAR) * 12 + today.month - 1
    val pagerState = rememberPagerState(initialPage = initialPage, pageCount = { MONTH_COUNT })
    val coroutineScope = rememberCoroutineScope()
    var selectedDate by remember { mutableStateOf<Ymd?>(null) }
    val scheduleDate = selectedDate ?: today
    val onDayClick =
        remember(today) { { date: Ymd -> selectedDate = date.takeUnless { it == today } } }

    val settledIndex = pagerState.settledPage
    val viewYear = BASE_YEAR + settledIndex / 12
    val viewMonth = settledIndex % 12 + 1
    val isCurrentMonth = viewYear == today.year && viewMonth == today.month
    val showHolidays = doc.calendarViewMode.showHolidays
    val showLunar = doc.calendarViewMode.showLunar
    val calendarStrings = rememberCalendarStrings()
    val weekStartDay = doc.weekStartDay.coerceIn(0, calendarStrings.weekdays.lastIndex)

    val roster = remember(doc) { Roster.of(doc) }
    val textMeasurer = rememberTextMeasurer(cacheSize = 512)
    val scrollBehavior = MiuixScrollBehavior()
    val scrollState = rememberScrollState()
    val summaryScrollState = rememberScrollState()
    val isAtTop by remember {
        derivedStateOf { scrollState.value == 0 && summaryScrollState.value == 0 }
    }
    val localBackdrop = rememberPageLayerBackdrop()
    val topBarStartInset = LocalTopBarStartInset.current
    val bottomBarPadding = LocalMainBottomBarPadding.current
    val showTodayAction = !isCurrentMonth || scheduleDate != today
    val onTodayClick =
        remember(coroutineScope, pagerState, initialPage) {
            {
                selectedDate = null
                coroutineScope.launch { pagerState.animateScrollToPage(initialPage) }
                Unit
            }
        }
    val homeTodayAction = LocalMainBottomBarTrailingActions.current?.homeToday
    val bottomBarHostsTrailingAction = LocalMainBottomBarHostsTrailingAction.current

    LaunchedEffect(homeTodayAction, showTodayAction, onTodayClick) {
        homeTodayAction?.let { controller ->
            controller.visible = showTodayAction
            controller.onClick = onTodayClick
        }
    }
    DisposableEffect(homeTodayAction) {
        onDispose {
            homeTodayAction?.let { controller ->
                controller.visible = false
                controller.onClick = {}
            }
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        popupHost = {},
        topBar = {
            GlassTopAppBar(
                title = stringResource(R.string.app_name),
                largeTitle = stringResource(R.string.app_name),
                progressiveBlur = true,
                backdrop = localBackdrop,
                scrollBehavior = scrollBehavior,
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
                    visible = showTodayAction && isAtTop,
                    backdrop = localBackdrop,
                    extraBottomPadding = bottomBarPadding,
                    onClick = onTodayClick,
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
        // 底部空间由外层底栏占据，这里不再重复算导航栏内边距
        contentWindowInsets =
            WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        val startPadding = padding.calculateStartPadding(layoutDirection)
        val endPadding = padding.calculateEndPadding(layoutDirection)
        val topPadding = padding.calculateTopPadding()
        val bottomPadding = padding.calculateBottomPadding() + bottomBarPadding
        BoxWithConstraints(
            Modifier.fillMaxSize()
                .optionalLayerBackdrop(localBackdrop)
                .consumeWindowInsets(padding),
        ) {
            val calendarPane: @Composable (Modifier) -> Unit = { modifier ->
                HomeCalendarPane(
                    doc = doc,
                    today = today,
                    onOpenPlan = onOpenPlan,
                    onDefaultGroupChange = onDefaultGroupChange,
                    viewYear = viewYear,
                    viewMonth = viewMonth,
                    pagerState = pagerState,
                    roster = roster,
                    textMeasurer = textMeasurer,
                    weekStartDay = weekStartDay,
                    strings = calendarStrings,
                    showHolidays = showHolidays,
                    showLunar = showLunar,
                    selectedDate = selectedDate,
                    onDayClick = onDayClick,
                    modifier = modifier,
                )
            }
            val summaryPane: @Composable (Modifier) -> Unit = { modifier ->
                HomeSummaryPane(
                    doc = doc,
                    roster = roster,
                    today = today,
                    date = scheduleDate,
                    weekdays = calendarStrings.weekdays,
                    showHolidays = showHolidays,
                    modifier = modifier,
                )
            }
            if (maxWidth >= 720.dp) {
                Row(
                    Modifier.fillMaxSize()
                        .topBarStartInset(topBarStartInset)
                        .padding(start = startPadding + 8.dp, end = endPadding + 8.dp),
                ) {
                    calendarPane(
                        Modifier.weight(1.45f)
                            .overScrollVertical()
                            .scrollEndHaptic()
                            .verticalScroll(scrollState, overscrollEffect = null)
                            .padding(top = topPadding, bottom = bottomPadding),
                    )
                    summaryPane(
                        Modifier.weight(1f)
                            .widthIn(max = 420.dp)
                            .overScrollVertical()
                            .scrollEndHaptic()
                            .verticalScroll(summaryScrollState, overscrollEffect = null)
                            .padding(top = topPadding, bottom = bottomPadding),
                    )
                }
            } else {
                Column(
                    Modifier.fillMaxSize()
                        .topBarStartInset(topBarStartInset)
                        .overScrollVertical()
                        .scrollEndHaptic()
                        .verticalScroll(scrollState, overscrollEffect = null)
                        .padding(
                            start = startPadding,
                            top = topPadding,
                            end = endPadding,
                            bottom = bottomPadding,
                        ),
                ) {
                    calendarPane(Modifier)
                    summaryPane(Modifier)
                }
            }
        }
    }
}

private fun Modifier.topBarStartInset(startInset: () -> Dp): Modifier =
    layout { measurable, constraints ->
        val insetPx = startInset().roundToPx().coerceAtLeast(0)
        val innerMaxWidth =
            if (constraints.hasBoundedWidth) {
                (constraints.maxWidth - insetPx).coerceAtLeast(0)
            } else {
                constraints.maxWidth
            }
        val innerMinWidth =
            if (constraints.hasBoundedWidth) {
                (constraints.minWidth - insetPx).coerceAtMost(innerMaxWidth).coerceAtLeast(0)
            } else {
                constraints.minWidth
            }
        val placeable =
            measurable.measure(constraints.copy(minWidth = innerMinWidth, maxWidth = innerMaxWidth))
        val layoutWidth =
            if (constraints.hasBoundedWidth) {
                (placeable.width + insetPx).coerceIn(constraints.minWidth, constraints.maxWidth)
            } else {
                placeable.width + insetPx
            }
        layout(width = layoutWidth, height = placeable.height) {
            placeable.placeRelative(insetPx, 0)
        }
    }

@Composable
private fun HomeCalendarPane(
    doc: PlanDocument,
    today: Ymd,
    onOpenPlan: () -> Unit,
    onDefaultGroupChange: (Long, Long) -> Unit,
    viewYear: Int,
    viewMonth: Int,
    pagerState: PagerState,
    roster: Roster,
    textMeasurer: TextMeasurer,
    weekStartDay: Int,
    strings: CalendarStrings,
    showHolidays: Boolean,
    showLunar: Boolean,
    selectedDate: Ymd?,
    onDayClick: (Ymd) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        RosterStatusCard(
            doc = doc,
            roster = roster,
            today = today,
            onClick = onOpenPlan,
            onDefaultGroupChange = onDefaultGroupChange,
        )
        Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp)) {
                Text(
                    text =
                        if (viewYear == today.year) {
                            stringResource(R.string.month_title, viewMonth)
                        } else {
                            stringResource(R.string.month_title_year, viewYear, viewMonth)
                        },
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.Bold,
                    modifier =
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                )
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val page = pagerState.currentPage
                    val year = BASE_YEAR + page / 12
                    val month = page % 12 + 1
                    val pagerHeight =
                        monthPagerHeight(
                            maxWidth = maxWidth,
                            year = year,
                            month = month,
                            weekStartDay = weekStartDay,
                            horizontalInset = CALENDAR_CARD_GRID_PADDING * 2,
                        )
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxWidth().height(pagerHeight),
                        beyondViewportPageCount = 1,
                    ) { pageIndex ->
                        MiuixMonthGrid(
                            roster = roster,
                            measurer = textMeasurer,
                            year = BASE_YEAR + pageIndex / 12,
                            month = pageIndex % 12 + 1,
                            today = today,
                            weekStartDay = weekStartDay,
                            strings = strings,
                            showHolidays = showHolidays,
                            showLunar = showLunar,
                            selected = selectedDate,
                            onDayClick = onDayClick,
                        )
                    }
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
    val holiday =
        remember(date, showHolidays) { LegalHolidays.of(date.epochDay).takeIf { showHolidays } }
    val isOverride =
        remember(date, doc.overrides, doc.templates) {
            doc.overrides[date.epochDay.toString()]?.let(doc::templateById) != null
        }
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
            holiday?.let {
                Text(
                    holidaySubtitle(it),
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Spacer(Modifier.height(12.dp))
            }
            GroupScheduleRows(doc = doc, roster = roster, epochDay = date.epochDay)
            if (isOverride) {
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
internal fun rememberToday(): Ymd {
    var today by remember { mutableStateOf(Ymd.today()) }
    LaunchedEffect(Unit) {
        while (true) {
            val current = Ymd.today()
            if (current != today) today = current
            val now = System.currentTimeMillis()
            delay(60_000L - now % 60_000L + 50L)
        }
    }
    return today
}

@Composable
internal fun rememberCurrentMinute(): Int {
    var currentMinute by remember { mutableIntStateOf(currentMinuteOfDay()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentMinute = currentMinuteOfDay()
            val now = System.currentTimeMillis()
            delay(60_000L - now % 60_000L + 50L)
        }
    }
    return currentMinute
}

@Composable
internal fun rememberCalendarStrings(): CalendarStrings {
    val resources = LocalResources.current
    return remember(resources) {
        CalendarStrings(
            weekdays = resources.getStringArray(R.array.weekday_short).toImmutableList(),
            lunar =
                LunarStrings(
                    months = resources.getStringArray(R.array.lunar_month_names).toList(),
                    days = resources.getStringArray(R.array.lunar_day_names).toList(),
                    leap = resources.getString(R.string.lunar_leap),
                    format = resources.getString(R.string.lunar_date, "%1\$s", "%2\$s", "%3\$s"),
                ),
            holidayNames =
                HOLIDAY_NAME_IDS.associateWith { resources.getString(it) }.toImmutableMap(),
        )
    }
}

@Composable
internal fun scheduleCardTitle(
    date: Ymd,
    today: Ymd,
    weekdays: ImmutableList<String>,
): String =
    if (date == today) {
        stringResource(R.string.today_schedule)
    } else {
        stringResource(
            R.string.date_schedule,
            date.year,
            date.month,
            date.day,
            weekdays[date.weekdayIndex],
        )
    }

@Composable
internal fun holidaySubtitle(holiday: LegalHolidays.HolidayDay): String =
    stringResource(
        if (holiday.isMakeupWorkday) R.string.makeup_workday else R.string.legal_holiday,
        stringResource(holiday.name.stringRes()),
    )

internal fun currentMinuteOfDay(): Int =
    Calendar.getInstance().run { get(Calendar.HOUR_OF_DAY) * 60 + get(Calendar.MINUTE) }

internal enum class RosterStatus {
    ON_SHIFT,
    RESTING,
    OFF_WORK,
}

internal fun resolveRosterStatus(
    todayShift: ResolvedShift?,
    previousShift: ResolvedShift?,
    currentMinute: Int,
): RosterStatus {
    val isWorking =
        todayShift?.template?.let { template ->
            !template.isRest &&
                if (template.crossesMidnight()) {
                    currentMinute >= template.startMinute
                } else {
                    currentMinute in template.startMinute until template.endMinute
                }
        } == true ||
            previousShift?.template?.let { template ->
                !template.isRest && template.crossesMidnight() && currentMinute < template.endMinute
            } == true
    return when {
        isWorking -> RosterStatus.ON_SHIFT
        todayShift?.template?.isRest == true -> RosterStatus.RESTING
        else -> RosterStatus.OFF_WORK
    }
}

@Composable
private fun MiuixMonthGrid(
    roster: Roster,
    measurer: TextMeasurer,
    year: Int,
    month: Int,
    today: Ymd,
    weekStartDay: Int,
    strings: CalendarStrings,
    showHolidays: Boolean,
    showLunar: Boolean,
    selected: Ymd?,
    onDayClick: (Ymd) -> Unit,
) {
    val colorScheme = MiuixTheme.colorScheme
    val isDark = colorScheme.background.luminance() < 0.5f
    // MiuixTheme 会保留同一个 Colors 实例并更新内部字段，不能只用对象身份作为缓存键。
    val colors =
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
    MonthGrid(
        roster = roster,
        measurer = measurer,
        year = year,
        month = month,
        today = today,
        weekStartDay = weekStartDay,
        strings = strings,
        showHolidays = showHolidays,
        showLunar = showLunar,
        selected = selected,
        onDayClick = onDayClick,
        colors = colors,
        baseTextStyle = MiuixTheme.textStyles.main,
        weekdayTextStyle = MiuixTheme.textStyles.footnote1,
        modifier = Modifier.padding(horizontal = CALENDAR_CARD_GRID_PADDING),
    ) { slot, cellText, cellMeasurer, isActive, onClick, cellModifier ->
        CalendarCell(
            slot = slot,
            text = cellText,
            measurer = cellMeasurer,
            isActive = isActive,
            onClick = onClick,
            modifier = cellModifier,
        )
    }
}

@Composable
internal fun MonthGrid(
    roster: Roster,
    measurer: TextMeasurer,
    year: Int,
    month: Int,
    today: Ymd,
    weekStartDay: Int,
    strings: CalendarStrings,
    showHolidays: Boolean,
    showLunar: Boolean,
    selected: Ymd?,
    onDayClick: (Ymd) -> Unit,
    colors: GridColors,
    baseTextStyle: TextStyle,
    weekdayTextStyle: TextStyle,
    modifier: Modifier = Modifier,
    cellContent:
        @Composable
        (
            slot: DaySlot,
            text: CellTextStyles,
            measurer: TextMeasurer,
            isActive: Boolean,
            onClick: (Ymd) -> Unit,
            modifier: Modifier,
        ) -> Unit,
) {
    val weekdays = strings.weekdays
    val slots =
        remember(roster, year, month, today, weekStartDay, strings, showHolidays, showLunar) {
            buildMonthSlots(
                roster = roster,
                year = year,
                month = month,
                today = today,
                weekStartDay = weekStartDay,
                strings = strings,
                showHolidays = showHolidays,
                showLunar = showLunar,
            )
        }
    val cellText = remember(colors, baseTextStyle) { CellTextStyles(colors, baseTextStyle) }
    val resolvedWeekdayStyle =
        remember(weekdayTextStyle, colors.onSurfaceVariantSummary) {
            weekdayTextStyle.merge(
                color = colors.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )
        }

    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(7) { column ->
                BasicText(
                    text = weekdays[(weekStartDay + column) % weekdays.size],
                    modifier = Modifier.weight(1f),
                    style = resolvedWeekdayStyle,
                    maxLines = 1,
                )
            }
        }
        repeat(slots.size / 7) { row ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { col ->
                    val slot = slots[row * 7 + col]
                    val isActive = selected == slot.date || (selected == null && slot.isToday)
                    cellContent(
                        slot,
                        cellText,
                        measurer,
                        isActive,
                        onDayClick,
                        Modifier.weight(1f),
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
    }
}

@Immutable
internal class DaySlot(
    val date: Ymd,
    val template: ShiftTemplate?,
    val isToday: Boolean,
    /** 非当月补位日整体弱化，但今天保持着重 */
    val fade: Float,
    val holiday: LegalHolidays.HolidayDay?,
    val subLabel: String?,
    /** 同月存在任意班次时为未排班格子预留胶囊高度，保持整行日期数字水平对齐 */
    val reserveShiftSlot: Boolean,
)

/** 日历配色，一屏读一次主题，避免 42 个格子各读一次 CompositionLocal */
@Immutable
internal class GridColors(
    val onSurface: Color,
    val primary: Color,
    val onPrimary: Color,
    val onSurfaceVariantSummary: Color,
    val isDark: Boolean,
)

@Immutable
internal class CellTextStyles(colors: GridColors, base: TextStyle) {
    val onSurface = colors.onSurface
    val primary = colors.primary
    val onPrimary = colors.onPrimary
    val isDark = colors.isDark
    val day = base.merge(fontSize = 16.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
    val dayActive =
        base.merge(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.onPrimary)
    val dayTodayInactive =
        base.merge(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.primary)
    val dayFaded =
        base.merge(
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = colors.onSurface.faded(OUT_OF_MONTH_FADE),
        )
    val subLabel = base.merge(fontSize = 9.sp, color = colors.onSurfaceVariantSummary)
    val subLabelFaded =
        base.merge(
            fontSize = 9.sp,
            color = colors.onSurfaceVariantSummary.faded(OUT_OF_MONTH_FADE),
        )
    val name = base.merge(fontSize = 10.sp, fontWeight = FontWeight.Medium)
}

internal val CELL_RADIUS = 8.dp
internal const val CELL_ASPECT_RATIO = 0.75f
internal val CALENDAR_CARD_GRID_PADDING = 6.dp
private val TODAY_BADGE_MIN_DIAMETER = 23.dp
private val SHIFT_PILL_RADIUS = 5.5.dp
private val SHIFT_PILL_MARGIN_H = 3.5.dp
private val SHIFT_PILL_TEXT_PAD_H = 3.dp
private const val TODAY_BADGE_INACTIVE_ALPHA_LIGHT = 0.14f
private const val TODAY_BADGE_INACTIVE_ALPHA_DARK = 0.22f

internal fun monthRowCount(year: Int, month: Int, weekStartDay: Int): Int {
    val firstOffset = Math.floorMod(Ymd(year, month, 1).weekdayIndex - weekStartDay, 7)
    return (firstOffset + Ymd.daysInMonth(year, month) + 6) / 7
}

internal fun monthPagerHeight(
    maxWidth: Dp,
    year: Int,
    month: Int,
    weekStartDay: Int,
    horizontalInset: Dp = 24.dp,
): Dp {
    val rowCount = monthRowCount(year, month, weekStartDay)
    val cellWidth = ((maxWidth - horizontalInset) / 7f).coerceAtLeast(0.dp)
    val cellHeight = ((cellWidth - 3.dp) / CELL_ASPECT_RATIO) + 3.dp
    return 24.dp + cellHeight * rowCount + 3.dp
}

internal fun buildMonthSlots(
    roster: Roster,
    year: Int,
    month: Int,
    today: Ymd,
    weekStartDay: Int,
    strings: CalendarStrings,
    showHolidays: Boolean,
    showLunar: Boolean,
): ImmutableList<DaySlot> {
    val daysInMonth = Ymd.daysInMonth(year, month)
    val firstOffset = Math.floorMod(Ymd(year, month, 1).weekdayIndex - weekStartDay, 7)
    // 只生成覆盖当前月的最少完整周数，月历高度随月份需要的周数动态变化。
    val cellCount = monthRowCount(year, month, weekStartDay) * 7
    val slots = ArrayList<DaySlot>(cellCount)
    for (index in 0 until cellCount) {
        val y: Int
        val m: Int
        val day: Int
        val inMonth = index >= firstOffset && index - firstOffset < daysInMonth
        when {
            inMonth -> {
                y = year
                m = month
                day = index - firstOffset + 1
            }
            // 前月尾部（index - firstOffset + 1 ≤ 0）
            index < firstOffset -> {
                m = if (month == 1) 12 else month - 1
                y = if (month == 1) year - 1 else year
                day = Ymd.daysInMonth(y, m) + (index - firstOffset + 1)
            }
            // 后月头部
            else -> {
                m = if (month == 12) 1 else month + 1
                y = if (month == 12) year + 1 else year
                day = index - firstOffset - daysInMonth + 1
            }
        }
        val date = Ymd(y, m, day)
        val lunar = if (showHolidays || showLunar) lunarDate(date) else null
        val isToday = date == today
        val holidayName =
            lunar
                ?.takeIf { showHolidays }
                ?.let { holidayNameRes(date, it) }
                ?.let(strings.holidayNames::get)
        val subLabel =
            holidayName ?: lunar?.takeIf { showLunar }?.let { lunarLabel(it, strings.lunar) }
        slots +=
            DaySlot(
                date = date,
                template = roster.templateFor(date.epochDay),
                isToday = isToday,
                fade = if (!inMonth && !isToday) OUT_OF_MONTH_FADE else 1f,
                holiday = LegalHolidays.of(date.epochDay).takeIf { showHolidays },
                subLabel = subLabel,
                reserveShiftSlot = false,
            )
    }
    if (slots.any { it.template != null }) {
        for (i in slots.indices) {
            val s = slots[i]
            slots[i] =
                DaySlot(
                    date = s.date,
                    template = s.template,
                    isToday = s.isToday,
                    fade = s.fade,
                    holiday = s.holiday,
                    subLabel = s.subLabel,
                    reserveShiftSlot = true,
                )
        }
    }
    return slots.toImmutableList()
}

@Immutable
internal data class CalendarStrings(
    val weekdays: ImmutableList<String>,
    val lunar: LunarStrings,
    val holidayNames: ImmutableMap<Int, String>,
)

private val HOLIDAY_NAME_IDS =
    listOf(
        R.string.holiday_new_year,
        R.string.holiday_spring_festival,
        R.string.holiday_lantern_festival,
        R.string.holiday_dragon_heads_raising,
        R.string.holiday_qingming,
        R.string.holiday_labor_day,
        R.string.holiday_dragon_boat,
        R.string.holiday_qixi,
        R.string.holiday_ghost_festival,
        R.string.holiday_mid_autumn,
        R.string.holiday_double_ninth,
        R.string.holiday_laba,
        R.string.holiday_new_year_eve,
        R.string.holiday_national_day,
        R.string.holiday_valentines,
        R.string.holiday_womens_day,
        R.string.holiday_april_fools,
        R.string.holiday_childrens_day,
        R.string.holiday_halloween,
        R.string.holiday_christmas,
        R.string.holiday_mothers_day,
        R.string.holiday_fathers_day,
        R.string.holiday_thanksgiving,
    )

@Immutable
internal class MeasuredCellText(
    val dayBadgeColor: Color?,
    val pillColor: Color?,
    val dayLayout: TextLayoutResult,
    val subLabelLayout: TextLayoutResult?,
    val subLabelText: String?,
    val subLabelStyle: TextStyle,
    val nameLayout: TextLayoutResult?,
    val nameText: String?,
    val nameStyle: TextStyle?,
    val defaultNameHeight: Int,
    val reserveShiftSlot: Boolean,
)

@Composable
internal fun rememberMeasuredCellText(
    slot: DaySlot,
    text: CellTextStyles,
    measurer: TextMeasurer,
    isActive: Boolean,
): MeasuredCellText {
    val template = slot.template
    val shiftColor = template?.let { ShiftPalette.color(it.colorArgb) }
    val fade = slot.fade
    val dayBadgeColor =
        remember(slot.isToday, isActive, text.primary, text.isDark) {
            when {
                isActive -> text.primary
                slot.isToday -> {
                    val alpha =
                        if (text.isDark) TODAY_BADGE_INACTIVE_ALPHA_DARK
                        else TODAY_BADGE_INACTIVE_ALPHA_LIGHT
                    text.primary.copy(alpha = alpha)
                }
                else -> null
            }
        }
    val pillColor =
        remember(shiftColor, text.isDark, fade) {
            shiftColor?.let { shiftPillBackgroundColor(it, text.isDark).faded(fade) }
        }
    val dayStyle =
        when {
            isActive -> text.dayActive
            slot.isToday -> text.dayTodayInactive
            fade < 1f -> text.dayFaded
            else -> text.day
        }
    val dayText = remember(slot.date.day) { slot.date.day.toString() }
    val dayLayout = remember(measurer, dayText, dayStyle) { measurer.measure(dayText, dayStyle) }
    val subLabelStyle = if (fade < 1f) text.subLabelFaded else text.subLabel
    val subLabelLayout =
        slot.subLabel?.let { label ->
            remember(measurer, label, subLabelStyle) {
                measurer.measure(label, subLabelStyle, maxLines = 1)
            }
        }
    val nameStyle =
        if (template != null && shiftColor != null) {
            remember(shiftColor, text.name, text.onSurface, text.isDark, fade) {
                text.name.copy(
                    color = shiftPillTextColor(shiftColor, text.onSurface, text.isDark).faded(fade),
                )
            }
        } else {
            null
        }
    val nameLayout =
        if (template != null && nameStyle != null) {
            remember(measurer, template.name, nameStyle) {
                measurer.measure(template.name, nameStyle, maxLines = 1)
            }
        } else {
            null
        }
    val defaultNameHeight =
        if (nameLayout != null) {
            nameLayout.size.height
        } else if (slot.reserveShiftSlot) {
            remember(measurer, text.name) { measurer.measure("班", text.name, maxLines = 1) }
                .size
                .height
        } else {
            0
        }
    return remember(
        dayBadgeColor,
        pillColor,
        dayLayout,
        subLabelLayout,
        slot.subLabel,
        subLabelStyle,
        nameLayout,
        template?.name,
        nameStyle,
        defaultNameHeight,
        slot.reserveShiftSlot,
    ) {
        MeasuredCellText(
            dayBadgeColor = dayBadgeColor,
            pillColor = pillColor,
            dayLayout = dayLayout,
            subLabelLayout = subLabelLayout,
            subLabelText = slot.subLabel,
            subLabelStyle = subLabelStyle,
            nameLayout = nameLayout,
            nameText = template?.name,
            nameStyle = nameStyle,
            defaultNameHeight = defaultNameHeight,
            reserveShiftSlot = slot.reserveShiftSlot,
        )
    }
}

internal fun Modifier.drawMeasuredCellText(
    measured: MeasuredCellText,
    measurer: TextMeasurer,
): Modifier = drawWithCache {
    val dayLayout = measured.dayLayout
    val dayBadgeDiameter =
        maxOf(TODAY_BADGE_MIN_DIAMETER.toPx(), dayLayout.size.height.toFloat() + 2.dp.toPx())
    val daySlotHeight = dayBadgeDiameter
    val pillMarginH = SHIFT_PILL_MARGIN_H.toPx()
    val pillTextPadH = SHIFT_PILL_TEXT_PAD_H.toPx()
    val pillWidth = (size.width - pillMarginH * 2f).coerceAtLeast(0f)
    val maxSubWidth = (size.width - 4.dp.toPx()).coerceAtLeast(1f)
    val maxPillTextWidth = (pillWidth - pillTextPadH * 2f).coerceAtLeast(1f)

    val subLabelLayout =
        measured.subLabelLayout?.let { cached ->
            val text = measured.subLabelText
            if (text != null && cached.size.width > maxSubWidth) {
                measurer.measure(
                    text = text,
                    style = measured.subLabelStyle,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    constraints = Constraints(maxWidth = maxSubWidth.toInt()),
                )
            } else {
                cached
            }
        }

    val nameLayout =
        measured.nameLayout?.let { cached ->
            val text = measured.nameText
            val style = measured.nameStyle
            if (text != null && style != null && cached.size.width > maxPillTextWidth) {
                measurer.measure(
                    text = text,
                    style = style,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    constraints = Constraints(maxWidth = maxPillTextWidth.toInt()),
                )
            } else {
                cached
            }
        }

    val hasShiftSlot = nameLayout != null || measured.reserveShiftSlot
    val slotNameHeight = nameLayout?.size?.height ?: measured.defaultNameHeight
    var pillPadV = 2.dp.toPx()
    var dayToSub = if (subLabelLayout != null) 1.5.dp.toPx() else 0f
    var toPillGap = if (hasShiftSlot) (if (subLabelLayout != null) 2.5.dp else 4.dp).toPx() else 0f

    fun calcTotalHeight(): Float {
        val pillH = if (hasShiftSlot) slotNameHeight + pillPadV * 2f else 0f
        return daySlotHeight +
            (subLabelLayout?.let { dayToSub + it.size.height } ?: 0f) +
            (if (hasShiftSlot) toPillGap + pillH else 0f)
    }

    val maxContentHeight = (size.height - 4.dp.toPx()).coerceAtLeast(0f)
    if (calcTotalHeight() > maxContentHeight) {
        var remaining = calcTotalHeight() - maxContentHeight
        if (hasShiftSlot) {
            val minGap = 1.dp.toPx()
            val gapReduce = remaining.coerceAtMost((toPillGap - minGap).coerceAtLeast(0f))
            toPillGap -= gapReduce
            remaining -= gapReduce
            if (remaining > 0f) {
                val minPadV = 1.dp.toPx()
                val padReduce =
                    (remaining / 2f).coerceAtMost((pillPadV - minPadV).coerceAtLeast(0f))
                pillPadV -= padReduce
                remaining -= padReduce * 2f
            }
        }
        if (remaining > 0f && subLabelLayout != null) {
            val minDayToSub = 0.5.dp.toPx()
            val subGapReduce = remaining.coerceAtMost((dayToSub - minDayToSub).coerceAtLeast(0f))
            dayToSub -= subGapReduce
        }
    }

    val totalHeight = calcTotalHeight()
    // 取整到整像素，贴近 Compose 布局的整数摆放（半像素会带来可见的字形差异）
    val top = ((size.height - totalHeight) / 2f).roundToInt().toFloat()
    val dayCenter = Offset(size.width / 2f, top + daySlotHeight / 2f)
    val dayX = ((size.width - dayLayout.size.width) / 2f).roundToInt().toFloat()
    val dayY = (top + (daySlotHeight - dayLayout.size.height) / 2f).roundToInt().toFloat()
    var nextY = top + daySlotHeight
    val subLabelX = subLabelLayout?.let {
        ((size.width - it.size.width) / 2f).roundToInt().toFloat()
    }
    val subLabelY = subLabelLayout?.let {
        val y = (nextY + dayToSub).roundToInt().toFloat()
        nextY = y + it.size.height
        y
    }

    val dayBadgeColor = measured.dayBadgeColor
    val pillColor = measured.pillColor
    val pillTop = (nextY + toPillGap).roundToInt().toFloat()
    val pillHeight = (slotNameHeight + pillPadV * 2f).roundToInt().toFloat()
    val pillLeft = pillMarginH
    val pillRadius = minOf(SHIFT_PILL_RADIUS.toPx(), pillHeight / 2f)
    val nameX = nameLayout?.let { ((size.width - it.size.width) / 2f).roundToInt().toFloat() }
    val nameY = nameLayout?.let {
        (pillTop + (pillHeight - it.size.height) / 2f).roundToInt().toFloat()
    }

    onDrawBehind {
        if (dayBadgeColor != null) {
            drawCircle(
                color = dayBadgeColor,
                radius = dayBadgeDiameter / 2f,
                center = dayCenter,
            )
        }
        drawText(dayLayout, topLeft = Offset(dayX, dayY))
        if (subLabelLayout != null && subLabelX != null && subLabelY != null) {
            drawText(subLabelLayout, topLeft = Offset(subLabelX, subLabelY))
        }
        if (pillColor != null && nameLayout != null && nameX != null && nameY != null) {
            drawRoundRect(
                color = pillColor,
                topLeft = Offset(pillLeft, pillTop),
                size = Size(pillWidth, pillHeight),
                cornerRadius = CornerRadius(pillRadius, pillRadius),
            )
            drawText(nameLayout, topLeft = Offset(nameX, nameY))
        }
    }
}

@Composable
private fun CalendarCell(
    slot: DaySlot,
    text: CellTextStyles,
    measurer: TextMeasurer,
    isActive: Boolean,
    onClick: (Ymd) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fade = slot.fade
    val measured = rememberMeasuredCellText(slot, text, measurer, isActive)

    Box(
        modifier
            .padding(1.5.dp)
            .aspectRatio(CELL_ASPECT_RATIO)
            .squircleClip(CELL_RADIUS)
            .drawMeasuredCellText(measured, measurer)
            .clickable(onClick = { onClick(slot.date) }),
        contentAlignment = Alignment.Center,
    ) {
        // 法定节假日角标：颜色预乘淡化系数，避免离屏 alpha 图层
        slot.holiday?.let { holiday ->
            val badge =
                remember(holiday.isMakeupWorkday, fade) {
                    if (holiday.isMakeupWorkday) {
                        HolidayPalette.makeupBadge.faded(fade) to
                            HolidayPalette.makeupOnBadge.faded(fade)
                    } else {
                        HolidayPalette.restBadge.faded(fade) to
                            HolidayPalette.restOnBadge.faded(fade)
                    }
                }
            Box(
                Modifier.align(Alignment.TopEnd)
                    .padding(2.dp)
                    .squircleBackground(color = badge.first, cornerRadius = 3.dp)
                    .padding(horizontal = 2.5.dp, vertical = 0.5.dp),
            ) {
                Text(
                    stringResource(
                        if (holiday.isMakeupWorkday) R.string.holiday_work_badge
                        else R.string.holiday_rest_badge,
                    ),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = badge.second,
                    maxLines = 1,
                )
            }
        }
    }
}
