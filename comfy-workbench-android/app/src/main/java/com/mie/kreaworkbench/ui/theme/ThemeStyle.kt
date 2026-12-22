package com.mie.kreaworkbench.ui.theme

/**
 * 界面风格（v2.4.0 统一改造）：三套可切换风格已砍，只剩一套简洁实心浅色
 * （暖纸底 + 白卡 + 墨绿/暖陶，无透明玻璃、无蓝色、强制浅色）。
 *
 * 枚举值保留仅为兼容旧存储值与既有调用方签名；无论存了什么，
 * [resolveThemeKind] 恒回落单一值 [ThemeKind.GLASS]（名字是历史遗留，
 * 实际渲染已是实心暖纸，见 Theme.kt / Kit.kt）。待页面调用方清理后，
 * 本枚举与 StyleChoices 可整体删除。
 */
enum class ThemeKind(val id: String) {
    GLASS("glass"),
    CLAUDE("claude"),
    FUJIFILM("fujifilm"),
    CLASSIC("classic"),
}

/** 单一风格：任何存储值（含 claude/fujifilm/classic/null/未知）恒回落 GLASS。 */
@Suppress("UNUSED_PARAMETER")
fun resolveThemeKind(raw: String?): ThemeKind = ThemeKind.GLASS

/** 外观页已无风格可选；保留空表兼容旧调用方（待删）。 */
val StyleChoices: List<ThemeKind> = emptyList()

/** 外观页的行。风格/深色行已下线，只剩语言；STYLE 保留枚举值兼容旧引用（待删）。 */
enum class AppearanceRow { STYLE, LANGUAGE }

/** 外观页只显示语言行。参数保留兼容调用方签名。 */
@Suppress("UNUSED_PARAMETER")
fun appearanceRows(kind: ThemeKind, sdkInt: Int): List<AppearanceRow> =
    listOf(AppearanceRow.LANGUAGE)
