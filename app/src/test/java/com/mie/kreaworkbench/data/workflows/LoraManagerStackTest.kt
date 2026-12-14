package com.mie.kreaworkbench.data.workflows

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * LoraManager 方言（class_type = "Lora Loader (LoraManager)"）：
 * 识别 / 解析 / 序列化 / text 标签重建 / 写回。
 * fixture 取自实测工作流「Moss大师8步」的节点 214。
 */
class LoraManagerStackTest {

    private fun wf(): JSONObject = JSONObject(MOSS_LM_WF)

    private fun node() = loraStackNodes(wf()).single()

    // ---------- 识别 ----------

    @Test
    fun findsLoraManagerNode() {
        val n = node()
        assertEquals("214", n.nodeId)
        assertEquals("Lora Loader (LoraManager)", n.classType)
        assertEquals(LoraStackDialect.LORA_MANAGER, n.dialect)
        assertTrue(n.editable)
        assertEquals("五行 LoRA", 5, n.rows.size)
    }

    @Test
    fun parsesRowsInPluginFormat() {
        val rows = node().rows
        assertEquals("Moss/style/真实系/风格-真实系-空気感写真", rows[0].name)
        assertEquals(1.0, rows[0].strength, 1e-9)
        assertEquals(1.0, rows[0].strengthClip, 1e-9)
        assertTrue(rows[0].enabled)
        assertEquals("负强度不夹紧（插件本身不夹）", -5.0, rows[2].strength, 1e-9)
        assertEquals(2.0, rows[4].strength, 1e-9)
        assertEquals("Moss/滑块/滑块-腿长（0~3）", rows[4].name)
    }

    @Test
    fun respectsInactiveRow() {
        val wf = JSONObject(
            """{"1":{"class_type":"Lora Loader (LoraManager)","inputs":{"text":"","loras":{"__value__":[{"name":"a","strength":"1.00","active":false}]}}}}""",
        )
        val n = loraStackNodes(wf).single()
        assertFalse(n.rows.single().enabled)
        assertEquals(0, enabledCount(n.rows))
    }

    @Test
    fun linkedLorasIsReadOnly() {
        val wf = JSONObject(
            """{"1":{"class_type":"Lora Loader (LoraManager)","inputs":{"loras":["9",0]}}}""",
        )
        val n = loraStackNodes(wf).single()
        assertFalse(n.editable)
        assertTrue(n.rows.isEmpty())
    }

    // ---------- 序列化 ----------

    @Test
    fun serializeKeepsPluginShape() {
        val rows = node().rows
        val value = serializeLoraManagerValue(rows)
        val arr = value.getJSONArray(LORA_MANAGER_VALUE_KEY)
        assertEquals(5, arr.length())
        val first = arr.getJSONObject(0)
        assertEquals("Moss/style/真实系/风格-真实系-空気感写真", first.getString("name"))
        assertEquals("强度必须是两位小数字符串", "1.00", first.getString("strength"))
        assertEquals("1.00", first.getString("clipStrength"))
        assertTrue(first.getBoolean("active"))
        assertEquals("Moss/更好的/PornMaster_Moss_de-SFT_rank_256", arr.getJSONObject(2).getString("name"))
        assertEquals("-5.00", arr.getJSONObject(2).getString("strength"))
    }

    @Test
    fun serializeParseRoundTrip() {
        val rows = node().rows
        val again = parseLoraManagerRows(serializeLoraManagerValue(rows))!!
        assertEquals(rows.map { it.name }, again.map { it.name })
        assertEquals(rows.map { it.strength }, again.map { it.strength })
        assertEquals(rows.map { it.strengthClip }, again.map { it.strengthClip })
        assertEquals(rows.map { it.enabled }, again.map { it.enabled })
    }

    @Test
    fun missingValueKeyReturnsNull() {
        assertNull(parseLoraManagerRows(JSONObject("""{"other":[]}""")))
    }

    // ---------- text 标签 ----------

    @Test
    fun rebuildsSyntaxTextFromActiveRows() {
        val text = loraManagerSyntaxText(node().rows)
        assertEquals(
            "<lora:Moss/style/真实系/风格-真实系-空気感写真:1.00> " +
                "<lora:Moss/style/真实系/风格-真实系-生命力写真:1.00> " +
                "<lora:Moss/更好的/PornMaster_Moss_de-SFT_rank_256:-5.00> " +
                "<lora:Moss/更好的/更好的亚洲女性:1.00> " +
                "<lora:Moss/滑块/滑块-腿长（0~3）:2.00>",
            text,
        )
    }

    @Test
    fun syntaxTextSkipsInactiveAndBlank() {
        val rows = listOf(
            newStackRow("a", 1.0, 0),
            newStackRow("", 1.0, 1),
            newStackRow("b", 0.5, 2).copy(enabled = false),
        )
        assertEquals("<lora:a:1.00>", loraManagerSyntaxText(rows))
    }

    // ---------- 写回 ----------

    @Test
    fun applyWritesLorasAndText() {
        val wf = wf()
        val rows = node().rows.withoutRow(node().rows[0].id)
        val stacks = JSONObject().put("214", JSONArray().also { a -> rows.forEach { a.put(stackRowJson(it)) } })
        assertEquals(1, applyLoraStacks(wf, stacks))

        val inputs = wf.getJSONObject("214").getJSONObject("inputs")
        val after = parseLoraManagerRows(inputs.getJSONObject("loras"))!!
        assertEquals(4, after.size)
        assertEquals("Moss/style/真实系/风格-真实系-生命力写真", after[0].name)

        val text = inputs.getString("text")
        assertFalse("删掉的行不能还留在 text 里", text.contains("空気感写真"))
        assertTrue(text.startsWith("<lora:Moss/style/真实系/风格-真实系-生命力写真:1.00>"))
        assertEquals("__lm_autocomplete_meta_text 必须原样保留", "text", 
            inputs.getJSONObject("__lm_autocomplete_meta_text").getString("textWidgetName"))
    }

    @Test
    fun applyLeavesLinkedTextAlone() {
        val wf = JSONObject(
            """{"1":{"class_type":"Lora Loader (LoraManager)","inputs":{
                 "text":["7",0],
                 "loras":{"__value__":[{"name":"a","strength":"1.00","active":true}]}}}}""",
        )
        val stacks = JSONObject().put("1", JSONArray().put(stackRowJson(newStackRow("b", 0.8))))
        assertEquals(1, applyLoraStacks(wf, stacks))
        val inputs = wf.getJSONObject("1").getJSONObject("inputs")
        assertEquals("text 是连线，不能覆盖", 2, inputs.getJSONArray("text").length())
        assertEquals(1, parseLoraManagerRows(inputs.getJSONObject("loras"))!!.size)
    }

    @Test
    fun ausBossUnchanged() {
        // 回归：同一个函数按现有值形态选方言，AusBoss 仍是字符串
        val wf = JSONObject(
            """{"38":{"class_type":"AUSBOSS_NODES_LoraLoader","inputs":{"loras":"[]"}}}""",
        )
        val stacks = JSONObject().put("38", JSONArray().put(stackRowJson(newStackRow("x.safetensors"))))
        assertEquals(1, applyLoraStacks(wf, stacks))
        assertTrue(wf.getJSONObject("38").getJSONObject("inputs").getString("loras").contains("x.safetensors"))
    }

    private companion object {
        /** 实测工作流的节点 214（只保留判定所需字段）。 */
        const val MOSS_LM_WF = """
{
  "214": {
    "inputs": {
      "__lm_autocomplete_meta_text": {"version": 1, "textWidgetName": "text"},
      "text": "<lora:Moss/style/真实系/风格-真实系-空気感写真:1.00>",
      "loras": {"__value__": [
        {"name":"Moss/style/真实系/风格-真实系-空気感写真","strength":"1.00","clipStrength":"1.00","active":true,"expanded":false,"selected":false,"locked":false},
        {"name":"Moss/style/真实系/风格-真实系-生命力写真","strength":"1.00","clipStrength":"1.00","active":true,"expanded":false,"selected":false,"locked":false},
        {"name":"Moss/更好的/PornMaster_Moss_de-SFT_rank_256","strength":"-5.00","clipStrength":"-5.00","active":true,"expanded":false,"selected":false,"locked":false},
        {"name":"Moss/更好的/更好的亚洲女性","strength":"1.00","clipStrength":"1.00","active":true,"expanded":false,"selected":false,"locked":false},
        {"name":"Moss/滑块/滑块-腿长（0~3）","strength":"2.00","clipStrength":"2.00","active":true,"expanded":false,"selected":false,"locked":false}
      ]},
      "model": ["1", 0]
    },
    "class_type": "Lora Loader (LoraManager)",
    "_meta": {"title": "LoRA 加载器 (LoraManager)", "cnr_id": "comfyui-lora-manager"}
  }
}
"""
    }
}
