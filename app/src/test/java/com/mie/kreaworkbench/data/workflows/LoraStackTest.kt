package com.mie.kreaworkbench.data.workflows

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * AusBoss LoRA 栈：识别、解析 / 序列化往返、写回、行编辑。
 * fixture 取自实测可跑通的 MOSS 文生图 API 工作流（节点 38，class_type = AUSBOSS_NODES_LoraLoader）。
 */
class LoraStackTest {

    private fun mossWf(): JSONObject = JSONObject(MOSS_WF)

    private fun stackNode(): LoraStackNode = loraStackNodes(mossWf()).single()

    // ---------- 识别 ----------

    @Test
    fun findsAusBossStackNode() {
        val nodes = loraStackNodes(mossWf())
        assertEquals("只应识别出 1 个栈节点", 1, nodes.size)
        val node = nodes.single()
        assertEquals("38", node.nodeId)
        assertEquals("AUSBOSS_NODES_LoraLoader", node.classType)
        assertEquals("LoRA 加载器 🆎", node.nodeTitle)
        assertTrue("字符串且可解析 → 可编辑", node.editable)
    }

    @Test
    fun parsesRowsFromRealStack() {
        val rows = stackNode().rows
        assertEquals(2, rows.size)
        assertEquals("lora_latest.safetensors", rows[0].name.substringAfterLast('\\'))
        assertEquals("Moss\\很好的工作流lora\\lora_latest.safetensors", rows[0].name)
        assertEquals(1.0, rows[0].strength, 1e-9)
        assertEquals(1.0, rows[0].strengthClip, 1e-9)
        assertTrue(rows[0].enabled)
        assertEquals("KOOK-MOSS-SFT-观澜(2).safetensors", rows[1].name.substringAfterLast('\\'))
        assertEquals("rmwvvgp4z305", rows[0].id)
        assertEquals("rmwvvh13r307", rows[1].id)
    }

    @Test
    fun ignoresSingleSlotLoaders() {
        // 标准 LoraLoader 有 lora_name，没有 loras → 不是栈节点（仍由现有 LoraToggle 处理）
        val wf = JSONObject(
            """{"4":{"class_type":"LoraLoader","inputs":{"lora_name":"a.safetensors","strength_model":0.8,"strength_clip":0.8}}}""",
        )
        assertTrue(loraStackNodes(wf).isEmpty())
    }

    @Test
    fun ignoresNonLoraNodesWithLorasField() {
        val wf = JSONObject(
            """{"9":{"class_type":"SomeSampler","inputs":{"loras":"[]"}}}""",
        )
        assertTrue("类名不含 lora 不算栈节点", loraStackNodes(wf).isEmpty())
    }

    @Test
    fun linkedStackIsReadOnly() {
        val wf = JSONObject(
            """{"5":{"class_type":"AUSBOSS_NODES_LoraLoader","inputs":{"loras":["7",0]}}}""",
        )
        val node = loraStackNodes(wf).single()
        assertFalse(node.editable)
        assertTrue(node.rows.isEmpty())
    }

    @Test
    fun brokenJsonIsReadOnlyNotCrash() {
        val wf = JSONObject(
            """{"5":{"class_type":"AUSBOSS_NODES_LoraLoader","inputs":{"loras":"{not json"}}}""",
        )
        val node = loraStackNodes(wf).single()
        assertFalse("解析失败必须只读，不能当成空栈", node.editable)
        assertNull(parseStackRows("{not json"))
    }

    // ---------- 解析 / 序列化 ----------

    @Test
    fun emptyStackIsLegal() {
        assertEquals(emptyList<LoraStackRow>(), parseStackRows(""))
        assertEquals(emptyList<LoraStackRow>(), parseStackRows("[]"))
        assertEquals(emptyList<LoraStackRow>(), parseStackRows("   "))
        assertEquals(emptyList<LoraStackRow>(), parseStackRows(null))
    }

    @Test
    fun defaultsFilledWhenMissing() {
        val rows = parseStackRows("""[{"name":"a.safetensors"}]""")!!
        assertEquals(1, rows.size)
        assertEquals(1.0, rows[0].strength, 1e-9)
        assertEquals("strength_clip 缺省跟随 strength", 1.0, rows[0].strengthClip, 1e-9)
        assertTrue("enabled 缺省 true", rows[0].enabled)
        assertEquals("", rows[0].id)
    }

    @Test
    fun serializeRoundTrip() {
        val original = parseStackRows(STACK_RAW)!!
        val again = parseStackRows(serializeStackRows(original))!!
        assertEquals(original, again)
    }

    @Test
    fun serializeWritesIntegralStrengthAsInteger() {
        // 上游写法是 "strength":1 而不是 1.0，保持一致（不影响解析，但便于人工核对）
        val text = serializeStackRows(parseStackRows(STACK_RAW)!!)
        assertTrue("整数强度不应写成 1.0：$text", text.contains("\"strength\":1,"))
        assertTrue("非整数强度保留小数", serializeStackRows(listOf(newStackRow("a", 0.75))).contains("0.75"))
    }

    @Test
    fun keepsUnknownGroupFields() {
        val rows = parseStackRows("""[{"name":"a","group":"人像","group_off":true,"strength":0.5}]""")!!
        assertEquals("人像", rows[0].group)
        assertTrue(rows[0].groupOff)
        val text = serializeStackRows(rows)
        val back = JSONArray(text).getJSONObject(0)
        assertEquals("人像", back.getString("group"))
        assertTrue(back.getBoolean("group_off"))
    }

    @Test
    fun clampsStrength() {
        assertEquals(10.0, clampStackStrength(50.0), 1e-9)
        assertEquals(-10.0, clampStackStrength(-50.0), 1e-9)
        assertEquals(0.76, clampStackStrength(0.7571), 1e-9)
        val rows = parseStackRows("""[{"name":"a","strength":99}]""")!!
        assertEquals(10.0, rows[0].strength, 1e-9)
    }

    // ---------- 写回 ----------

    @Test
    fun applyWritesStackBack() {
        val wf = mossWf()
        val rows = stackNode().rows + newStackRow("Moss\\style\\new.safetensors", 0.6, 1)
        val stacks = JSONObject().put("38", JSONArray().also { a -> rows.forEach { a.put(stackRowJson(it)) } })
        assertEquals(1, applyLoraStacks(wf, stacks))

        val after = parseStackRows(wf.getJSONObject("38").getJSONObject("inputs").getString("loras"))!!
        assertEquals(3, after.size)
        assertEquals("Moss\\style\\new.safetensors", after[2].name)
        assertEquals(0.6, after[2].strength, 1e-9)
        assertEquals("原行不受影响", "rmwvvgp4z305", after[0].id)
    }

    @Test
    fun applySkipsLinkedAndUnknownNodes() {
        val wf = JSONObject(
            """{"5":{"class_type":"AUSBOSS_NODES_LoraLoader","inputs":{"loras":["7",0]}},"6":{"class_type":"KSampler","inputs":{}}}""",
        )
        val stacks = JSONObject()
            .put("5", JSONArray().put(stackRowJson(newStackRow("a"))))
            .put("6", JSONArray().put(stackRowJson(newStackRow("b"))))
            .put("99", JSONArray().put(stackRowJson(newStackRow("c"))))
        assertEquals("连线节点与非栈节点都不写", 0, applyLoraStacks(wf, stacks))
        assertNotNull(wf.getJSONObject("5").getJSONObject("inputs").getJSONArray("loras"))
    }

    @Test
    fun applyWithNullStacksIsNoop() {
        val wf = mossWf()
        val before = wf.getJSONObject("38").getJSONObject("inputs").getString("loras")
        assertEquals(0, applyLoraStacks(wf, null))
        assertEquals(before, wf.getJSONObject("38").getJSONObject("inputs").getString("loras"))
    }

    @Test
    fun emptyRowIsKeptSoNodeCanStillRun() {
        // 空 name 的行上游会跳过，不报错；界面上允许存在"刚加还没选文件"的行
        val rows = listOf(newStackRow("")) + stackNode().rows
        val wf = mossWf()
        applyLoraStacks(wf, JSONObject().put("38", JSONArray().also { a -> rows.forEach { a.put(stackRowJson(it)) } }))
        val after = parseStackRows(wf.getJSONObject("38").getJSONObject("inputs").getString("loras"))!!
        assertEquals(3, after.size)
        assertEquals("", after[0].name)
    }

    // ---------- 行编辑 ----------

    @Test
    fun rowEditingOps() {
        val rows = stackNode().rows
        val id0 = rows[0].id
        val id1 = rows[1].id

        assertEquals("fixture 两行都开着", 2, enabledCount(rows))

        val off = rows.withRow(rows[0].copy(enabled = false))
        assertEquals(1, enabledCount(off))
        assertEquals(id1, off[1].id)

        assertEquals(listOf(id1, id0), rows.movedRow(id0, 1).map { it.id })
        assertEquals("越界不动", rows, rows.movedRow(id0, -1))
        assertEquals(listOf(id1), rows.withoutRow(id0).map { it.id })

        val allOn = rows.allEnabled(true)
        assertEquals(2, enabledCount(allOn))
        assertEquals(0, enabledCount(allOn.allEnabled(false)))
    }

    @Test
    fun newRowIdIsUniqueAndPrefixed() {
        val a = newStackRow("a", 1.0, 0)
        val b = newStackRow("a", 1.0, 1)
        assertTrue(a.id.startsWith("r"))
        assertTrue("同一毫秒内连续添加也不撞", a.id != b.id)
        assertTrue("新行默认开启", a.enabled)
    }

    private companion object {
        /** 真实工作流里的 loras 原文（值本身，已去掉外层转义）。 */
        const val STACK_RAW =
            """[{"id":"rmwvvgp4z305","name":"Moss\\很好的工作流lora\\lora_latest.safetensors","strength":1,"strength_clip":1,"enabled":true,"triggers":""},{"id":"rmwvvh13r307","name":"Moss\\style\\KOOK-MOSS-SFT-观澜(2).safetensors","strength":1,"strength_clip":1,"enabled":true,"triggers":""}]"""

        /** 实测可跑通的 MOSS 文生图 API 工作流（只保留验道所需节点）。 */
        const val MOSS_WF = """
{
  "2": {"inputs": {"seed": 491776580265472, "steps": 8, "cfg": 1, "sampler_name": "euler",
        "scheduler": "sgm_uniform", "denoise": 1, "model": ["38", 0], "positive": ["5", 0],
        "negative": ["9", 0], "latent_image": ["3", 0]},
        "class_type": "KSampler", "_meta": {"title": "K采样器"}},
  "11": {"inputs": {"unet_name": "Moss\\Moss-dirtyMoss_int8_convrot.safetensors", "weight_dtype": "default"},
         "class_type": "UNETLoader", "_meta": {"title": "UNet加载器"}},
  "38": {"inputs": {"loras": "[{\"id\":\"rmwvvgp4z305\",\"name\":\"Moss\\\\很好的工作流lora\\\\lora_latest.safetensors\",\"strength\":1,\"strength_clip\":1,\"enabled\":true,\"triggers\":\"\"},{\"id\":\"rmwvvh13r307\",\"name\":\"Moss\\\\style\\\\KOOK-MOSS-SFT-观澜(2).safetensors\",\"strength\":1,\"strength_clip\":1,\"enabled\":true,\"triggers\":\"\"}]",
         "trigger_separator": ", ", "on_missing": "error", "model": ["11", 0], "clip": ["12", 0]},
         "class_type": "AUSBOSS_NODES_LoraLoader", "_meta": {"title": "LoRA 加载器 🆎"}}
}
"""
    }
}
