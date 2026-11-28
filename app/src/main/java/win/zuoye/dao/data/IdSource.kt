package win.zuoye.dao.data

/** 文档里出现过的全部 ID：班次模板、方案、班组。 */
internal fun PlanDocument.usedIds(): Set<Long> = buildSet {
    templates.forEach { add(it.id) }
    schemes.forEach { scheme ->
        add(scheme.id)
        scheme.groups.forEach { add(it.id) }
    }
}

/** 文档内单调递增的唯一 ID 分配器，以当前时间戳和已有最大 ID 之后为起点。 */
internal class IdSource(
    used: Collection<Long> = emptyList(),
    now: Long = System.currentTimeMillis(),
) {
    private var next = maxOf(now, used.maxOrNull() ?: 0L) + 1

    fun nextId(): Long = next++
}
