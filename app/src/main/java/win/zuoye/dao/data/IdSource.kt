package win.zuoye.dao.data

/** 文档内单调递增的唯一 ID 分配器，以当前时间戳和已有最大 ID 之后为起点。 */
internal class IdSource(maxUsedId: Long, now: Long = System.currentTimeMillis()) {
    private var next = maxOf(now, maxUsedId) + 1

    fun nextId(): Long = next++
}

internal fun PlanDocument.idSource(now: Long = System.currentTimeMillis()): IdSource {
    var maxId = 0L
    templates.forEach { if (it.id > maxId) maxId = it.id }
    schemes.forEach { scheme ->
        if (scheme.id > maxId) maxId = scheme.id
        scheme.groups.forEach { if (it.id > maxId) maxId = it.id }
    }
    return IdSource(maxId, now)
}
