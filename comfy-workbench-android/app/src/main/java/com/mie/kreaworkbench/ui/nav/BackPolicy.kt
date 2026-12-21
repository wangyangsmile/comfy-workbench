package com.mie.kreaworkbench.ui.nav

import com.mie.kreaworkbench.ui.components.AppTab

/**
 * 根级返回手势决策（v2.2.0）。
 *
 * 规则：
 * 1. 有二级页（overlay 栈非空）先回退二级页；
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
}
