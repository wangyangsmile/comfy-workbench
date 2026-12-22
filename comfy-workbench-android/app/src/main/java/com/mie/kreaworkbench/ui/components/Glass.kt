package com.mie.kreaworkbench.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState

/**
 * 已废弃的玻璃管线兼容层（v2.4.0）：全 App 实心化，不再有透明/模糊。
 * 名字与签名保留以免页面编译断裂；[glass] 恒画实心 [fallback]，
 * [hazeSourceIfEnabled] 恒 no-op。LocalHazeState/LocalBlurEnabled 保留
 * 兼容 MainActivity 的 provider，值不再被消费。待页面调用清零后整文件删除。
 */
val LocalHazeState = staticCompositionLocalOf<HazeState?> { null }
val LocalBlurEnabled = staticCompositionLocalOf { false }

@Composable
fun Modifier.hazeSourceIfEnabled(): Modifier = this

@Composable
@Suppress("UNUSED_PARAMETER")
fun Modifier.glass(
    fallback: Color,
    radius: Dp = 16.dp,
    tint: Color? = null,
    fade: HazeProgressive? = null,
    shape: RoundedCornerShape = RoundedCornerShape(0.dp),
): Modifier = background(fallback, shape)
