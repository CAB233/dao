package win.zuoye.dao.widget

import android.content.Context
import win.zuoye.dao.data.CALENDAR_SUB_LABEL_RES_IDS
import win.zuoye.dao.data.LegalHolidays
import win.zuoye.dao.data.LunarStrings
import win.zuoye.dao.data.Ymd
import win.zuoye.dao.data.calendarSubLabel

internal data class WidgetDayLabels(
    val holiday: LegalHolidays.HolidayDay?,
    val detail: String?,
)

internal class WidgetDateLabels(
    private val context: Context,
    private val showHolidays: Boolean,
    private val showLunar: Boolean,
) {
    private val strings by lazy(LazyThreadSafetyMode.NONE) { LunarStrings.from(context.resources) }
    private val labelNames = HashMap<Int, String>(CALENDAR_SUB_LABEL_RES_IDS.size)
    private val cache = HashMap<Long, WidgetDayLabels>()

    fun resolve(date: Ymd): WidgetDayLabels {
        if (!showHolidays && !showLunar) return EMPTY
        return cache.getOrPut(date.epochDay) { compute(date) }
    }

    private fun compute(date: Ymd): WidgetDayLabels {
        val holiday = if (showHolidays) LegalHolidays.of(date) else null
        val detail =
            calendarSubLabel(
                date = date,
                showHolidays = showHolidays,
                showLunar = showLunar,
                lunarStrings = strings,
                resolveString = { resId ->
                    labelNames.getOrPut(resId) { context.getString(resId) }
                },
                holiday = holiday,
            )
        return WidgetDayLabels(holiday = holiday, detail = detail)
    }

    private companion object {
        val EMPTY = WidgetDayLabels(holiday = null, detail = null)
    }
}
