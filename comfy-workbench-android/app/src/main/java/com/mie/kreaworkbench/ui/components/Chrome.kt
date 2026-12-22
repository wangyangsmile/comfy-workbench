@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.mie.kreaworkbench.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Cpu
import com.composables.icons.lucide.Images
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Sparkles
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.ui.motion.buzz
import com.mie.kreaworkbench.ui.motion.pressScale
import com.mie.kreaworkbench.ui.theme.DemoAccent
import com.mie.kreaworkbench.ui.theme.DemoCard
import com.mie.kreaworkbench.ui.theme.DemoHairline
import com.mie.kreaworkbench.ui.theme.DemoInk
import com.mie.kreaworkbench.ui.theme.DemoInk2

/**
 * 全部页面 tab。WORKFLOWS（工作流库）不在底栏，从生成页「流」入口进入，
 * 路由保留；底栏四格见 [DockItem]（LoRA 是 overlay，不是 tab）。
 */
enum class AppTab(@StringRes val labelRes: Int) {
    T2I(R.string.tab_generate),
    WORKFLOWS(R.string.tab_library),
    SETTINGS(R.string.title_settings),
    GALLERY(R.string.tab_gallery),
}

/** 底栏四格，顺序即视觉顺序：生成 / 相册 / LoRA / 设置。 */
enum class DockItem(@StringRes val labelRes: Int) {
    T2I(R.string.tab_generate),
    GALLERY(R.string.tab_gallery),
    LORA(R.string.viewer_meta_loras),
    SETTINGS(R.string.title_settings),
}

/** 兼容旧引用：底栏里的 tab（不含 LoRA overlay），顺序同视觉顺序。 */
val DockTabOrder: List<AppTab> = listOf(AppTab.T2I, AppTab.GALLERY, AppTab.SETTINGS)

/** 「流」是生成页的子页，停在流页时底栏的「生成」保持选中。 */
fun dockTabSelected(tab: AppTab, item: AppTab): Boolean =
    tab == item || (tab == AppTab.WORKFLOWS && item == AppTab.T2I)

/** 转场方向按底栏视觉顺序算（生成 0 / 相册 1 / 设置 3，流按生成算）。 */
fun dockTabPosition(tab: AppTab): Int = when (tab) {
    AppTab.T2I, AppTab.WORKFLOWS -> 0
    AppTab.GALLERY -> 1
    AppTab.SETTINGS -> 3
}

/** 实心白卡：圆角 16 + 发丝描边，内边距默认 16。 */
@Composable
fun KreaCard(
    modifier: Modifier = Modifier,
    padding: androidx.compose.ui.unit.Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    CompositionLocalProvider(LocalContentColor provides DemoInk) {
        Column(
            modifier
                .fillMaxWidth()
                .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>())
                .clip(shape)
                .background(DemoCard)
                .border(1.dp, DemoHairline, shape)
                .padding(padding),
            content = content,
        )
    }
}

/** 主按钮：墨绿实心、圆角 12、高 52、字号 15。 */
@Composable
fun PrimaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = DemoAccent,
            contentColor = Color.White,
            disabledContainerColor = DemoHairline,
            disabledContentColor = DemoInk2,
        ),
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** 页头：标题 22sp 墨字，水平边距 16，可选返回与右侧动作。 */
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
            start = if (onBack != null) 8.dp else 16.dp,
            end = 8.dp,
            top = 8.dp,
            bottom = 8.dp,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(Lucide.ArrowLeft, stringResource(R.string.action_back), tint = ink ?: DemoInk)
            }
        }
        Text(
            title,
            color = ink ?: DemoInk,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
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
        Icon(icon, desc, tint = DemoInk)
    }
}

/** 生成页 chrome 藏显动效（淡入淡出 + 小幅下滑），行为不变。 */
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

/**
 * 实心白底底部导航四格：生成 / 相册 / LoRA / 设置。
 * 选中墨绿、未选次要色，顶边一条发丝线，无玻璃/胶囊/投影。
 * [selected] 为 null 时无高亮（如工作流库页）。
 */
@Composable
fun BottomDock(selected: DockItem?, onSelect: (DockItem) -> Unit, modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    Column(
        modifier
            .fillMaxWidth()
            .background(DemoCard)
            .drawBehind {
                drawLine(
                    DemoHairline,
                    Offset(0f, 0f),
                    Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .navigationBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DockItem.entries.forEach { item ->
                val isSelected = selected == item
                val ink = if (isSelected) DemoAccent else DemoInk2
                val press = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .pressScale(press)
                        .clickable(
                            interactionSource = press,
                            indication = ripple(color = DemoAccent),
                        ) {
                            haptic.buzz(HapticFeedbackType.SegmentTick)
                            onSelect(item)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                    ) {
                        Icon(
                            dockIcon(item),
                            contentDescription = null,
                            tint = ink,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            stringResource(item.labelRes),
                            color = ink,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            lineHeight = 13.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** 兼容旧签名：按 tab 高亮；LoRA 格点击无对应 tab，忽略（新调用方用 DockItem 版）。 */
@Composable
fun BottomDock(tab: AppTab, onSelect: (AppTab) -> Unit, modifier: Modifier = Modifier) {
    val selected = when (tab) {
        AppTab.T2I, AppTab.WORKFLOWS -> DockItem.T2I
        AppTab.GALLERY -> DockItem.GALLERY
        AppTab.SETTINGS -> DockItem.SETTINGS
    }
    BottomDock(selected, { item ->
        when (item) {
            DockItem.T2I -> onSelect(AppTab.T2I)
            DockItem.GALLERY -> onSelect(AppTab.GALLERY)
            DockItem.SETTINGS -> onSelect(AppTab.SETTINGS)
            DockItem.LORA -> Unit
        }
    }, modifier)
}

private fun dockIcon(item: DockItem): ImageVector = when (item) {
    DockItem.T2I -> Lucide.Sparkles
    DockItem.GALLERY -> Lucide.Images
    DockItem.LORA -> Lucide.Cpu
    DockItem.SETTINGS -> Lucide.Settings
}

