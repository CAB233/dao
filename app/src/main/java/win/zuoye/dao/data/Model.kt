package win.zuoye.dao.data

import androidx.compose.runtime.Immutable
import java.util.Locale
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.Serializable

/** 班次模板；起止时间为当天 0:00 起的分钟数，非休班且 end <= start 视为跨零点夜班。 */
@Immutable
@Serializable
data class ShiftTemplate(
    val id: Long,
    val name: String,
    val startMinute: Int = 0,
    val endMinute: Int = 0,
    val colorArgb: Int,
    val isRest: Boolean = false,
) {
    fun crossesMidnight(): Boolean = !isRest && endMinute <= startMinute

    companion object {
        const val MAX_MINUTE_OF_DAY = 24 * 60 - 1

        fun format(minuteOfDay: Int): String =
            String.format(Locale.ROOT, "%02d:%02d", minuteOfDay / 60, minuteOfDay % 60)
    }
}

@Immutable
@Serializable
data class SchemeGroup(
    val id: Long,
    val name: String,
    val anchorEpochDay: Long,
)

@Immutable
@Serializable
data class Scheme(
    val id: Long,
    val name: String,
    val cycleDays: Int,
    @Serializable(with = ImmutableListSerializer::class) val dayTemplateIds: ImmutableList<Long>,
    val createdAt: Long,
    @Serializable(with = ImmutableListSerializer::class) val groups: ImmutableList<SchemeGroup>,
    val defaultGroupId: Long,
) {
    companion object {
        const val MIN_COUNT = 1
        const val MAX_COUNT = 99
        const val MAX_COUNT_DIGITS = 2
        val VALID_COUNT_RANGE = MIN_COUNT..MAX_COUNT
    }
}

fun Scheme.defaultGroup(): SchemeGroup? = groups.firstOrNull { it.id == defaultGroupId }

fun Scheme.primaryAnchorEpochDay(): Long? = defaultGroup()?.anchorEpochDay

/** 日历中节假日与农历信息的显示方式。 */
@Serializable
enum class CalendarViewMode(
    val showHolidays: Boolean,
    val showLunar: Boolean,
) {
    HOLIDAYS_ONLY(showHolidays = true, showLunar = false),
    LUNAR_ONLY(showHolidays = false, showLunar = true),
    NONE(showHolidays = false, showLunar = false),
    ALL(showHolidays = true, showLunar = true),
}

@Serializable
enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM,
}

@Serializable
enum class UiStyle {
    MIUIX,
    COUI,
}

@Serializable
enum class UpdateChannel(val urlPrefix: String) {
    GITHUB(urlPrefix = ""),
    MIRROR(urlPrefix = "https://gh-proxy.com/"),
}

/** 应用持久化根文档；[overrides] 预留按日期（epochDay 字符串）覆盖班次。 */
@Immutable
@Serializable
data class PlanDocument(
    @Serializable(with = ImmutableListSerializer::class)
    val templates: ImmutableList<ShiftTemplate> = persistentListOf(),
    @Serializable(with = ImmutableListSerializer::class)
    val schemes: ImmutableList<Scheme> = persistentListOf(),
    val activeSchemeId: Long? = null,
    @Serializable(with = ImmutableMapSerializer::class)
    val overrides: ImmutableMap<String, Long> = persistentMapOf(),
    /** 用户跳过首次引导后置位，避免每次启动都进引导。 */
    val onboardingDone: Boolean = false,
    /** 一周第一天：0 = 周一，依次到 6 = 周日。 */
    val weekStartDay: Int = 0,
    val calendarViewMode: CalendarViewMode = CalendarViewMode.ALL,
    val checkUpdatesOnLaunch: Boolean = true,
    val updateChannel: UpdateChannel = UpdateChannel.MIRROR,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val uiStyle: UiStyle = UiStyle.MIUIX,
) {
    fun activeScheme(): Scheme? = schemes.firstOrNull { it.id == activeSchemeId }

    fun templateById(id: Long): ShiftTemplate? = templates.firstOrNull { it.id == id }
}

/** 移除指定方案；若当前启用方案被移除则顺位启用剩余首项。 */
fun PlanDocument.withoutSchemes(ids: Set<Long>): PlanDocument {
    val remaining = schemes.filterNot { it.id in ids }.toImmutableList()
    return copy(
        schemes = remaining,
        activeSchemeId =
            activeSchemeId?.takeIf { id -> remaining.any { it.id == id } }
                ?: remaining.firstOrNull()?.id,
    )
}
