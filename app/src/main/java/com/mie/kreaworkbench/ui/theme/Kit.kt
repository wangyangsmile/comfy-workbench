package com.mie.kreaworkbench.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 三套正式界面语言（r1.3.2 主题重做）：
 * - APPLE  默认：air 底 + 白卡 + 墨色胶囊（原 GLASS / 旧 CLASSIC 兼容都走它）。
 * - CLAUDE 暖象牙纸面：宋体标题/导语、发丝线、衬线数字、clay 星芒、每屏一个墨黑实心块。
 * - FUJI   相纸底 + 哑黑机身 + 胶片盒绿实面 + 红色指示标，硬边小圆角、拉丁刻字/等宽读数。
 *
 * 只读 token 都从这里取，别在页面里散落写死色值。
 */
enum class KitKind { APPLE, CLAUDE, FUJI }

/** 纯映射（可单测）：CLAUDE → CLAUDE，FUJIFILM → FUJI，Apple / 旧 classic 兼容 → APPLE。 */
fun kitKindOf(kind: ThemeKind): KitKind = when (kind) {
    ThemeKind.CLAUDE -> KitKind.CLAUDE
    ThemeKind.FUJIFILM -> KitKind.FUJI
    else -> KitKind.APPLE
}

@Composable
@ReadOnlyComposable
fun kitKind(): KitKind = kitKindOf(LocalThemeKind.current)

@Composable
@ReadOnlyComposable
fun isClaude(): Boolean = kitKind() == KitKind.CLAUDE

@Composable
@ReadOnlyComposable
fun isFuji(): Boolean = kitKind() == KitKind.FUJI

/** 是否是新做的两套品牌主题之一（需要走新组件版式的分支）。 */
@Composable
@ReadOnlyComposable
fun isBrandKit(): Boolean = kitKind() != KitKind.APPLE

@Composable
@ReadOnlyComposable
private fun dark(): Boolean = LocalIsDark.current

// ---- 纸 / 面 ----
@Composable
@ReadOnlyComposable
fun kitPaper(): Color = when (kitKind()) {
    KitKind.CLAUDE -> if (dark()) ClaudeCanvasDark else ClaudeCanvas
    KitKind.FUJI -> if (dark()) Color(0xFF141413) else FujiPaper
    KitKind.APPLE -> MaterialTheme.colorScheme.background
}

/** 卡片 / 分组面：Claude 白纸卡；Fuji 比相纸深一档的哑光面。 */
@Composable
@ReadOnlyComposable
fun kitCard(): Color = when (kitKind()) {
    KitKind.CLAUDE -> if (dark()) Color(0xFF22201C) else ClaudeSurface
    KitKind.FUJI -> if (dark()) Color(0xFF1F1F1D) else FujiPaper2
    KitKind.APPLE -> MaterialTheme.colorScheme.surface
}

/** 下沉面：Claude 浅米灰（芯片/图标井）；Fuji 相纸再深一档。 */
@Composable
@ReadOnlyComposable
fun kitSunk(): Color = when (kitKind()) {
    KitKind.CLAUDE -> if (dark()) Color(0xFF2C2A26) else ClaudeSunk
    KitKind.FUJI -> if (dark()) Color(0xFF282825) else Color(0xFFE0DDD4)
    KitKind.APPLE -> MaterialTheme.colorScheme.surfaceVariant
}

// ---- 墨色三级 ----
@Composable
@ReadOnlyComposable
fun kitInk(): Color = when (kitKind()) {
    KitKind.CLAUDE -> if (dark()) Color(0xFFF5F0E8) else ClaudeInk
    KitKind.FUJI -> if (dark()) FujiEngraving else FujiInk
    KitKind.APPLE -> MaterialTheme.colorScheme.onSurface
}

@Composable
@ReadOnlyComposable
fun kitInk2(): Color = when (kitKind()) {
    KitKind.CLAUDE -> if (dark()) Color(0xFFC9C5BD) else ClaudeSecondary
    KitKind.FUJI -> if (dark()) Color(0xFFB8B7B0) else FujiInk2
    KitKind.APPLE -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
@ReadOnlyComposable
fun kitInk3(): Color = when (kitKind()) {
    KitKind.CLAUDE -> if (dark()) Color(0xFF9C978D) else ClaudeTertiary
    KitKind.FUJI -> if (dark()) Color(0xFF8A8883) else FujiInk3
    KitKind.APPLE -> MaterialTheme.colorScheme.outline
}

@Composable
@ReadOnlyComposable
fun kitHairline(): Color = when (kitKind()) {
    KitKind.CLAUDE -> if (dark()) Color(0xFF34322D) else ClaudeHairline
    KitKind.FUJI -> if (dark()) Color(0xFF34342F) else FujiHairline
    KitKind.APPLE -> MaterialTheme.colorScheme.outlineVariant
}

// ---- 强调 / 危险 ----
/** Claude = clay 陶土（只做星芒/选中）；Fuji = 胶片绿（盒面实底与正向）。 */
@Composable
@ReadOnlyComposable
fun kitAccent(): Color = when (kitKind()) {
    KitKind.CLAUDE -> if (dark()) ClaudeClayLight else ClaudeClay
    KitKind.FUJI -> if (dark()) FujiGreenLight else FujiGreen
    KitKind.APPLE -> MaterialTheme.colorScheme.primary
}

@Composable
@ReadOnlyComposable
fun kitDanger(): Color = when (kitKind()) {
    KitKind.CLAUDE -> if (dark()) ClaudeClayLight else Color(0xFFB5573D)
    KitKind.FUJI -> if (dark()) Color(0xFFFF5C6E) else FujiRed
    KitKind.APPLE -> MaterialTheme.colorScheme.error
}

/** 图库删除提示的语义色（与旧 GlassDanger 兼容）。 */
@Composable
@ReadOnlyComposable
fun kitOnAccent(): Color = when (kitKind()) {
    KitKind.FUJI -> FujiEngraving
    KitKind.CLAUDE -> if (dark()) ClaudeInk else ClaudeCanvas
    KitKind.APPLE -> MaterialTheme.colorScheme.onPrimary
}

/** Fuji 哑黑机身面（顶盖 / EVF 板 / 片边 / 黑键）。Claude 用它做每屏唯一墨黑实面。 */
@Composable
@ReadOnlyComposable
fun kitBody(): Color = when (kitKind()) {
    KitKind.FUJI -> Color(0xFF161616)
    KitKind.CLAUDE -> if (dark()) Color(0xFFF5F0E8) else ClaudeInk
    KitKind.APPLE -> MaterialTheme.colorScheme.primary
}

@Composable
@ReadOnlyComposable
fun kitBodyOn(): Color = when (kitKind()) {
    KitKind.FUJI -> FujiEngraving
    KitKind.CLAUDE -> if (dark()) ClaudeInk else ClaudeCanvas
    KitKind.APPLE -> MaterialTheme.colorScheme.onPrimary
}

// ---- 形状 ----
/** 卡片圆角：Claude 14（大卡 16）、Fuji 3 硬边；Apple 维持 Material large。 */
@Composable
@ReadOnlyComposable
fun kitCardShape(): RoundedCornerShape = when (kitKind()) {
    KitKind.CLAUDE -> RoundedCornerShape(16.dp)
    KitKind.FUJI -> RoundedCornerShape(3.dp)
    KitKind.APPLE -> RoundedCornerShape(20.dp)
}

/** 控件圆角：Claude 14、Fuji 3；Apple 胶囊由调用方自己给。 */
@Composable
@ReadOnlyComposable
fun kitControlShape(): RoundedCornerShape = when (kitKind()) {
    KitKind.CLAUDE -> RoundedCornerShape(14.dp)
    KitKind.FUJI -> RoundedCornerShape(3.dp)
    KitKind.APPLE -> RoundedCornerShape(22.dp)
}

@Composable
@ReadOnlyComposable
fun kitSheetShape(): RoundedCornerShape = when (kitKind()) {
    KitKind.CLAUDE -> RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    KitKind.FUJI -> RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
    KitKind.APPLE -> RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
}

// ---- 字体 ----
/** Claude 的「说话声」：宋体；其余走系统黑体。 */
@Composable
@ReadOnlyComposable
fun kitSerif(): FontFamily = if (kitKind() == KitKind.CLAUDE) FontFamily.Serif else FontFamily.Default

/** 计量/读数：Claude 衬线数字（Georgia 不可用，回落 Serif）；Fuji 等宽拉丁。 */
@Composable
@ReadOnlyComposable
fun kitNumeric(): FontFamily = when (kitKind()) {
    KitKind.CLAUDE -> FontFamily.Serif
    KitKind.FUJI -> FontFamily.Monospace
    KitKind.APPLE -> FontFamily.Default
}

/** 刻字/大写标签字体（Fuji 用等宽拉丁；中文不进此字体）。 */
@Composable
@ReadOnlyComposable
fun kitEngrave(): FontFamily = if (kitKind() == KitKind.FUJI) FontFamily.SansSerif else FontFamily.Default

@Composable
@ReadOnlyComposable
fun kitHeaderSize(): Dp = if (kitKind() == KitKind.CLAUDE) 29.dp else 27.dp
