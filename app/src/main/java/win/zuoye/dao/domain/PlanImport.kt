package win.zuoye.dao.domain

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList
import win.zuoye.dao.data.IdSource
import win.zuoye.dao.data.PlanDocument
import win.zuoye.dao.data.PlanShare
import win.zuoye.dao.data.Scheme
import win.zuoye.dao.data.SchemeGroup
import win.zuoye.dao.data.ShiftTemplate
import win.zuoye.dao.data.idSource

data class ImportResult(
    val templatesAdded: Int = 0,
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

    val newIds = idSource(now)
    val templateMerge = mergeTemplates(templates, payload.templates, newIds)
    val schemeMerge = mergeSchemes(schemes, payload.schemes, templateMerge.idMap, newIds, now)

    val importedActiveId =
        payload.activeSchemeId?.let { schemeMerge.idMap[it] }
            ?: payload.schemes.firstOrNull()?.let { schemeMerge.idMap[it.id] }
    val activated = activeSchemeId == null && importedActiveId != null

    val merged =
        copy(
            templates = templateMerge.templates,
            schemes = schemeMerge.schemes,
            activeSchemeId = if (activated) importedActiveId else activeSchemeId,
        )
    return merged to
        ImportResult(
            templatesAdded = templateMerge.added,
            schemesAdded = schemeMerge.added,
            schemesSkipped = schemeMerge.skipped,
            activated = activated,
        )
}

private class TemplateMergeResult(
    val templates: PersistentList<ShiftTemplate>,
    val idMap: Map<Long, Long>,
    val added: Int,
)

private class SchemeMergeResult(
    val schemes: PersistentList<Scheme>,
    val idMap: Map<Long, Long>,
    val added: Int,
    val skipped: Int,
)

private fun mergeTemplates(
    existingTemplates: ImmutableList<ShiftTemplate>,
    incomingTemplates: ImmutableList<ShiftTemplate>,
    newIds: IdSource,
): TemplateMergeResult {
    var merged = existingTemplates.toPersistentList()
    val idMap = HashMap<Long, Long>(incomingTemplates.size)
    var added = 0
    incomingTemplates.forEach { incoming ->
        val existing = merged.firstOrNull { it.sameContentAs(incoming) }
        if (existing != null) {
            idMap[incoming.id] = existing.id
        } else {
            val id = newIds.nextId()
            merged = merged.adding(incoming.copy(id = id))
            idMap[incoming.id] = id
            added++
        }
    }
    return TemplateMergeResult(merged, idMap, added)
}

private fun mergeSchemes(
    existingSchemes: ImmutableList<Scheme>,
    incomingSchemes: ImmutableList<Scheme>,
    templateIdMap: Map<Long, Long>,
    newIds: IdSource,
    now: Long,
): SchemeMergeResult {
    var merged = existingSchemes.toPersistentList()
    val usedNames = merged.mapTo(mutableSetOf()) { it.name }
    val idMap = HashMap<Long, Long>(incomingSchemes.size)
    var added = 0
    var skipped = 0
    incomingSchemes.forEach { incoming ->
        val dayIds = incoming.dayTemplateIds.mapNotNull { templateIdMap[it] }
        if (dayIds.size != incoming.dayTemplateIds.size) return@forEach
        val defaultIndex = incoming.groups.indexOfFirst { it.id == incoming.defaultGroupId }
        if (defaultIndex < 0) return@forEach

        val duplicate = merged.firstOrNull { it.sameConfigAs(incoming, dayIds, defaultIndex) }
        if (duplicate != null) {
            idMap[incoming.id] = duplicate.id
            skipped++
            return@forEach
        }
        val id = newIds.nextId()
        val remappedGroups =
            incoming.groups.map { group -> group.copy(id = newIds.nextId()) }.toImmutableList()
        merged =
            merged.adding(
                incoming.copy(
                    id = id,
                    name = uniqueName(incoming.name, usedNames),
                    dayTemplateIds = dayIds.toImmutableList(),
                    groups = remappedGroups,
                    defaultGroupId = remappedGroups[defaultIndex].id,
                    createdAt = now + added,
                ),
            )
        idMap[incoming.id] = id
        added++
    }
    return SchemeMergeResult(merged, idMap, added, skipped)
}

private fun Scheme.sameConfigAs(
    incoming: Scheme,
    remappedDayIds: List<Long>,
    incomingDefaultIndex: Int,
): Boolean =
    name == incoming.name &&
        cycleDays == incoming.cycleDays &&
        dayTemplateIds == remappedDayIds &&
        groups.sameGroupConfigAs(incoming.groups) &&
        groups.indexOfFirst { it.id == defaultGroupId } == incomingDefaultIndex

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
