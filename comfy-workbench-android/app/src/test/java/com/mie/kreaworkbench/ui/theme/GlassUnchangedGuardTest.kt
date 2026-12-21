package com.mie.kreaworkbench.ui.theme

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 主题 token 的「三分支字面量」守卫（源码级，不需要 Android 运行时）。
 *
 * r1.2 起毛玻璃 token 是三段式：经典主题跟主题色；深色主题保留原来的黑底白字原值；
 * 浅色 air 主题是「近白毛玻璃 + ink 字」。这里把两套非经典分支的字面量钉在源码里，
 * 防止「顺手整理」时把深色或浅色的值/alpha 改掉。
 */
class GlassUnchangedGuardTest {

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

    private fun assertLiteral(file: String, vararg literals: String) {
        for (lit in literals) {
            assertTrue("$file 缺少 token 原值：$lit", file.contains(lit))
        }
    }

    @Test
    fun `immersive chrome glass literals unchanged`() {
        assertLiteral(
            mainSource("ui", "components", "ImmersiveChrome.kt"),
            // 深色分支原值
            "Color.Black.copy(alpha = 0.58f)",
            "Color.Black.copy(alpha = 0.22f)",
            "Color.White.copy(alpha = 0.72f)",
            "Color.White.copy(alpha = 0.22f)",
            "Color.Black.copy(alpha = 0.65f)",
            // 浅色 air 分支
            "Color(0xFFF7F7F9).copy(alpha = 0.86f)",
            "Color.White.copy(alpha = 0.55f)",
            "Color(0x14111114)",
        )
    }

    @Test
    fun `glass dialogs literals unchanged`() {
        assertLiteral(
            mainSource("ui", "components", "GlassDialogs.kt"),
            // r1.2.1：弹层面改为不透明实色（浅 #F7F8FA / 深 #191A1F），遮罩 0.20
            "Color(0xFF191A1F)",
            "Color(0xFFF7F8FA)",
            "Color.Black.copy(alpha = 0.55f)",
            "Color(0xFFFF8A80)",
            "Color.Black.copy(alpha = 0.20f * scrim.value)",
            "GLASS_OPEN_MS",
            "Color.White.copy(alpha = 0.40f)",
            "Ember",
        )
    }

    @Test
    fun `glass controls literals unchanged`() {
        assertLiteral(
            mainSource("ui", "components", "GlassControls.kt"),
            "Color.White.copy(alpha = 0.08f)",
            "Color.White.copy(alpha = 0.70f)",
            // 浅色 air 分支
            "Color(0x0D111114)",
            "Color(0x24111114)",
            "Color.White.copy(alpha = 0.92f)",
            "Color(0x33000000)",
        )
    }

    @Test
    fun `app nav scrim literals unchanged`() {
        assertLiteral(
            mainSource("ui", "nav", "AppNav.kt"),
            "alpha = 0.75f",
            "alpha = 0.85f",
            "alpha = 0.82f",
            "alpha = 0.48f",
            "alpha = 0.52f",
        )
    }

    @Test
    fun `settings pages veil literals unchanged`() {
        assertLiteral(
            mainSource("ui", "screens", "settings", "SettingsPages.kt"),
            "alpha = 0.48f",
            "alpha = 0.82f",
        )
    }

    @Test
    fun `glass liquid style unchanged`() {
        val src = mainSource("ui", "components", "Glass.kt")
        // r53 液态玻璃：开启路径钉 hazeGlass + Sources 采景 + clear 底 + 轻 tint 数值链。
        assertLiteral(
            src,
            "hazeGlass(",
            "HazeInput.Sources(state)",
            "GlassStyle.clear",
            "specularIntensity(0.5f)",
            "ambientResponse(0.2f)",
        )
        // 旧 blur 管线已废弃，不许回退（r52 的灰黑扁块就是它）。
        assertFalse("Glass.kt 不许再引用 hazeBlur", src.contains("hazeBlur"))
    }

    @Test
    fun `local theme kind defaults to glass`() {
        assertLiteral(
            mainSource("ui", "theme", "Theme.kt"),
            "staticCompositionLocalOf { ThemeKind.GLASS }",
        )
    }
}
