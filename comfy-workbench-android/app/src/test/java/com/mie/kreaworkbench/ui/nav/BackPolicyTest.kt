package com.mie.kreaworkbench.ui.nav

import com.mie.kreaworkbench.ui.components.AppTab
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
}
