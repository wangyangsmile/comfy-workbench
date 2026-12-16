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
        assertEquals(listOf("glass", "claude", "fujifilm", "classic"), ThemeKind.entries.map { it.id })
    }

    /** r1.3.x：新增 Claude / Fujifilm 正式风格，识别与回落。 */
    @Test
    fun `claude and fujifilm recognized and fall back`() {
        assertEquals(ThemeKind.CLAUDE, resolveThemeKind("claude"))
        assertEquals(ThemeKind.FUJIFILM, resolveThemeKind("fujifilm"))
        assertEquals(ThemeKind.GLASS, resolveThemeKind("claudeX"))
        assertEquals(ThemeKind.GLASS, resolveThemeKind("CLAUDE"))
    }

    /** r1.3.2：品牌主题 kit 映射；旧 classic 兼容与 Apple 都走 APPLE。 */
    @Test
    fun `brand kits map to theme kinds`() {
        assertEquals(KitKind.CLAUDE, kitKindOf(ThemeKind.CLAUDE))
        assertEquals(KitKind.FUJI, kitKindOf(ThemeKind.FUJIFILM))
        assertEquals(KitKind.APPLE, kitKindOf(ThemeKind.GLASS))
        assertEquals(KitKind.APPLE, kitKindOf(ThemeKind.CLASSIC))
    }

    /** r1.3.x：外观页可选顺序 Apple → Claude → Fujifilm。 */
    @Test
    fun `style choices order`() {
        assertEquals(
            listOf(ThemeKind.GLASS, ThemeKind.CLAUDE, ThemeKind.FUJIFILM),
            StyleChoices,
        )
    }
}
