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
 * 只走 Waxa-Studio 的资产接口：ComfyUI 原生没有「列 output 目录」的 HTTP 端点，靠 `/history`
 * 只能看到本 App 自己的任务，拿不到整个目录。插件不在时 [probe] 返回 [GalleryAvailability.NO_PLUGIN]，
 * 界面走说明页并保留原「已下载」相册的入口——不把功能做成黑屏。
 */
class AssetApi(
    private val settings: SettingsStore,
    auth: Interceptor? = null,
) {
    private val http = jsonClient(auth)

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
            Request.Builder().url("$base/waxa/assets/meta?id=$q&light=${if (light) 1 else 0}")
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
            Request.Builder().url(base + "/waxa/assets/move")
                .post(jsonBody(body)).build()
        }, idempotent = false)
        return parseMoveOutcome(json)
    }

    private fun pagePath(offset: Int, limit: Int, folder: String? = null): String {
        val folderPart = if (folder.isNullOrBlank()) ""
        else "&folder=" + URLEncoder.encode(folder, "UTF-8")
        return "/waxa/assets/query?source=output&media_type=image" +
            "&sort=generated&order=desc&limit=${limit.coerceIn(1, 200)}&offset=${offset.coerceAtLeast(0)}" +
            folderPart
    }
}
