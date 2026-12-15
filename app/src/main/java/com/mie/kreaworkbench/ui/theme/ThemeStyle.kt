package com.mie.kreaworkbench.ui.theme

/** 主题风格。r1.3.0 起 UI 只保留 Apple（GLASS）；CLASSIC 仅作旧版本存储值兼容解析，不再有入口。 */
enum class ThemeKind(val id: String) { GLASS("glass"), CLASSIC("classic") }

/** 读取存储值：只认 "classic"，其它一切（含 null、空串、未知值）回落 Apple（GLASS）。 */
fun resolveThemeKind(raw: String?): ThemeKind =
    if (raw == ThemeKind.CLASSIC.id) ThemeKind.CLASSIC else ThemeKind.GLASS

/** 外观页的行，顺序即显示顺序。r1.3.0：只留风格（Apple）与语言；经典主题行、模糊效果开关已下线。 */
enum class AppearanceRow { STYLE, LANGUAGE }

/**
 * 外观页要显示哪些行：r1.3.0 起固定为「风格、语言」。
 * 参数保留（不再影响结果）是为了少动调用方与历史单测签名。
 */
@Suppress("UNUSED_PARAMETER")
fun appearanceRows(kind: ThemeKind, sdkInt: Int): List<AppearanceRow> =
    listOf(AppearanceRow.STYLE, AppearanceRow.LANGUAGE)
