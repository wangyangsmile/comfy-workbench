@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.mie.kreaworkbench.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Cpu
import com.composables.icons.lucide.FolderOpen
import com.composables.icons.lucide.Images
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Sparkles
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.ui.motion.buzz
import com.mie.kreaworkbench.ui.motion.pressScale
import com.mie.kreaworkbench.ui.theme.ClaudeInk
import com.mie.kreaworkbench.ui.theme.ClaudeTertiary
import com.mie.kreaworkbench.ui.theme.FujiHairline
import com.mie.kreaworkbench.ui.theme.FujiInk3
import com.mie.kreaworkbench.ui.theme.FujiPaper
import com.mie.kreaworkbench.ui.theme.FujiRed
import com.mie.kreaworkbench.ui.theme.FujiSilver
import com.mie.kreaworkbench.ui.theme.LocalIsDark
import com.mie.kreaworkbench.ui.theme.cardBorder
import com.mie.kreaworkbench.ui.theme.isBrandKit
import com.mie.kreaworkbench.ui.theme.isClaude
import com.mie.kreaworkbench.ui.theme.isClassic
import com.mie.kreaworkbench.ui.theme.kitSerif
import com.mie.kreaworkbench.ui.theme.isFuji
import com.mie.kreaworkbench.ui.theme.kitHairline
import com.mie.kreaworkbench.ui.theme.kitInk
import com.mie.kreaworkbench.ui.theme.kitPaper

/**
 * 全部页面 tab。注意枚举顺序只用于内部兼容与转场兜底，**底栏显示顺序由 [DockTabOrder] 决定**。
 * WORKFLOWS（「流」）从底栏移出，作为生成页顶部的入口，转场时按 T2I 的位置算方向。
 */
enum class AppTab(@StringRes val labelRes: Int) {
    T2I(R.string.tab_generate),
    WORKFLOWS(R.string.tab_library),
    SETTINGS(R.string.title_settings),

    /** 服务器图库（ComfyUI output 整目录）。底栏最左。 */
    GALLERY(R.string.tab_gallery),
}

/** 底栏三项，顺序即视觉顺序：图库 / 生成 / 设置。三套主题共用。 */
val DockTabOrder: List<AppTab> = listOf(AppTab.GALLERY, AppTab.T2I, AppTab.SETTINGS)

/** 「流」是生成页的子页，停在流页时底栏的「生成」保持选中。 */
fun dockTabSelected(tab: AppTab, item: AppTab): Boolean =
    tab == item || (tab == AppTab.WORKFLOWS && item == AppTab.T2I)

/** 转场方向按底栏视觉顺序算，不用枚举 ordinal（GALLERY 的 ordinal 是 3，按它算方向会反）。 */
fun dockTabPosition(tab: AppTab): Int = DockTabOrder.indexOf(
    if (tab == AppTab.WORKFLOWS) AppTab.T2I else tab,
).coerceAtLeast(0)

@Composable
fun KreaCard(
    modifier: Modifier = Modifier,
    padding: androidx.compose.ui.unit.Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.large
    CompositionLocalProvider(LocalContentColor provides scheme.onSurface) {
        Column(
            modifier
                .fillMaxWidth()
                .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>())
                .clip(shape)
                .background(scheme.surfaceBright)
                .border(1.dp, cardBorder(), shape)
                .padding(padding),
            content = content,
        )
    }
}

@Composable
fun PrimaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shapes = ButtonDefaults.shapes(),
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        Text(text, color = MaterialTheme.colorScheme.onPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ScreenHeader(
    title: String,
    actions: @Composable () -> Unit = {},
    ink: Color? = null,
    onBack: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(
            start = if (onBack != null) 8.dp else 20.dp,
            end = 8.dp,
            top = 8.dp,
            bottom = 8.dp,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Lucide.ArrowLeft, stringResource(R.string.action_back), tint = ink ?: MaterialTheme.colorScheme.primary)
            }
        }
        Text(
            title,
            color = ink ?: MaterialTheme.colorScheme.primary,
            style = if (isBrandKit()) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.headlineMediumEmphasized,
            fontFamily = if (isClaude()) kitSerif() else androidx.compose.ui.text.font.FontFamily.Default,
            fontWeight = if (isClaude()) FontWeight.Normal else FontWeight.Bold,
            fontSize = if (isClaude()) 29.sp else 27.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

@Composable
fun HeaderIcon(icon: ImageVector, desc: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(icon, desc, tint = MaterialTheme.colorScheme.primary)
    }
}

/**
 * r55：生成页 chrome（底栏/表单/参考槽/图库卡片）藏显的统一动效。
 * r55.1：退场 = 淡出 + 整体小幅下滑（24dp，「收走/坠走」手感）；入场从下方 24dp 滑回 + 淡入。
 * 包一层是为了避开 Compose 编译器对 ColumnScope.AnimatedVisibility 隐式接收者的限制
 * （调用点常在 ColumnScope 扩展内部的 Box lambda 里，不能带外层接收者调用）。
 */
@Composable
fun ChromeFade(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val dipPx = with(LocalDensity.current) { ChromeFadeDip.roundToPx() }
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(tween(CHROME_FADE_MS)) { dipPx } + fadeIn(tween(CHROME_FADE_MS)),
        exit = slideOutVertically(tween(CHROME_FADE_MS)) { dipPx } + fadeOut(tween(CHROME_FADE_MS)),
        modifier = modifier,
        content = { content() },
    )
}

private const val CHROME_FADE_MS = 200
private val ChromeFadeDip = 24.dp

@Composable
fun BottomDock(tab: AppTab, onSelect: (AppTab) -> Unit, modifier: Modifier = Modifier) {
    if (isClaude()) {
        ClaudeDock(tab, onSelect, modifier)
        return
    }
    if (isFuji()) {
        FujiDock(tab, onSelect, modifier)
        return
    }
    // r1.2.1（mockup ①）：54dp 高玻璃胶囊条，内边距 4dp；选中项垫 46dp 高浅白药丸（94% 白），
    // 图标 19dp 在上、文字 9.5sp 在下；未选中 titanium。经典主题仍走 Material 颜色。
    val haptic = LocalHapticFeedback.current
    val classic = isClassic()
    val dark = LocalIsDark.current
    val scheme = MaterialTheme.colorScheme
    val barShape = RoundedCornerShape(27.dp)
    val itemShape = RoundedCornerShape(23.dp)
    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 13.dp, end = 13.dp, top = 4.dp, bottom = 10.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(barShape)
                .immersiveGlass(27.dp, barShape)
                .border(1.dp, ImmersiveHairline, barShape),
        )
        Row(
            Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            DockTabOrder.forEach { item ->
                val selected = dockTabSelected(tab, item)
                val ink = when {
                    selected && classic -> scheme.primary
                    selected -> ImmersiveInk
                    classic -> scheme.onSurfaceVariant
                    else -> ImmersiveInkMuted
                }
                val press = remember { MutableInteractionSource() }
                val pill by animateColorAsState(
                    targetValue = when {
                        selected && classic -> scheme.primary.copy(alpha = 0.14f)
                        selected && dark -> ImmersiveInk.copy(alpha = 0.09f)
                        selected -> Color.White.copy(alpha = 0.94f)
                        else -> Color.Transparent
                    },
                    animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Color>(),
                    label = "tab-pill",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pressScale(press)
                        .clip(itemShape)
                        .background(pill, itemShape)
                        .clickable(
                            interactionSource = press,
                            indication = ripple(color = if (classic) scheme.primary else ImmersiveInk.copy(alpha = 0.20f)),
                        ) {
                            haptic.buzz(HapticFeedbackType.SegmentTick)
                            onSelect(item)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val label = stringResource(item.labelRes)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    ) {
                        Icon(
                            tabIcon(item),
                            contentDescription = null,
                            tint = ink,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            label,
                            color = ink,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 10.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: AppTab): ImageVector = when (tab) {
    AppTab.T2I -> Lucide.Sparkles
    AppTab.WORKFLOWS -> Lucide.FolderOpen
    AppTab.SETTINGS -> Lucide.Settings
    AppTab.GALLERY -> Lucide.Images
}


/**
 * Claude 底栏（设计稿 C01）：象牙纸底 + 顶部一条发丝线，四个「仅图标」tab。
 * 选中墨黑、未选暖灰；没有胶囊、没有药丸、没有投影。
 */
@Composable
private fun ClaudeDock(tab: AppTab, onSelect: (AppTab) -> Unit, modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    val paper = kitPaper()
    Column(
        modifier
            .fillMaxWidth()
            .background(paper)
            .drawBehind {
                drawLine(
                    ClaudeHairlineLine,
                    Offset(0f, 0f),
                    Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            DockTabOrder.forEach { item ->
                val selected = dockTabSelected(tab, item)
                val press = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .size(48.dp, 44.dp)
                        .pressScale(press)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(
                            interactionSource = press,
                            indication = ripple(color = ClaudeInk.copy(alpha = 0.12f)),
                        ) {
                            haptic.buzz(HapticFeedbackType.SegmentTick)
                            onSelect(item)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        tabIcon(item),
                        contentDescription = stringResource(item.labelRes),
                        tint = if (selected) ClaudeInk else ClaudeTertiary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

private val ClaudeHairlineLine = Color(0xFFE6E3DA)

/**
 * Fuji 底栏（设计稿 F06/F07）：先是一条哑黑片边（顶部齿孔 + 等宽刻字），再是相纸 tab 条。
 * 选中 tab 顶部一枚红 ▲（每屏唯一红点），其余银灰；图标在上、10sp 标签在下。
 */
@Composable
private fun FujiDock(tab: AppTab, onSelect: (AppTab) -> Unit, modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    val paper = kitPaper()
    val version = com.mie.kreaworkbench.BuildConfig.VERSION_NAME
    Column(modifier.fillMaxWidth().navigationBarsPadding()) {
        // 黑片边：顶部一排相纸色齿孔 + 居中刻字
        Box(
            Modifier
                .fillMaxWidth()
                .height(24.dp)
                .background(Color(0xFF121212))
                .drawBehind {
                    val hole = 4.dp.toPx()
                    val step = 9.dp.toPx()
                    var x = 0f
                    while (x < size.width) {
                        drawRect(FujiPaper.copy(alpha = 0.92f), Offset(x, 0f), androidx.compose.ui.geometry.Size(hole, 5.dp.toPx()))
                        x += step
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "COMFY WORKBENCH · SET 01 · v$version",
                color = FujiSilver,
                fontSize = 8.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.16.em,
                fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                maxLines = 1,
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(paper)
                .drawBehind {
                    drawLine(FujiHairline, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = 1.dp.toPx())
                },
        ) {
            DockTabOrder.forEach { item ->
                val selected = dockTabSelected(tab, item)
                val press = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = press,
                            indication = ripple(color = ClaudeInk.copy(alpha = 0.10f)),
                        ) {
                            haptic.buzz(HapticFeedbackType.SegmentTick)
                            onSelect(item)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (selected) {
                            androidx.compose.foundation.Canvas(Modifier.size(7.dp, 4.dp)) {
                                val p = Path().apply {
                                    moveTo(0f, size.height)
                                    lineTo(size.width / 2f, 0f)
                                    lineTo(size.width, size.height)
                                    close()
                                }
                                drawPath(p, FujiRed)
                            }
                        } else {
                            Spacer(Modifier.size(7.dp, 4.dp))
                        }
                        Spacer(Modifier.height(3.dp))
                        Icon(
                            tabIcon(item),
                            contentDescription = null,
                            tint = if (selected) ClaudeInk else FujiInk3,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            stringResource(item.labelRes),
                            color = if (selected) ClaudeInk else FujiInk3,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            letterSpacing = 0.02.em,
                            lineHeight = 11.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
