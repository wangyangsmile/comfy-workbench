package com.mie.kreaworkbench.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 单一设计令牌层（v2.4.0）：全 App 只剩一套简洁实心浅色——
 * 暖纸底、白卡、沉底、墨绿主色、暖陶次点缀、墨字、发丝描边；
 * 无透明玻璃、无蓝色、不分深浅（强制浅色）。
 *
 * 公开 API 名字（kitPaper/kitCard/isClaude 等）全部保留，以免页面编译断裂；
 * 内部恒返回 demo 令牌。isClaude/isFuji/isBrandKit 恒 false，
 * 页面里的品牌分支因此永不命中，可在后续清理时整段删除。
 */
enum class KitKind { APPLE, CLAUDE, FUJI }

/** 纯映射（兼容保留）：恒 APPLE，与 [resolveThemeKind] 的单一回落一致。 */
@Suppress("UNUSED_PARAMETER")
fun kitKindOf(kind: ThemeKind): KitKind = KitKind.APPLE

@Composable
@ReadOnlyComposable
fun kitKind(): KitKind = KitKind.APPLE

@Composable
@ReadOnlyComposable
fun isClaude(): Boolean = false

@Composable
@ReadOnlyComposable
fun isFuji(): Boolean = false

/** 品牌主题已砍，恒 false。 */
@Composable
@ReadOnlyComposable
fun isBrandKit(): Boolean = false

// ---- demo 令牌（唯一来源；GalleryPalette 与之对齐） ----
val DemoPaper = Color(0xFFF6F3EC)
val DemoCard = Color(0xFFFFFFFF)
val DemoSunk = Color(0xFFEFEBE3)
val DemoAccent = Color(0xFF1F4D3A)
val DemoWarm = Color(0xFFC4622D)
val DemoInk = Color(0xFF23201B)
val DemoInk2 = Color(0xFF7A7468)
val DemoHairline = Color(0xFFE7E0D2)
val DemoDanger = Color(0xFFB33A2B)
/** 墨绿浅底（选中芯片/徽标底）。 */
val DemoAccentWash = Color(0xFFE2EFE7)
/** 暖陶浅底（次点缀徽标底）。 */
val DemoWarmWash = Color(0xFFF7E8DE)

// ---- 纸 / 面 ----
@Composable
@ReadOnlyComposable
fun kitPaper(): Color = DemoPaper

@Composable
@ReadOnlyComposable
fun kitCard(): Color = DemoCard

/** 下沉面：搜索框、未选中分段、参数格。 */
@Composable
@ReadOnlyComposable
fun kitSunk(): Color = DemoSunk

// ---- 墨色 ----
@Composable
@ReadOnlyComposable
fun kitInk(): Color = DemoInk

@Composable
@ReadOnlyComposable
fun kitInk2(): Color = DemoInk2

/** 三级文字与次要同色（demo 只有两档墨色）。 */
@Composable
@ReadOnlyComposable
fun kitInk3(): Color = DemoInk2

@Composable
@ReadOnlyComposable
fun kitHairline(): Color = DemoHairline

// ---- 强调 / 危险 ----
/** 主色墨绿。 */
@Composable
@ReadOnlyComposable
fun kitAccent(): Color = DemoAccent

@Composable
@ReadOnlyComposable
fun kitDanger(): Color = DemoDanger

@Composable
@ReadOnlyComposable
fun kitOnAccent(): Color = Color.White

/** 实心主操作面：墨绿。 */
@Composable
@ReadOnlyComposable
fun kitBody(): Color = DemoAccent

@Composable
@ReadOnlyComposable
fun kitBodyOn(): Color = Color.White

// ---- 形状（demo：卡片 16 / 按钮 12 / 小控件 10 / 抽屉顶角 20） ----
@Composable
@ReadOnlyComposable
fun kitCardShape(): RoundedCornerShape = RoundedCornerShape(16.dp)

/** 按钮圆角 12。 */
@Composable
@ReadOnlyComposable
fun kitControlShape(): RoundedCornerShape = RoundedCornerShape(12.dp)

@Composable
@ReadOnlyComposable
fun kitSheetShape(): RoundedCornerShape =
    RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)

// ---- 字体（恒系统默认） ----
@Composable
@ReadOnlyComposable
fun kitSerif(): FontFamily = FontFamily.Default

@Composable
@ReadOnlyComposable
fun kitNumeric(): FontFamily = FontFamily.Default

@Composable
@ReadOnlyComposable
fun kitEngrave(): FontFamily = FontFamily.Default

/** 页标题字号档 22（demo 字号 22/17/15/13/11）。 */
@Composable
@ReadOnlyComposable
fun kitHeaderSize(): Dp = 22.dp
