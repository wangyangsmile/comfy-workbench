package com.mie.kreaworkbench.data.assets

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 图库数据契约的单测：解析、待删除判定、URL 拼装。
 * 样例照抄 Waxa-Studio `/waxa/assets/query` 与 `/waxa/assets/meta` 的真实返回形状。
 */
class AssetParseTest {

    private fun assetJson(
        id: String = "ac641dd6-b088-4e3f-8374-c353a790589a",
        name: String = "ComfyUI_00013_.png",
        filename: String = "ComfyUI_00013_.png",
        subfolder: String = "",
        source: String = "output",
        kind: String = "image",
        mime: String? = "image/png",
    ) = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("filename", filename)
        put("subfolder", subfolder)
        put("source", source)
        put("kind", kind)
        put("mime_type", mime ?: JSONObject.NULL)
        put("size", 1_234_567L)
        put("created_at", 1_700_000_000_000L)
    }

    @Test
    fun parsesAsset() {
        val a = parseRemoteAsset(assetJson())!!
        assertEquals("ComfyUI_00013_.png", a.filename)
        assertEquals("output", a.source)
        assertEquals("ComfyUI_00013_", a.displayName)
        assertEquals("image/png", a.mime)
        assertTrue(a.isImage)
        assertFalse(a.inTrash)
    }

    @Test
    fun ratingAndFavAreParsedFromServerShape() {
        val rated = parseRemoteAsset(assetJson().put("rating", 4).put("fav", true))!!
        assertEquals(4, rated.rating)
        assertTrue(rated.fav)
        // 越界/缺省收敛到 0..5
        assertEquals(5, parseRemoteAsset(assetJson().put("rating", 9))!!.rating)
        assertEquals(0, parseRemoteAsset(assetJson().put("rating", -3))!!.rating)
        val plain = parseRemoteAsset(assetJson())!!
        assertEquals(0, plain.rating)
        assertFalse(plain.fav)
    }

    @Test
    fun albumOnlyShowsOutputImagesAndNeverVideos() {
        assertTrue(parseRemoteAsset(assetJson())!!.showInAlbum)
        // 视频：无论扩展名/mime 怎么写都不进相册
        assertFalse(parseRemoteAsset(assetJson(filename = "clip.mp4", kind = "video", mime = "video/mp4"))!!.showInAlbum)
        assertFalse(parseRemoteAsset(assetJson(filename = "live.webm", kind = "image", mime = "video/webm"))!!.showInAlbum)
        // 非 output 来源（input/temp）也不进
        assertFalse(parseRemoteAsset(assetJson(source = "input"))!!.showInAlbum)
        // 待删除目录不进
        assertFalse(parseRemoteAsset(assetJson(subfolder = "_trash"))!!.showInAlbum)
    }

    @Test
    fun missingIdOrFilenameIsRejected() {
        assertNull(parseRemoteAsset(assetJson(id = "")))
        // filename 空时回退 name；两个都空才丢
        val fallback = parseRemoteAsset(assetJson(filename = "", name = "x.png"))!!
        assertEquals("x.png", fallback.filename)
        assertNull(parseRemoteAsset(assetJson(filename = "", name = "")))
    }

    @Test
    fun subfolderIsNormalizedAndTrashDetected() {
        val nested = parseRemoteAsset(assetJson(subfolder = "/ANIMA图片/"))!!
        assertEquals("ANIMA图片", nested.subfolder)
        assertFalse(nested.inTrash)

        val trashed = parseRemoteAsset(assetJson(subfolder = "_trash"))!!
        assertTrue(trashed.inTrash)
        val deeper = parseRemoteAsset(assetJson(subfolder = "_trash/2026"))!!
        assertTrue(deeper.inTrash)
    }

    @Test
    fun pageCarriesPagingFlags() {
        val json = JSONObject().apply {
            put("assets", org.json.JSONArray().put(assetJson()).put(assetJson(id = "b")))
            put("has_more", true)
            put("total", 919)
        }
        val page = parseAssetPage(json)
        assertEquals(2, page.items.size)
        assertTrue(page.hasMore)
        assertEquals(919, page.total)
    }

    @Test
    fun emptyOrBrokenPageIsEmptyNotCrash() {
        val page = parseAssetPage(JSONObject())
        assertTrue(page.items.isEmpty())
        assertFalse(page.hasMore)
        assertNull(page.total)
    }

    @Test
    fun metaSplitsCheckpointAndLoras() {
        val json = JSONObject().apply {
            put("id", "a1")
            put("prompt", "1girl, 观澜, best quality")
            put("negative_prompt", "lowres")
            put("resources", org.json.JSONArray().apply {
                put(JSONObject().put("type", "checkpoint").put("name", "krea2_turbo.safetensors"))
                put(JSONObject().put("type", "lora").put("name", "Moss/style/真实系/空気感写真").put("weight", 0.8))
                put(JSONObject().put("type", "lora").put("name", "Moss\\很好的工作流lora\\lora_latest.safetensors"))
                // 非 checkpoint/lora 的资源不冒充基座
                put(JSONObject().put("type", "vae").put("name", "ae.safetensors"))
            })
            put("params", JSONObject().apply {
                put("seed", 12345L).put("steps", 8).put("cfg", 1.0).put("denoise", 0.75)
                put("sampler_name", "euler").put("scheduler", "simple")
                put("width", 1328).put("height", 1776)
            })
            put("has_workflow", true)
        }
        val meta = parseGenerationMeta(json)
        assertEquals("1girl, 观澜, best quality", meta.prompt)
        assertEquals("krea2_turbo.safetensors", meta.checkpointName)
        assertEquals(1, meta.checkpoints.size)
        assertEquals(2, meta.loras.size)
        assertEquals(0.8, meta.loras[0].weight!!, 0.0001)
        // 目录与扩展名都不进显示名
        assertEquals("空気感写真", meta.loras[0].displayName)
        assertEquals("lora_latest", meta.loras[1].displayName)
        assertEquals(8, meta.params!!.steps)
        assertEquals(12345L, meta.params!!.seed)
        assertEquals(1.0, meta.params!!.cfg!!, 0.0001)
        assertEquals(0.75, meta.params!!.denoise!!, 0.0001)
        assertEquals("euler", meta.params!!.sampler)
        assertEquals("simple", meta.params!!.scheduler)
        assertEquals(1328, meta.params!!.width)
        assertEquals(1776, meta.params!!.height)
        assertTrue(meta.hasWorkflow)
        assertFalse(meta.isEmpty)
    }

    @Test
    fun metaWithoutPromptIsEmpty() {
        val meta = parseGenerationMeta(JSONObject().put("id", "a1"))
        assertNull(meta.prompt)
        assertNull(meta.negative)
        assertTrue(meta.resources.isEmpty())
        assertNull(meta.params)
        assertTrue(meta.isEmpty)
        assertEquals("", meta.checkpointName)
    }

    @Test
    fun viewUrlIsAbsoluteAndCarriesFolderAndThumbFlag() {
        val a = parseRemoteAsset(assetJson(subfolder = "blacked"))!!
        val base = "http://192.168.1.9:8188"
        val full = assetViewUrl(a, base, thumb = false)
        // v1.0 第一版就是漏了 base，Coil 拿到相对路径直接放弃 → 有参数没图。
        assertTrue("必须以 http 开头（相对路径 Coil 不认）", full.startsWith("http://192.168.1.9:8188/view?filename=ComfyUI_00013_.png"))
        assertTrue(full.contains("subfolder=blacked"))
        assertTrue(full.contains("type=output"))
        assertFalse(full.contains("preview="))

        // r1.2.2：缩略图不再带 preview=（服务端会同步重编码整张 PNG、阻塞事件循环 ~1s），与大图同址
        val thumb = assetViewUrl(a, base, thumb = true)
        assertEquals(full, thumb)
        assertFalse(thumb.contains("preview="))
        assertTrue(thumb.startsWith(base))

        // 尾斜杠不会拼出 //view
        assertTrue(assetViewUrl(a, "$base/").startsWith("$base/view"))
        // base 为空时返回空串（界面走占位，而不是发一个无 scheme 的请求）
        assertEquals("", assetViewUrl(a, ""))
    }

    @Test
    fun createdAtNaiveStringIsUtc() {
        // ComfyUI assets 表形状："2026-12-14 14:48:43.406602" 是 UTC，不是本地时间；
        // 界面分组时再转 Asia/Shanghai（+8h → 上海 22:48，仍是 14 日）。
        val fromString = parseCreatedAt(
            JSONObject().put("created_at", "2026-12-14 14:48:43.406602"),
        )
        val expected = java.time.LocalDateTime.of(2026, 12, 14, 14, 48, 43, 406_602_000)
            .toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
        assertEquals(expected, fromString)
        // 带 Z / 偏移的 ISO 形状按其时区解析
        assertEquals(
            java.time.Instant.parse("2026-12-14T14:48:43Z").toEpochMilli(),
            parseCreatedAt(JSONObject().put("created_at", "2026-12-14T14:48:43Z")),
        )
        assertEquals(
            java.time.Instant.parse("2026-12-14T14:48:43Z").toEpochMilli(),
            parseCreatedAt(JSONObject().put("created_at", "2026-12-14T22:48:43+08:00")),
        )
        // 数字形状：毫秒照收，秒级（10 位）放大到毫秒
        assertEquals(1_700_000_000_000L, parseCreatedAt(JSONObject().put("created_at", 1_700_000_000_000L)))
        assertEquals(1_700_000_000_000L, parseCreatedAt(JSONObject().put("created_at", 1_700_000_000L)))
        // 坏值不炸
        assertNull(parseCreatedAt(JSONObject().put("created_at", "not a date")))
        assertNull(parseCreatedAt(JSONObject()))
        // 数字形状仍能进 RemoteAsset
        assertEquals(1_700_000_000_000L, parseRemoteAsset(assetJson())!!.createdAt)
    }

    @Test
    fun metaParamsNullFieldsStayNull() {
        val json = JSONObject().apply {
            put("id", "a2")
            put("params", JSONObject().apply {
                put("seed", JSONObject.NULL)
                put("denoise", 0.6)
            })
        }
        val meta = parseGenerationMeta(json)
        // 缺失/null 绝不读成 0 展示
        assertNull(meta.params!!.seed)
        assertNull(meta.params!!.steps)
        assertNull(meta.params!!.cfg)
        assertEquals(0.6, meta.params!!.denoise!!, 0.0001)
        assertFalse(meta.isEmpty)
    }

    @Test
    fun moveOutcomeCounts() {
        val all = parseMoveOutcome(JSONObject().put("moved", 3).put("failed", 0))
        assertTrue(all.ok)
        assertEquals(3, all.moved)

        val partial = parseMoveOutcome(
            JSONObject().put("moved", 2).put("failed", 1)
                .put("errors", org.json.JSONArray().put(JSONObject().put("error", "file_missing"))),
        )
        assertFalse(partial.ok)
        assertEquals(1, partial.failed)
        assertEquals("file_missing", partial.firstError)
    }
}
