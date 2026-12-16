package com.mie.kreaworkbench.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mie.kreaworkbench.ui.theme.Ink
import com.mie.kreaworkbench.ui.theme.LocalIsDark
import com.mie.kreaworkbench.ui.theme.Titanium
import com.mie.kreaworkbench.ui.theme.isClassic

/**
 * 压在大图上的控件。DESIGN.md：浅色（air）下是近白毛玻璃 + ink 字；深色主题回落深底白字。
 * 经典主题跟主题色，两套都保留。
 */
val ImmersiveGlassFallback: Color
    @Composable @ReadOnlyComposable
    get() = when {
        isClassic() -> MaterialTheme.colorScheme.surfaceBright
        LocalIsDark.current -> Color.Black.copy(alpha = 0.58f)
        else -> Color(0xFFF7F7F9).copy(alpha = 0.86f)
    }
val ImmersiveGlassTint: Color
    @Composable @ReadOnlyComposable
    get() = when {
        isClassic() -> MaterialTheme.colorScheme.surfaceBright
        LocalIsDark.current -> Color.Black.copy(alpha = 0.22f)
        else -> Color.White.copy(alpha = 0.55f)
    }
/** 浅色下 ink 字；直接压在照片上（[LocalOverPhoto]）或深色主题为白字。 */
val ImmersiveInk: Color
    @Composable @ReadOnlyComposable
    get() = when {
        isClassic() -> MaterialTheme.colorScheme.onSurface
        LocalIsDark.current || LocalOverPhoto.current -> Color.White
        else -> Ink
    }
val ImmersiveInkMuted: Color
    @Composable @ReadOnlyComposable
    get() = when {
        isClassic() -> MaterialTheme.colorScheme.onSurfaceVariant
        LocalIsDark.current || LocalOverPhoto.current -> Color.White.copy(alpha = 0.72f)
        else -> Titanium
    }
val ImmersiveHairline: Color
    @Composable @ReadOnlyComposable
    get() = when {
        isClassic() -> MaterialTheme.colorScheme.outlineVariant
        LocalIsDark.current -> Color.White.copy(alpha = 0.22f)
        else -> Color(0x14111114)
    }
val ImmersiveShadow: Shadow
    @Composable @ReadOnlyComposable
    get() = when {
        isClassic() -> Shadow(color = Color.Transparent, offset = Offset.Zero, blurRadius = 0f)
        LocalIsDark.current || LocalOverPhoto.current -> Shadow(
            color = Color.Black.copy(alpha = 0.65f),
            offset = Offset(0f, 1.2f),
            blurRadius = 4f,
        )
        else -> Shadow(color = Color.Transparent, offset = Offset.Zero, blurRadius = 0f)
    }

/** 经典主题下压在实心面上时字色跟主题；直接压在大图/黑底上时仍是白字。毛玻璃下永远 false。 */
@Composable
@ReadOnlyComposable
internal fun themedInk(): Boolean = isClassic() && !LocalOverPhoto.current

/** 经典主题里「直接压在大图上」的子树（生成页沉浸态、看图页）由根部 provide true；面内部 provide 回 false。 */
val LocalOverPhoto = staticCompositionLocalOf { false }

@Composable
fun Modifier.immersiveGlass(radius: Dp = 18.dp, shape: RoundedCornerShape = RoundedCornerShape(0.dp)): Modifier =
    when {
        // r1.3.2：Claude / Fuji 是纸面设计语言，不吃毛玻璃管线——控件直接给实面（白卡 / 相纸深档），
        // 保留细发丝边由调用方 / 组件自己画。
        com.mie.kreaworkbench.ui.theme.isBrandKit() -> background(
            if (com.mie.kreaworkbench.ui.theme.isFuji()) {
                if (LocalIsDark.current) Color(0xFF232321) else Color(0xFFEAE7DF)
            } else {
                if (LocalIsDark.current) Color(0xFF22201C) else Color.White
            },
            shape,
        )
        !isClassic() && !LocalIsDark.current -> {
            // r1.2.2：浅色 GLASS 的控件一律白底实面。毛玻璃会采样邻近的预览图 / 照片（发粉、发灰、透底），
            // 文字对比度跟着背景漂；参考「air 网底 + 白控件」直接给不透明白。深色 / 经典仍走原玻璃。
            background(Color.White, shape)
        }
        else -> glass(ImmersiveGlassFallback, radius, ImmersiveGlassTint, shape = shape)
    }

/** 图标永远跟 [ImmersiveInk]（浅色 ink / 压图白 / 深色白）；显式 tint 可换选中态颜色。 */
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
        tint = (tint ?: ImmersiveInk).copy(alpha = alpha),
        modifier = modifier.size(size),
    )
}
