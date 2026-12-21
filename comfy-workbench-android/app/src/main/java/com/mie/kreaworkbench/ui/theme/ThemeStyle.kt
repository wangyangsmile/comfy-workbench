package com.mie.kreaworkbench.ui.theme

/**
 * 界面风格。
 * - GLASS：Apple（默认）
 * - CLAUDE：Claude 设计语言（暖象牙纸面 + 宋体 + 发丝线）
 * - FUJIFILM：Fujifilm 设计语言（相纸 + 哑黑顶盖 + 胶片绿）
 * - CLASSIC：旧版本存储值兼容解析，不再有入口
 */
enum class ThemeKind(val id: String) {
    GLASS("glass"),
    CLAUDE("claude"),
    FUJIFILM("fujifilm"),
    CLASSIC("classic"),
}

/** 读取存储值：精确匹配三个正式风格，其余一切（含 null、空串、未知值、classic）回落 Apple（GLASS）。 */
fun resolveThemeKind(raw: String?): ThemeKind = when (raw) {
    ThemeKind.CLAUDE.id -> ThemeKind.CLAUDE
    ThemeKind.FUJIFILM.id -> ThemeKind.FUJIFILM
    ThemeKind.CLASSIC.id -> ThemeKind.CLASSIC
    else -> ThemeKind.GLASS
}

/** 外观页可选的正式风格，顺序即 chip 显示顺序。 */
val StyleChoices: List<ThemeKind> = listOf(ThemeKind.GLASS, ThemeKind.CLAUDE, ThemeKind.FUJIFILM)

/** 外观页的行，顺序即显示顺序。只留风格与语言。 */
enum class AppearanceRow { STYLE, LANGUAGE }

/**
 * 外观页要显示哪些行：固定为「风格、语言」。
 * 参数保留（不再影响结果）是为了少动调用方与历史单测签名。
 */
@Suppress("UNUSED_PARAMETER")
fun appearanceRows(kind: ThemeKind, sdkInt: Int): List<AppearanceRow> =
    listOf(AppearanceRow.STYLE, AppearanceRow.LANGUAGE)
