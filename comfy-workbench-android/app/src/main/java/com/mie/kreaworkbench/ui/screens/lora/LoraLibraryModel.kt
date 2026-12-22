package com.mie.kreaworkbench.ui.screens.lora

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mie.kreaworkbench.KreaApp
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.data.loras.LmDetail
import com.mie.kreaworkbench.data.loras.LmFolder
import com.mie.kreaworkbench.data.loras.LmItem
import com.mie.kreaworkbench.data.loras.LmSort
import com.mie.kreaworkbench.data.loras.normalFolder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 一次性轻提示：优先资源串，否则直接文案（多用于服务器报错）。 */
data class LoraNotice(val resId: Int? = null, val text: String? = null, val arg: String? = null)

/**
 * v2.2.0：LoRA 库（LoRA Manager 插件）的列表 / 文件夹树 / 详情 / 管理操作。
 * 不做删除模型文件；收藏、重命名、移动到文件夹、新建文件夹、删除空文件夹走插件接口。
 */
class LoraLibraryModel(app: Application) : AndroidViewModel(app) {
    private val api = (app as KreaApp).container.loraManager

    var items by mutableStateOf(emptyList<LmItem>())
        private set
    var total by mutableStateOf(0)
        private set
    var page by mutableStateOf(1)
        private set
    var totalPages by mutableStateOf(1)
        private set
    var loading by mutableStateOf(false)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var scanning by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var search by mutableStateOf("")
        private set
    var folder by mutableStateOf("")
        private set
    var usageAsc by mutableStateOf(false)
        private set
    var tree by mutableStateOf<LmFolder?>(null)
        private set
    var treeLoading by mutableStateOf(false)
        private set
    var detail by mutableStateOf<LmDetail?>(null)
        private set
    var detailLoading by mutableStateOf(false)
        private set
    var detailError by mutableStateOf<String?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var notice by mutableStateOf<LoraNotice?>(null)
        private set
    var roots by mutableStateOf(emptyList<String>())
        private set

    private var loadJob: Job? = null
    private var searchJob: Job? = null
    private var started = false

    /** 首次进入时拉一次（列表 + 文件夹树 + 根目录）。 */
    fun start() {
        if (started) return
        started = true
        refresh()
    }

    fun refresh() {
        refreshTree()
        loadPage(1)
    }

    fun loadMore() {
        if (loading || loadingMore || page >= totalPages) return
        loadPage(page + 1)
    }

    fun onSearchChange(q: String) {
        if (search == q) return
        search = q
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(320)
            loadPage(1)
        }
    }

    fun submitSearch() {
        searchJob?.cancel()
        loadPage(1)
    }

    fun clearSearch() {
        searchJob?.cancel()
        if (search.isEmpty()) return
        search = ""
        loadPage(1)
    }

    fun toggleUsageSort() {
        usageAsc = !usageAsc
        loadPage(1)
    }

    fun openFolder(path: String) {
        val p = normalFolder(path)
        if (folder == p) return
        folder = p
        loadPage(1)
    }

    fun refreshTree() {
        treeLoading = true
        viewModelScope.launch {
            try {
                val rootList = try {
                    api.roots()
                } catch (_: Exception) {
                    emptyList()
                }
                if (rootList.isNotEmpty()) roots = rootList
                tree = api.folderIndex()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notice = LoraNotice(text = e.message)
            } finally {
                treeLoading = false
            }
        }
    }

    fun openDetail(item: LmItem) {
        detailLoading = true
        detailError = null
        // 先用列表项（含列表带回的备注）占位渲染详情页，详情接口回来再合并刷新，
        // 接口失败也保留占位内容、只在页内提示重试，不白屏。
        detail = LmDetail(item)
        viewModelScope.launch {
            try {
                detail = api.details(item)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                detailError = e.message ?: "加载详情失败"
            } finally {
                detailLoading = false
            }
        }
    }

    fun closeDetail() {
        detail = null
        detailError = null
        detailLoading = false
    }

    fun toggleFavorite(item: LmItem) {
        if (busy) return
        busy = true
        viewModelScope.launch {
            try {
                val updated = api.setFavorite(item, !item.favorite)
                replaceItem(updated)
                val d = detail
                if (d != null && d.item.filePath == item.filePath) {
                    detail = d.copy(item = d.item.copy(favorite = updated.favorite))
                }
                notice = LoraNotice(resId = if (updated.favorite) R.string.lora_lib_faved else R.string.lora_lib_unfaved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notice = LoraNotice(text = e.message)
            } finally {
                busy = false
            }
        }
    }

    /** 保存备注到 LoRA Manager（save-metadata 的 notes 字段），成功后同步列表与详情。 */
    fun saveNotes(item: LmItem, notes: String) {
        if (busy) return
        val trimmed = notes.trim()
        busy = true
        viewModelScope.launch {
            try {
                val updated = api.saveNotes(item, trimmed)
                replaceItem(updated)
                val d = detail
                if (d != null && d.item.filePath == item.filePath) {
                    detail = d.copy(item = d.item.copy(notes = updated.notes))
                }
                notice = LoraNotice(resId = R.string.lora_lib_notes_saved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notice = LoraNotice(text = e.message)
            } finally {
                busy = false
            }
        }
    }

    fun rename(item: LmItem, newStem: String) {
        val stem = newStem.trim()
        if (stem.isEmpty() || busy) return
        busy = true
        viewModelScope.launch {
            try {
                api.rename(item, stem)
                detail = null
                notice = LoraNotice(resId = R.string.lora_lib_rename_done)
                refreshTree()
                loadPage(1)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notice = LoraNotice(text = e.message)
            } finally {
                busy = false
            }
        }
    }

    fun moveTo(item: LmItem, targetRelFolder: String) {
        if (busy) return
        val target = normalFolder(targetRelFolder)
        if (target.equals(normalFolder(item.folder), ignoreCase = true)) return
        val abs = api.absFolder(target)
        if (abs.isBlank()) {
            notice = LoraNotice(resId = R.string.lora_lib_no_root)
            return
        }
        busy = true
        viewModelScope.launch {
            try {
                api.move(item, abs)
                detail = null
                notice = LoraNotice(resId = R.string.lora_lib_moved)
                refreshTree()
                loadPage(1)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notice = LoraNotice(text = e.message)
            } finally {
                busy = false
            }
        }
    }

    fun createFolder(relPath: String) {
        val rel = normalFolder(relPath)
        if (rel.isEmpty()) {
            notice = LoraNotice(resId = R.string.lora_lib_folder_hint)
            return
        }
        val abs = api.absFolder(rel)
        if (abs.isBlank()) {
            notice = LoraNotice(resId = R.string.lora_lib_no_root)
            return
        }
        busy = true
        viewModelScope.launch {
            try {
                api.createFolder(abs)
                notice = LoraNotice(resId = R.string.lora_lib_folder_created)
                refreshTree()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notice = LoraNotice(text = e.message)
            } finally {
                busy = false
            }
        }
    }

    fun deleteFolder(relPath: String) {
        val rel = normalFolder(relPath)
        if (rel.isEmpty() || busy) return
        val abs = api.absFolder(rel)
        if (abs.isBlank()) {
            notice = LoraNotice(resId = R.string.lora_lib_no_root)
            return
        }
        busy = true
        viewModelScope.launch {
            try {
                api.deleteFolder(abs)
                notice = LoraNotice(resId = R.string.lora_lib_folder_deleted)
                if (folder == rel || folder.startsWith("$rel/")) {
                    folder = ""
                    loadPage(1)
                }
                refreshTree()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notice = LoraNotice(text = e.message)
            } finally {
                busy = false
            }
        }
    }

    fun scanLibrary() {
        if (scanning) return
        scanning = true
        viewModelScope.launch {
            try {
                api.scan()
                notice = LoraNotice(resId = R.string.lora_lib_scan_done)
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                notice = LoraNotice(text = e.message)
            } finally {
                scanning = false
            }
        }
    }

    fun clearNotice() {
        notice = null
    }

    private fun loadPage(p: Int) {
        loadJob?.cancel()
        val target = if (usageAsc) LmSort.USAGE_ASC else LmSort.USAGE_DESC
        val q = search.trim()
        loadJob = viewModelScope.launch {
            if (p == 1) {
                loading = true
                error = null
            } else {
                loadingMore = true
            }
            try {
                val res = api.list(
                    page = p,
                    pageSize = PAGE_SIZE,
                    sort = target,
                    search = q,
                    folder = folder,
                )
                items = if (p == 1) res.items else (items + res.items).distinctBy { it.filePath }
                total = res.total
                page = res.page
                totalPages = res.totalPages.coerceAtLeast(1)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (p == 1) {
                    items = emptyList()
                    total = 0
                    error = e.message ?: "LoRA Manager 请求失败"
                } else {
                    notice = LoraNotice(text = e.message)
                }
            } finally {
                if (p == 1) loading = false else loadingMore = false
            }
        }
    }

    private fun replaceItem(updated: LmItem) {
        val idx = items.indexOfFirst { it.filePath == updated.filePath }
        if (idx >= 0) {
            items = items.toMutableList().also { it[idx] = updated }
        }
    }

    companion object {
        const val PAGE_SIZE = 50
    }
}
