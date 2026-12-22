package com.mie.kreaworkbench.ui.screens.gallery

import com.mie.kreaworkbench.data.assets.RemoteAsset
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * 相册改版的纯逻辑：模型识别、分组、搜索、排序与统计。
 *
 * 全部是无 Android 依赖的纯函数，JVM 单测直接覆盖（见 GalleryGroupingTest）。
 * 界面层只负责把 [GallerySection] 的描述符翻成本地化标题。
 */

/** 相册分组方式（分段控件三档）。 */
enum class GalleryGroupMode { DATE, MODEL, RATING }

/** 组内排序：最新（创建时间倒序）/ 评分（高分优先，同分再按最新）。 */
enum class GallerySort { NEWEST, RATING }

/** 按文件名识别出的基座模型家族；[OTHER] 为未识别。 */
enum class GalleryModelKind(val label: String) {
    MOSS("Moss"),
    KREA2("Krea2"),
    QWEN21("Qwen2.1"),
    OTHER(""),
}

/**
 * 模型关键词（不分大小写）。同一文件名命中多个关键词时，取**最先出现**者归类
 * （例如 `moss_krea2_0001.png` 归 Moss，`krea2_moss_0001.png` 归 Krea2）。
 *
 * Qwen2.1 的常见写法：`qwen2.1` / `Qwen-Image-2.1` / `Qwen2_1` / `qwen_image_2_1` / `qwen21`。
 */
private val MODEL_PATTERNS: List<Pair<GalleryModelKind, Regex>> = listOf(
    GalleryModelKind.MOSS to Regex("""moss""", RegexOption.IGNORE_CASE),
    GalleryModelKind.KREA2 to Regex("""krea[\s_-]?2(?![0-9])""", RegexOption.IGNORE_CASE),
    GalleryModelKind.QWEN21 to Regex(
        """qwen(?:[\s_-]?image)?[\s_-]?2[._-]1(?![0-9])|qwen[\s_-]?21(?![0-9])""",
        RegexOption.IGNORE_CASE,
    ),
)

/** 从文件名识别模型家族；无命中归 [GalleryModelKind.OTHER]。 */
fun detectGalleryModel(filename: String): GalleryModelKind {
    var best: GalleryModelKind = GalleryModelKind.OTHER
    var bestIndex = Int.MAX_VALUE
    var bestLength = -1
    for ((kind, pattern) in MODEL_PATTERNS) {
        val match = pattern.find(filename) ?: continue
        val index = match.range.first
        val length = match.value.length
        // 先出现者胜；同位置起步时更长的命中更具体（如 qwen-image-2.1 对 moss 的同位竞争不存在，仅作确定性兜底）
        if (index < bestIndex || (index == bestIndex && length > bestLength)) {
            best = kind
            bestIndex = index
            bestLength = length
        }
    }
    return best
}

/** 相册日期一律按上海时区切分：服务端 created_at 是 UTC，先转 Asia/Shanghai 再取日期。 */
val GALLERY_ZONE: ZoneId = ZoneId.of("Asia/Shanghai")

/** 创建时间（epoch 毫秒，UTC）→ 上海时区的日期；时间缺失返回 null（归入「更早」）。 */
fun galleryDateOf(createdAtMs: Long?): LocalDate? =
    createdAtMs?.let { Instant.ofEpochMilli(it).atZone(GALLERY_ZONE).toLocalDate() }

/** 上海时区的今天（日期分组「今天 / 昨天」判定用）。 */
fun galleryToday(): LocalDate = LocalDate.now(GALLERY_ZONE)

/**
 * 一个分组段。[key] 是折叠状态与列表 key 用的稳定键（带模式前缀，切换模式不串）；
 * [date] / [model] / [rating] 三者恰有一个非空，界面据此生成标题。
 */
data class GallerySection(
    val key: String,
    val date: LocalDate? = null,
    /** 日期分组里时间缺失的「更早」组（此时 [date] 为 null）。 */
    val unknownDate: Boolean = false,
    val model: GalleryModelKind? = null,
    val rating: Int? = null,
    val items: List<RemoteAsset>,
)

/** 组内排序比较器：最新在前；评分排序时高分在前、同分最新在前；时间缺失沉底。 */
private fun galleryComparator(sort: GallerySort): Comparator<RemoteAsset> =
    when (sort) {
        GallerySort.NEWEST -> compareByDescending<RemoteAsset> { it.createdAt ?: Long.MIN_VALUE }
            .thenBy { it.filename.lowercase() }
        GallerySort.RATING -> compareByDescending<RemoteAsset> { it.rating }
            .thenByDescending { it.createdAt ?: Long.MIN_VALUE }
            .thenBy { it.filename.lowercase() }
    }

/**
 * 按 [mode] 分组、组内按 [sort] 排序。空组不返回。
 * - DATE：上海时区日期倒序，时间缺失的「更早」组殿后；
 * - MODEL：Moss → Krea2 → Qwen2.1 → 其他；
 * - RATING：5 星 → 1 星 → 未评分。
 */
fun groupGalleryAssets(
    items: List<RemoteAsset>,
    mode: GalleryGroupMode,
    sort: GallerySort,
): List<GallerySection> {
    if (items.isEmpty()) return emptyList()
    val cmp = galleryComparator(sort)
    return when (mode) {
        GalleryGroupMode.DATE -> {
            val byDate = items.groupBy { galleryDateOf(it.createdAt) }
            val dates = byDate.keys.filterNotNull().sortedDescending()
            buildList {
                dates.forEach { date ->
                    add(
                        GallerySection(
                            key = "date-$date",
                            date = date,
                            items = byDate.getValue(date).sortedWith(cmp),
                        ),
                    )
                }
                byDate[null]?.let { unknown ->
                    add(
                        GallerySection(
                            key = "date-unknown",
                            unknownDate = true,
                            items = unknown.sortedWith(cmp),
                        ),
                    )
                }
            }
        }
        GalleryGroupMode.MODEL -> {
            val byModel = items.groupBy { detectGalleryModel(it.filename) }
            GalleryModelKind.entries.mapNotNull { kind ->
                byModel[kind]?.takeIf { it.isNotEmpty() }?.let { group ->
                    GallerySection(
                        key = "model-${kind.name}",
                        model = kind,
                        items = group.sortedWith(cmp),
                    )
                }
            }
        }
        GalleryGroupMode.RATING -> {
            val byRating = items.groupBy { it.rating.coerceIn(0, 5) }
            (5 downTo 0).mapNotNull { stars ->
                byRating[stars]?.takeIf { it.isNotEmpty() }?.let { group ->
                    GallerySection(
                        key = "rating-$stars",
                        rating = stars,
                        items = group.sortedWith(cmp),
                    )
                }
            }
        }
    }
}

/** 文件名搜索：匹配文件名 / 展示名 / 子目录 / 版本组名，不分大小写；空查询返回原列表。 */
fun filterGalleryAssets(items: List<RemoteAsset>, query: String): List<RemoteAsset> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return items
    return items.filter { asset ->
        asset.filename.lowercase().contains(q) ||
            asset.name.lowercase().contains(q) ||
            asset.subfolder.lowercase().contains(q) ||
            asset.groupName.lowercase().contains(q)
    }
}

/** 顶部统计条数据：总张数、各模型数、已评分张数、平均分（只算已评分；无人评分时为 null）。 */
data class GalleryStats(
    val total: Int,
    val byModel: Map<GalleryModelKind, Int>,
    val rated: Int,
    val averageRating: Double?,
    /** 评分分布：键 5..0（含未评分），缺档为 0。 */
    val byRating: Map<Int, Int>,
) {
    fun countOf(kind: GalleryModelKind): Int = byModel[kind] ?: 0
}

fun galleryStats(items: List<RemoteAsset>): GalleryStats {
    val byModel = items.groupingBy { detectGalleryModel(it.filename) }.eachCount()
    val ratedItems = items.filter { it.rating in 1..5 }
    val byRating = (5 downTo 0).associateWith { stars ->
        items.count { it.rating.coerceIn(0, 5) == stars }
    }
    return GalleryStats(
        total = items.size,
        byModel = byModel,
        rated = ratedItems.size,
        averageRating = if (ratedItems.isEmpty()) {
            null
        } else {
            ratedItems.sumOf { it.rating }.toDouble() / ratedItems.size
        },
        byRating = byRating,
    )
}

/** LoRA 强度等两位小数展示（Locale.US，避免逗号小数点）。 */
fun formatWeight2(value: Double): String = String.format(java.util.Locale.US, "%.2f", value)

/** CFG / Denoise 展示：保留至多两位小数，去掉无意义的尾零（1.0 → "1.0"，0.75 → "0.75"）。 */
fun formatParamNumber(value: Double): String {
    val two = formatWeight2(value)
    return when {
        two.endsWith("00") -> two.dropLast(1)
        two.endsWith("0") -> two.dropLast(1)
        else -> two
    }
}
