package win.zuoye.dao.data

import androidx.compose.runtime.Immutable
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import java.util.zip.Inflater
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** 分享/导入用的排班配置载荷（不含本机引导状态、换班覆盖等个人数据）。 */
@Immutable
data class PlanShare(
    val templates: ImmutableList<ShiftTemplate> = persistentListOf(),
    val schemes: ImmutableList<Scheme> = persistentListOf(),
    val activeSchemeId: Long? = null,
)

/** 紧凑分享载荷编解码：短字段 JSON → deflate → base64url。 */
object PlanShareCodec {

    private const val PAYLOAD_PREFIX = "DAO1:"
    private const val SCHEME_ID_BASE = 1_000_000L
    private const val GROUP_ID_BASE = 2_000_000L
    private const val MAX_INPUT_CHARS = 1_500_000
    private const val MAX_COMPRESSED_BYTES = 256 * 1024
    private const val MAX_INFLATED_BYTES = 1024 * 1024
    private const val MAX_TEMPLATES = 512
    private const val MAX_SCHEMES = 128
    private const val MAX_GROUPS_PER_SCHEME = 99
    private const val MAX_NAME_LENGTH = 200

    private val compactJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        explicitNulls = false
    }

    private val legacyJson = Json { ignoreUnknownKeys = true }

    @OptIn(ExperimentalEncodingApi::class)
    private val base64 = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)

    fun encodePayload(payload: PlanShare): String {
        require(payload.isValid()) { "Invalid plan share payload" }
        val raw = compactJson.encodeToString(payload.toCompactPlan()).encodeToByteArray()
        return PAYLOAD_PREFIX + base64.encode(deflate(raw))
    }

    /** 从紧凑载荷、分享文本或旧版完整 JSON 中解析排班配置。 */
    fun decode(text: String): PlanShare? {
        if (text.length > MAX_INPUT_CHARS) return null
        val marker = text.indexOf(PAYLOAD_PREFIX)
        if (marker >= 0) {
            val token =
                text.substring(marker + PAYLOAD_PREFIX.length).takeWhile { !it.isWhitespace() }
            return decodePayload(token)
        }
        val surrogate =
            runCatching { legacyJson.decodeFromString<PlanShareSurrogate>(text.trim()) }.getOrNull()
                ?: return null
        return surrogate.toPlanShare().takeIf { it.isValid() }
    }

    private fun decodePayload(token: String): PlanShare? {
        val trimmed = token.trim().removePrefix(PAYLOAD_PREFIX)
        if (trimmed.isEmpty() || trimmed.length > MAX_INPUT_CHARS) return null
        val compressed = runCatching { base64.decode(trimmed) }.getOrNull() ?: return null
        if (compressed.size > MAX_COMPRESSED_BYTES) return null
        val inflated = inflate(compressed) ?: return null
        val compact =
            runCatching { compactJson.decodeFromString<CompactPlan>(inflated.decodeToString()) }
                .getOrNull() ?: return null
        if (!compact.withinDecodeLimits()) return null
        return compact.toPlanShare()?.takeIf { it.isValid() }
    }

    private fun PlanShare.toCompactPlan(): CompactPlan {
        val exportedTemplates =
            if (schemes.isEmpty()) {
                templates
            } else {
                val usedIds = schemes.flatMap { it.dayTemplateIds }.toSet()
                templates.filter { it.id in usedIds }
            }
        val indexOf =
            exportedTemplates.withIndex().associate { (index, template) -> template.id to index }
        return CompactPlan(
            templates =
                exportedTemplates.map {
                    CompactTemplate(it.name, it.startMinute, it.endMinute, it.colorArgb, it.isRest)
                },
            schemes =
                schemes.map { scheme ->
                    CompactScheme(
                        name = scheme.name,
                        cycleDays = scheme.cycleDays,
                        days = scheme.dayTemplateIds.map { indexOf[it] ?: -1 },
                        groups = scheme.groups.map { CompactGroup(it.name, it.anchorEpochDay) },
                        defaultGroup =
                            scheme.groups.indexOfFirst { it.id == scheme.defaultGroupId },
                    )
                },
            active =
                activeSchemeId?.let { id ->
                    schemes.indexOfFirst { it.id == id }.takeIf { it >= 0 }
                },
        )
    }

    private fun CompactPlan.toPlanShare(): PlanShare? {
        // 使用互不重叠的临时 ID 重建；导入时按内容去重并重新分配本机 ID。
        val decodedTemplates =
            templates
                .mapIndexed { index, t ->
                    ShiftTemplate(
                        id = index.toLong(),
                        name = t.name,
                        startMinute = t.start,
                        endMinute = t.end,
                        colorArgb = t.color,
                        isRest = t.isRest,
                    )
                }
                .toImmutableList()
        val decodedSchemes =
            schemes
                .mapIndexed { index, s ->
                    val decodedGroups =
                        s.groups
                            .mapIndexed { groupIndex, group ->
                                SchemeGroup(
                                    id = GROUP_ID_BASE + index * 1_000L + groupIndex,
                                    name = group.name,
                                    anchorEpochDay = group.anchor,
                                )
                            }
                            .toImmutableList()
                    val defaultGroup = decodedGroups.getOrNull(s.defaultGroup) ?: return null
                    Scheme(
                        id = SCHEME_ID_BASE + index,
                        name = s.name,
                        cycleDays = s.cycleDays,
                        dayTemplateIds = s.days.map { it.toLong() }.toImmutableList(),
                        createdAt = SCHEME_ID_BASE + index,
                        groups = decodedGroups,
                        defaultGroupId = defaultGroup.id,
                    )
                }
                .toImmutableList()
        return PlanShare(
            templates = decodedTemplates,
            schemes = decodedSchemes,
            activeSchemeId = active?.let { decodedSchemes.getOrNull(it)?.id },
        )
    }

    private fun deflate(input: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION, true)
        return try {
            deflater.setInput(input)
            deflater.finish()
            val out = ByteArrayOutputStream(input.size)
            val buffer = ByteArray(256)
            while (!deflater.finished()) {
                out.write(buffer, 0, deflater.deflate(buffer))
            }
            out.toByteArray()
        } finally {
            deflater.end()
        }
    }

    private fun inflate(input: ByteArray): ByteArray? = runCatching {
        val inflater = Inflater(true)
        try {
            inflater.setInput(input)
            val out = ByteArrayOutputStream((input.size * 4).coerceAtMost(MAX_INFLATED_BYTES))
            val buffer = ByteArray(4096)
            while (!inflater.finished()) {
                val read = inflater.inflate(buffer)
                if (read <= 0 || out.size() + read > MAX_INFLATED_BYTES) return@runCatching null
                out.write(buffer, 0, read)
            }
            out.toByteArray()
        } finally {
            inflater.end()
        }
    }
        .getOrNull()

    private fun CompactPlan.withinDecodeLimits(): Boolean =
        templates.size <= MAX_TEMPLATES &&
            schemes.size <= MAX_SCHEMES &&
            (active == null || active in schemes.indices) &&
            schemes.all {
                it.cycleDays in Scheme.VALID_COUNT_RANGE &&
                    it.days.size == it.cycleDays &&
                    it.groups.size in 1..MAX_GROUPS_PER_SCHEME &&
                    it.defaultGroup in it.groups.indices
            }

    private fun PlanShare.isValid(): Boolean {
        if (templates.isEmpty() && schemes.isEmpty()) return false
        if (templates.size > MAX_TEMPLATES || schemes.size > MAX_SCHEMES) return false
        val templateIdSet = templates.mapTo(HashSet(templates.size)) { it.id }
        if (templateIdSet.size != templates.size) return false
        if (
            templates.any {
                !validName(it.name) ||
                    it.startMinute !in 0..ShiftTemplate.MAX_MINUTE_OF_DAY ||
                    it.endMinute !in 0..ShiftTemplate.MAX_MINUTE_OF_DAY
            }
        ) {
            return false
        }
        val schemeIdSet = schemes.mapTo(HashSet(schemes.size)) { it.id }
        if (schemeIdSet.size != schemes.size) return false
        if (activeSchemeId != null && activeSchemeId !in schemeIdSet) return false
        return schemes.all { scheme ->
            val groupIdSet = scheme.groups.mapTo(HashSet(scheme.groups.size)) { it.id }
            validName(scheme.name) &&
                scheme.cycleDays in Scheme.VALID_COUNT_RANGE &&
                scheme.dayTemplateIds.size == scheme.cycleDays &&
                scheme.dayTemplateIds.all { it in templateIdSet } &&
                scheme.groups.size in 1..MAX_GROUPS_PER_SCHEME &&
                groupIdSet.size == scheme.groups.size &&
                scheme.defaultGroupId in groupIdSet &&
                scheme.groups.all { validName(it.name) }
        }
    }

    private fun validName(name: String): Boolean =
        name.isNotBlank() && name.length <= MAX_NAME_LENGTH
}

@Serializable
private class PlanShareSurrogate(
    val templates: List<ShiftTemplate> = emptyList(),
    val schemes: List<Scheme> = emptyList(),
    val activeSchemeId: Long? = null,
) {
    fun toPlanShare(): PlanShare =
        PlanShare(
            templates = templates.toImmutableList(),
            schemes = schemes.toImmutableList(),
            activeSchemeId = activeSchemeId,
        )
}

/** 取出可分享的配置；指定 [schemeId] 时仅包含该方案及其用到的班次。 */
fun PlanDocument.toShare(schemeId: Long? = null): PlanShare {
    val picked = if (schemeId == null) schemes else schemes.filter { it.id == schemeId }
    val usedTemplateIds = picked.flatMap { it.dayTemplateIds }.toSet()
    return PlanShare(
        templates = templates.filter { it.id in usedTemplateIds }.toImmutableList(),
        schemes = picked.toImmutableList(),
        activeSchemeId = activeSchemeId?.takeIf { id -> picked.any { it.id == id } },
    )
}

@Serializable
private class CompactTemplate(
    val name: String,
    val start: Int,
    val end: Int,
    val color: Int,
    val isRest: Boolean = false,
)

@Serializable
private class CompactScheme(
    val name: String,
    val cycleDays: Int,
    val days: List<Int>,
    val groups: List<CompactGroup>,
    val defaultGroup: Int,
)

@Serializable
private class CompactGroup(
    val name: String,
    val anchor: Long,
)

@Serializable
private class CompactPlan(
    val templates: List<CompactTemplate> = emptyList(),
    val schemes: List<CompactScheme> = emptyList(),
    val active: Int? = null,
)
