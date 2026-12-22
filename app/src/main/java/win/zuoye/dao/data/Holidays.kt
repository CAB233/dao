package win.zuoye.dao.data

import com.tyme.solar.SolarDay

/** 由 Tyme 提供的法定节假日与调休上班日。 */
object LegalHolidays {

    enum class HolidayName {
        NEW_YEAR,
        SPRING_FESTIVAL,
        QINGMING,
        LABOR_DAY,
        DRAGON_BOAT,
        MID_AUTUMN,
        NATIONAL_DAY,
    }

    /** 某天的节假日属性；[isMakeupWorkday] 为 true 时显示「班」，否则显示「休」。 */
    data class HolidayDay(
        val name: HolidayName,
        val isMakeupWorkday: Boolean,
        /** 仅节日本日显示名称，连续假期的其他日期只显示休/班角标。 */
        val isNameDay: Boolean = false,
    )

    fun of(date: Ymd): HolidayDay? {
        val solar = SolarDay.fromYmd(date.year, date.month, date.day)
        val holiday = solar.getLegalHoliday() ?: return null
        val rawName = holiday.getName()
        val isWork = holiday.work
        if (rawName == "国庆中秋") {
            return when {
                !isWork && solar.month == 10 && solar.day == 1 ->
                    HolidayDay(HolidayName.NATIONAL_DAY, isMakeupWorkday = false, isNameDay = true)
                !isWork && isMidAutumn(solar) ->
                    HolidayDay(HolidayName.MID_AUTUMN, isMakeupWorkday = false, isNameDay = true)
                else ->
                    HolidayDay(
                        HolidayName.NATIONAL_DAY,
                        isMakeupWorkday = isWork,
                        isNameDay = false,
                    )
            }
        }
        val name = rawName.toHolidayName() ?: return null
        return HolidayDay(
            name = name,
            isMakeupWorkday = isWork,
            isNameDay = !isWork && isHolidayNameDay(solar, name),
        )
    }

    private fun isMidAutumn(solar: SolarDay): Boolean =
        solar.getLunarDay().let { it.month == 8 && it.day == 15 }

    private fun isHolidayNameDay(solar: SolarDay, name: HolidayName): Boolean =
        when (name) {
            HolidayName.NEW_YEAR -> solar.month == 1 && solar.day == 1
            HolidayName.SPRING_FESTIVAL -> solar.getLunarDay().let { it.month == 1 && it.day == 1 }
            HolidayName.QINGMING ->
                solar.getTermDay().let { it.dayIndex == 0 && it.getSolarTerm().getName() == "清明" }
            HolidayName.LABOR_DAY -> solar.month == 5 && solar.day == 1
            HolidayName.DRAGON_BOAT -> solar.getLunarDay().let { it.month == 5 && it.day == 5 }
            HolidayName.MID_AUTUMN -> isMidAutumn(solar)
            HolidayName.NATIONAL_DAY -> solar.month == 10 && solar.day == 1
        }

    private fun String.toHolidayName(): HolidayName? =
        when (this) {
            "元旦" -> HolidayName.NEW_YEAR
            "春节" -> HolidayName.SPRING_FESTIVAL
            "清明节" -> HolidayName.QINGMING
            "劳动节" -> HolidayName.LABOR_DAY
            "端午节" -> HolidayName.DRAGON_BOAT
            "中秋节" -> HolidayName.MID_AUTUMN
            "国庆节" -> HolidayName.NATIONAL_DAY
            else -> null
        }
}
