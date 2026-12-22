package com.mie.kreaworkbench.ui.screens.gallery

import androidx.compose.ui.graphics.Color

/**
 * 相册改版配色：与 PC 相册 demo 同一套浅色 Apple 风——暖纸底、白卡、墨字，
 * 只用墨绿与暖陶两种点缀色，**不用蓝色**。
 *
 * 相册页（含大图信息区）固定走这套浅色，不随深色模式反转：照片在浅底上更接近
 * PC 端观感，统计条/徽标的墨绿与暖陶在深底上也容易发脏。其余页面不受影响。
 */
internal object GalleryPalette {
    /** 暖纸底（页面背景）。 */
    val Paper = Color(0xFFF6F3EE)

    /** 白卡。 */
    val Card = Color(0xFFFFFFFF)

    /** 沉底块（搜索框、未选中分段、参数格）。 */
    val Sunk = Color(0xFFEFEBE3)

    /** 主墨字。 */
    val Ink = Color(0xFF1D1B16)

    /** 次级文字。 */
    val Ink2 = Color(0xFF5C574D)

    /** 三级文字 / 占位。 */
    val Ink3 = Color(0xFF98917F)

    /** 发丝线。 */
    val Hairline = Color(0xFFE3DDD0)

    /** 墨绿：主点缀（选中分段、Moss 徽标、统计主色）。 */
    val DeepGreen = Color(0xFF1F5C46)

    /** 墨绿浅底（徽标/选中芯片背景）。 */
    val DeepGreenWash = Color(0xFFE2EFE7)

    /** 暖陶：次点缀（Krea2 徽标、评分星、平均分）。 */
    val Terracotta = Color(0xFFC0653F)

    /** 暖陶浅底。 */
    val TerracottaWash = Color(0xFFF7E8DE)

    /** 鼠尾草灰绿：Qwen2.1 徽标 / 分布条第三段。 */
    val Sage = Color(0xFF7D8C6F)

    /** 鼠尾草浅底。 */
    val SageWash = Color(0xFFEBEFE3)

    /** 未识别模型的暖灰。 */
    val WarmGray = Color(0xFF8A8375)
    val WarmGrayWash = Color(0xFFEFEBE1)

    /** 星级金（暖陶同族，不用冷黄）。 */
    val Star = Color(0xFFD98E2B)

    /** 危险（移入待删除）：陶红，与暖陶同族。 */
    val Danger = Color(0xFFB33A2B)
}

/** 模型徽标 / 分布条配色：前景色 + 浅底。 */
internal fun galleryModelColors(kind: GalleryModelKind): Pair<Color, Color> = when (kind) {
    GalleryModelKind.MOSS -> GalleryPalette.DeepGreen to GalleryPalette.DeepGreenWash
    GalleryModelKind.KREA2 -> GalleryPalette.Terracotta to GalleryPalette.TerracottaWash
    GalleryModelKind.QWEN21 -> GalleryPalette.Sage to GalleryPalette.SageWash
    GalleryModelKind.OTHER -> GalleryPalette.WarmGray to GalleryPalette.WarmGrayWash
}
