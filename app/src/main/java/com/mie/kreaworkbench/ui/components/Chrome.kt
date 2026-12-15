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
import com.composables.icons.lucide.Cpu
import com.composables.icons.lucide.FolderOpen
import com.composables.icons.lucide.Images
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Sparkles
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.ui.motion.buzz
import com.mie.kreaworkbench.ui.motion.pressScale
import com.mie.kreaworkbench.ui.theme.LocalIsDark
import com.mie.kreaworkbench.ui.theme.cardBorder
import com.mie.kreaworkbench.ui.theme.isClassic

/** 底栏四格：生成 / 库 / 设置 / 相册。「模型和采样」已并入生成页齿轮弹层，不再是独立 tab。 */
enum class AppTab(@StringRes val labelRes: Int) {
    T2I(R.string.tab_generate),
    WORKFLOWS(R.string.tab_library),
    SETTINGS(R.string.title_settings),

    /** 服务器图库（ComfyUI output 整目录）。按需求放在底栏最右。 */
    GALLERY(R.string.tab_gallery),
}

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
fun ScreenHeader(title: String, actions: @Composable () -> Unit = {}, ink: Color? = null) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            color = ink ?: MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.headlineMediumEmphasized,
            fontWeight = FontWeight.Bold,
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
            AppTab.entries.forEach { item ->
                val selected = tab == item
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
