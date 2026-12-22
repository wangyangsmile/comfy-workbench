package com.mie.kreaworkbench.ui.screens.gallery

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mie.kreaworkbench.KreaApp
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.data.assets.AssetGroup
import com.mie.kreaworkbench.data.assets.FolderListing
import com.mie.kreaworkbench.data.assets.GalleryAvailability
import com.mie.kreaworkbench.data.assets.GenerationMeta
import com.mie.kreaworkbench.data.api.baseUrl
import com.mie.kreaworkbench.data.assets.RemoteAsset
import com.mie.kreaworkbench.data.assets.TRASH_FOLDER
import com.mie.kreaworkbench.data.assets.assetViewUrl
import com.mie.kreaworkbench.ui.locale.str
import com.mie.kreaworkbench.data.api.fileClient
import com.mie.kreaworkbench.util.GalleryThumbCache
import com.mie.kreaworkbench.util.saveRemoteImageToAlbum
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * 服务器图库 tab 的状态机：整页分页 + 多选 + 移入待删除。
 *
 * 不缓存到本地库：用户要的是「看电脑上 output 目录此刻的样子」，本地副本会出现
 * 手机上有一张、电脑上已经挪走的对不上。Coil 的磁盘缓存负责滚动流畅度。
 */
class AssetGalleryModel(app: Application) : AndroidViewModel(app) {
    private val c = (app as KreaApp).container
    private val api = c.assets

    var items by mutableStateOf(emptyList<RemoteAsset>())
        private set
    var availability by mutableStateOf(GalleryAvailability.UNKNOWN)
        private set
    var loading by mutableStateOf(false)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var hasMore by mutableStateOf(false)
        private set
    var total by mutableStateOf<Int?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var selection by mutableStateOf<Set<String>>(emptySet())
        private set

    /** 显式进入的多选态：没有它的话「点一下多选」因为选中集为空而什么都不发生。 */
    var picking by mutableStateOf(false)
        private set

    var busy by mutableStateOf(false)
        private set

    // ——— 相册评分（与 PC 相册共用 /houtai/assets/rating）；相册只含图片 ———

    /**
     * 给一张图片评分（0 = 清除，1..5 星）。成功后同步内存里的相册与回收站列表；
     * 大图页拿到更新后的 RemoteAsset，列表页下次刷新时也从服务端带回最新分值。
     */
    fun rate(asset: RemoteAsset, stars: Int, onDone: (RemoteAsset?) -> Unit) {
        val target = stars.coerceIn(0, 5)
        viewModelScope.launch {
            val updated = try {
                val saved = api.rate(listOf(asset.id), target)
                asset.copy(rating = saved)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                null
            }
            if (updated != null) {
                items = items.map { if (it.id == updated.id) it.copy(rating = updated.rating) else it }
                trashItems = trashItems.map { if (it.id == updated.id) it.copy(rating = updated.rating) else it }
            }
            onDone(updated)
        }
    }

    val selecting: Boolean get() = picking || selection.isNotEmpty()

    fun startPicking() {
        picking = true
    }

    fun exitPicking() {
        picking = false
        selection = emptySet()
    }

    /**
     * 图片 URL 的前缀（`http://ip:8188`）。
     * `/view?...` 是相对路径，Coil 不认——必须拼上这个前缀，否则界面一片空白但参数正常。
     */
    var imageBase by mutableStateOf("")
        private set

    fun viewUrl(asset: RemoteAsset, thumb: Boolean): String = assetViewUrl(asset, imageBase, thumb)

    /** 已确认的宽高比（宽/高）：瀑布流按它排版，未知时用 [DEFAULT_RATIO]。 */
    private val ratios = mutableStateMapOf<String, Float>()

    private var offset = 0

    fun ratioOf(id: String): Float = ratios[id]?.takeIf { it > 0f } ?: DEFAULT_RATIO

    fun setRatio(id: String, width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        val r = width.toFloat() / height.toFloat()
        if (ratios[id] != r) ratios[id] = r
    }

    /** 首次进 tab 才拉；下拉刷新走 [refresh]。 */
    fun ensureLoaded() {
        if (availability == GalleryAvailability.UNKNOWN && !loading && items.isEmpty()) refresh()
    }

    fun refresh() {
        if (loading) return
        viewModelScope.launch { refreshNow() }
    }

    private suspend fun refreshNow() {
        loading = true
        error = null
        try {
            val av = api.probe()
            availability = av
            // 列表能拉到说明地址可用，顺手把图片前缀定下来（Coil 用）
            imageBase = try {
                c.settings.baseUrl()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                ""
            }
            if (av != GalleryAvailability.READY) {
                items = emptyList()
                hasMore = false
                total = null
                return
            }
            // 相册改版：分组（日期/模型/评分）、文件名搜索与统计都在本地做，
            // 只拉第一页的话这些都只覆盖最新 60 张。改为 200 一页拉全（上限
            // MAX_ALBUM_ITEMS，超限时 hasMore 保持 true、滚动到底继续 loadMore）。
            val collected = ArrayList<RemoteAsset>()
            val seen = HashSet<String>()
            var nextOffset = 0
            var more = true
            var serverTotal: Int? = null
            while (more && collected.size < MAX_ALBUM_ITEMS) {
                val page = api.filteredPage(offset = nextOffset, limit = ALBUM_PAGE_SIZE)
                nextOffset += ALBUM_PAGE_SIZE
                more = page.hasMore
                if (serverTotal == null) serverTotal = page.total
                page.items.filter { it.showInAlbum }.forEach { asset ->
                    if (seen.add(asset.id)) collected.add(asset)
                }
                // 服务端整页都是 _trash/非 output 时 collected 不增长，靠 offset 推进；
                // hasMore 为 false 时自然停，不会死循环。
                if (page.items.isEmpty()) break
            }
            offset = nextOffset
            val visible = collected
            items = visible
            hasMore = more
            total = serverTotal
            // 选中项收敛到还在列表里的（刷新后可能已不属于当前页）
            val alive = visible.mapTo(HashSet()) { it.id }
            if (selection.isNotEmpty()) selection = selection.filterTo(HashSet()) { it in alive }
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            availability = GalleryAvailability.FAILED
            error = t.message ?: getApplication<Application>().str(R.string.gallery_remote_load_failed)
        } finally {
            loading = false
        }
    }

    /**
     * 下一页。服务端不替我们隐藏 `_trash`，所以过滤后可能整页为空——继续往后翻，
     * 但最多连翻 3 页，避免历史垃圾全在 _trash 时无限请求。
     */
    fun loadMore() {
        if (loading || loadingMore || !hasMore) return
        viewModelScope.launch {
            loadingMore = true
            try {
                var guard = 0
                var added = 0
                while (guard < 3) {
                    val page = api.filteredPage(offset = offset, limit = ALBUM_PAGE_SIZE)
                    offset += ALBUM_PAGE_SIZE
                    hasMore = page.hasMore
                    page.total?.let { total = it }
                    val fresh = page.items.filter { it.showInAlbum }.filter { a -> items.none { it.id == a.id } }
                    if (fresh.isNotEmpty()) {
                        items = items + fresh
                        added += fresh.size
                    }
                    guard++
                    if (added > 0 || !hasMore) break
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                error = t.message
            } finally {
                loadingMore = false
            }
        }
    }

    // ——— r1.4.0 评分 / r1.4.1 版本组 ———

    /**
     * 合并版本：相册里多选几张相似图 → 直接并成一组（不命名、不弹确认）。
     * 第一张选中项做封面；之后相册列表里这组只显示封面这一张（带绿色「多版本」标注），
     * 点开封面才在详情页里逐张看、换封面或删掉某一张。
     */
    fun mergeSelection(onDone: (Boolean) -> Unit) {
        val ids = selection.toList()
        if (ids.size < 2 || busy) return
        viewModelScope.launch {
            busy = true
            val ok = try {
                api.createGroup(ids, ids.first()).id.isNotBlank()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                false
            } finally {
                busy = false
            }
            if (ok) {
                picking = false
                selection = emptySet()
                refreshNow()
            }
            onDone(ok)
        }
    }

    /** 点开一个版本组封面：取回组内全部成员（封面排第一），交给大图页展示。 */
    fun openGroupMembers(asset: RemoteAsset, onReady: (List<RemoteAsset>, Int) -> Unit) {
        if (asset.groupId.isBlank()) {
            onReady(listOf(asset), 0)
            return
        }
        viewModelScope.launch {
            val members = try {
                api.groupMembers(asset.groupId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                emptyList()
            }
            val filtered = members.filterNot { it.inTrash }
            if (filtered.isEmpty()) {
                onReady(listOf(asset), 0)
            } else {
                val start = filtered.indexOfFirst { it.id == asset.id }.let { if (it < 0) 0 else it }
                onReady(filtered, start)
            }
        }
    }

    /** 版本组里选封面。成功后刷新相册，回去时列表显示的就是新封面。 */
    fun setCover(groupId: String, assetId: String, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = try {
                api.setGroupCover(groupId, assetId) > 0
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                false
            }
            if (ok) refresh()
            onDone(ok)
        }
    }

    fun toggle(id: String) {
        selection = if (id in selection) selection - id else selection + id
    }

    fun clearSelection() {
        picking = false
        selection = emptySet()
    }

    fun selectAll() {
        selection = items.mapTo(HashSet()) { it.id }
    }

    /** 全选当前可见（搜索过滤后）的图片，避免把搜不到的图也选上。 */
    fun selectIds(ids: Collection<String>) {
        selection = ids.toHashSet()
    }

    fun isSelected(id: String): Boolean = id in selection

    // ---- 大图页的生成参数（基座 / LoRA / 提示词）----

    private val metas = androidx.compose.runtime.mutableStateMapOf<String, GenerationMeta>()
    private val metaFailures = HashSet<String>()

    fun metaOf(id: String): GenerationMeta? = metas[id]

    /** 只拉一次；失败的 id 记下来不再重试（滑动时不要为一张坏图反复打服务器）。 */
    suspend fun ensureMeta(id: String) {
        if (id.isBlank() || metas.containsKey(id) || id in metaFailures) return
        try {
            metas[id] = api.meta(id)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            metaFailures.add(id)
        }
    }

    /**
     * 移入 output/_trash。成功就地从列表摘掉（服务端只改路径不动记录，不摘就会「删了还在」）。
     * 部分失败时刷新整页，让真实结果以服务器为准。
     */
    fun moveSelectedToTrash(onDone: (String) -> Unit) {
        val ids = selection.toList()
        if (ids.isEmpty() || busy) return
        rememberOrigin(items.filter { it.id in ids })
        viewModelScope.launch {
            busy = true
            try {
                val outcome = api.moveToTrash(ids)
                picking = false
                selection = emptySet()
                if (outcome.ok) {
                    items = items.filterNot { it.id in ids }
                    onDone(getApplication<Application>().str(R.string.gallery_trashed, outcome.moved))
                } else {
                    // 部分成功：计数交给用户，列表以服务器为准重拉
                    onDone(getApplication<Application>().str(R.string.gallery_trash_partial, outcome.moved, outcome.failed))
                    refreshNow()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                onDone(t.message ?: getApplication<Application>().str(R.string.gallery_remote_delete_failed))
            } finally {
                busy = false
            }
        }
    }

    /** 大图页删掉当前这张（单张，与多选共用同一条链路）。 */
    fun moveOneToTrash(id: String, onDone: (Boolean) -> Unit) {
        if (busy) return
        items.firstOrNull { it.id == id }?.let { rememberOrigin(listOf(it)) }
        viewModelScope.launch {
            busy = true
            try {
                val outcome = api.moveToTrash(listOf(id))
                if (outcome.ok) {
                    items = items.filterNot { it.id == id }
                    selection = selection - id
                    onDone(true)
                } else {
                    onDone(false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                onDone(false)
            } finally {
                busy = false
            }
        }
    }

    // ---- r1.2：下载远程原图到手机相册 Pictures/ComfyWorkbench ----

    private val downloadClient by lazy { fileClient(c.auth.interceptor) }

    /** 多选：逐张下载选中项到手机相册，结束后回报成功/失败张数（不改变选中态）。 */
    fun downloadSelected(onDone: (ok: Int, fail: Int) -> Unit) {
        val ids = selection.toList()
        if (ids.isEmpty() || busy) return
        val targets = items.filter { it.id in ids }
        if (targets.isEmpty()) return
        viewModelScope.launch {
            busy = true
            var ok = 0
            var fail = 0
            try {
                targets.forEach { a -> if (downloadToPhone(a)) ok++ else fail++ }
            } finally {
                busy = false
            }
            onDone(ok, fail)
        }
    }

    /** 大图页：下载当前这一张到手机相册。 */
    fun downloadOne(asset: RemoteAsset, onDone: (Boolean) -> Unit) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            val ok = try {
                downloadToPhone(asset)
            } finally {
                busy = false
            }
            onDone(ok)
        }
    }

    private suspend fun downloadToPhone(asset: RemoteAsset): Boolean {
        return try {
            val base = imageBase.ifBlank { c.settings.baseUrl() }
            val url = assetViewUrl(asset, base, thumb = false)
            val bytes = withContext(Dispatchers.IO) {
                downloadClient.newCall(Request.Builder().url(url).get().build()).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    resp.body?.bytes() ?: error("empty body")
                }
            }
            val name = asset.filename.ifBlank { asset.displayName.ifBlank { asset.id + ".png" } }
            withContext(Dispatchers.IO) {
                saveRemoteImageToAlbum(getApplication(), bytes, name)
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            false
        }
    }

    // ---- r1.3.0：相册缩略图本地小图缓存（App 端，不改 Waxa 插件）----

    private val thumbCache by lazy { GalleryThumbCache(getApplication()) }
    private var thumbEpoch by mutableStateOf(0)

    /**
     * 缩略图数据源：本地小图优先（[Int] 状态订阅让落盘后的格子自动从网络 URL 切到本地文件），
     * 首次没有本地图时回退到网络原图地址；加载成功后由界面回调 [cacheThumb] 压一份小图。
     */
    fun thumbModel(asset: RemoteAsset): Any {
        thumbEpoch // 订阅：新缩略图落盘后触发重组
        return thumbCache.cached(asset) ?: viewUrl(asset, thumb = true)
    }

    /** 是否已有本地缩略图（界面据此决定加载成功后要不要再压小图）。 */
    fun hasThumb(asset: RemoteAsset): Boolean = thumbCache.cached(asset) != null

    fun cacheThumb(asset: RemoteAsset, bitmap: Bitmap) {
        viewModelScope.launch {
            if (thumbCache.save(asset, bitmap)) thumbEpoch++
        }
    }

    // ---- r1.3.0：待删除抽屉（output/_trash）----

    var trashMode by mutableStateOf(false)
        private set
    var trashItems by mutableStateOf(emptyList<RemoteAsset>())
        private set
    var trashLoading by mutableStateOf(false)
        private set
    var trashError by mutableStateOf<String?>(null)
        private set

    /** 移入前的原目录（id → subfolder）：App 里移走的图可以移回原文件夹；外面移走的回 output 根目录。 */
    private val originPrefs by lazy {
        getApplication<Application>().getSharedPreferences("gallery_trash_origin", Application.MODE_PRIVATE)
    }

    private fun rememberOrigin(assets: List<RemoteAsset>) {
        val e = originPrefs.edit()
        assets.forEach { a ->
            val sub = a.subfolder.split('/')
                .filter { it.isNotBlank() && !it.equals(TRASH_FOLDER, ignoreCase = true) }
                .joinToString("/")
            e.putString(a.id, sub)
        }
        e.apply()
    }

    private fun originOf(asset: RemoteAsset): String {
        val saved = originPrefs.getString(asset.id, null)
        if (!saved.isNullOrBlank()) return saved
        return asset.subfolder.split('/')
            .filter { it.isNotBlank() && !it.equals(TRASH_FOLDER, ignoreCase = true) }
            .joinToString("/")
    }

    fun openTrash() {
        trashMode = true
        refreshTrash()
    }

    fun closeTrash() {
        trashMode = false
        trashItems = emptyList()
        trashError = null
    }

    fun refreshTrash() {
        if (trashLoading) return
        viewModelScope.launch {
            trashLoading = true
            trashError = null
            try {
                if (imageBase.isBlank()) {
                    imageBase = try {
                        c.settings.baseUrl()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                        ""
                    }
                }
                val page = api.page(0, 200, folder = TRASH_FOLDER)
                trashItems = page.items.filter { it.inTrash }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                trashError = t.message ?: getApplication<Application>().str(R.string.gallery_remote_load_failed)
            } finally {
                trashLoading = false
            }
        }
    }

    /** 从待删除移回：优先回移入前的原目录，其次回 output 根目录。 */
    fun restoreFromTrash(asset: RemoteAsset, onDone: (Boolean) -> Unit) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            val ok = try {
                val outcome = api.moveToTrash(listOf(asset.id), folder = originOf(asset))
                if (outcome.ok) {
                    originPrefs.edit().remove(asset.id).apply()
                    trashItems = trashItems.filterNot { it.id == asset.id }
                    true
                } else {
                    false
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                false
            } finally {
                busy = false
            }
            onDone(ok)
        }
    }

    companion object {
        /** 竖图（3:4）占多数，未知比例时按它排版，加载完再校正，跳动最小。 */
        const val DEFAULT_RATIO = 0.75f

        /** 拉全相册的单页大小（服务端上限 200）。 */
        const val ALBUM_PAGE_SIZE = 200

        /** 一次拉全的上限：超过后靠滚动 loadMore 继续，避免超大图库首屏等太久。 */
        const val MAX_ALBUM_ITEMS = 6000
    }
}
