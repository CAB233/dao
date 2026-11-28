package win.zuoye.dao.widget

import android.content.Context
import win.zuoye.dao.R
import win.zuoye.dao.data.LegalHolidays
import win.zuoye.dao.data.LunarStrings
import win.zuoye.dao.data.Ymd
import win.zuoye.dao.data.holidayNameRes
import win.zuoye.dao.data.lunarDate
import win.zuoye.dao.data.lunarLabel

internal data class WidgetDayLabels(
    val holiday: LegalHolidays.HolidayDay?,
    val detail: String?,
)

/** 缓存单次小组件更新内的节日与农历标签。 */
internal class WidgetDateLabels(
    private val context: Context,
    private val showHolidays: Boolean,
    private val showLunar: Boolean,
) {
    private val strings by
        lazy(LazyThreadSafetyMode.NONE) {
            LunarStrings(
                months = context.resources.getStringArray(R.array.lunar_month_names).toList(),
                days = context.resources.getStringArray(R.array.lunar_day_names).toList(),
                leap = context.getString(R.string.lunar_leap),
                format = context.getString(R.string.lunar_date, "%1\$s", "%2\$s", "%3\$s"),
            )
        }

    private val holidayNames = HashMap<Int, String>()
    private val cache = HashMap<Long, WidgetDayLabels>()

    fun resolve(date: Ymd): WidgetDayLabels {
        if (!showHolidays && !showLunar) return EMPTY
        return cache.getOrPut(date.epochDay) { compute(date) }
    }

    private fun compute(date: Ymd): WidgetDayLabels {
        val holiday = if (showHolidays) LegalHolidays.of(date.epochDay) else null
        val lunar = lunarDate(date)
        val holidayName =
            if (showHolidays) {
                holidayNameRes(date, lunar, holiday)?.let { resId ->
                    holidayNames.getOrPut(resId) { context.getString(resId) }
                }
            } else {
                null
            }
        val detail = holidayName ?: if (showLunar) lunarLabel(lunar, strings) else null
        return WidgetDayLabels(holiday = holiday, detail = detail)
    }

    private companion object {
        val EMPTY = WidgetDayLabels(holiday = null, detail = null)
    }
}
