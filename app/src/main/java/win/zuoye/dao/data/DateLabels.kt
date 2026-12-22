package win.zuoye.dao.data

import android.content.res.Resources
import com.tyme.solar.SolarDay
import win.zuoye.dao.R

/** 农历日期；[daysInMonth] 用于判断除夕。 */
private data class LunarDate(
    val month: Int,
    val day: Int,
    val isLeapMonth: Boolean,
    val daysInMonth: Int,
)

internal data class LunarStrings(
    val months: List<String>,
    val days: List<String>,
    val leap: String,
    val format: String,
) {
    companion object {
        fun from(resources: Resources): LunarStrings =
            LunarStrings(
                months = resources.getStringArray(R.array.lunar_month_names).toList(),
                days = resources.getStringArray(R.array.lunar_day_names).toList(),
                leap = resources.getString(R.string.lunar_leap),
                format = resources.getString(R.string.lunar_date, "%1\$s", "%2\$s", "%3\$s"),
            )
    }
}

private fun lunarDate(solar: SolarDay): LunarDate {
    val lunar = solar.getLunarDay()
    return LunarDate(
        month = kotlin.math.abs(lunar.month),
        day = lunar.day,
        isLeapMonth = lunar.month < 0,
        daysInMonth = lunar.lunarMonth.dayCount,
    )
}

/** 农历标签：初一显示月份，其余日期显示日名。 */
private fun lunarLabel(lunar: LunarDate, strings: LunarStrings): String {
    val dayName = strings.days.getOrElse(lunar.day - 1) { lunar.day.toString() }
    if (lunar.day != 1) return dayName
    val leapPrefix = if (lunar.isLeapMonth) strings.leap else ""
    val monthName = strings.months.getOrElse(lunar.month - 1) { lunar.month.toString() }
    return strings.format
        .replace("%1\$s", leapPrefix)
        .replace("%2\$s", monthName)
        .replace("%3\$s", dayName)
}

/**
 * 解析日历单元格副标签文案。
 *
 * 优先级：法定节假日名称日 → 农历传统节日 → 清明节（开启节假日时）→ 二十四节气（开启农历时）→ 其他公历节日 → 农历日期。
 */
internal fun calendarSubLabel(
    date: Ymd,
    showHolidays: Boolean,
    showLunar: Boolean,
    lunarStrings: LunarStrings,
    resolveString: (Int) -> String?,
    holiday: LegalHolidays.HolidayDay?,
): String? {
    if (!showHolidays && !showLunar) return null
    val solar = SolarDay.fromYmd(date.year, date.month, date.day)
    val lunar = lunarDate(solar)
    val termName =
        if (showLunar || (date.month == 4 && date.day in 4..6)) {
            solarTermName(solar)
        } else {
            null
        }
    val resId =
        calendarSubLabelRes(
            date = date,
            lunar = lunar,
            termName = termName,
            holiday = holiday,
            showHolidays = showHolidays,
            showLunar = showLunar,
        )
    if (resId != null) return resolveString(resId)
    return if (showLunar) lunarLabel(lunar, lunarStrings) else null
}

private fun calendarSubLabelRes(
    date: Ymd,
    lunar: LunarDate,
    termName: String?,
    holiday: LegalHolidays.HolidayDay?,
    showHolidays: Boolean,
    showLunar: Boolean,
): Int? {
    if (showHolidays) {
        holiday
            ?.takeIf { it.isNameDay }
            ?.let {
                return it.name.stringRes()
            }
        // 闰月里的同名农历日期不算节日（闰五月初五不是端午）；公历节日与节气不受闰月影响
        if (!lunar.isLeapMonth) {
            lunarFestivalRes(lunar)?.let {
                return it
            }
        }
        // 清明是节气而不是固定日期：开启节假日时始终优先显示“清明节”，不依赖法定节假日数据年份范围
        if (termName == "清明") return R.string.holiday_qingming
    }
    if (showLunar && termName != null) {
        SOLAR_TERM_RES[termName]?.let {
            return it
        }
    }
    if (showHolidays) {
        return solarFestivalRes(date)
    }
    return null
}

private fun lunarFestivalRes(lunar: LunarDate): Int? {
    if (lunar.month == 12 && lunar.day >= lunar.daysInMonth) return R.string.holiday_new_year_eve
    return LUNAR_FESTIVAL_RES[monthDayKey(lunar.month, lunar.day)]
}

private fun solarFestivalRes(date: Ymd): Int? =
    SOLAR_FESTIVAL_RES[monthDayKey(date.month, date.day)]
        ?: when {
            date.month == 5 && date.weekdayIndex == 6 && date.day in 8..14 ->
                R.string.holiday_mothers_day
            date.month == 6 && date.weekdayIndex == 6 && date.day in 15..21 ->
                R.string.holiday_fathers_day
            date.month == 11 && date.weekdayIndex == 3 && date.day in 22..28 ->
                R.string.holiday_thanksgiving
            else -> null
        }

private fun solarTermName(solar: SolarDay): String? {
    val termDay = solar.getTermDay()
    return if (termDay.dayIndex == 0) termDay.getSolarTerm().getName() else null
}

private fun monthDayKey(month: Int, day: Int): Int = month * 100 + day

private val LUNAR_FESTIVAL_RES: Map<Int, Int> =
    mapOf(
        monthDayKey(1, 1) to R.string.holiday_spring_festival,
        monthDayKey(1, 15) to R.string.holiday_lantern_festival,
        monthDayKey(2, 2) to R.string.holiday_dragon_heads_raising,
        monthDayKey(5, 5) to R.string.holiday_dragon_boat,
        monthDayKey(7, 7) to R.string.holiday_qixi,
        monthDayKey(7, 15) to R.string.holiday_ghost_festival,
        monthDayKey(8, 15) to R.string.holiday_mid_autumn,
        monthDayKey(9, 9) to R.string.holiday_double_ninth,
        monthDayKey(12, 8) to R.string.holiday_laba,
    )

private val SOLAR_FESTIVAL_RES: Map<Int, Int> =
    mapOf(
        monthDayKey(1, 1) to R.string.holiday_new_year,
        monthDayKey(2, 14) to R.string.holiday_valentines,
        monthDayKey(3, 8) to R.string.holiday_womens_day,
        monthDayKey(4, 1) to R.string.holiday_april_fools,
        monthDayKey(5, 1) to R.string.holiday_labor_day,
        monthDayKey(6, 1) to R.string.holiday_childrens_day,
        monthDayKey(10, 1) to R.string.holiday_national_day,
        monthDayKey(10, 31) to R.string.holiday_halloween,
        monthDayKey(12, 25) to R.string.holiday_christmas,
    )

private val SOLAR_TERM_RES: Map<String, Int> =
    mapOf(
        "小寒" to R.string.solar_term_minor_cold,
        "大寒" to R.string.solar_term_major_cold,
        "立春" to R.string.solar_term_start_of_spring,
        "雨水" to R.string.solar_term_rain_water,
        "惊蛰" to R.string.solar_term_awakening_of_insects,
        "春分" to R.string.solar_term_spring_equinox,
        "清明" to R.string.solar_term_qingming,
        "谷雨" to R.string.solar_term_grain_rain,
        "立夏" to R.string.solar_term_start_of_summer,
        "小满" to R.string.solar_term_grain_buds,
        "芒种" to R.string.solar_term_grain_in_ear,
        "夏至" to R.string.solar_term_summer_solstice,
        "小暑" to R.string.solar_term_minor_heat,
        "大暑" to R.string.solar_term_major_heat,
        "立秋" to R.string.solar_term_start_of_autumn,
        "处暑" to R.string.solar_term_end_of_heat,
        "白露" to R.string.solar_term_white_dew,
        "秋分" to R.string.solar_term_autumn_equinox,
        "寒露" to R.string.solar_term_cold_dew,
        "霜降" to R.string.solar_term_frosts_descent,
        "立冬" to R.string.solar_term_start_of_winter,
        "小雪" to R.string.solar_term_minor_snow,
        "大雪" to R.string.solar_term_major_snow,
        "冬至" to R.string.solar_term_winter_solstice,
    )

/** 日历副标签可能用到的全部节日与节气字符串资源，供月历一次性预加载。 */
internal val CALENDAR_SUB_LABEL_RES_IDS: List<Int> = buildSet {
    addAll(LUNAR_FESTIVAL_RES.values)
    add(R.string.holiday_new_year_eve)
    add(R.string.holiday_qingming)
    addAll(SOLAR_FESTIVAL_RES.values)
    add(R.string.holiday_mothers_day)
    add(R.string.holiday_fathers_day)
    add(R.string.holiday_thanksgiving)
    addAll(SOLAR_TERM_RES.values)
}
    .toList()

internal fun LegalHolidays.HolidayName.stringRes(): Int =
    when (this) {
        LegalHolidays.HolidayName.NEW_YEAR -> R.string.holiday_new_year
        LegalHolidays.HolidayName.SPRING_FESTIVAL -> R.string.holiday_spring_festival
        LegalHolidays.HolidayName.QINGMING -> R.string.holiday_qingming
        LegalHolidays.HolidayName.LABOR_DAY -> R.string.holiday_labor_day
        LegalHolidays.HolidayName.DRAGON_BOAT -> R.string.holiday_dragon_boat
        LegalHolidays.HolidayName.MID_AUTUMN -> R.string.holiday_mid_autumn
        LegalHolidays.HolidayName.NATIONAL_DAY -> R.string.holiday_national_day
    }
