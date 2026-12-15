package win.zuoye.dao.domain

import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import win.zuoye.dao.data.IdSource
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.PlanShare
import win.zuoye.dao.data.SchemeGroup
import win.zuoye.dao.data.ShiftTemplate
import win.zuoye.dao.data.usedIds

data class ImportResult(
    val templatesAdded: Int = 0,
    val templatesReused: Int = 0,
    val schemesAdded: Int = 0,
    val schemesSkipped: Int = 0,
    val activated: Boolean = false,
) {
    val changed: Boolean
        get() = templatesAdded > 0 || schemesAdded > 0
}

/**
 * 合并分享的排班方案：
 * - 班次按内容（名称、时间、颜色、休班）去重，复用本机已有模板并重映射引用 ID
 * - 方案按名称、周期、班组配置、默认班组与日序去重，重复则跳过，同名不同内容自动加序号
 * - 本机已有启用方案时保持不变，否则自动启用导入的方案
 */
fun PlanDocument.importPlan(
    payload: PlanShare,
    now: Long = System.currentTimeMillis(),
): Pair<PlanDocument, ImportResult> {
    if (payload.templates.isEmpty() && payload.schemes.isEmpty()) return this to ImportResult()

    val newIds = IdSource(usedIds(), now)

    var mergedTemplates = templates.toPersistentList()
    val templateIdMap = HashMap<Long, Long>(payload.templates.size)
    var templatesAdded = 0
    var templatesReused = 0
    payload.templates.forEach { incoming ->
        val existing = mergedTemplates.firstOrNull { it.sameContentAs(incoming) }
        if (existing != null) {
            templateIdMap[incoming.id] = existing.id
            templatesReused++
        } else {
            val id = newIds.nextId()
            mergedTemplates = mergedTemplates.adding(incoming.copy(id = id))
            templateIdMap[incoming.id] = id
            templatesAdded++
        }
    }

    var mergedSchemes = schemes.toPersistentList()
    val usedNames = mergedSchemes.mapTo(mutableSetOf()) { it.name }
    val schemeIdMap = HashMap<Long, Long>(payload.schemes.size)
    var schemesAdded = 0
    var schemesSkipped = 0
    payload.schemes.forEach { incoming ->
        val dayIds = incoming.dayTemplateIds.mapNotNull { templateIdMap[it] }
        if (dayIds.size != incoming.dayTemplateIds.size) return@forEach // 引用了缺失的班次，跳过
        val incomingGroups = incoming.groups
        val incomingDefaultIndex = incomingGroups.indexOfFirst { it.id == incoming.defaultGroupId }
        if (incomingDefaultIndex < 0) return@forEach
        val duplicate = mergedSchemes.firstOrNull {
            it.cycleDays == incoming.cycleDays &&
                it.groups.sameGroupConfigAs(incomingGroups) &&
                it.groups.indexOfFirst { group -> group.id == it.defaultGroupId } ==
                    incomingDefaultIndex &&
                it.dayTemplateIds == dayIds &&
                it.name == incoming.name
        }
        if (duplicate != null) {
            schemeIdMap[incoming.id] = duplicate.id
            schemesSkipped++
            return@forEach
        }
        val id = newIds.nextId()
        val remappedGroups =
            incomingGroups.map { group -> group.copy(id = newIds.nextId()) }.toImmutableList()
        mergedSchemes =
            mergedSchemes.adding(
                incoming.copy(
                    id = id,
                    name = uniqueName(incoming.name, usedNames),
                    dayTemplateIds = dayIds.toImmutableList(),
                    groups = remappedGroups,
                    defaultGroupId = remappedGroups[incomingDefaultIndex].id,
                    createdAt = now + schemesAdded,
                ),
            )
        schemeIdMap[incoming.id] = id
        schemesAdded++
    }

    val importedActiveId =
        payload.activeSchemeId?.let { schemeIdMap[it] }
            ?: payload.schemes.firstOrNull()?.let { schemeIdMap[it.id] }
    val activated = activeSchemeId == null && importedActiveId != null

    val merged =
        copy(
            templates = mergedTemplates,
            schemes = mergedSchemes,
            activeSchemeId = if (activated) importedActiveId else activeSchemeId,
        )
    return merged to
        ImportResult(
            templatesAdded = templatesAdded,
            templatesReused = templatesReused,
            schemesAdded = schemesAdded,
            schemesSkipped = schemesSkipped,
            activated = activated,
        )
}

private fun ShiftTemplate.sameContentAs(other: ShiftTemplate): Boolean =
    name == other.name &&
        startMinute == other.startMinute &&
        endMinute == other.endMinute &&
        colorArgb == other.colorArgb &&
        isRest == other.isRest

private fun List<SchemeGroup>.sameGroupConfigAs(other: List<SchemeGroup>): Boolean =
    size == other.size &&
        zip(other).all { (left, right) ->
            left.name == right.name && left.anchorEpochDay == right.anchorEpochDay
        }

private fun uniqueName(base: String, used: MutableSet<String>): String {
    if (used.add(base)) return base
    var index = 2
    while (!used.add("$base ($index)")) index++
    return "$base ($index)"
}
