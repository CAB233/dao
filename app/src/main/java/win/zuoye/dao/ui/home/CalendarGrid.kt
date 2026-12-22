package win.zuoye.dao.ui.home

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import win.zuoye.dao.R
import win.zuoye.dao.data.CALENDAR_SUB_LABEL_RES_IDS
import win.zuoye.dao.data.LegalHolidays
import win.zuoye.dao.data.LunarStrings
import win.zuoye.dao.data.ShiftTemplate
import win.zuoye.dao.data.Ymd
import win.zuoye.dao.data.calendarSubLabel
import win.zuoye.dao.domain.Roster
import win.zuoye.dao.ui.ShiftPalette
import win.zuoye.dao.ui.faded
import win.zuoye.dao.ui.shiftPillBackgroundColor
import win.zuoye.dao.ui.shiftPillTextColor

internal const val BASE_YEAR = Ymd.MIN_BROWSE_YEAR
internal const val MONTH_COUNT = (Ymd.MAX_BROWSE_YEAR - Ymd.MIN_BROWSE_YEAR + 1) * 12
internal const val OUT_OF_MONTH_FADE = 0.35f

internal val CELL_RADIUS = 8.dp
internal const val CELL_ASPECT_RATIO = 0.75f
internal val CALENDAR_CARD_GRID_PADDING = 6.dp
internal val CALENDAR_CELL_PADDING = 1.5.dp
private val TODAY_BADGE_MIN_DIAMETER = 23.dp
private val SHIFT_PILL_RADIUS = 5.5.dp
private val SHIFT_PILL_MARGIN_H = 3.5.dp
private val SHIFT_PILL_TEXT_PAD_H = 3.dp
private const val TODAY_BADGE_INACTIVE_ALPHA_LIGHT = 0.14f
private const val TODAY_BADGE_INACTIVE_ALPHA_DARK = 0.22f

@Immutable
internal data class CalendarStrings(
    val weekdays: ImmutableList<String>,
    val lunar: LunarStrings,
    val subLabelNames: ImmutableMap<Int, String>,
)

@Composable
internal fun rememberCalendarStrings(): CalendarStrings {
    val resources = LocalResources.current
    return remember(resources) {
        CalendarStrings(
            weekdays = resources.getStringArray(R.array.weekday_short).toImmutableList(),
            lunar = LunarStrings.from(resources),
            subLabelNames =
                CALENDAR_SUB_LABEL_RES_IDS.associateWith { resources.getString(it) }
                    .toImmutableMap(),
        )
    }
}

@Immutable
internal data class DaySlot(
    val date: Ymd,
    val template: ShiftTemplate?,
    val isToday: Boolean,
    /** 非当月补位日整体弱化，但今天保持着重 */
    val fade: Float,
    val holiday: LegalHolidays.HolidayDay?,
    val subLabel: String?,
)

@Immutable
internal data class MonthSlots(
    val days: ImmutableList<DaySlot>,
    /** 同月存在任意班次时为未排班格子预留胶囊高度，保持整行日期数字水平对齐 */
    val reserveShiftSlot: Boolean,
)

/** 日历配色，一屏读一次主题，避免 42 个格子各读一次 CompositionLocal */
@Immutable
internal data class GridColors(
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

@Composable
internal fun MonthPager(
    pagerState: PagerState,
    roster: Roster,
    measurer: TextMeasurer,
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
    cellContent:
        @Composable
        (
            slot: DaySlot,
            reserveShiftSlot: Boolean,
            text: CellTextStyles,
            measurer: TextMeasurer,
            isActive: Boolean,
            onClick: (Ymd) -> Unit,
            modifier: Modifier,
        ) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val page = pagerState.currentPage
        val pagerHeight =
            monthPagerHeight(
                maxWidth = maxWidth,
                year = BASE_YEAR + page / 12,
                month = page % 12 + 1,
                weekStartDay = weekStartDay,
            )
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().height(pagerHeight),
            beyondViewportPageCount = 1,
        ) { pageIndex ->
            MonthGrid(
                roster = roster,
                measurer = measurer,
                year = BASE_YEAR + pageIndex / 12,
                month = pageIndex % 12 + 1,
                today = today,
                weekStartDay = weekStartDay,
                strings = strings,
                showHolidays = showHolidays,
                showLunar = showLunar,
                selected = selected,
                onDayClick = onDayClick,
                colors = colors,
                baseTextStyle = baseTextStyle,
                weekdayTextStyle = weekdayTextStyle,
                modifier = Modifier.padding(horizontal = CALENDAR_CARD_GRID_PADDING),
                cellContent = cellContent,
            )
        }
    }
}

@Composable
private fun MonthGrid(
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
            reserveShiftSlot: Boolean,
            text: CellTextStyles,
            measurer: TextMeasurer,
            isActive: Boolean,
            onClick: (Ymd) -> Unit,
            modifier: Modifier,
        ) -> Unit,
) {
    val weekdays = strings.weekdays
    val monthSlots =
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
        repeat(monthSlots.days.size / 7) { row ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { col ->
                    val slot = monthSlots.days[row * 7 + col]
                    val isActive = selected == slot.date || (selected == null && slot.isToday)
                    cellContent(
                        slot,
                        monthSlots.reserveShiftSlot,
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

private fun monthRowCount(year: Int, month: Int, weekStartDay: Int): Int {
    val firstOffset = Math.floorMod(Ymd(year, month, 1).weekdayIndex - weekStartDay, 7)
    return (firstOffset + Ymd.daysInMonth(year, month) + 6) / 7
}

private fun monthPagerHeight(
    maxWidth: Dp,
    year: Int,
    month: Int,
    weekStartDay: Int,
): Dp {
    val rowCount = monthRowCount(year, month, weekStartDay)
    val cellPaddingTwice = CALENDAR_CELL_PADDING * 2
    val cellWidth = ((maxWidth - CALENDAR_CARD_GRID_PADDING * 2) / 7f).coerceAtLeast(0.dp)
    val cellHeight = ((cellWidth - cellPaddingTwice) / CELL_ASPECT_RATIO) + cellPaddingTwice
    return 24.dp + cellHeight * rowCount + 3.dp
}

private fun buildMonthSlots(
    roster: Roster,
    year: Int,
    month: Int,
    today: Ymd,
    weekStartDay: Int,
    strings: CalendarStrings,
    showHolidays: Boolean,
    showLunar: Boolean,
): MonthSlots {
    val daysInMonth = Ymd.daysInMonth(year, month)
    val firstOffset = Math.floorMod(Ymd(year, month, 1).weekdayIndex - weekStartDay, 7)
    // 只生成覆盖当前月的最少完整周数，月历高度随月份需要的周数动态变化。
    val cellCount = ((firstOffset + daysInMonth + 6) / 7) * 7
    val slots = ArrayList<DaySlot>(cellCount)
    var hasAnyShift = false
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
            index < firstOffset -> {
                m = if (month == 1) 12 else month - 1
                y = if (month == 1) year - 1 else year
                day = Ymd.daysInMonth(y, m) + (index - firstOffset + 1)
            }
            else -> {
                m = if (month == 12) 1 else month + 1
                y = if (month == 12) year + 1 else year
                day = index - firstOffset - daysInMonth + 1
            }
        }
        val date = Ymd(y, m, day)
        val isToday = date == today
        val template = roster.templateFor(date.epochDay)
        if (template != null) hasAnyShift = true
        val holiday = LegalHolidays.of(date).takeIf { showHolidays }
        val subLabel =
            calendarSubLabel(
                date = date,
                showHolidays = showHolidays,
                showLunar = showLunar,
                lunarStrings = strings.lunar,
                resolveString = strings.subLabelNames::get,
                holiday = holiday,
            )
        slots +=
            DaySlot(
                date = date,
                template = template,
                isToday = isToday,
                fade = if (!inMonth && !isToday) OUT_OF_MONTH_FADE else 1f,
                holiday = holiday,
                subLabel = subLabel,
            )
    }
    return MonthSlots(days = slots.toImmutableList(), reserveShiftSlot = hasAnyShift)
}

@Immutable
internal data class MeasuredCellText(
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
    reserveShiftSlot: Boolean,
    text: CellTextStyles,
    measurer: TextMeasurer,
    isActive: Boolean,
): MeasuredCellText {
    val template = slot.template
    val shiftColor = template?.let { ShiftPalette.color(it.colorArgb) }
    val fade = slot.fade
    val dayBadgeColor =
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
    val pillColor = shiftColor?.let { shiftPillBackgroundColor(it, text.isDark).faded(fade) }
    val dayStyle =
        when {
            isActive -> text.dayActive
            slot.isToday -> text.dayTodayInactive
            fade < 1f -> text.dayFaded
            else -> text.day
        }
    val dayLayout =
        remember(measurer, slot.date.day, dayStyle) {
            measurer.measure(slot.date.day.toString(), dayStyle)
        }
    val subLabelStyle = if (fade < 1f) text.subLabelFaded else text.subLabel
    val subLabelLayout =
        slot.subLabel?.let { label ->
            remember(measurer, label, subLabelStyle) {
                measurer.measure(label, subLabelStyle, maxLines = 1)
            }
        }
    val nameStyle = shiftColor?.let { color ->
        remember(color, text.name, text.onSurface, text.isDark, fade) {
            text.name.copy(
                color = shiftPillTextColor(color, text.onSurface, text.isDark).faded(fade),
            )
        }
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
        when {
            nameLayout != null -> nameLayout.size.height
            reserveShiftSlot ->
                remember(measurer, text.name) { measurer.measure("班", text.name, maxLines = 1) }
                    .size
                    .height
            else -> 0
        }
    return MeasuredCellText(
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
        reserveShiftSlot = reserveShiftSlot,
    )
}

internal fun Modifier.drawMeasuredCellText(
    measured: MeasuredCellText,
    measurer: TextMeasurer,
): Modifier = drawWithCache {
    val dayLayout = measured.dayLayout
    val dayBadgeDiameter =
        maxOf(TODAY_BADGE_MIN_DIAMETER.toPx(), dayLayout.size.height.toFloat() + 2.dp.toPx())
    val pillMarginH = SHIFT_PILL_MARGIN_H.toPx()
    val pillTextPadH = SHIFT_PILL_TEXT_PAD_H.toPx()
    val pillWidth = (size.width - pillMarginH * 2f).coerceAtLeast(0f)
    val maxSubWidth = (size.width - 4.dp.toPx()).coerceAtLeast(1f)
    val maxPillTextWidth = (pillWidth - pillTextPadH * 2f).coerceAtLeast(1f)

    val subLabelLayout =
        measureFitted(
            cached = measured.subLabelLayout,
            text = measured.subLabelText,
            style = measured.subLabelStyle,
            maxWidth = maxSubWidth,
            measurer = measurer,
        )
    val nameLayout =
        measureFitted(
            cached = measured.nameLayout,
            text = measured.nameText,
            style = measured.nameStyle,
            maxWidth = maxPillTextWidth,
            measurer = measurer,
        )

    val hasShiftSlot = nameLayout != null || measured.reserveShiftSlot
    val slotNameHeight = nameLayout?.size?.height ?: measured.defaultNameHeight
    var pillPadV = 2.dp.toPx()
    var dayToSub = if (subLabelLayout != null) 1.5.dp.toPx() else 0f
    var toPillGap = if (hasShiftSlot) (if (subLabelLayout != null) 2.5.dp else 4.dp).toPx() else 0f

    fun calcTotalHeight(): Float {
        val pillH = if (hasShiftSlot) slotNameHeight + pillPadV * 2f else 0f
        return dayBadgeDiameter +
            (subLabelLayout?.let { dayToSub + it.size.height } ?: 0f) +
            (if (hasShiftSlot) toPillGap + pillH else 0f)
    }

    val maxContentHeight = (size.height - 4.dp.toPx()).coerceAtLeast(0f)
    val initialHeight = calcTotalHeight()
    if (initialHeight > maxContentHeight) {
        var remaining = initialHeight - maxContentHeight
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
            dayToSub -= remaining.coerceAtMost((dayToSub - minDayToSub).coerceAtLeast(0f))
        }
    }

    val totalHeight = calcTotalHeight()
    // 取整到整像素，贴近 Compose 布局的整数摆放（半像素会带来可见的字形差异）
    val top = ((size.height - totalHeight) / 2f).roundToInt().toFloat()
    val dayCenter = Offset(size.width / 2f, top + dayBadgeDiameter / 2f)
    val dayX = ((size.width - dayLayout.size.width) / 2f).roundToInt().toFloat()
    val dayY = (top + (dayBadgeDiameter - dayLayout.size.height) / 2f).roundToInt().toFloat()
    var nextY = top + dayBadgeDiameter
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
    val pillRadius = minOf(SHIFT_PILL_RADIUS.toPx(), pillHeight / 2f)
    val nameX = nameLayout?.let { ((size.width - it.size.width) / 2f).roundToInt().toFloat() }
    val nameY = nameLayout?.let {
        (pillTop + (pillHeight - it.size.height) / 2f).roundToInt().toFloat()
    }

    onDrawBehind {
        if (dayBadgeColor != null) {
            drawCircle(color = dayBadgeColor, radius = dayBadgeDiameter / 2f, center = dayCenter)
        }
        drawText(dayLayout, topLeft = Offset(dayX, dayY))
        if (subLabelLayout != null && subLabelX != null && subLabelY != null) {
            drawText(subLabelLayout, topLeft = Offset(subLabelX, subLabelY))
        }
        if (pillColor != null && nameLayout != null && nameX != null && nameY != null) {
            drawRoundRect(
                color = pillColor,
                topLeft = Offset(pillMarginH, pillTop),
                size = Size(pillWidth, pillHeight),
                cornerRadius = CornerRadius(pillRadius, pillRadius),
            )
            drawText(nameLayout, topLeft = Offset(nameX, nameY))
        }
    }
}

private fun measureFitted(
    cached: TextLayoutResult?,
    text: String?,
    style: TextStyle?,
    maxWidth: Float,
    measurer: TextMeasurer,
): TextLayoutResult? {
    if (cached == null) return null
    if (text == null || style == null || cached.size.width <= maxWidth) return cached
    return measurer.measure(
        text = text,
        style = style,
        overflow = TextOverflow.Ellipsis,
        maxLines = 1,
        constraints = Constraints(maxWidth = maxWidth.toInt()),
    )
}
