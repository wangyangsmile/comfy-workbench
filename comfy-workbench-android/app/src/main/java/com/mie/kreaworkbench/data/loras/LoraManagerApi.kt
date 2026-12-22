package com.mie.kreaworkbench.data.loras

import com.mie.kreaworkbench.data.api.callJson
import com.mie.kreaworkbench.data.api.jsonBody
import com.mie.kreaworkbench.data.api.jsonClient
import com.mie.kreaworkbench.data.settings.SettingsStore
import com.mie.kreaworkbench.data.api.baseUrl
import com.mie.kreaworkbench.data.workflows.loraManagerName
import okhttp3.Interceptor
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/** LoRA Manager 列表/详情里的一条 LoRA。 */
data class LmItem(
    val filePath: String,
    val modelName: String,
    val fileName: String,
    val folder: String,
    val baseModel: String = "",
    val previewUrl: String = "",
    val previewNsfw: Int = 0,
    val favorite: Boolean = false,
    val exclude: Boolean = false,
    val usageCount: Int = 0,
    val tags: List<String> = emptyList(),
    val notes: String = "",
    val fromCivitai: Boolean = false,
    val civitaiModelId: Long = 0L,
    val civitaiModelName: String = "",
    val creator: String = "",
    val sha256: String = "",
    val fileSize: Long = 0L,
    val modified: Double = 0.0,
) {
    /**
     * 写入 LoRA stack 的 Manager 写法：`folder/file_name`（正斜杠，去扩展名）。
     * 必须用真实文件名（file_name），不能用展示标题（model_name）——
     * 标题可以是 "A" 而文件是 "aaa.safetensors"，栈里写标题会找不到文件。
     */
    val stackName: String
        get() = loraManagerName(if (folder.isBlank()) fileName else "$folder/$fileName")

    /** details / trigger-words 接口接受的 name（相对文件名，去扩展名）。 */
    val lookupName: String
        get() = if (folder.isBlank()) fileName else "$folder/$fileName"

    val ext: String
        get() = filePath.substringAfterLast('.', "safetensors").ifBlank { "safetensors" }
}

data class LmPage(
    val items: List<LmItem>,
    val total: Int,
    val page: Int,
    val totalPages: Int,
)

data class LmRef(val relativePath: String, val modelName: String)

/** folder-index 的树节点；name 为该层文件夹名（根为 ""）。 */
class LmFolder(
    val name: String,
    val relativePath: String,
    val count: Int,
    val folders: List<LmFolder>,
    val items: List<LmRef>,
) {
    fun find(path: String): LmFolder? {
        val target = path.trim('/')
        if (target.isEmpty()) return this
        var node: LmFolder = this
        for (seg in target.split('/').filter { it.isNotBlank() }) {
            node = node.folders.firstOrNull { it.name == seg } ?: return null
        }
        return node
    }
}

data class LmDetail(
    val item: LmItem,
    val triggers: List<String> = emptyList(),
)

fun normalFolder(raw: String): String =
    raw.replace('\\', '/').trim('/').let { parts -> parts.split('/').filter { it.isNotBlank() }.joinToString("/") }

fun parseLmItem(o: JSONObject): LmItem {
    val civ = o.optJSONObject("civitai")
    val creator = civ?.optJSONObject("creator")
    val filePath = o.optString("file_path")
    val fileName = o.optString("file_name").ifBlank {
        filePath.replace('\\', '/').substringAfterLast('/')
    }
    return LmItem(
        filePath = filePath,
        modelName = o.optString("model_name").ifBlank { fileName },
        fileName = fileName,
        folder = normalFolder(o.optString("folder")),
        baseModel = o.optString("base_model"),
        previewUrl = o.optString("preview_url"),
        previewNsfw = o.optInt("preview_nsfw_level", 0),
        favorite = o.optBoolean("favorite", false),
        exclude = o.optBoolean("exclude", false),
        usageCount = o.optInt("usage_count", 0),
        tags = stringList(o.optJSONArray("tags")),
        notes = o.optString("notes"),
        fromCivitai = o.optBoolean("from_civitai", false),
        civitaiModelId = civ?.optLong("modelId", 0L) ?: 0L,
        civitaiModelName = civ?.optString("name") ?: "",
        creator = creator?.optString("username") ?: "",
        sha256 = o.optString("sha256"),
        fileSize = o.optLong("file_size", 0L),
        modified = o.optDouble("modified", 0.0),
    )
}

/**
 * 详情 metadata 的备注合并：metadata 明确带 notes（哪怕是空串，即用户已清空）就用它，
 * 没带这个字段才回落列表项的备注。
 */
fun detailNotes(meta: JSONObject, fallback: String): String =
    if (meta.has("notes") && !meta.isNull("notes")) meta.optString("notes") else fallback

fun parseLmPage(o: JSONObject): LmPage {
    val arr = o.optJSONArray("items") ?: JSONArray()
    val items = ArrayList<LmItem>(arr.length())
    for (i in 0 until arr.length()) {
        val item = arr.optJSONObject(i) ?: continue
        items += parseLmItem(item)
    }
    return LmPage(
        items = items,
        total = o.optInt("total", items.size),
        page = o.optInt("page", 1),
        totalPages = o.optInt("total_pages", 1).coerceAtLeast(1),
    )
}

fun parseLmFolder(raw: JSONObject): LmFolder = parseLmFolderNode("", "", raw)

private fun parseLmFolderNode(name: String, path: String, raw: JSONObject): LmFolder {
    val foldersObj = raw.optJSONObject("folders")
    val folders = ArrayList<LmFolder>()
    if (foldersObj != null) {
        val keys = foldersObj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val child = foldersObj.optJSONObject(key) ?: continue
            val childPath = if (path.isBlank()) key else "$path/$key"
            folders += parseLmFolderNode(key, childPath, child)
        }
    }
    folders.sortBy { it.name.lowercase() }
    val itemsArr = raw.optJSONArray("items") ?: JSONArray()
    val items = ArrayList<LmRef>(itemsArr.length())
    for (i in 0 until itemsArr.length()) {
        val it = itemsArr.optJSONObject(i) ?: continue
        items += LmRef(
            relativePath = it.optString("relative_path"),
            modelName = it.optString("model_name"),
        )
    }
    return LmFolder(name, path, raw.optInt("count", 0), folders, items)
}

fun stringList(arr: JSONArray?): List<String> {
    if (arr == null) return emptyList()
    val out = ArrayList<String>(arr.length())
    for (i in 0 until arr.length()) {
        val s = arr.optString(i)
        if (s.isNotBlank()) out += s
    }
    return out
}

/** 列表排序（v2.2.0：只保留使用次数，高→低 / 低→高）。 */
enum class LmSort(val query: String) {
    USAGE_DESC("usage:desc"),
    USAGE_ASC("usage:asc"),
}

/** LoRA Manager 插件的 HTTP API 客户端。 */
class LoraManagerApi(
    private val settings: SettingsStore,
    auth: Interceptor? = null,
) {
    private val http = jsonClient(auth)
    private var cachedBase: String? = null
    private var roots: List<String> = emptyList()

    private suspend fun base(): String {
        cachedBase?.let { if (it.isNotBlank()) return it }
        val u = settings.baseUrl().trimEnd('/')
        cachedBase = u
        return u
    }

    suspend fun list(
        page: Int,
        pageSize: Int,
        sort: LmSort = LmSort.USAGE_DESC,
        search: String = "",
        favoritesOnly: Boolean = false,
        folder: String = "",
    ): LmPage {
        val b = base()
        val url = buildString {
            append(b).append("/api/lm/loras/list?")
            append("page=").append(page)
            append("&page_size=").append(pageSize.coerceIn(1, 100))
            append("&sort_by=").append(sort.query)
            if (search.isNotBlank()) {
                append("&search=").append(enc(search))
                // 名称/文件名/标签/触发词一起搜（v2.2.0 需求）
                append("&search_tags=true&search_trigger_words=true&fuzzy=true")
            }
            if (favoritesOnly) append("&favorites_only=true")
            if (folder.isNotBlank()) append("&folder=").append(enc(folder))
        }
        val o = http.callJson({ Request.Builder().url(url).get().build() }, idempotent = true)
        if (!o.optBoolean("success", true)) throw error(o)
        return parseLmPage(o)
    }

    suspend fun details(item: LmItem): LmDetail {
        val b = base()
        val url = b + "/api/lm/loras/details?name=" + enc(item.lookupName)
        val o = http.callJson({ Request.Builder().url(url).get().build() }, idempotent = true)
        if (!o.optBoolean("success", false)) throw error(o)
        val meta = o.optJSONObject("metadata") ?: o
        val merged = parseLmItem(meta)
        val triggers = ArrayList<String>()
        val civ = meta.optJSONObject("civitai")
        triggers += trainedWordsOf(civ)
        triggers += trainedWordsOf(meta)
        // get-trigger-words 兜底
        try {
            val t = http.callJson(
                { Request.Builder().url(b + "/api/lm/loras/get-trigger-words?name=" + enc(item.lookupName)).get().build() },
                idempotent = true,
            )
            triggers += trainedWordsOf(t)
        } catch (_: Exception) {
        }
        return LmDetail(
            item = item.copy(
                modelName = merged.modelName.ifBlank { item.modelName },
                baseModel = merged.baseModel.ifBlank { item.baseModel },
                previewUrl = merged.previewUrl.ifBlank { item.previewUrl },
                favorite = merged.favorite,
                exclude = merged.exclude,
                usageCount = merged.usageCount,
                // 详情 metadata 里明确带了 tags/notes 就以它为准（包括被清空的空值），
                // 没带才回落列表值，避免列表旧备注在详情里「复活」。
                tags = if (meta.has("tags") && !meta.isNull("tags")) merged.tags else item.tags,
                notes = detailNotes(meta, item.notes),
                fromCivitai = merged.fromCivitai,
                civitaiModelId = merged.civitaiModelId,
                civitaiModelName = merged.civitaiModelName,
                creator = merged.creator.ifBlank { item.creator },
                sha256 = merged.sha256.ifBlank { item.sha256 },
                fileSize = if (merged.fileSize > 0) merged.fileSize else item.fileSize,
                modified = if (merged.modified > 0) merged.modified else item.modified,
            ),
            triggers = triggers.distinct(),
        )
    }

    suspend fun folderIndex(): LmFolder {
        val b = base()
        val o = http.callJson(
            { Request.Builder().url(b + "/api/lm/loras/folder-index").get().build() },
            idempotent = true,
        )
        if (!o.optBoolean("success", false)) throw error(o)
        val root = o.optJSONObject("root") ?: return LmFolder("", "", 0, emptyList(), emptyList())
        return parseLmFolder(root)
    }

    suspend fun roots(): List<String> {
        val b = base()
        val o = http.callJson(
            { Request.Builder().url(b + "/api/lm/loras/roots").get().build() },
            idempotent = true,
        )
        if (!o.optBoolean("success", false)) throw error(o)
        val arr = o.optJSONArray("roots") ?: JSONArray()
        roots = stringList(arr)
        return roots
    }

    suspend fun setFavorite(item: LmItem, on: Boolean): LmItem {
        val b = base()
        val body = JSONObject().put("file_path", item.filePath).put("favorite", on)
        val o = http.callJson(
            { Request.Builder().url(b + "/api/lm/loras/save-metadata").post(jsonBody(body)).build() },
            idempotent = false,
        )
        if (!o.optBoolean("success", false)) throw error(o)
        return item.copy(favorite = on)
    }

    /**
     * 保存备注：走 LoRA Manager 的 save-metadata（与收藏同一个接口、同样只传要改的字段），
     * notes 是其 .metadata.json 里用户可编辑的备注字段。
     */
    suspend fun saveNotes(item: LmItem, notes: String): LmItem {
        val b = base()
        val body = JSONObject().put("file_path", item.filePath).put("notes", notes)
        val o = http.callJson(
            { Request.Builder().url(b + "/api/lm/loras/save-metadata").post(jsonBody(body)).build() },
            idempotent = false,
        )
        if (!o.optBoolean("success", false)) throw error(o)
        return item.copy(notes = notes)
    }

    suspend fun rename(item: LmItem, newStem: String) {
        val b = base()
        val body = JSONObject().put("file_path", item.filePath).put("new_file_name", newStem)
        val o = http.callJson(
            { Request.Builder().url(b + "/api/lm/loras/rename").post(jsonBody(body)).build() },
            idempotent = false,
        )
        if (!o.optBoolean("success", false)) throw error(o)
    }

    suspend fun move(item: LmItem, targetAbsFolder: String) {
        val b = base()
        val body = JSONObject()
            .put("file_path", item.filePath)
            .put("target_path", targetAbsFolder)
            .put("use_default_paths", false)
        val o = http.callJson(
            { Request.Builder().url(b + "/api/lm/loras/move_model").post(jsonBody(body)).build() },
            idempotent = false,
        )
        if (!o.optBoolean("success", false)) throw error(o)
    }

    suspend fun createFolder(absPath: String) {
        val b = base()
        val body = JSONObject().put("folder_path", absPath)
        val o = http.callJson(
            { Request.Builder().url(b + "/api/lm/loras/create-folder").post(jsonBody(body)).build() },
            idempotent = false,
        )
        if (!o.optBoolean("success", false)) throw error(o)
    }

    suspend fun deleteFolder(absPath: String) {
        val b = base()
        val body = JSONObject().put("folder_path", absPath)
        val o = http.callJson(
            { Request.Builder().url(b + "/api/lm/loras/delete-folder").post(jsonBody(body)).build() },
            idempotent = false,
        )
        if (!o.optBoolean("success", false)) throw error(o)
    }

    suspend fun delete(item: LmItem) {
        val b = base()
        val body = JSONObject().put("file_path", item.filePath)
        val o = http.callJson(
            { Request.Builder().url(b + "/api/lm/loras/delete").post(jsonBody(body)).build() },
            idempotent = false,
        )
        if (!o.optBoolean("success", false)) throw error(o)
    }

    suspend fun scan() {
        val b = base()
        val o = http.callJson(
            { Request.Builder().url(b + "/api/lm/loras/scan").get().build() },
            idempotent = true,
        )
        if (!o.optBoolean("success", true)) throw error(o)
    }

    /** 根目录绝对路径 + 相对文件夹 → 绝对路径；根相对时用第一个 roots。 */
    fun absFolder(relative: String): String {
        val root = roots.firstOrNull()?.trimEnd('/') ?: return ""
        val rel = normalFolder(relative)
        return if (rel.isBlank()) root else "$root/$rel"
    }

    private fun error(o: JSONObject): Exception {
        val msg = o.optString("error").ifBlank { o.optString("message") }.ifBlank { "LoRA Manager 请求失败" }
        return IllegalStateException(msg)
    }

    private fun trainedWordsOf(o: JSONObject?): List<String> {
        if (o == null) return emptyList()
        val out = ArrayList<String>()
        o.optJSONArray("trainedWords")?.let { out += stringList(it) }
        o.optJSONArray("trigger_words")?.let { out += stringList(it) }
        return out
    }

    private fun enc(s: String): String =
        java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20")
}
