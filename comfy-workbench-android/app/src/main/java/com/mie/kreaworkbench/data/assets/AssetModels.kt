package com.mie.kreaworkbench.data.assets

import org.json.JSONArray
import org.json.JSONObject

/**
 * 服务器图库（ComfyUI output 目录）的数据契约。
 *
 * 数据源是自研插件 comfyui-WYGZT 的 houtai 资产接口——它建在 ComfyUI 自带的
 * `user/comfyui.db`（assets / asset_contents）之上，能列出**所有** output 文件，
 * 而不只是本 App 生成的那些。没有这个插件时整个图库 tab 走降级说明页（见 AssetApi.probe）。
 *
 * 接口契约（全部是相对 baseUrl 的路径）：
 * - 列表  `GET /houtai/assets/query?source=output&limit=&offset=`
 * - 元数据 `GET /houtai/assets/meta?id=<id>&light=1`
 * - 评分  `POST /houtai/assets/rating  {"ids":[…],"rating":0..5}`
 * - 移走  `POST /houtai/assets/move  {"ids":[…],"folder":"_trash"}`（只挪进 _trash，绝不真删）
 *
 * 本文件只有纯函数与 data class，JVM 单测直接调用（见 AssetParseTest）。
 */

/** 「待删除」子目录名：删除只是把文件挪进 output/_trash，彻底删除由用户在电脑上手动做。 */
const val TRASH_FOLDER = "_trash"

/** query 接口单页上限（服务端 limit 夹在 1..200）。 */
const val GALLERY_PAGE_SIZE = 60

/** r1.4.0：图片文件夹（来自自研插件 /houtai/assets/folders）。 */
data class FolderEntry(val name: String, val path: String, val files: Int, val hasChildren: Boolean)

data class FolderListing(
    val root: String,
    val path: String,
    val parent: String,
    val files: Int,
    val folders: List<FolderEntry>,
)

/** r1.4.0：照片合并的逻辑分组。 */
data class AssetGroup(
    val id: String,
    val name: String,
    val coverId: String,
    val count: Int = 0,
)

data class RemoteAsset(
    val id: String,
    val name: String,
    val filename: String,
    val subfolder: String,
    val source: String,
    val kind: String,
    val mime: String?,
    val size: Long,
    val createdAt: Long?,
    /** 所属版本组（自研插件）。 */
    val groupId: String = "",
    val groupName: String = "",
    /** r1.4.1 版本组：组内成员数（非组 = 0）与是否当前封面。 */
    val groupCount: Int = 0,
    val isCover: Boolean = false,
    /** 服务端评分：0 = 未评分，1..5 星。 */
    val rating: Int = 0,
    /** 服务端收藏标记。 */
    val fav: Boolean = false,
) {
    /**
     * 是否图片：视频扩展名 / video mime 一律先排除（服务端偶尔对 webm 之类报 kind=image，
     * 不能只信 kind 字段），再看 kind 或 mime。相册过滤依赖它，视频绝不进相册。
     */
    val isImage: Boolean
        get() {
            val n = filename.lowercase()
            if (n.endsWith(".mp4") || n.endsWith(".webm") || n.endsWith(".mov") || n.endsWith(".mkv")) return false
            if (mime?.startsWith("video/") == true) return false
            return kind == "image" || mime?.startsWith("image/") == true
        }

    /** 已经在待删除目录里：列表不显示（服务端不会替我们隐藏，移动只改路径不动记录）。 */
    val inTrash: Boolean
        get() = subfolder.split('/').any { it.equals(TRASH_FOLDER, ignoreCase = true) }

    /** v2.2.0：相册只展示 output 来源（input/temp 等其他目录一律排除）；相册只看图片，视频一律不进相册。 */
    val showInAlbum: Boolean
        get() = !inTrash && source.equals("output", ignoreCase = true) && isImage

    /** 展示名：去掉扩展名，文件名太长时靠 Text 的 ellipsis 收。 */
    val displayName: String get() = filename.substringBeforeLast('.', filename)
}

data class AssetPage(
    val items: List<RemoteAsset>,
    val hasMore: Boolean,
    val total: Int?,
)

/** 一条资源（基座 / LoRA）。LoraManager 的栈式节点在服务端已按 active 过滤。 */
data class AssetResource(val type: String, val name: String, val weight: Double?) {
    val isLora: Boolean get() = type.equals("lora", ignoreCase = true)

    /** 基座模型只认 `type=checkpoint`，其他资源类型（vae/clip 等）不冒充基座。 */
    val isCheckpoint: Boolean get() = type.equals("checkpoint", ignoreCase = true)

    /** `Moss\style\x.safetensors` → `x`；只影响显示，写回不碰。 */
    val displayName: String
        get() {
            val file = name.replace('\\', '/').substringAfterLast('/')
            return file.substringBeforeLast('.', file)
        }
}

data class AssetParams(
    val seed: Long? = null,
    val steps: Int? = null,
    val cfg: Double? = null,
    val denoise: Double? = null,
    val sampler: String? = null,
    val scheduler: String? = null,
    val width: Int? = null,
    val height: Int? = null,
) {
    val isEmpty: Boolean
        get() = seed == null && steps == null && cfg == null && denoise == null &&
            sampler == null && scheduler == null && width == null && height == null
}

/** 一张图的生成参数：大图页的三项（基座 / LoRA / 提示词）都从这里取。 */
data class GenerationMeta(
    val id: String,
    val prompt: String?,
    val negative: String?,
    val title: String,
    val resources: List<AssetResource>,
    val params: AssetParams?,
    val hasWorkflow: Boolean,
) {
    val checkpoints: List<AssetResource> get() = resources.filter { it.isCheckpoint }
    val loras: List<AssetResource> get() = resources.filter { it.isLora }

    /** 基座显示名（可能为空：老图没存 workflow / 用了不认的加载器）。 */
    val checkpointName: String get() = checkpoints.firstOrNull()?.name.orEmpty()

    val isEmpty: Boolean
        get() = prompt.isNullOrBlank() && negative.isNullOrBlank() &&
            resources.isEmpty() && (params == null || params.isEmpty)
}

fun parseRemoteAsset(o: JSONObject): RemoteAsset? {
    val id = o.optString("id").trim()
    if (id.isEmpty()) return null
    val filename = o.optString("filename").trim().ifBlank { o.optString("name").trim() }
    if (filename.isEmpty()) return null
    return RemoteAsset(
        id = id,
        name = o.optString("name").trim().ifBlank { filename },
        filename = filename,
        subfolder = o.optString("subfolder").trim().trim('/'),
        source = o.optString("source").trim().ifBlank { "output" },
        kind = o.optString("kind").trim().ifBlank { "image" },
        mime = o.optString("mime_type").trim().takeIf { it.isNotEmpty() && it != "null" },
        size = o.optLong("size", 0L),
        createdAt = parseCreatedAt(o),
        groupId = o.optString("group_id", ""),
        groupName = o.optString("group_name", ""),
        groupCount = o.optInt("group_count", 0),
        isCover = o.optBoolean("is_cover", false),
        rating = o.optInt("rating", 0).coerceIn(0, 5),
        fav = o.optBoolean("fav", false),
    )
}

fun parseFolderListing(o: JSONObject): FolderListing {
    val arr = o.optJSONArray("folders") ?: JSONArray()
    val folders = (0 until arr.length()).mapNotNull { i ->
        arr.optJSONObject(i)?.let {
            FolderEntry(
                name = it.optString("name"),
                path = it.optString("path"),
                files = it.optInt("files", 0),
                hasChildren = it.optBoolean("has_children", false),
            )
        }
    }
    return FolderListing(
        root = o.optString("root", "output"),
        path = o.optString("path", ""),
        parent = o.optString("parent", ""),
        files = o.optInt("files", 0),
        folders = folders,
    )
}

/**
 * `created_at` 的形状与时区约定（相册按日期分组依赖它）：
 * - 数字：epoch 毫秒（老形状）；小于 1e11 的按 epoch **秒**放大（秒级时间戳只有 10 位）。
 * - 带时区的 ISO 字符串（`2026-12-14T14:48:43Z` / `...+00:00`）：按其时区解析。
 * - 无时区的 `"2026-12-14 14:48:43.406602"`（ComfyUI assets 表的形状）：这是 **UTC**，
 *   不是本地时间——界面分组时再转 Asia/Shanghai。早先按手机时区解释会让凌晨的图
 *   错位到前一天（上海时区下差 8 小时）。
 *
 * 解析失败返回 null——这类图归入「更早」组，不炸列表。
 */
private val CREATED_AT_FMT = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss[.SSSSSS]")

/** epoch 秒与毫秒的分界：秒级时间戳到 5138 年才够 1e11，毫秒级在 1973 年就已超过。 */
private const val EPOCH_SECONDS_CEILING = 100_000_000_000L

private fun epochToMillis(value: Long): Long? = when {
    value <= 0L -> null
    value < EPOCH_SECONDS_CEILING -> value * 1000L
    else -> value
}

fun parseCreatedAt(o: JSONObject): Long? {
    return when (val raw = o.opt("created_at")) {
        is Number -> epochToMillis(raw.toLong())
        is String -> {
            val s = raw.trim()
            if (s.isEmpty()) return null
            s.toLongOrNull()?.let { return epochToMillis(it) }
            runCatching { java.time.Instant.parse(s).toEpochMilli() }.getOrNull()
                ?: runCatching { java.time.OffsetDateTime.parse(s).toInstant().toEpochMilli() }.getOrNull()
                ?: runCatching {
                    java.time.LocalDateTime.parse(s, CREATED_AT_FMT)
                        .toInstant(java.time.ZoneOffset.UTC)
                        .toEpochMilli()
                }.getOrNull()
                ?: runCatching {
                    java.time.LocalDateTime.parse(s)
                        .toInstant(java.time.ZoneOffset.UTC)
                        .toEpochMilli()
                }.getOrNull()
        }
        else -> null
    }
}

fun parseAssetPage(o: JSONObject): AssetPage {
    val arr = o.optJSONArray("assets") ?: JSONArray()
    val out = ArrayList<RemoteAsset>(arr.length())
    for (i in 0 until arr.length()) {
        val item = arr.optJSONObject(i) ?: continue
        parseRemoteAsset(item)?.let { out.add(it) }
    }
    return AssetPage(
        items = out,
        hasMore = o.optBoolean("has_more", false),
        total = if (o.has("total") && !o.isNull("total")) o.optInt("total", 0) else null,
    )
}

/** params 字段守卫：缺失 / JSON null / 非数字一律 null，绝不把缺失读成 0 展示。 */
private fun JSONObject.optLongOrNull(key: String): Long? =
    if (!has(key) || isNull(key)) null else optLong(key, Long.MIN_VALUE).takeIf { it != Long.MIN_VALUE }

private fun JSONObject.optIntOrNull(key: String): Int? =
    if (!has(key) || isNull(key)) null else optInt(key, Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE }

private fun JSONObject.optDoubleOrNull(key: String): Double? =
    if (!has(key) || isNull(key)) null else optDouble(key, Double.NaN).takeIf { !it.isNaN() }

fun parseGenerationMeta(o: JSONObject): GenerationMeta {
    val params = o.optJSONObject("params")
    val res = ArrayList<AssetResource>()
    o.optJSONArray("resources")?.let { arr ->
        for (i in 0 until arr.length()) {
            val r = arr.optJSONObject(i) ?: continue
            val name = r.optString("name").trim()
            if (name.isEmpty()) continue
            res.add(
                AssetResource(
                    type = r.optString("type").trim().ifBlank { "lora" },
                    name = name,
                    weight = if (r.has("weight") && !r.isNull("weight")) r.optDouble("weight") else null,
                ),
            )
        }
    }
    return GenerationMeta(
        id = o.optString("id"),
        prompt = o.optString("prompt").trim().takeIf { it.isNotEmpty() && it != "null" },
        negative = o.optString("negative_prompt").trim().takeIf { it.isNotEmpty() && it != "null" },
        title = o.optString("title").trim(),
        resources = res,
        params = params?.let {
            AssetParams(
                seed = it.optLongOrNull("seed") ?: it.optLongOrNull("noise_seed"),
                steps = it.optIntOrNull("steps"),
                cfg = it.optDoubleOrNull("cfg"),
                denoise = it.optDoubleOrNull("denoise"),
                sampler = it.optString("sampler_name").takeIf { s -> s.isNotBlank() && s != "null" }
                    ?: it.optString("sampler").takeIf { s -> s.isNotBlank() && s != "null" },
                scheduler = it.optString("scheduler").takeIf { s -> s.isNotBlank() && s != "null" },
                width = it.optIntOrNull("width"),
                height = it.optIntOrNull("height"),
            )
        },
        hasWorkflow = o.optBoolean("has_workflow", false),
    )
}

/**
 * 图片地址。**必须传 [base]**（`http://ip:8188`）：`imageUrl()` 给的是以 `/` 开头的相对路径，
 * 忘了拼就是 `/view?...` 这种没有 scheme 的地址，Coil 会直接放弃加载（界面一片空白，
 * 但同一页的参数走 API、照常显示——v1.0 第一版就是这么挂的）。
 *
 * r1.2.2：**不再给 `/view` 加 `preview=webp;72`**。实测（本机 1440×2560 PNG，3.4MB）：
 * - 带 preview：ComfyUI 在 aiohttp 事件循环里同步 `Image.open` + 全尺寸 webp 重编码，
 *   每张 ~1.1s 且**阻塞整个事件循环**，瀑布流 N 张就是串行 N 秒；
 * - 不带 preview：直接静态文件流式返回，~10–20ms，解码/缩放交给手机端 Coil（`.size(540)`）。
 * Waxa 自己的网页相册对图片也是 `/waxa/media/thumb` → 302 到同一个 `/view` 原文件，
 * 所以浏览器才快。
 *
 * [thumb] 参数保留只为调用签名兼容（缩略图和大图同址，靠 Coil 的磁盘/内存缓存复用）。
 */
@Suppress("UNUSED_PARAMETER")
fun assetViewUrl(asset: RemoteAsset, base: String, thumb: Boolean = false): String {
    if (base.isBlank()) return ""
    // 不用 Transfer.imageUrl：它把 `+` 当空格（form 编码）、把 `/` 也编码成 `%2F`，
    // 多级子目录会被当成一个目录名。这里按路径段编码，分隔符保留。
    val fn = encPath(asset.filename)
    val sub = asset.subfolder.split('/').filter { it.isNotBlank() }.joinToString("/") { encPath(it) }
    val type = encPath(asset.source.ifBlank { "output" })
    return base.trimEnd('/') + "/view?filename=$fn&subfolder=$sub&type=$type"
}

private fun encPath(s: String): String =
    java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")

/** 单条移走结果（服务端是逐个 move，部分失败也算成功，给计数）。 */
data class MoveOutcome(val moved: Int, val failed: Int, val firstError: String?) {
    val ok: Boolean get() = failed == 0
}

fun parseMoveOutcome(o: JSONObject): MoveOutcome {
    val errors = o.optJSONArray("errors")
    val first = errors?.optJSONObject(0)?.optString("error")?.takeIf { it.isNotBlank() }
    return MoveOutcome(
        moved = o.optInt("moved", 0),
        failed = o.optInt("failed", 0),
        firstError = first,
    )
}
