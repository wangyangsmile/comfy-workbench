package com.mie.kreaworkbench.ui.screens.gallery

import com.mie.kreaworkbench.data.assets.RemoteAsset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * 相册改版纯逻辑单测：模型识别（多写法/多关键词先出现者）、
 * 日期分组（UTC → Asia/Shanghai）、模型/评分分组、搜索、排序、统计。
 */
class GalleryGroupingTest {

    private fun asset(
        id: String,
        filename: String = "$id.png",
        createdAt: Long? = null,
        rating: Int = 0,
        subfolder: String = "",
        groupName: String = "",
    ) = RemoteAsset(
        id = id,
        name = filename,
        filename = filename,
        subfolder = subfolder,
        source = "output",
        kind = "image",
        mime = "image/png",
        size = 1L,
        createdAt = createdAt,
        groupName = groupName,
        rating = rating,
    )

    // ——— 模型识别 ———

    @Test
    fun detectsMossAndKrea2CaseInsensitively() {
        assertEquals(GalleryModelKind.MOSS, detectGalleryModel("Moss_00001_.png"))
        assertEquals(GalleryModelKind.MOSS, detectGalleryModel("portrait_moss_v2.png"))
        assertEquals(GalleryModelKind.KREA2, detectGalleryModel("krea2_turbo_00013_.png"))
        assertEquals(GalleryModelKind.KREA2, detectGalleryModel("KREA2_00001.png"))
        assertEquals(GalleryModelKind.KREA2, detectGalleryModel("krea-2_edit.png"))
        assertEquals(GalleryModelKind.KREA2, detectGalleryModel("krea_2_i2i.png"))
    }

    @Test
    fun detectsQwen21Spellings() {
        assertEquals(GalleryModelKind.QWEN21, detectGalleryModel("qwen2.1_00001_.png"))
        assertEquals(GalleryModelKind.QWEN21, detectGalleryModel("Qwen-Image-2.1_00002_.png"))
        assertEquals(GalleryModelKind.QWEN21, detectGalleryModel("Qwen2_1_edit_00003_.png"))
        assertEquals(GalleryModelKind.QWEN21, detectGalleryModel("qwen_image_2_1_t2i.png"))
        assertEquals(GalleryModelKind.QWEN21, detectGalleryModel("QWEN21_00004_.png"))
    }

    @Test
    fun earliestKeywordWinsWhenMultipleModelsInFilename() {
        assertEquals(GalleryModelKind.MOSS, detectGalleryModel("moss_krea2_mix.png"))
        assertEquals(GalleryModelKind.KREA2, detectGalleryModel("krea2_moss_mix.png"))
        assertEquals(GalleryModelKind.QWEN21, detectGalleryModel("Qwen2_1_then_moss.png"))
        assertEquals(GalleryModelKind.MOSS, detectGalleryModel("moss_then_Qwen-Image-2.1.png"))
    }

    @Test
    fun unknownModelIsOther() {
        assertEquals(GalleryModelKind.OTHER, detectGalleryModel("ComfyUI_00013_.png"))
        assertEquals(GalleryModelKind.OTHER, detectGalleryModel("zimage_turbo.png"))
        // krea 后面不是 2、qwen 不是 2.1 的不误判
        assertEquals(GalleryModelKind.OTHER, detectGalleryModel("krea1_legacy.png"))
        assertEquals(GalleryModelKind.OTHER, detectGalleryModel("qwen_image_edit.png"))
    }

    // ——— 日期：UTC → Asia/Shanghai ———

    @Test
    fun dateGroupingUsesShanghaiDayForUtcTimestamp() {
        // 2026-12-22T16:30:00Z = 上海 2026-12-23 00:30 → 归 23 日，不是 UTC 的 22 日
        val ms = java.time.Instant.parse("2026-12-22T16:30:00Z").toEpochMilli()
        assertEquals(LocalDate.of(2026, 12, 23), galleryDateOf(ms))
        // 2026-12-22T15:59:59Z = 上海 23:59:59 → 仍是 22 日
        val before = java.time.Instant.parse("2026-12-22T15:59:59Z").toEpochMilli()
        assertEquals(LocalDate.of(2026, 12, 22), galleryDateOf(before))
        assertNull(galleryDateOf(null))
    }

    @Test
    fun dateSectionsDescendAndUnknownLast() {
        val day1 = java.time.Instant.parse("2026-12-20T04:00:00Z").toEpochMilli() // 上海 12-20 12:00
        val day2 = java.time.Instant.parse("2026-12-22T04:00:00Z").toEpochMilli() // 上海 12-22 12:00
        val items = listOf(
            asset("a", createdAt = day1),
            asset("b", createdAt = day2),
            asset("c", createdAt = null),
            asset("d", createdAt = day2 + 60_000),
        )
        val sections = groupGalleryAssets(items, GalleryGroupMode.DATE, GallerySort.NEWEST)
        assertEquals(3, sections.size)
        assertEquals(LocalDate.of(2026, 12, 22), sections[0].date)
        assertEquals(listOf("d", "b"), sections[0].items.map { it.id })
        assertEquals(LocalDate.of(2026, 12, 20), sections[1].date)
        assertTrue(sections[2].unknownDate)
        assertEquals(listOf("c"), sections[2].items.map { it.id })
    }

    // ——— 模型 / 评分分组 ———

    @Test
    fun modelSectionsInFixedOrderAndSkipEmpty() {
        val items = listOf(
            asset("a", filename = "ComfyUI_1.png"),
            asset("b", filename = "Qwen2_1_1.png"),
            asset("c", filename = "moss_1.png"),
            asset("d", filename = "moss_2.png"),
        )
        val sections = groupGalleryAssets(items, GalleryGroupMode.MODEL, GallerySort.NEWEST)
        assertEquals(
            listOf(GalleryModelKind.MOSS, GalleryModelKind.QWEN21, GalleryModelKind.OTHER),
            sections.map { it.model },
        )
        assertEquals(2, sections[0].items.size)
    }

    @Test
    fun ratingSectionsFromFiveStarsToUnrated() {
        val items = listOf(
            asset("a", rating = 0),
            asset("b", rating = 5),
            asset("c", rating = 3),
            asset("d", rating = 5),
            asset("e", rating = 1),
        )
        val sections = groupGalleryAssets(items, GalleryGroupMode.RATING, GallerySort.NEWEST)
        assertEquals(listOf(5, 3, 1, 0), sections.map { it.rating })
        assertEquals(2, sections[0].items.size)
    }

    @Test
    fun ratingSortPutsHighScoreFirstThenNewest() {
        val items = listOf(
            asset("old5", createdAt = 1000, rating = 5),
            asset("new3", createdAt = 9000, rating = 3),
            asset("new5", createdAt = 8000, rating = 5),
            asset("unrated", createdAt = 9999, rating = 0),
        )
        val sections = groupGalleryAssets(items, GalleryGroupMode.MODEL, GallerySort.RATING)
        // 全部 OTHER 一组：5 星（新→旧）→ 3 星 → 未评分
        assertEquals(
            listOf("new5", "old5", "new3", "unrated"),
            sections.single().items.map { it.id },
        )
        val newest = groupGalleryAssets(items, GalleryGroupMode.MODEL, GallerySort.NEWEST)
        assertEquals(
            listOf("unrated", "new3", "new5", "old5"),
            newest.single().items.map { it.id },
        )
    }

    // ——— 搜索 ———

    @Test
    fun searchMatchesFilenameFolderAndGroupCaseInsensitively() {
        val items = listOf(
            asset("a", filename = "Moss_portrait.png"),
            asset("b", filename = "krea2_landscape.png", subfolder = "精选"),
            asset("c", filename = "ComfyUI_9.png", groupName = "海边一组"),
        )
        assertEquals(listOf("a"), filterGalleryAssets(items, "moss").map { it.id })
        assertEquals(listOf("b"), filterGalleryAssets(items, "精选").map { it.id })
        assertEquals(listOf("c"), filterGalleryAssets(items, "海边").map { it.id })
        assertEquals(3, filterGalleryAssets(items, "  ").size)
        assertTrue(filterGalleryAssets(items, "不存在").isEmpty())
    }

    // ——— 统计 ———

    @Test
    fun statsCountsModelsRatedAndAverage() {
        val items = listOf(
            asset("a", filename = "moss_1.png", rating = 5),
            asset("b", filename = "moss_2.png", rating = 4),
            asset("c", filename = "krea2_1.png", rating = 0),
            asset("d", filename = "Qwen-Image-2.1_1.png", rating = 3),
            asset("e", filename = "ComfyUI_1.png", rating = 0),
        )
        val stats = galleryStats(items)
        assertEquals(5, stats.total)
        assertEquals(2, stats.countOf(GalleryModelKind.MOSS))
        assertEquals(1, stats.countOf(GalleryModelKind.KREA2))
        assertEquals(1, stats.countOf(GalleryModelKind.QWEN21))
        assertEquals(1, stats.countOf(GalleryModelKind.OTHER))
        assertEquals(3, stats.rated)
        assertEquals(4.0, stats.averageRating!!, 0.0001)
        assertEquals(1, stats.byRating[5])
        assertEquals(2, stats.byRating[0])
        assertEquals(0, stats.byRating[2])
    }

    @Test
    fun statsAverageIsNullWhenNothingRated() {
        val stats = galleryStats(listOf(asset("a", filename = "moss_1.png")))
        assertEquals(0, stats.rated)
        assertNull(stats.averageRating)
        assertEquals(0, galleryStats(emptyList()).total)
    }

    // ——— 数字格式 ———

    @Test
    fun weightAndParamFormatting() {
        assertEquals("0.80", formatWeight2(0.8))
        assertEquals("1.00", formatWeight2(1.0))
        assertEquals("0.75", formatWeight2(0.75))
        assertEquals("1.0", formatParamNumber(1.0))
        assertEquals("3.5", formatParamNumber(3.5))
        assertEquals("0.75", formatParamNumber(0.75))
        assertEquals("0.6", formatParamNumber(0.6))
    }
}
