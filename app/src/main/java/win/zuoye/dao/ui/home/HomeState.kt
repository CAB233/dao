package win.zuoye.dao.ui.home

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import java.util.Calendar
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import win.zuoye.dao.R
import win.zuoye.dao.data.LegalHolidays
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.ShiftTemplate
import win.zuoye.dao.data.Ymd
import win.zuoye.dao.data.stringRes
import win.zuoye.dao.domain.ResolvedShift
import win.zuoye.dao.domain.Roster
import win.zuoye.dao.ui.HolidayPalette
import win.zuoye.dao.ui.faded

@Stable
internal class HomeCalendarState(
    val today: Ymd,
    val pagerState: PagerState,
    val selectedDate: Ymd?,
    val scheduleDate: Ymd,
    val viewYear: Int,
    val viewMonth: Int,
    val showHolidays: Boolean,
    val showLunar: Boolean,
    val strings: CalendarStrings,
    val weekStartDay: Int,
    val roster: Roster,
    val textMeasurer: TextMeasurer,
    val scrollState: ScrollState,
    val summaryScrollState: ScrollState,
    val showTodayAction: Boolean,
    val onDayClick: (Ymd) -> Unit,
    val onTodayClick: () -> Unit,
)

@Composable
internal fun rememberHomeCalendarState(doc: PlanDocument): HomeCalendarState {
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
    val strings = rememberCalendarStrings()
    val weekStartDay = doc.weekStartDay.coerceIn(0, strings.weekdays.lastIndex)
    val roster = remember(doc) { Roster.of(doc) }
    val textMeasurer = rememberTextMeasurer(cacheSize = 512)
    val scrollState = rememberScrollState()
    val summaryScrollState = rememberScrollState()
    val showTodayAction = !isCurrentMonth || scheduleDate != today
    val onTodayClick =
        remember(coroutineScope, pagerState, initialPage) {
            {
                selectedDate = null
                coroutineScope.launch { pagerState.animateScrollToPage(initialPage) }
                Unit
            }
        }
    return HomeCalendarState(
        today = today,
        pagerState = pagerState,
        selectedDate = selectedDate,
        scheduleDate = scheduleDate,
        viewYear = viewYear,
        viewMonth = viewMonth,
        showHolidays = doc.calendarViewMode.showHolidays,
        showLunar = doc.calendarViewMode.showLunar,
        strings = strings,
        weekStartDay = weekStartDay,
        roster = roster,
        textMeasurer = textMeasurer,
        scrollState = scrollState,
        summaryScrollState = summaryScrollState,
        showTodayAction = showTodayAction,
        onDayClick = onDayClick,
        onTodayClick = onTodayClick,
    )
}

@Immutable
internal data class ScheduleCardMeta(
    val holiday: LegalHolidays.HolidayDay?,
    val isOverride: Boolean,
)

@Composable
internal fun rememberScheduleCardMeta(
    doc: PlanDocument,
    date: Ymd,
    showHolidays: Boolean,
): ScheduleCardMeta {
    val holiday = remember(date, showHolidays) { LegalHolidays.of(date).takeIf { showHolidays } }
    val isOverride =
        remember(date, doc.overrides, doc.templates) {
            doc.overrides[date.epochDay.toString()]?.let(doc::templateById) != null
        }
    return ScheduleCardMeta(holiday = holiday, isOverride = isOverride)
}

@Immutable internal data class HolidayBadgeColors(val background: Color, val content: Color)

@Composable
internal fun rememberHolidayBadgeColors(
    isMakeupWorkday: Boolean,
    fade: Float,
): HolidayBadgeColors =
    remember(isMakeupWorkday, fade) {
        if (isMakeupWorkday) {
            HolidayBadgeColors(
                background = HolidayPalette.makeupBadge.faded(fade),
                content = HolidayPalette.makeupOnBadge.faded(fade),
            )
        } else {
            HolidayBadgeColors(
                background = HolidayPalette.restBadge.faded(fade),
                content = HolidayPalette.restOnBadge.faded(fade),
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
            delayUntilNextMinute()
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
            delayUntilNextMinute()
        }
    }
    return currentMinute
}

private suspend fun delayUntilNextMinute() {
    val now = System.currentTimeMillis()
    delay(60_000L - now % 60_000L + 50L)
}

internal fun currentMinuteOfDay(): Int =
    Calendar.getInstance().run { get(Calendar.HOUR_OF_DAY) * 60 + get(Calendar.MINUTE) }

@Composable
internal fun monthTitle(viewYear: Int, viewMonth: Int, todayYear: Int): String =
    if (viewYear == todayYear) {
        stringResource(R.string.month_title, viewMonth)
    } else {
        stringResource(R.string.month_title_year, viewYear, viewMonth)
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

internal enum class RosterStatus {
    ON_SHIFT,
    RESTING,
    OFF_WORK,
}

internal fun activeRunningShift(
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

internal fun resolveRosterStatus(
    todayShift: ResolvedShift?,
    previousShift: ResolvedShift?,
    currentMinute: Int,
): RosterStatus =
    when {
        activeRunningShift(todayShift, previousShift, currentMinute) != null ->
            RosterStatus.ON_SHIFT
        todayShift?.template?.isRest == true -> RosterStatus.RESTING
        else -> RosterStatus.OFF_WORK
    }
