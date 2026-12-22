package com.mie.kreaworkbench.ui.nav

import com.mie.kreaworkbench.ui.components.AppTab
import com.mie.kreaworkbench.ui.components.DockItem
import org.junit.Assert.assertEquals
import org.junit.Test

class BackPolicyTest {
    @Test
    fun stackNotEmptyAlwaysPopsOverlay() {
        assertEquals(
            BackPolicy.Action.POP_OVERLAY,
            BackPolicy.decide(stackEmpty = false, tab = AppTab.T2I, nowMs = 5_000L, lastBackAtMs = 4_900L),
        )
    }

    @Test
    fun nonGenerateTabsGoBackToGenerate() {
        listOf(AppTab.WORKFLOWS, AppTab.GALLERY, AppTab.SETTINGS).forEach { tab ->
            assertEquals(
                "tab=$tab",
                BackPolicy.Action.GO_GENERATE,
                BackPolicy.decide(stackEmpty = true, tab = tab, nowMs = 10_000L, lastBackAtMs = 9_900L),
            )
        }
    }

    @Test
    fun firstBackOnGenerateWarns() {
        assertEquals(
            BackPolicy.Action.WARN_EXIT,
            BackPolicy.decide(stackEmpty = true, tab = AppTab.T2I, nowMs = 10_000L, lastBackAtMs = 0L),
        )
    }

    @Test
    fun secondBackWithinWindowExits() {
        assertEquals(
            BackPolicy.Action.EXIT,
            BackPolicy.decide(stackEmpty = true, tab = AppTab.T2I, nowMs = 11_500L, lastBackAtMs = 10_000L),
        )
    }

    @Test
    fun secondBackAfterWindowWarnsAgain() {
        assertEquals(
            BackPolicy.Action.WARN_EXIT,
            BackPolicy.decide(stackEmpty = true, tab = AppTab.T2I, nowMs = 13_500L, lastBackAtMs = 10_000L),
        )
    }

    /** 底栏四格高亮：tab 对应格；工作流库不在底栏，高亮生成。 */
    @Test
    fun dockSelectionFollowsTab() {
        assertEquals(DockItem.T2I, BackPolicy.dockSelection(AppTab.T2I, loraOpen = false))
        assertEquals(DockItem.T2I, BackPolicy.dockSelection(AppTab.WORKFLOWS, loraOpen = false))
        assertEquals(DockItem.GALLERY, BackPolicy.dockSelection(AppTab.GALLERY, loraOpen = false))
        assertEquals(DockItem.SETTINGS, BackPolicy.dockSelection(AppTab.SETTINGS, loraOpen = false))
    }

    /** LoRA overlay 打开时高亮 LoRA 且不改原 tab；返回弹栈后恢复原 tab 高亮。 */
    @Test
    fun dockSelectionHighlightsLoraOverlay() {
        AppTab.entries.forEach { tab ->
            assertEquals("tab=$tab", DockItem.LORA, BackPolicy.dockSelection(tab, loraOpen = true))
        }
        // LoRA 是 overlay：返回先弹栈，不回生成、不退出
        assertEquals(
            BackPolicy.Action.POP_OVERLAY,
            BackPolicy.decide(stackEmpty = false, tab = AppTab.GALLERY, nowMs = 5_000L, lastBackAtMs = 0L),
        )
    }
}
