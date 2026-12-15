package win.zuoye.dao.ui.home

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Share2
import com.itos.coui.effect.couiButtonFeedback
import com.itos.coui.layout.CouiPageDefaults
import com.itos.coui.layout.Group
import com.itos.coui.layout.Scaffold
import com.itos.coui.progressbar.CouiConicProgressRenderer
import com.itos.coui.progressbar.CouiProgressBarDefaults
import com.itos.coui.progressbar.ProgressBar
import com.itos.coui.scroll.couiVerticalScroll
import com.itos.coui.shape.CouiCapsuleShape
import com.itos.coui.shape.CouiShape
import com.itos.coui.text.CouiTextKind
import com.itos.coui.text.Text
import com.itos.coui.theme.CouiTheme
import com.itos.coui.theme.LocalCouiContentColor
import com.itos.coui.theme.LocalCouiTextStyle
import com.itos.coui.topappbar.CouiTopAppBarDefaults
import com.itos.coui.topappbar.LargeTopAppBar
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.launch
import win.zuoye.dao.R
import win.zuoye.dao.data.LegalHolidays
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.Scheme
import win.zuoye.dao.data.ShiftTemplate
import win.zuoye.dao.data.Ymd
import win.zuoye.dao.data.defaultGroup
import win.zuoye.dao.domain.ResolvedShift
import win.zuoye.dao.domain.Roster
import win.zuoye.dao.ui.HolidayPalette
import win.zuoye.dao.ui.ShiftPalette
import win.zuoye.dao.ui.components.localizedTimeRangeText
import win.zuoye.dao.ui.coui.CouiCornerFab
import win.zuoye.dao.ui.coui.CouiIcon
import win.zuoye.dao.ui.coui.CouiTopBarIconButton
import win.zuoye.dao.ui.coui.CouiTopBarTitle
import win.zuoye.dao.ui.coui.LocalCouiBottomBarHostsRightAction
import win.zuoye.dao.ui.coui.LocalCouiBottomBarPadding
import win.zuoye.dao.ui.coui.LocalCouiMainRightActions
import win.zuoye.dao.ui.coui.plusBottom
import win.zuoye.dao.ui.faded
import win.zuoye.dao.ui.scheme.DefaultGroupDialog

private val CALENDAR_CELL_PADDING = 1.5.dp

@Composable
internal fun CouiHomeScreen(
    doc: PlanDocument,
    onSharePlan: () -> Unit,
    onOpenPlan: () -> Unit,
    onDefaultGroupChange: (Long, Long) -> Unit,
) {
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
    val scrollBehavior = CouiTopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val scrollState = rememberScrollState()
    val summaryScrollState = rememberScrollState()
    val isAtTop by remember {
        derivedStateOf { scrollState.value == 0 && summaryScrollState.value == 0 }
    }

    val pageColors = CouiPageDefaults.themeColors()
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val bottomBarPadding = LocalCouiBottomBarPadding.current
    val showTodayAction = (!isCurrentMonth || scheduleDate != today) && isAtTop
    val onTodayClick =
        remember(coroutineScope, pagerState, initialPage) {
            {
                selectedDate = null
                coroutineScope.launch { pagerState.animateScrollToPage(initialPage) }
                Unit
            }
        }
    val homeTodayAction = LocalCouiMainRightActions.current?.homeToday
    val bottomBarHostsRightAction = LocalCouiBottomBarHostsRightAction.current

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
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = pageColors.background,
        topBar = {
            LargeTopAppBar(
                title = { CouiTopBarTitle(stringResource(R.string.app_name)) },
                actions = {
                    CouiTopBarIconButton(onClick = onSharePlan) {
                        CouiIcon(
                            imageVector = Lucide.Share2,
                            contentDescription = stringResource(R.string.share_plan_description),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            if (!bottomBarHostsRightAction) {
                CouiCornerFab(
                    visible = showTodayAction,
                    onClick = onTodayClick,
                ) {
                    val fabTextColor = LocalCouiContentColor.current.takeOrElse { Color.White }
                    BasicText(
                        text = stringResource(R.string.today_short),
                        style =
                            LocalCouiTextStyle.current.merge(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = fabTextColor,
                            ),
                        maxLines = 1,
                    )
                }
            }
        },
    ) { insets ->
        val contentPadding =
            remember(scrollBehavior.state, insets, density) {
                    scrollBehavior.state.contentPadding(insets, density)
                }
                .plusBottom(bottomBarPadding)

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val calendarPane: @Composable (Modifier) -> Unit = { modifier ->
                CouiHomeCalendarPane(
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
            val summaryPane: @Composable (Modifier, Boolean) -> Unit = { modifier, isWide ->
                CouiHomeSummaryPane(
                    doc = doc,
                    roster = roster,
                    today = today,
                    date = scheduleDate,
                    weekdays = calendarStrings.weekdays,
                    showHolidays = showHolidays,
                    isWide = isWide,
                    modifier = modifier,
                )
            }

            if (maxWidth >= 720.dp) {
                val topPadding = contentPadding.calculateTopPadding()
                val bottomPadding = contentPadding.calculateBottomPadding()
                val startPadding = contentPadding.calculateStartPadding(layoutDirection)
                val endPadding = contentPadding.calculateEndPadding(layoutDirection)
                Row(Modifier.fillMaxSize().consumeWindowInsets(insets)) {
                    calendarPane(
                        Modifier.weight(1.45f)
                            .fillMaxHeight()
                            .couiVerticalScroll(scrollState)
                            .padding(
                                start = startPadding,
                                top = topPadding,
                                bottom = bottomPadding,
                            ),
                    )
                    summaryPane(
                        Modifier.weight(1f)
                            .widthIn(max = 420.dp)
                            .fillMaxHeight()
                            .couiVerticalScroll(summaryScrollState)
                            .padding(
                                top = topPadding,
                                end = endPadding,
                                bottom = bottomPadding,
                            ),
                        true,
                    )
                }
            } else {
                Column(
                    Modifier.fillMaxSize()
                        .couiVerticalScroll(scrollState)
                        .padding(contentPadding)
                        .consumeWindowInsets(insets),
                ) {
                    calendarPane(Modifier)
                    summaryPane(Modifier, false)
                }
            }
        }
    }
}

@Composable
private fun CouiHomeCalendarPane(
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
    val pageColors = CouiPageDefaults.themeColors()
    val dark = CouiTheme.isDark
    val accent = CouiTheme.colorScheme.accent
    val onAccent = remember(accent) { if (accent.luminance() > 0.6f) Color.Black else Color.White }
    val gridColors =
        remember(pageColors.title, accent, onAccent, pageColors.summary, dark) {
            GridColors(
                onSurface = pageColors.title,
                primary = accent,
                onPrimary = onAccent,
                onSurfaceVariantSummary = pageColors.summary,
                isDark = dark,
            )
        }
    val baseTextStyle = LocalCouiTextStyle.current
    val weekdayTextStyle = remember(baseTextStyle) { baseTextStyle.merge(fontSize = 12.sp) }

    Column(modifier) {
        CouiRosterStatusCard(
            doc = doc,
            roster = roster,
            today = today,
            onClick = onOpenPlan,
            onDefaultGroupChange = onDefaultGroupChange,
        )
        Spacer(Modifier.height(4.dp))
        Group(colors = pageColors) {
            Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp)) {
                BasicText(
                    text =
                        if (viewYear == today.year) {
                            stringResource(R.string.month_title, viewMonth)
                        } else {
                            stringResource(R.string.month_title_year, viewYear, viewMonth)
                        },
                    style =
                        baseTextStyle.merge(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = pageColors.title,
                        ),
                    modifier =
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                    maxLines = 1,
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
                        MonthGrid(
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
                            colors = gridColors,
                            baseTextStyle = baseTextStyle,
                            weekdayTextStyle = weekdayTextStyle,
                            modifier = Modifier.padding(horizontal = CALENDAR_CARD_GRID_PADDING),
                        ) { slot, cellText, cellMeasurer, isActive, onClick, cellModifier ->
                            CouiCalendarCell(
                                slot = slot,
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
    }
}

@Composable
private fun CouiHomeSummaryPane(
    doc: PlanDocument,
    roster: Roster,
    today: Ymd,
    date: Ymd,
    weekdays: ImmutableList<String>,
    showHolidays: Boolean,
    isWide: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Spacer(Modifier.height(if (isWide) 4.dp else 12.dp))
        CouiGroupsScheduleCard(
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
private fun CouiGroupsScheduleCard(
    doc: PlanDocument,
    roster: Roster,
    today: Ymd,
    date: Ymd,
    weekdays: ImmutableList<String>,
    showHolidays: Boolean,
) {
    val pageColors = CouiPageDefaults.themeColors()
    val holiday =
        remember(date, showHolidays) { LegalHolidays.of(date.epochDay).takeIf { showHolidays } }
    val isOverride =
        remember(date, doc.overrides, doc.templates) {
            doc.overrides[date.epochDay.toString()]?.let(doc::templateById) != null
        }

    Group(colors = pageColors) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            BasicText(
                text = scheduleCardTitle(date = date, today = today, weekdays = weekdays),
                style =
                    LocalCouiTextStyle.current.merge(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = pageColors.title,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(12.dp))
            holiday?.let {
                Text(
                    text = holidaySubtitle(it),
                    kind = CouiTextKind.ItemSummary,
                    color = pageColors.summary,
                )
                Spacer(Modifier.height(12.dp))
            }
            CouiGroupScheduleRows(doc = doc, roster = roster, epochDay = date.epochDay)
            if (isOverride) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.shift_override),
                    kind = CouiTextKind.ItemSummary,
                    color = pageColors.summary,
                )
            }
        }
    }
}

@Composable
private fun CouiGroupScheduleRows(
    doc: PlanDocument,
    roster: Roster,
    epochDay: Long,
) {
    val pageColors = CouiPageDefaults.themeColors()
    val scheme = doc.activeScheme()
    val groups = scheme?.groups.orEmpty()
    if (groups.isEmpty()) {
        Text(
            text = stringResource(if (scheme == null) R.string.no_plan else R.string.no_group),
            kind = CouiTextKind.ItemSummary,
            color = pageColors.summary,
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
                    .background(
                        color =
                            template?.let { ShiftPalette.color(it.colorArgb) }
                                ?: pageColors.summary,
                        shape = CircleShape,
                    ),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = group.name,
                modifier = Modifier.weight(1f),
                kind = CouiTextKind.ItemTitle,
                color = pageColors.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Column(horizontalAlignment = Alignment.End) {
                BasicText(
                    text = template?.name ?: stringResource(R.string.no_schedule),
                    style =
                        LocalCouiTextStyle.current.merge(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = pageColors.title,
                        ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                        template?.localizedTimeRangeText()
                            ?: stringResource(R.string.unassigned_shift),
                    kind = CouiTextKind.ItemSummary,
                    color = pageColors.summary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** COUI 倒班状态卡片；点击编辑方案，长按弹出默认班组单选弹窗。 */
@Composable
private fun CouiRosterStatusCard(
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
    val (todayShift, previousShift) =
        remember(roster, today) {
            roster.resolve(today.epochDay) to roster.resolve(today.epochDay - 1)
        }
    val status = resolveRosterStatus(todayShift, previousShift, currentMinute)
    val activeShift = activeRunningShift(todayShift, previousShift, currentMinute)
    val displayShift = activeShift ?: todayShift?.template
    val currentGroupName = activeScheme?.defaultGroup()?.name
    val cycleDay = roster.cycleDay(today.epochDay)
    val hasActiveScheme = activeScheme != null
    val dark = CouiTheme.isDark
    val pageColors = CouiPageDefaults.themeColors()
    val controlAccent = CouiTheme.colorScheme.controlAccent
    val onSurface = CouiTheme.colorScheme.onSurface
    val cardShape = remember { CouiShape(16.dp) }
    val interactionSource = remember { MutableInteractionSource() }
    val pillBackground =
        remember(pageColors.card, onSurface, dark) {
            lerp(pageColors.card, onSurface, if (dark) 0.10f else 0.055f)
        }

    val titleText =
        if (hasActiveScheme) {
            displayShift?.name ?: stringResource(R.string.no_schedule)
        } else {
            stringResource(R.string.status_no_config)
        }
    val subtitleText =
        if (hasActiveScheme) {
            when {
                displayShift == null -> stringResource(R.string.unassigned_shift)
                displayShift.isRest -> stringResource(R.string.on_rest)
                else -> displayShift.localizedTimeRangeText()
            }
        } else {
            stringResource(R.string.status_no_config_hint)
        }

    Box(
        modifier =
            Modifier.fillMaxWidth()
                .padding(horizontal = CouiPageDefaults.horizontalMargin)
                .padding(top = 4.dp, bottom = 8.dp)
                .clip(cardShape)
                .background(pageColors.card, cardShape)
                .couiButtonFeedback(
                    dark = dark,
                    interactionSource = interactionSource,
                    enabled = true,
                    list = false,
                    hoverLocked = showDefaultGroupDialog,
                )
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                    onLongClick =
                        if (activeScheme?.groups?.isNotEmpty() == true) {
                            {
                                shownScheme = activeScheme
                                showDefaultGroupDialog = true
                            }
                        } else {
                            null
                        },
                ),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    BasicText(
                        text = titleText,
                        style =
                            LocalCouiTextStyle.current.merge(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = pageColors.title,
                            ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitleText,
                        kind = CouiTextKind.ItemSummary,
                        color = pageColors.summary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (hasActiveScheme || currentGroupName != null) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier =
                            Modifier.background(color = pillBackground, shape = CouiCapsuleShape)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = currentGroupName ?: stringResource(R.string.no_group),
                            modifier = Modifier.widthIn(max = 104.dp),
                            style =
                                LocalCouiTextStyle.current.merge(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = pageColors.title,
                                ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (hasActiveScheme) {
                val totalDays = roster.cycleLength.coerceAtLeast(1)
                val currentDay = (cycleDay ?: 1).coerceIn(1, totalDays)
                val progressFraction = cycleProgressFraction(currentDay, totalDays)
                val progressColor =
                    displayShift?.let { ShiftPalette.color(it.colorArgb) }
                        ?: if (status == RosterStatus.RESTING) HolidayPalette.restBadge
                        else controlAccent
                val leftLabel = stringResource(R.string.cycle_day, currentDay)
                val rightLabel = pluralStringResource(R.plurals.days_count, totalDays, totalDays)

                Spacer(Modifier.height(12.dp))
                CouiStatusProgressBar(
                    progress = progressFraction,
                    playing = status == RosterStatus.ON_SHIFT,
                    color = progressColor,
                    leftLabel = leftLabel,
                    rightLabel = rightLabel,
                    dark = dark,
                    summaryColor = pageColors.summary,
                )
            }
        }
    }

    val dialogScheme = (shownScheme ?: activeScheme)?.takeIf { it.groups.isNotEmpty() }
    dialogScheme?.let { scheme ->
        val currentGroupId =
            activeScheme?.takeIf { it.id == scheme.id }?.defaultGroup()?.id
                ?: scheme.defaultGroup()?.id
        DefaultGroupDialog(
            groups = scheme.groups,
            currentId = currentGroupId,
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
private fun CouiStatusProgressBar(
    progress: Float,
    playing: Boolean,
    color: Color,
    leftLabel: String,
    rightLabel: String,
    dark: Boolean,
    summaryColor: Color,
) {
    val safeProgress = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
    val trackColor = CouiProgressBarDefaults.trackColor(dark = dark)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val renderer = remember { runCatching { CouiConicProgressRenderer() }.getOrNull() }
        if (renderer != null) {
            val labelStyle =
                CouiProgressBarDefaults.textStyle(
                    CouiProgressBarDefaults.textColor(dark = dark),
                )
            ProgressBar(
                modifier = Modifier.fillMaxWidth().height(28.dp),
                progress = safeProgress,
                playing = playing,
                onSeek = null,
                showConicLight = true,
                renderer = renderer,
                dark = dark,
                color = color,
                trackColor = trackColor,
                textStyle = labelStyle,
                elapsedText = { leftLabel },
                durationText = rightLabel,
            )
            return
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier =
                Modifier.fillMaxWidth()
                    .height(6.dp)
                    .clip(CouiCapsuleShape)
                    .background(trackColor, CouiCapsuleShape),
        ) {
            if (safeProgress > 0f) {
                Box(
                    modifier =
                        Modifier.fillMaxHeight()
                            .fillMaxWidth(safeProgress)
                            .background(color, CouiCapsuleShape),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val fallbackStyle =
                LocalCouiTextStyle.current.merge(
                    fontSize = 11.sp,
                    color = summaryColor,
                    fontFeatureSettings = "tnum",
                )
            BasicText(
                text = leftLabel,
                style = fallbackStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(8.dp))
            BasicText(
                text = rightLabel,
                style = fallbackStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun activeRunningShift(
    todayShift: ResolvedShift?,
    previousShift: ResolvedShift?,
    currentMinute: Int,
): ShiftTemplate? {
    todayShift?.template?.let { template ->
        val running =
            !template.isRest &&
                if (template.crossesMidnight()) {
                    currentMinute >= template.startMinute
                } else {
                    currentMinute in template.startMinute until template.endMinute
                }
        if (running) return template
    }
    previousShift?.template?.let { template ->
        if (!template.isRest && template.crossesMidnight() && currentMinute < template.endMinute) {
            return template
        }
    }
    return null
}

private fun cycleProgressFraction(cycleDay: Int?, cycleLength: Int): Float {
    val safeLength = cycleLength.coerceAtLeast(1)
    val safeDay = (cycleDay ?: 1).coerceIn(1, safeLength)
    val raw = safeDay.toFloat() / safeLength.toFloat()
    return if (raw.isFinite()) raw.coerceIn(0f, 1f) else 0f
}

@Composable
private fun CouiCalendarCell(
    slot: DaySlot,
    text: CellTextStyles,
    measurer: TextMeasurer,
    isActive: Boolean,
    onClick: (Ymd) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = CouiTheme.isDark
    val fade = slot.fade
    val measured = rememberMeasuredCellText(slot, text, measurer, isActive)
    val cellShape = remember { CouiShape(CELL_RADIUS) }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier
            .padding(CALENDAR_CELL_PADDING)
            .aspectRatio(CELL_ASPECT_RATIO)
            .clip(cellShape)
            .couiButtonFeedback(
                dark = dark,
                interactionSource = interactionSource,
                enabled = true,
                list = false,
                hoverLocked = false,
            )
            .drawMeasuredCellText(measured, measurer)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onClick(slot.date) },
            ),
        contentAlignment = Alignment.Center,
    ) {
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
            val badgeShape = remember { CouiShape(3.dp) }
            val badgeStyle =
                remember(badge.second) {
                    TextStyle(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = badge.second,
                    )
                }
            Box(
                Modifier.align(Alignment.TopEnd)
                    .padding(2.dp)
                    .background(color = badge.first, shape = badgeShape)
                    .padding(horizontal = 2.5.dp, vertical = 0.5.dp),
            ) {
                BasicText(
                    text =
                        stringResource(
                            if (holiday.isMakeupWorkday) R.string.holiday_work_badge
                            else R.string.holiday_rest_badge,
                        ),
                    style = badgeStyle,
                    maxLines = 1,
                )
            }
        }
    }
}
