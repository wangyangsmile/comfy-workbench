package com.mie.kreaworkbench.data.workflows

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * v2.1.2：definition 缺正向提示词槽时，从 API 工作流 JSON 的文本编码节点兜底合成 prompt_pool。
 */
class FallbackPromptSpecTest {

    private fun node(clazz: String, title: String, text: String): JSONObject = JSONObject()
        .put("class_type", clazz)
        .put("inputs", JSONObject().put("text", text))
        .put("_meta", JSONObject().put("title", title))

    @Test
    fun picksPositiveTextEncodeAndSkipsNegative() {
        val wf = JSONObject()
            .put("3", node("CLIPTextEncode", "负面提示词", "blurry, low quality"))
            .put("4", node("CLIPTextEncode", "正面提示词", "a girl in white dress"))
        val spec = fallbackPromptSpec(wf)!!
        assertEquals("4", spec.getString("node_id"))
        assertEquals("text", spec.getString("field"))
        assertEquals("prompt_pool", spec.getString("type"))
        assertEquals("a girl in white dress", spec.getString("default"))
        assertEquals("basic", spec.getString("tier"))
    }

    @Test
    fun skipsNegativeTitleCaseInsensitive() {
        val wf = JSONObject()
            .put("3", node("CLIPTextEncode", "Negative Prompt", "bad anatomy"))
        assertNull(fallbackPromptSpec(wf))
    }

    @Test
    fun prefersLongestPositiveCandidate() {
        val wf = JSONObject()
            .put("3", node("CLIPTextEncode", "prompt", "short"))
            .put("6", node("QwenImage21TextEncode", "prompt", "a much longer positive prompt"))
        val spec = fallbackPromptSpec(wf)!!
        assertEquals("6", spec.getString("node_id"))
        assertEquals("a much longer positive prompt", spec.getString("default"))
    }

    @Test
    fun returnsNullWhenNoUsableTextValue() {
        val wf = JSONObject()
            .put("3", JSONObject()
                .put("class_type", "CLIPTextEncode")
                .put("inputs", JSONObject().put("text", ""))
                .put("_meta", JSONObject().put("title", "正面")))
        assertNull(fallbackPromptSpec(wf))
    }
}
