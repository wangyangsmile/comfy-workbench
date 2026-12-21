package com.mie.kreaworkbench.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Sparkles
import com.mie.kreaworkbench.ui.theme.KitKind
import com.mie.kreaworkbench.ui.theme.isClaude
import com.mie.kreaworkbench.ui.theme.isFuji
import com.mie.kreaworkbench.ui.theme.kitAccent
import com.mie.kreaworkbench.ui.theme.kitBody
import com.mie.kreaworkbench.ui.theme.kitBodyOn
import com.mie.kreaworkbench.ui.theme.kitCard
import com.mie.kreaworkbench.ui.theme.kitCardShape
import com.mie.kreaworkbench.ui.theme.kitControlShape
import com.mie.kreaworkbench.ui.theme.kitDanger
import com.mie.kreaworkbench.ui.theme.kitEngrave
import com.mie.kreaworkbench.ui.theme.kitHairline
import com.mie.kreaworkbench.ui.theme.kitInk
import com.mie.kreaworkbench.ui.theme.kitInk2
import com.mie.kreaworkbench.ui.theme.kitInk3
import com.mie.kreaworkbench.ui.theme.kitKind
import com.mie.kreaworkbench.ui.theme.kitNumeric
import com.mie.kreaworkbench.ui.theme.kitOnAccent
import com.mie.kreaworkbench.ui.theme.kitSerif
import com.mie.kreaworkbench.ui.theme.kitSunk

/**
 * 品牌主题组件（Claude / Fuji）。所有组件在 Apple 下回落到中性值，调用方用 [isBrandKit] 决定是否走这里。
 */

/** 小字眉题。Claude 前面带 clay 星芒；Fuji 纯大写刻字（Latin）。 */
@Composable
fun KitKicker(text: String, modifier: Modifier = Modifier, color: Color? = null) {
    val ink = color ?: kitInk3()
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (isClaude()) {
            Icon(
                Lucide.Sparkles,
                contentDescription = null,
                tint = kitAccent(),
                modifier = Modifier.size(11.dp),
            )
        }
        Text(
            text,
            color = ink,
            fontSize = if (isFuji()) 9.5.sp else 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = if (isFuji()) 0.14.em else 0.05.em,
            fontFamily = if (isFuji()) kitEngrave() else FontFamily.Default,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 页头：眉题 + 大标题（Claude 宋体 / Fuji 黑体加粗）+ 右侧插槽。 */
@Composable
fun KitPageHeader(
    title: String,
    modifier: Modifier = Modifier,
    kicker: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    bottomGap: Dp = 10.dp,
) {
    Row(
        modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, top = 4.dp, bottom = bottomGap),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(Modifier.weight(1f)) {
            if (!kicker.isNullOrBlank()) {
                KitKicker(kicker)
                Spacer(Modifier.height(4.dp))
            }
            Text(
                title,
                color = kitInk(),
                fontSize = if (isClaude()) 29.sp else 27.sp,
                fontWeight = if (isClaude()) FontWeight.Normal else FontWeight.Bold,
                fontFamily = if (isClaude()) kitSerif() else FontFamily.Default,
                letterSpacing = if (isClaude()) 0.005.em else (-0.1).sp,
                lineHeight = if (isClaude()) 36.sp else 32.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/** 分组节标题：Claude 小号大写拉字距；Fuji 刻字 + 右侧发丝线。 */
@Composable
fun KitSectionLabel(text: String, modifier: Modifier = Modifier) {
    if (isFuji()) {
        Row(
            modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, top = 12.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text,
                color = kitInk2(),
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.14.em,
                fontFamily = kitEngrave(),
                maxLines = 1,
            )
            Box(Modifier.weight(1f).height(1.dp).background(kitHairline()))
        }
    } else {
        Text(
            text,
            color = kitInk3(),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.1.em,
            modifier = modifier.padding(start = 3.dp, end = 3.dp, top = 12.dp, bottom = 5.dp),
        )
    }
}

/** 主题卡片：Claude 白卡 r16 发丝线；Fuji 哑光面 r3 发丝线。 */
@Composable
fun KitCard(
    modifier: Modifier = Modifier,
    padding: Dp = 12.dp,
    tone: Color = kitCard(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = kitCardShape()
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tone)
            .border(1.dp, kitHairline(), shape)
            .padding(padding),
        content = content,
    )
}

/** 主操作：Claude = 墨黑圆角实心；Fuji = 胶片绿盒面（底缘双细线）。 */
@Composable
fun KitButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = true,
    danger: Boolean = false,
    enabled: Boolean = true,
    height: Dp = 44.dp,
    bgColor: Color? = null,
    fgColor: Color? = null,
    borderColor: Color? = null,
    onClick: () -> Unit,
) {
    val shape = kitControlShape()
    val alpha = if (enabled) 1f else 0.45f
    val brand = kitKind()
    val bg = bgColor ?: when {
        !primary -> Color.Transparent
        brand == KitKind.FUJI -> kitAccent()
        else -> kitBody()
    }
    val fg = fgColor ?: when {
        !primary && danger -> kitDanger()
        !primary -> kitInk()
        brand == KitKind.FUJI -> kitOnAccent()
        else -> kitBodyOn()
    }
    val border = borderColor ?: when {
        !primary -> kitHairline()
        else -> Color.Transparent
    }
    Box(
        modifier
            .height(height)
            .clip(shape)
            .background(bg.copy(alpha = if (enabled) 1f else 0.45f))
            .then(if (bgColor == null && primary && brand == KitKind.FUJI) Modifier.kitBoxRule() else Modifier)
            .then(
                when {
                    borderColor != null -> Modifier.border(1.dp, borderColor, shape)
                    !primary -> Modifier.border(1.dp, border, shape)
                    else -> Modifier
                }
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg.copy(alpha = alpha), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text,
                color = fg.copy(alpha = alpha),
                fontSize = if (isClaude()) 14.sp else 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = if (isFuji()) 0.03.em else 0.01.em,
                maxLines = 1,
            )
        }
    }
}

/** Fuji 绿色盒面底部双细线（刻线感）；其它主题不加。 */
fun Modifier.kitBoxRule(inset: Dp = 10.dp, bottom: Dp = 6.dp): Modifier = drawBehind {
    val c = Color.White.copy(alpha = 0.9f)
    val s = 1.dp.toPx()
    val x0 = inset.toPx()
    val x1 = size.width - inset.toPx()
    val yTop = size.height - bottom.toPx() - 3.dp.toPx()
    val yBot = size.height - bottom.toPx()
    drawLine(c, Offset(x0, yTop), Offset(x1, yTop), strokeWidth = s)
    drawLine(c, Offset(x0, yBot), Offset(x1, yBot), strokeWidth = s)
}

/**
 * Fuji 胶片盒面张数戳：绿实面 + 大号数字 + 拉字距单位 + 底缘双细线。
 * Claude 不调用（Claude 用衬线数字段落）。
 */
@Composable
fun KitStamp(count: String, unit: String = "EXP", compact: Boolean = false, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(3.dp)
    Box(
        modifier
            .clip(shape)
            .background(kitAccent())
            .kitBoxRule(inset = if (compact) 6.dp else 9.dp, bottom = if (compact) 4.dp else 6.dp)
            .padding(
                horizontal = if (compact) 6.dp else 9.dp,
                vertical = if (compact) 3.dp else 5.dp,
            )
            .padding(bottom = if (compact) 4.dp else 6.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                count,
                color = Color.White,
                fontSize = if (compact) 13.sp else 19.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = if (compact) 14.sp else 20.sp,
                fontFamily = FontFamily.SansSerif,
            )
            Spacer(Modifier.width(3.dp))
            Text(
                unit,
                color = Color.White,
                fontSize = if (compact) 7.sp else 8.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.12.em,
                fontFamily = FontFamily.SansSerif,
                maxLines = 1,
            )
        }
    }
}

/** Fuji 哑黑顶盖顶部的滚花条（银色细纹）。 */
@Composable
fun KitKnurl(modifier: Modifier = Modifier, height: Dp = 6.dp) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .drawBehind {
                val step = 3.dp.toPx()
                val w = 1.dp.toPx()
                var x = 0f
                while (x < size.width) {
                    drawLine(
                        com.mie.kreaworkbench.ui.theme.FujiSilver.copy(alpha = 0.36f),
                        Offset(x, 0f),
                        Offset(x, size.height),
                        strokeWidth = w,
                    )
                    x += step
                }
            },
    )
}

/** Fuji 哑黑机身面（顶盖/EVF 板/输入条）：圆角 14 + 顶部滚花。 */
@Composable
fun KitBlackPlate(
    modifier: Modifier = Modifier,
    radius: Dp = 14.dp,
    knurl: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(kitBody()),
    ) {
        if (knurl) KitKnurl()
        content()
    }
}

/** Fuji 绿色对焦框：四角 L 形折角线（描在预览/缩略图外侧）。 */
fun Modifier.kitAfFrame(
    color: Color = Color(0xFF00995A),
    length: Dp = 12.dp,
    stroke: Dp = 1.5.dp,
    inset: Dp = 0.dp,
): Modifier = drawBehind {
    val c = color
    val len = length.toPx()
    val sw = stroke.toPx()
    val off = inset.toPx()
    val l = off
    val t = off
    val r = size.width - off
    val b = size.height - off
    // 左上
    drawLine(c, Offset(l, t), Offset(l + len, t), sw, cap = StrokeCap.Square)
    drawLine(c, Offset(l, t), Offset(l, t + len), sw, cap = StrokeCap.Square)
    // 右上
    drawLine(c, Offset(r, t), Offset(r - len, t), sw, cap = StrokeCap.Square)
    drawLine(c, Offset(r, t), Offset(r, t + len), sw, cap = StrokeCap.Square)
    // 左下
    drawLine(c, Offset(l, b), Offset(l + len, b), sw, cap = StrokeCap.Square)
    drawLine(c, Offset(l, b), Offset(l, b - len), sw, cap = StrokeCap.Square)
    // 右下
    drawLine(c, Offset(r, b), Offset(r - len, b), sw, cap = StrokeCap.Square)
    drawLine(c, Offset(r, b), Offset(r, b - len), sw, cap = StrokeCap.Square)
}

/** 下沉面引用芯片：Claude 浅米灰胶囊 + 圆点；Fuji 相纸深档硬边小标签。 */
@Composable
fun KitChip(text: String, modifier: Modifier = Modifier) {
    val shape = if (isFuji()) RoundedCornerShape(2.dp) else RoundedCornerShape(12.dp)
    Row(
        modifier
            .clip(shape)
            .background(kitSunk())
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (isClaude()) {
            Box(Modifier.size(4.dp).clip(CircleShape).background(kitInk3()))
        }
        Text(
            text,
            color = if (isFuji()) kitInk2() else kitInk2(),
            fontSize = if (isFuji()) 10.sp else 11.sp,
            fontWeight = if (isFuji()) FontWeight.Normal else FontWeight.Medium,
            fontFamily = if (isFuji()) kitNumeric() else FontFamily.Default,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 主题开关配色：Claude 墨黑轨道；Fuji 绿轨道 / 灰米轨道。 */
@Composable
fun kitSwitchColors() = if (isClaude()) {
    SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = kitInk(),
        checkedBorderColor = Color.Transparent,
        uncheckedThumbColor = Color.White,
        uncheckedTrackColor = kitSunk(),
        uncheckedBorderColor = kitHairline(),
        disabledCheckedThumbColor = Color.White.copy(alpha = 0.6f),
        disabledCheckedTrackColor = kitInk().copy(alpha = 0.3f),
        disabledUncheckedThumbColor = Color.White,
        disabledUncheckedTrackColor = kitSunk().copy(alpha = 0.5f),
        disabledUncheckedBorderColor = kitHairline(),
    )
} else {
    SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = kitAccent(),
        checkedBorderColor = Color.Transparent,
        uncheckedThumbColor = Color.White,
        uncheckedTrackColor = Color(0xFFD0CCC0),
        uncheckedBorderColor = Color.Transparent,
        disabledCheckedThumbColor = Color.White.copy(alpha = 0.6f),
        disabledCheckedTrackColor = kitAccent().copy(alpha = 0.35f),
        disabledUncheckedThumbColor = Color.White,
        disabledUncheckedTrackColor = Color(0xFFD0CCC0).copy(alpha = 0.5f),
        disabledUncheckedBorderColor = Color.Transparent,
    )
}

/** 圆形/方形小工具键：Claude 下沉圆钮；Fuji 硬边纸键（按下态由调用方处理）。 */
@Composable
fun KitIconKey(
    icon: ImageVector,
    desc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 38.dp,
    iconSize: Dp = 17.dp,
    tint: Color = kitInk(),
) {
    val shape = if (isFuji()) RoundedCornerShape(3.dp) else RoundedCornerShape(50)
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(if (isClaude()) kitSunk() else Color.Transparent)
            .then(
                if (isFuji()) Modifier.border(1.dp, kitHairline(), shape) else Modifier,
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = tint.copy(alpha = if (enabled) 1f else 0.4f), modifier = Modifier.size(iconSize))
    }
}

/** Claude 独有的「当前」星芒标记（clay）。 */
@Composable
fun KitSpark(color: Color = kitAccent(), size: Dp = 12.dp) {
    Icon(Lucide.Sparkles, contentDescription = null, tint = color, modifier = Modifier.size(size))
}
