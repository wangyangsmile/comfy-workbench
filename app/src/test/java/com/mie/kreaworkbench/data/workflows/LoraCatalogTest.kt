package com.mie.kreaworkbench.data.workflows

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** LoRA 目录树 / 名字归一化：选择器的数据准备（逐级展开 + 搜索 + 两家写法转换）。 */
class LoraCatalogTest {

    private val files = listOf(
        "Moss\\style\\真实系\\风格-真实系-空気感写真.safetensors",
        "Moss\\style\\真实系\\风格-真实系-生命力写真.safetensors",
        "Moss\\更好的\\更好的亚洲女性.safetensors",
        "Moss\\滑块\\滑块-腿长（0~3）.safetensors",
        "SDXL\\inkwash.ckpt",
        "loose_lora.pt",
    )

    @Test
    fun splitsBackslashAndSlash() {
        assertEquals(listOf("Moss", "style", "a.safetensors"), loraPathParts("Moss\\style\\a.safetensors"))
        assertEquals(listOf("Moss", "style", "a.safetensors"), loraPathParts("Moss/style/a.safetensors"))
        assertEquals(listOf("a.safetensors"), loraPathParts("a.safetensors"))
    }

    @Test
    fun managerNameDropsExtensionAndUsesSlash() {
        assertEquals(
            "Moss/style/真实系/风格-真实系-空気感写真",
            loraManagerName("Moss\\style\\真实系\\风格-真实系-空気感写真.safetensors"),
        )
        assertEquals("SDXL/inkwash", loraManagerName("SDXL\\inkwash.ckpt"))
        assertEquals("loose_lora", loraManagerName("loose_lora.pt"))
    }

    @Test
    fun stripExtensionIsCaseInsensitive() {
        assertEquals("a", stripLoraExtension("a.safetensors"))
        assertEquals("a", stripLoraExtension("a.SafeTensors"))
        assertEquals("a.ckpt.bak", stripLoraExtension("a.ckpt.bak"))
    }

    @Test
    fun buildsTreeWithCounts() {
        val root = buildLoraTree(files)
        assertEquals("", root.path)
        assertEquals(files.size, root.totalFiles)
        assertEquals(listOf("loose_lora.pt"), root.files.map { it.raw })
        assertEquals(listOf("Moss", "SDXL"), root.dirs.map { it.name })
        val moss = root.dirs.first()
        assertEquals(4, moss.totalFiles)
        assertEquals("按名字排序（ASCII 在中文之前）", listOf("style", "更好的", "滑块"), moss.dirs.map { it.name })
    }

    @Test
    fun flattenHonoursExpandedSet() {
        val root = buildLoraTree(files)
        val collapsed = flattenLoraTree(root, emptySet())
        // 根文件 + 两个折叠目录
        assertEquals(3, collapsed.size)
        assertTrue(collapsed[1] is LoraTreeRow.DirRow && !(collapsed[1] as LoraTreeRow.DirRow).expanded)

        val open = flattenLoraTree(root, setOf("Moss"))
        assertTrue((open[1] as LoraTreeRow.DirRow).expanded)
        assertEquals("根文件 + Moss + Moss 的 3 个子目录 + SDXL", 6, open.size)
    }

    @Test
    fun defaultExpandOpensTopLevel() {
        val root = buildLoraTree(files)
        assertEquals(setOf("Moss", "SDXL"), defaultExpandedDirs(root))
    }

    @Test
    fun searchesByNameAndFolder() {
        val root = buildLoraTree(files)
        assertEquals(
            listOf("风格-真实系-空気感写真"),
            searchLoraFiles(root, "空気感").map { it.displayName },
        )
        assertEquals(2, searchLoraFiles(root, "真实系").size)
        assertEquals(1, searchLoraFiles(root, "SDXL").size)
        assertTrue(searchLoraFiles(root, "  ").isEmpty())
        assertTrue(searchLoraFiles(root, "不存在的名字").isEmpty())
        assertEquals(1, searchLoraFiles(root, "moss", limit = 1).size)
    }
}
