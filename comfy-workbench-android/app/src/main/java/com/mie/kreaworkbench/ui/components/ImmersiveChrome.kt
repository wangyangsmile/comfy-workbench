package com.mie.kreaworkbench.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mie.kreaworkbench.ui.theme.DemoCard
import com.mie.kreaworkbench.ui.theme.DemoHairline
import com.mie.kreaworkbench.ui.theme.DemoInk
import com.mie.kreaworkbench.ui.theme.DemoInk2

/**
 * 旧「沉浸白字/玻璃」令牌兼容层（v2.4.0 实心化）：名字保留，
 * 值全部收敛为 demo 实心令牌——白卡面、墨字、次要色、发丝线、无投影。
 * 唯一例外：直接压在照片上（[LocalOverPhoto] = true，如看图页控件）
 * 仍用白字 + 功能性文字阴影保可读，那是压图功能需求，不是玻璃风格。
 */
val ImmersiveGlassFallback: Color
    @Composable @ReadOnlyComposable
    get() = DemoCard

val ImmersiveGlassTint: Color
    @Composable @ReadOnlyComposable
    get() = DemoCard

/** 墨字；直接压照片时白字。 */
val ImmersiveInk: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalOverPhoto.current) Color.White else DemoInk

val ImmersiveInkMuted: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalOverPhoto.current) Color.White else DemoInk2

val ImmersiveHairline: Color
    @Composable @ReadOnlyComposable
    get() = DemoHairline

val ImmersiveShadow: Shadow
    @Composable @ReadOnlyComposable
    get() = if (LocalOverPhoto.current) {
        // 功能性：白字压照片的文字阴影，非卡片投影。
        Shadow(color = Color(0x99000000), offset = Offset(0f, 1.2f), blurRadius = 4f)
    } else {
        Shadow(color = Color.Transparent, offset = Offset.Zero, blurRadius = 0f)
    }

/** 实心面上恒 true（字色跟主题墨字）；压照片时 false。 */
@Composable
@ReadOnlyComposable
internal fun themedInk(): Boolean = !LocalOverPhoto.current

/** 直接压在大图/黑底上的子树（看图页等）provide true；实心面内部 provide 回 false。 */
val LocalOverPhoto = staticCompositionLocalOf { false }

/** 实心白面（原玻璃控件的统一替代），无半透明、无模糊。 */
@Composable
@Suppress("UNUSED_PARAMETER")
fun Modifier.immersiveGlass(
    radius: Dp = 18.dp,
    shape: RoundedCornerShape = RoundedCornerShape(0.dp),
): Modifier = background(DemoCard, shape)

@Composable
fun ImmersiveIcon(
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    alpha: Float = 1f,
    tint: Color? = null,
) {
    Icon(
        icon,
        contentDescription = contentDescription,
        // alpha 参数为图标禁用态等功能性透明度，调用方显式传入。
        tint = (tint ?: ImmersiveInk).copy(alpha = alpha),
        modifier = modifier.size(size),
    )
}
