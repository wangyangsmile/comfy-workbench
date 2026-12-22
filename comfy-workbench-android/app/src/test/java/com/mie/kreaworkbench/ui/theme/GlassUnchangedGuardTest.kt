package com.mie.kreaworkbench.ui.theme

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 实心统一守卫（源码级，v2.4.0）：主题/组件/导航只剩一套简洁实心浅色——
 * 暖纸底、白卡、墨绿/暖陶，无透明玻璃、无蓝色、无共享大图背景/遮罩。
 * 原 GlassUnchangedGuardTest 钉的是玻璃字面量，已随玻璃下线整体替换。
 */
class SolidUnifyGuardTest {

    private fun source(relative: String): String {
        val candidates = listOf(File(relative), File("..", relative), File("../..", relative))
        val f = candidates.firstOrNull { it.isFile }
        assertTrue(
            "找不到源文件，试过：${candidates.joinToString { it.absolutePath }}",
            f != null,
        )
        return f!!.readText()
    }

    private fun mainSource(vararg parts: String): String =
        source("app/src/main/java/com/mie/kreaworkbench/" + parts.joinToString("/"))

    @Test
    fun `demo tokens are the single palette`() {
        val kit = mainSource("ui", "theme", "Kit.kt")
        listOf(
            "0xFFF6F3EC", // 暖纸底
            "0xFFEFEBE3", // 沉底
            "0xFF1F4D3A", // 墨绿主色
            "0xFFC4622D", // 暖陶
            "0xFF23201B", // 正文
            "0xFF7A7468", // 次要
            "0xFFE7E0D2", // 描边
            "0xFFB33A2B", // 危险
        ).forEach { hex ->
            assertTrue("Kit.kt 缺少 demo 令牌：$hex", kit.contains(hex))
        }
        // 品牌/深色分支恒关
        assertTrue(kit.contains("fun isClaude(): Boolean = false"))
        assertTrue(kit.contains("fun isFuji(): Boolean = false"))
        assertTrue(kit.contains("fun isBrandKit(): Boolean = false"))
    }

    @Test
    fun `theme is forced light with no blue`() {
        val theme = mainSource("ui", "theme", "Theme.kt")
        assertTrue(theme.contains("LocalIsDark provides false"))
        assertFalse("Theme.kt 不许再有深色 scheme", theme.contains("darkColorScheme"))
        assertFalse("Theme.kt 不许再有动态取色", theme.contains("dynamicLightColorScheme"))
        assertFalse("Theme.kt 不许再有蓝色字面量", theme.contains("0xFF2F6BFF"))
    }

    @Test
    fun `glass pipeline is solid only`() {
        val glass = mainSource("ui", "components", "Glass.kt")
        assertFalse("Glass.kt 不许再引用 hazeGlass", glass.contains("hazeGlass("))
        assertFalse("Glass.kt 不许再引用 hazeBlur", glass.contains("hazeBlur"))
        val immersive = mainSource("ui", "components", "ImmersiveChrome.kt")
        assertFalse("ImmersiveChrome 不许再 blur", immersive.contains(".blur("))
    }

    @Test
    fun `app nav has solid dock and no shared backdrop`() {
        val nav = mainSource("ui", "nav", "AppNav.kt")
        assertTrue(nav.contains("BottomDock("))
        assertTrue(nav.contains("DockItem.LORA"))
        assertFalse("AppNav 不许再挂共享大图背景", nav.contains("ImmersiveBackdrop"))
        assertFalse("AppNav 不许再有可读性遮罩", nav.contains("ReadabilityScrim"))
        assertFalse("AppNav 不许再有黑纱", nav.contains("ClassicPageVeil"))
    }

    @Test
    fun `local theme kind defaults to single style`() {
        assertTrue(
            mainSource("ui", "theme", "Theme.kt")
                .contains("staticCompositionLocalOf { ThemeKind.GLASS }"),
        )
    }
}
