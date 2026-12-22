package com.mie.kreaworkbench.data.assets

import com.mie.kreaworkbench.data.api.ApiException
import com.mie.kreaworkbench.data.api.baseUrl
import com.mie.kreaworkbench.data.api.callJson
import com.mie.kreaworkbench.data.api.jsonBody
import com.mie.kreaworkbench.data.api.jsonClient
import com.mie.kreaworkbench.data.settings.SettingsStore
import okhttp3.Interceptor
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import kotlin.coroutines.cancellation.CancellationException

/** 图库通道的可用性：决定 tab 首屏是列表还是「去装插件」说明。 */
enum class GalleryAvailability { UNKNOWN, READY, NO_PLUGIN, FAILED }

/**
 * 服务器图库（ComfyUI output）直连客户端。
 *
 * r1.4.0 起只走自研插件（2026-12-20 统一为 comfyui-WYGZT，旧名 comfyui-WYGZT-houtai）
 * 的 houtai 路由，彻底摆脱对
 * ComfyUI-Waxa-Studio 的依赖。ComfyUI 原生没有「列 output 目录」的 HTTP 端点，
 * 靠 `/history` 只能看到本 App 自己的任务。插件不在时 [probe] 返回 NO_PLUGIN。
 */
class AssetApi(
    private val settings: SettingsStore,
    auth: Interceptor? = null,
) {
    private val http = jsonClient(auth)

    companion object {
        private const val ROOT = "/houtai"
    }

    /**
     * 探测插件。409 = 插件装了但资源索引还没建（可查，只是没有 has_workflow 标记）；
     * 404 = 没装。网络不通也归到 FAILED，让界面给「重试」而不是「去装插件」。
     */
    suspend fun probe(): GalleryAvailability {
        return try {
            val base = settings.baseUrl()
            http.callJson({
                Request.Builder().url(base + pagePath(0, 1)).get().build()
            }, idempotent = true, attempts = 1)
            GalleryAvailability.READY
        } catch (e: ApiException) {
            when (e.code) {
                404 -> GalleryAvailability.NO_PLUGIN
                200, 202, 409 -> GalleryAvailability.READY
                else -> GalleryAvailability.FAILED
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            GalleryAvailability.FAILED
        }
    }

    /** r1.4.0：探测自研 houtai 插件。返回 true 则用自有接口（评分/分组/文件夹），否则降级 waxa。 */
    suspend fun probeHoutai(): Boolean = try {
        val base = settings.baseUrl()
        http.callJson({
            Request.Builder().url(base + "$ROOT/groups").get().build()
        }, idempotent = true, attempts = 1)
        true
    } catch (_: Exception) {
        false
    }

    /**
     * 一页资产。r1.3.0 起可传 [folder]：列待删除抽屉传 `_trash`（服务端按路径前缀过滤，
     * 默认递归子目录）；不传 = 整个 output（主列表自己过滤 `inTrash`）。
     */
    suspend fun page(offset: Int, limit: Int = GALLERY_PAGE_SIZE, folder: String? = null): AssetPage {
        val base = settings.baseUrl()
        val json = http.callJson({
            Request.Builder().url(base + pagePath(offset, limit, folder)).get().build()
        }, idempotent = true)
        return parseAssetPage(json)
    }

    /**
     * 生成参数。light=1 让服务端把 workflow 图（动辄几百 KB）剔掉，滑动时每张只要几百字节；
     * 需要 workflow 全文时再单独要（目前界面不用，留着给以后「复原参数」）。
     */
    suspend fun meta(id: String, light: Boolean = true): GenerationMeta {
        val q = URLEncoder.encode(id, "UTF-8")
        val base = settings.baseUrl()
        val json = http.callJson({
            Request.Builder().url("$base$ROOT/assets/meta?id=$q&light=${if (light) 1 else 0}")
                .get().build()
        }, idempotent = true)
        return parseGenerationMeta(json)
    }

    /**
     * 移进待删除目录（不删文件，只挪位置：彻底删除由用户在电脑上做）。
     *
     * 非幂等：同一批重复提交会第二次改名为 `x-1.png`，所以不走自动重试。
     */
    suspend fun moveToTrash(ids: List<String>, folder: String = TRASH_FOLDER): MoveOutcome {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        val body = JSONObject().put("ids", arr).put("folder", folder)
        val base = settings.baseUrl()
        val json = http.callJson({
            Request.Builder().url(base + "$ROOT/assets/move")
                .post(jsonBody(body)).build()
        }, idempotent = false)
        return parseMoveOutcome(json)
    }

    private fun pagePath(offset: Int, limit: Int, folder: String? = null): String {
        val folderPart = if (folder.isNullOrBlank()) ""
        else "&folder=" + URLEncoder.encode(folder, "UTF-8")
        return "$ROOT/assets/query?source=output&media_type=image" +
            "&sort=generated&order=desc&limit=${limit.coerceIn(1, 200)}&offset=${offset.coerceAtLeast(0)}" +
            folderPart
    }

    // ——— r1.4.0 自研插件专有能力：文件夹 / 评分 / 照片合并 ———

    /** 列 output 下的直接子文件夹（带媒体数）。 */
    suspend fun folders(path: String = ""): FolderListing {
        val q = if (path.isBlank()) "" else "?path=" + URLEncoder.encode(path, "UTF-8")
        val base = settings.baseUrl()
        val json = http.callJson({
            Request.Builder().url(base + "$ROOT/assets/folders$q").get().build()
        }, idempotent = true)
        return parseFolderListing(json)
    }

    /**
     * 相册资产页（服务端默认折叠版本组，只返回封面一张）。
     * [limit] 服务端夹在 1..200；相册改版后分组/搜索/统计都在本地做，模型层用 200 一页拉全。
     */
    suspend fun filteredPage(offset: Int = 0, limit: Int = GALLERY_PAGE_SIZE): AssetPage {
        val base = settings.baseUrl()
        // v2.2.0：相册只展示 output 来源，排除 input/temp 等非 output 目录。
        val q = "source=output&limit=" + limit.coerceIn(1, 200) + "&offset=" + offset.coerceAtLeast(0)
        val json = http.callJson({
            Request.Builder().url(base + "$ROOT/assets/query?" + q).get().build()
        }, idempotent = true)
        return parseAssetPage(json)
    }

    suspend fun groups(): List<AssetGroup> {
        val base = settings.baseUrl()
        val json = http.callJson({
            Request.Builder().url(base + "$ROOT/groups").get().build()
        }, idempotent = true)
        val arr = json.optJSONArray("groups") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let {
                AssetGroup(
                    id = it.optString("id"),
                    name = it.optString("name"),
                    coverId = it.optString("cover_id"),
                    count = it.optInt("count", 0),
                )
            }
        }
    }

    /** r1.4.1：合并为一个版本组（不命名、不确认；封面默认第一张）。 */
    suspend fun createGroup(ids: List<String>, coverId: String = ""): AssetGroup {
        val body = JSONObject()
            .put("cover_id", coverId.ifBlank { ids.firstOrNull().orEmpty() })
            .put("ids", JSONArray().also { arr -> ids.forEach(arr::put) })
        val base = settings.baseUrl()
        val json = http.callJson({
            Request.Builder().url(base + "$ROOT/groups/create")
                .post(jsonBody(body)).build()
        }, idempotent = false)
        return AssetGroup(
            id = json.optString("id"),
            name = json.optString("name"),
            coverId = json.optString("cover_id"),
        )
    }

    /** 版本组成员（封面排第一）。 */
    suspend fun groupMembers(groupId: String): List<RemoteAsset> {
        val q = URLEncoder.encode(groupId, "UTF-8")
        val base = settings.baseUrl()
        val json = http.callJson({
            Request.Builder().url("$base$ROOT/groups/members?id=$q").get().build()
        }, idempotent = true)
        return parseAssetPage(json).items
    }

    /**
     * 给相册图片评分（0 = 清除评分，1..5 星）。APP 端与 PC 网页共用同一份服务端评分
     * （`POST /houtai/assets/rating {ids, rating}`），改完两端都能看到。
     * 返回服务端回写的评分值。
     */
    suspend fun rate(ids: List<String>, rating: Int): Int {
        val v = rating.coerceIn(0, 5)
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        val body = JSONObject().put("ids", arr).put("rating", v)
        val base = settings.baseUrl()
        val json = http.callJson({
            Request.Builder().url(base + "$ROOT/assets/rating")
                .post(jsonBody(body)).build()
        }, idempotent = false)
        return json.optInt("rating", v).coerceIn(0, 5)
    }

    /** 指定组内哪一张作为相册列表里的封面。 */
    suspend fun setGroupCover(groupId: String, assetId: String): Int {
        val body = JSONObject().put("id", groupId).put("asset_id", assetId)
        val base = settings.baseUrl()
        val json = http.callJson({
            Request.Builder().url(base + "$ROOT/groups/cover")
                .post(jsonBody(body)).build()
        }, idempotent = false)
        return json.optInt("changed", 0)
    }

    suspend fun updateGroup(id: String, name: String? = null, delete: Boolean = false): Boolean {
        val body = JSONObject().put("id", id)
        if (delete) body.put("action", "delete") else body.put("name", name.orEmpty())
        val base = settings.baseUrl()
        val json = http.callJson({
            Request.Builder().url(base + "$ROOT/groups/update")
                .post(jsonBody(body)).build()
        }, idempotent = false)
        return !json.has("error")
    }

    suspend fun addToGroup(groupId: String, ids: List<String>): Int {
        val body = JSONObject().put("id", groupId)
            .put("ids", JSONArray().also { ids.forEach(it::put) })
        val base = settings.baseUrl()
        val json = http.callJson({
            Request.Builder().url(base + "$ROOT/groups/add")
                .post(jsonBody(body)).build()
        }, idempotent = false)
        return json.optInt("changed", 0)
    }

    suspend fun removeFromGroup(ids: List<String>): Int {
        val body = JSONObject().put("ids", JSONArray().also { ids.forEach(it::put) })
        val base = settings.baseUrl()
        val json = http.callJson({
            Request.Builder().url(base + "$ROOT/groups/remove")
                .post(jsonBody(body)).build()
        }, idempotent = false)
        return json.optInt("changed", 0)
    }
}
