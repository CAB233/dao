package win.zuoye.dao.widget

import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.SchemeGroup
import win.zuoye.dao.data.ShiftTemplate
import win.zuoye.dao.data.Ymd
import win.zuoye.dao.domain.Roster

enum class RosterWidgetKind {
    WEEK,
    MONTH,
}

internal enum class WidgetLayout(
    val navigationKind: RosterWidgetKind,
    val hasHeader: Boolean = true,
    val hasGroups: Boolean = false,
    val weeks: Int = 1,
) {
    COMPACT_WEEK(RosterWidgetKind.WEEK, hasHeader = false),
    WEEK(RosterWidgetKind.WEEK, hasGroups = true),
    THREE_WEEKS(RosterWidgetKind.WEEK, weeks = 3),
    MONTH(RosterWidgetKind.MONTH),
    MONTH_WITH_GROUPS(RosterWidgetKind.MONTH, hasGroups = true),
}

private const val COMPACT_WEEK_MAX_HEIGHT_DP = 130f
private const val WEEK_MAX_HEIGHT_DP = 200f
private const val THREE_WEEKS_MAX_HEIGHT_DP = 250f
private const val MONTH_MAX_HEIGHT_DP = 350f

internal fun widgetLayout(height: Float): WidgetLayout =
    when {
        height < COMPACT_WEEK_MAX_HEIGHT_DP -> WidgetLayout.COMPACT_WEEK
        height < WEEK_MAX_HEIGHT_DP -> WidgetLayout.WEEK
        height < THREE_WEEKS_MAX_HEIGHT_DP -> WidgetLayout.THREE_WEEKS
        height < MONTH_MAX_HEIGHT_DP -> WidgetLayout.MONTH
        else -> WidgetLayout.MONTH_WITH_GROUPS
    }

private const val FIRST_WIDGET_YEAR = Ymd.MIN_BROWSE_YEAR
private const val LAST_WIDGET_YEAR = Ymd.MAX_BROWSE_YEAR
private val FIRST_WIDGET_DATE = Ymd(FIRST_WIDGET_YEAR, 1, 1)
private val LAST_WIDGET_DATE = Ymd(LAST_WIDGET_YEAR, 12, 31)

internal const val FIRST_WIDGET_MONTH = FIRST_WIDGET_YEAR * 12
internal const val LAST_WIDGET_MONTH = LAST_WIDGET_YEAR * 12 + 11

internal fun Ymd.widgetMonth(): Int = year * 12 + month - 1

internal fun widgetMonthDate(month: Int): Ymd =
    Ymd(Math.floorDiv(month, 12), Math.floorMod(month, 12) + 1, 1)

internal fun moveWidgetMonth(month: Int, delta: Int): Int =
    (month.toLong() + delta)
        .coerceIn(FIRST_WIDGET_MONTH.toLong(), LAST_WIDGET_MONTH.toLong())
        .toInt()

internal fun widgetWeekStart(date: Ymd, weekStartDay: Int): Long =
    date.epochDay - Math.floorMod(date.weekdayIndex - Math.floorMod(weekStartDay, 7), 7)

internal fun clampWidgetWeek(week: Long, weekStartDay: Int): Long =
    week.coerceIn(
        widgetWeekStart(FIRST_WIDGET_DATE, weekStartDay),
        widgetWeekStart(LAST_WIDGET_DATE, weekStartDay),
    )

internal fun moveWidgetWeek(week: Long, delta: Int, weekStartDay: Int): Long =
    clampWidgetWeek(week + delta.toLong() * 7, weekStartDay)

/** 生成网格日期列表；周视图按起始日对齐，月视图补齐首尾完整周。 */
internal fun widgetDates(
    kind: RosterWidgetKind,
    referenceDate: Ymd,
    month: Int,
    weekStartDay: Int,
    weeks: Int = 1,
): List<Ymd> {
    val start: Long
    val count: Int
    if (kind == RosterWidgetKind.WEEK) {
        start = widgetWeekStart(referenceDate, weekStartDay) - (weeks / 2) * 7L
        count = 7 * weeks
    } else {
        val monthFirst = widgetMonthDate(month)
        val firstDay = widgetWeekStart(monthFirst, weekStartDay)
        val leadingDays = (monthFirst.epochDay - firstDay).toInt()
        val totalDays = leadingDays + Ymd.daysInMonth(monthFirst.year, monthFirst.month)
        start = firstDay
        count = ((totalDays + 6) / 7) * 7
    }
    return List(count) { Ymd.fromEpochDay(start + it) }
}

internal data class WidgetGroupShift(val group: SchemeGroup, val template: ShiftTemplate?)

internal fun widgetGroupShifts(
    document: PlanDocument,
    date: Ymd,
    roster: Roster,
): List<WidgetGroupShift> {
    val scheme = document.activeScheme() ?: return emptyList()
    return scheme.groups.map {
        WidgetGroupShift(it, roster.templateFor(date.epochDay, it.anchorEpochDay))
    }
}
