package com.mie.kreaworkbench.ui.nav

import com.mie.kreaworkbench.ui.components.AppTab
import com.mie.kreaworkbench.ui.components.DockItem

/**
 * 根级返回手势决策 + 底栏高亮（v2.4.0 实心底栏四格：生成/相册/LoRA/设置）。
 *
 * 返回规则不变：
 * 1. 有二级页（overlay 栈非空）先回退二级页（含 LoRA overlay，返回恢复原 tab）；
 * 2. 无二级页且在非生成 tab 时，回到生成页；
 * 3. 只有在生成页才允许退出，且 2 秒内连续两次返回才真正退出，第一次给出提示。
 */
object BackPolicy {
    const val EXIT_WINDOW_MS = 2000L

    enum class Action { POP_OVERLAY, GO_GENERATE, WARN_EXIT, EXIT }

    fun decide(
        stackEmpty: Boolean,
        tab: AppTab,
        nowMs: Long,
        lastBackAtMs: Long,
    ): Action = when {
        !stackEmpty -> Action.POP_OVERLAY
        tab != AppTab.T2I -> Action.GO_GENERATE
        lastBackAtMs > 0L && nowMs - lastBackAtMs in 0L..EXIT_WINDOW_MS -> Action.EXIT
        else -> Action.WARN_EXIT
    }

    /**
     * 底栏高亮格：LoRA overlay 打开时高亮 LoRA（原 tab 不变，返回后恢复）；
     * 工作流库不在底栏，作为生成子页高亮生成。
     */
    fun dockSelection(tab: AppTab, loraOpen: Boolean): DockItem = when {
        loraOpen -> DockItem.LORA
        tab == AppTab.GALLERY -> DockItem.GALLERY
        tab == AppTab.SETTINGS -> DockItem.SETTINGS
        else -> DockItem.T2I
    }
}
