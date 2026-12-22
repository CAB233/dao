package win.zuoye.dao.data

import com.tyme.solar.SolarDay
import win.zuoye.dao.R

/** 农历日期；[daysInMonth] 用于判断除夕。 */
private data class LunarDate(
    val month: Int,
    val day: Int,
    val isLeapMonth: Boolean,
    val daysInMonth: Int,
)

/** 农历格式化所需的本地化文案。 */
internal data class LunarStrings(
    val months: List<String>,
    val days: List<String>,
    val leap: String,
    val format: String,
)

private fun lunarDate(solar: SolarDay): LunarDate {
    val lunar = solar.getLunarDay()
    val lunarMonth = lunar.lunarMonth
    return LunarDate(
        month = kotlin.math.abs(lunar.month),
        day = lunar.day,
        isLeapMonth = lunar.month < 0,
        daysInMonth = lunarMonth.dayCount,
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
    holiday: LegalHolidays.HolidayDay? = if (showHolidays) LegalHolidays.of(date) else null,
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
        solarTermRes(termName)?.let {
            return it
        }
    }
    if (showHolidays) {
        return solarFestivalRes(date)
    }
    return null
}

private fun lunarFestivalRes(lunar: LunarDate): Int? =
    when {
        lunar.month == 1 && lunar.day == 1 -> R.string.holiday_spring_festival
        lunar.month == 1 && lunar.day == 15 -> R.string.holiday_lantern_festival
        lunar.month == 2 && lunar.day == 2 -> R.string.holiday_dragon_heads_raising
        lunar.month == 5 && lunar.day == 5 -> R.string.holiday_dragon_boat
        lunar.month == 7 && lunar.day == 7 -> R.string.holiday_qixi
        lunar.month == 7 && lunar.day == 15 -> R.string.holiday_ghost_festival
        lunar.month == 8 && lunar.day == 15 -> R.string.holiday_mid_autumn
        lunar.month == 9 && lunar.day == 9 -> R.string.holiday_double_ninth
        lunar.month == 12 && lunar.day == 8 -> R.string.holiday_laba
        lunar.month == 12 && lunar.day >= lunar.daysInMonth -> R.string.holiday_new_year_eve
        else -> null
    }

private fun solarFestivalRes(date: Ymd): Int? =
    when {
        date.month == 1 && date.day == 1 -> R.string.holiday_new_year
        date.month == 2 && date.day == 14 -> R.string.holiday_valentines
        date.month == 3 && date.day == 8 -> R.string.holiday_womens_day
        date.month == 4 && date.day == 1 -> R.string.holiday_april_fools
        date.month == 5 && date.day == 1 -> R.string.holiday_labor_day
        date.month == 6 && date.day == 1 -> R.string.holiday_childrens_day
        date.month == 10 && date.day == 1 -> R.string.holiday_national_day
        date.month == 10 && date.day == 31 -> R.string.holiday_halloween
        date.month == 12 && date.day == 25 -> R.string.holiday_christmas
        date.month == 5 && date.weekdayIndex == 6 && date.day in 8..14 ->
            R.string.holiday_mothers_day
        date.month == 6 && date.weekdayIndex == 6 && date.day in 15..21 ->
            R.string.holiday_fathers_day
        date.month == 11 && date.weekdayIndex == 3 && date.day in 22..28 ->
            R.string.holiday_thanksgiving
        else -> null
    }

/** 当日恰好为节气交节日时返回节气中文名，否则返回 null。 */
private fun solarTermName(solar: SolarDay): String? {
    val termDay = solar.getTermDay()
    return if (termDay.dayIndex == 0) termDay.getSolarTerm().getName() else null
}

private fun solarTermRes(termName: String): Int? =
    when (termName) {
        "小寒" -> R.string.solar_term_minor_cold
        "大寒" -> R.string.solar_term_major_cold
        "立春" -> R.string.solar_term_start_of_spring
        "雨水" -> R.string.solar_term_rain_water
        "惊蛰" -> R.string.solar_term_awakening_of_insects
        "春分" -> R.string.solar_term_spring_equinox
        "清明" -> R.string.solar_term_qingming
        "谷雨" -> R.string.solar_term_grain_rain
        "立夏" -> R.string.solar_term_start_of_summer
        "小满" -> R.string.solar_term_grain_buds
        "芒种" -> R.string.solar_term_grain_in_ear
        "夏至" -> R.string.solar_term_summer_solstice
        "小暑" -> R.string.solar_term_minor_heat
        "大暑" -> R.string.solar_term_major_heat
        "立秋" -> R.string.solar_term_start_of_autumn
        "处暑" -> R.string.solar_term_end_of_heat
        "白露" -> R.string.solar_term_white_dew
        "秋分" -> R.string.solar_term_autumn_equinox
        "寒露" -> R.string.solar_term_cold_dew
        "霜降" -> R.string.solar_term_frosts_descent
        "立冬" -> R.string.solar_term_start_of_winter
        "小雪" -> R.string.solar_term_minor_snow
        "大雪" -> R.string.solar_term_major_snow
        "冬至" -> R.string.solar_term_winter_solstice
        else -> null
    }

/** 日历副标签可能用到的全部节日与节气字符串资源，供月历一次性预加载。 */
internal val CALENDAR_SUB_LABEL_RES_IDS: List<Int> =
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
        R.string.solar_term_minor_cold,
        R.string.solar_term_major_cold,
        R.string.solar_term_start_of_spring,
        R.string.solar_term_rain_water,
        R.string.solar_term_awakening_of_insects,
        R.string.solar_term_spring_equinox,
        R.string.solar_term_qingming,
        R.string.solar_term_grain_rain,
        R.string.solar_term_start_of_summer,
        R.string.solar_term_grain_buds,
        R.string.solar_term_grain_in_ear,
        R.string.solar_term_summer_solstice,
        R.string.solar_term_minor_heat,
        R.string.solar_term_major_heat,
        R.string.solar_term_start_of_autumn,
        R.string.solar_term_end_of_heat,
        R.string.solar_term_white_dew,
        R.string.solar_term_autumn_equinox,
        R.string.solar_term_cold_dew,
        R.string.solar_term_frosts_descent,
        R.string.solar_term_start_of_winter,
        R.string.solar_term_minor_snow,
        R.string.solar_term_major_snow,
        R.string.solar_term_winter_solstice,
    )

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
