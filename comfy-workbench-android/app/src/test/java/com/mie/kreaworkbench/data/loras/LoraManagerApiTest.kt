package com.mie.kreaworkbench.data.loras

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v2.2.0：LoRA 库（LoRA Manager）响应解析与文件夹树/名称归一化。纯 JVM，不联网。 */
class LoraManagerApiTest {

    @Test
    fun normalFolder_handlesBackslashAndExtraSlashes() {
        assertEquals("", normalFolder(""))
        assertEquals("style/real", normalFolder("\\style\\real\\"))
        assertEquals("a/b/c", normalFolder(" /a//b/c/ "))
    }

    @Test
    fun parseLmItem_readsAllFieldsAndStackName() {
        val o = JSONObject(
            """
            {
              "file_path": "D:\\models\\loras\\style\\real\\hair_v2.safetensors",
              "file_name": "hair_v2.safetensors",
              "model_name": "hair_v2",
              "folder": "style\\real",
              "base_model": "Illustrious",
              "preview_url": "/api/lm/previews?path=hair_v2.png",
              "preview_nsfw_level": 1,
              "favorite": true,
              "usage_count": 12,
              "tags": ["hair", "", "style"],
              "notes": "n",
              "from_civitai": true,
              "civitai": {"modelId": 555, "name": "HairModel", "creator": {"username": "alice"}},
              "sha256": "abc",
              "file_size": 123456,
              "modified": 1700000000.5
            }
            """.trimIndent(),
        )
        val item = parseLmItem(o)
        assertEquals("hair_v2", item.modelName)
        assertEquals("style/real", item.folder)
        assertEquals("style/real/hair_v2", item.stackName)
        assertEquals("style/real/hair_v2.safetensors", item.lookupName)
        assertEquals("safetensors", item.ext)
        assertEquals("Illustrious", item.baseModel)
        assertTrue(item.favorite)
        assertEquals(12, item.usageCount)
        assertEquals(listOf("hair", "style"), item.tags)
        assertEquals("n", item.notes)
        assertEquals(555L, item.civitaiModelId)
        assertEquals("alice", item.creator)
        assertEquals(123456L, item.fileSize)
        assertEquals(1700000000.5, item.modified, 0.0001)
    }

    @Test
    fun parseLmItem_fallsBackToFileNameAndDefaults() {
        val o = JSONObject("""{"file_path": "x.safetensors", "file_name": "x.safetensors"}""")
        val item = parseLmItem(o)
        assertEquals("x.safetensors", item.modelName)
        assertEquals("", item.folder)
        assertEquals("x", item.stackName)
        assertFalse(item.favorite)
        assertEquals(0, item.usageCount)
        assertEquals(0L, item.civitaiModelId)
        assertEquals("", item.creator)
        assertEquals("", item.notes)
        assertEquals("safetensors", item.ext)
    }

    @Test
    fun parseLmPage_parsesItemsAndTotals() {
        val o = JSONObject(
            """
            {
              "items": [
                {"file_path": "a.safetensors", "model_name": "a", "folder": ""},
                {"file_path": "b.safetensors", "model_name": "b", "folder": "f"}
              ],
              "total": 25,
              "page": 2,
              "total_pages": 3
            }
            """.trimIndent(),
        )
        val page = parseLmPage(o)
        assertEquals(2, page.items.size)
        assertEquals(25, page.total)
        assertEquals(2, page.page)
        assertEquals(3, page.totalPages)
        assertEquals("f/b", page.items[1].stackName)
    }

    @Test
    fun parseLmItem_stackNameUsesRealFileNameNotDisplayTitle() {
        // 标题是 A、真实文件是 aaa.safetensors：发到 LoRA Manager 栈里的必须是 aaa（目录保留、去扩展名）
        val o = JSONObject(
            """{"file_path": "D:\\models\\loras\\style\\aaa.safetensors", "file_name": "aaa.safetensors", "model_name": "A", "folder": "style"}""",
        )
        val item = parseLmItem(o)
        assertEquals("A", item.modelName)
        assertEquals("style/aaa", item.stackName)
        assertEquals("style/aaa.safetensors", item.lookupName)

        // 没给 file_name 时从 file_path 兜底取文件名
        val onlyPath = parseLmItem(JSONObject("""{"file_path": "D:\\loras\\bbb.safetensors", "model_name": "B"}"""))
        assertEquals("bbb.safetensors", onlyPath.fileName)
        assertEquals("bbb", onlyPath.stackName)
        assertEquals("B", onlyPath.modelName)
    }

    @Test
    fun parseLmPage_emptyDefaults() {
        val page = parseLmPage(JSONObject("{}"))
        assertEquals(0, page.items.size)
        assertEquals(0, page.total)
        assertEquals(1, page.page)
        assertEquals(1, page.totalPages)
    }

    @Test
    fun parseLmFolder_buildsNestedTreeAndFind() {
        val o = JSONObject(
            """
            {
              "count": 3,
              "folders": {
                "zeta": {"count": 1, "items": [{"relative_path": "z", "model_name": "z"}]},
                "anima": {
                  "count": 2,
                  "folders": {"sub": {"count": 1, "items": []}},
                  "items": [{"relative_path": "a", "model_name": "a"}]
                }
              },
              "items": [{"relative_path": "root_lora", "model_name": "root_lora"}]
            }
            """.trimIndent(),
        )
        val root = parseLmFolder(o)
        assertEquals("", root.name)
        assertEquals("", root.relativePath)
        assertEquals(3, root.count)
        assertEquals(1, root.items.size)
        // 子文件夹按名称排序
        assertEquals(listOf("anima", "zeta"), root.folders.map { it.name })
        assertEquals("anima", root.folders[0].relativePath)
        assertEquals("anima/sub", root.folders[0].folders[0].relativePath)
        assertNotNull(root.find("anima/sub"))
        assertEquals("sub", root.find("anima/sub")?.name)
        assertEquals("", root.find("")?.relativePath)
        assertEquals(null, root.find("missing"))
    }

    @Test
    fun detailNotes_prefersMetadataEvenWhenCleared() {
        // 详情 metadata 带备注 → 用详情的
        assertEquals("新备注", detailNotes(JSONObject("""{"notes": "新备注"}"""), "旧备注"))
        // 详情 metadata 明确是空串（用户已清空）→ 不能回落列表旧备注
        assertEquals("", detailNotes(JSONObject("""{"notes": ""}"""), "旧备注"))
        // metadata 没带 notes 字段 / 为 null → 回落列表值
        assertEquals("旧备注", detailNotes(JSONObject("""{"model_name": "a"}"""), "旧备注"))
        assertEquals("旧备注", detailNotes(JSONObject("""{"notes": null}"""), "旧备注"))
    }

    @Test
    fun lmSort_queries() {
        assertEquals("usage:desc", LmSort.USAGE_DESC.query)
        assertEquals("usage:asc", LmSort.USAGE_ASC.query)
    }
}
