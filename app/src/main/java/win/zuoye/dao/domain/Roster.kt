package win.zuoye.dao.domain

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableMap
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.ShiftTemplate
import win.zuoye.dao.data.primaryAnchorEpochDay

@Immutable data class ResolvedShift(val template: ShiftTemplate, val isOverride: Boolean)

/** 预索引的当前方案排班查询器，避免按日遍历模板与班组列表。 */
@Immutable
class Roster
private constructor(
    private val templatesById: ImmutableMap<Long, ShiftTemplate>,
    private val overrides: ImmutableMap<String, Long>,
    private val cycleDays: Int,
    private val dayTemplateIds: ImmutableList<Long>,
    private val defaultAnchorEpochDay: Long?,
) {
    /** 默认班组下该日期的班次模板；需要区分换班覆盖时用 [resolve]。 */
    fun templateFor(epochDay: Long): ShiftTemplate? = defaultAnchorEpochDay?.let {
        templateFor(epochDay, it)
    }

    /** 使用指定班组的基准日期查询该日期的班次。 */
    fun templateFor(epochDay: Long, anchorEpochDay: Long): ShiftTemplate? =
        overrideTemplate(epochDay) ?: cycleTemplateFor(epochDay, anchorEpochDay)

    /** 任意日期的班次结果：换班覆盖优先，其次按 (日期 − 锚点) mod 周期推导。 */
    fun resolve(epochDay: Long): ResolvedShift? {
        overrideTemplate(epochDay)?.let {
            return ResolvedShift(it, isOverride = true)
        }
        val anchor = defaultAnchorEpochDay ?: return null
        val template = cycleTemplateFor(epochDay, anchor) ?: return null
        return ResolvedShift(template, isOverride = false)
    }

    /** 当天在本周期中的序号（1 起）；无周期或默认班组锚点时为 null。 */
    fun cycleDay(epochDay: Long): Int? {
        val anchor = defaultAnchorEpochDay ?: return null
        if (cycleDays <= 0) return null
        return (epochDay - anchor).mod(cycleDays) + 1
    }

    /** 周期总天数；无激活方案时为 0。 */
    val cycleLength: Int
        get() = cycleDays

    private fun overrideTemplate(epochDay: Long): ShiftTemplate? {
        // 避免无覆盖时分配 epochDay 字符串。
        if (overrides.isEmpty()) return null
        return overrides[epochDay.toString()]?.let(templatesById::get)
    }

    private fun cycleTemplateFor(epochDay: Long, anchorEpochDay: Long): ShiftTemplate? {
        if (cycleDays <= 0) return null
        val index = (epochDay - anchorEpochDay).mod(cycleDays)
        val templateId = dayTemplateIds.getOrNull(index) ?: return null
        return templatesById[templateId]
    }

    companion object {
        fun of(doc: PlanDocument): Roster {
            val scheme = doc.activeScheme()
            return Roster(
                templatesById = doc.templates.associateBy { it.id }.toImmutableMap(),
                overrides = doc.overrides,
                cycleDays = scheme?.cycleDays ?: 0,
                dayTemplateIds = scheme?.dayTemplateIds ?: persistentListOf(),
                defaultAnchorEpochDay = scheme?.primaryAnchorEpochDay(),
            )
        }
    }
}
