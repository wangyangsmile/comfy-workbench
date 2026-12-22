package com.mie.kreaworkbench.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeStyleTest {

    /** v2.4.0：三套风格已砍，任何存储值恒回落单一风格。 */
    @Test
    fun `every stored value resolves to the single style`() {
        listOf(null, "", "glass", "claude", "fujifilm", "classic", "Classic", "CLAUDE", "modern")
            .forEach { raw ->
                assertEquals("raw=$raw", ThemeKind.GLASS, resolveThemeKind(raw))
            }
    }

    /** 外观页只剩语言行，风格/深色行已下线。 */
    @Test
    fun `appearance rows are language only`() {
        ThemeKind.entries.forEach { kind ->
            listOf(28, 34).forEach { sdk ->
                assertEquals(
                    listOf(AppearanceRow.LANGUAGE),
                    appearanceRows(kind, sdk),
                )
            }
        }
    }

    @Test
    fun `no style choices remain`() {
        assertTrue(StyleChoices.isEmpty())
    }

    @Test
    fun `stored ids stay stable for compatibility`() {
        assertEquals(listOf("glass", "claude", "fujifilm", "classic"), ThemeKind.entries.map { it.id })
    }

    /** kit 映射恒 APPLE，与单一风格回落一致。 */
    @Test
    fun `kit kind is always the single kit`() {
        ThemeKind.entries.forEach { kind ->
            assertEquals(KitKind.APPLE, kitKindOf(kind))
        }
    }
}
