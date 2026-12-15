package com.mie.kreaworkbench.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeStyleTest {

    @Test
    fun `classic recognized only case-sensitively`() {
        assertEquals(ThemeKind.CLASSIC, resolveThemeKind("classic"))
        assertEquals(ThemeKind.GLASS, resolveThemeKind("glass"))
        assertEquals(ThemeKind.GLASS, resolveThemeKind(null))
        assertEquals(ThemeKind.GLASS, resolveThemeKind(""))
        assertEquals(ThemeKind.GLASS, resolveThemeKind("Classic"))
        assertEquals(ThemeKind.GLASS, resolveThemeKind("modern"))
    }

    /** r1.3.0：外观页固定只显示风格（Apple）与语言；模糊效果开关与经典主题行已下线。 */
    @Test
    fun `appearance rows are style and language only on any api`() {
        assertEquals(
            listOf(AppearanceRow.STYLE, AppearanceRow.LANGUAGE),
            appearanceRows(ThemeKind.GLASS, 34),
        )
        assertEquals(
            listOf(AppearanceRow.STYLE, AppearanceRow.LANGUAGE),
            appearanceRows(ThemeKind.GLASS, 28),
        )
        assertEquals(
            listOf(AppearanceRow.STYLE, AppearanceRow.LANGUAGE),
            appearanceRows(ThemeKind.CLASSIC, 34),
        )
        assertEquals(
            listOf(AppearanceRow.STYLE, AppearanceRow.LANGUAGE),
            appearanceRows(ThemeKind.CLASSIC, 30),
        )
    }

    @Test
    fun `appearance enum trimmed to two rows`() {
        assertEquals(
            listOf(AppearanceRow.STYLE, AppearanceRow.LANGUAGE),
            AppearanceRow.entries.toList(),
        )
    }

    @Test
    fun `stored ids stay stable`() {
        assertEquals(listOf("glass", "classic"), ThemeKind.entries.map { it.id })
    }
}
