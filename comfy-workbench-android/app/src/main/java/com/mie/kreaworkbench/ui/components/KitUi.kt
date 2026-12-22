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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Sparkles
import com.mie.kreaworkbench.ui.theme.DemoAccent
import com.mie.kreaworkbench.ui.theme.DemoCard
import com.mie.kreaworkbench.ui.theme.DemoDanger
import com.mie.kreaworkbench.ui.theme.DemoHairline
import com.mie.kreaworkbench.ui.theme.DemoInk
import com.mie.kreaworkbench.ui.theme.DemoInk2
import com.mie.kreaworkbench.ui.theme.DemoSunk
import com.mie.kreaworkbench.ui.theme.kitAccent
import com.mie.kreaworkbench.ui.theme.kitCard
import com.mie.kreaworkbench.ui.theme.kitCardShape
import com.mie.kreaworkbench.ui.theme.kitControlShape
import com.mie.kreaworkbench.ui.theme.kitHairline
import com.mie.kreaworkbench.ui.theme.kitInk
import com.mie.kreaworkbench.ui.theme.kitInk2
import com.mie.kreaworkbench.ui.theme.kitSunk

/**
 * 通用组件（原品牌主题组件，v2.4.0 收敛为单一实心 demo 规格）：
 * 白卡圆角 16、按钮圆角 12、小控件圆角 10、字号 22/17/15/13/11。
 * 名字/签名保留兼容页面调用。
 */

/** 小字眉题 11sp 次要色。 */
@Composable
fun KitKicker(text: String, modifier: Modifier = Modifier, color: Color? = null) {
    Text(
        text,
        color = color ?: DemoInk2,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/** 页头：眉题 + 22sp 大标题 + 右侧插槽。 */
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
                color = DemoInk,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 28.sp,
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

/** 分组节标题 11sp 次要色。 */
@Composable
fun KitSectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = DemoInk2,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(start = 3.dp, end = 3.dp, top = 12.dp, bottom = 5.dp),
    )
}

/** 实心白卡：圆角 16 + 发丝描边。 */
@Composable
fun KitCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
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

/**
 * 按钮：primary = 墨绿实心白字；次级 = 白底发丝描边墨字；
 * danger 次级 = 危险色字。圆角 12，字号 15。
 */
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
    val bg = when {
        !enabled -> DemoSunk
        bgColor != null -> bgColor
        primary && danger -> DemoDanger
        primary -> DemoAccent
        else -> DemoCard
    }
    val fg = when {
        !enabled -> DemoInk2
        fgColor != null -> fgColor
        primary -> Color.White
        danger -> DemoDanger
        else -> DemoInk
    }
    val border = borderColor ?: if (primary) Color.Transparent else DemoHairline
    Box(
        modifier
            .height(height)
            .clip(shape)
            .background(bg)
            .then(if (border != Color.Transparent) Modifier.border(1.dp, border, shape) else Modifier)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text,
                color = fg,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

/** 已废弃装饰（原胶片盒双细线）：恒 no-op，保留签名兼容。 */
@Suppress("UNUSED_PARAMETER")
fun Modifier.kitBoxRule(inset: Dp = 10.dp, bottom: Dp = 6.dp): Modifier = this

/** 计数戳：墨绿实面白字，小控件圆角 10。 */
@Composable
fun KitStamp(count: String, unit: String = "EXP", compact: Boolean = false, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier
            .clip(shape)
            .background(DemoAccent)
            .padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 4.dp else 6.dp,
            ),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                count,
                color = Color.White,
                fontSize = if (compact) 13.sp else 17.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = if (compact) 15.sp else 20.sp,
            )
            Spacer(Modifier.width(3.dp))
            Text(
                unit,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

/** 已废弃装饰条：恒沉底细条，保留签名兼容。 */
@Composable
fun KitKnurl(modifier: Modifier = Modifier, height: Dp = 6.dp) {
    Box(modifier.fillMaxWidth().height(height).background(DemoSunk))
}

/** 深色实心板（暖黑）：圆角 16，内容白字由调用方给。 */
@Composable
@Suppress("UNUSED_PARAMETER")
fun KitBlackPlate(
    modifier: Modifier = Modifier,
    radius: Dp = 16.dp,
    knurl: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(DemoInk),
        content = content,
    )
}

/** 对焦框四角折线（墨绿），描在预览/缩略图外侧。 */
fun Modifier.kitAfFrame(
    color: Color = DemoAccent,
    length: Dp = 12.dp,
    stroke: Dp = 1.5.dp,
    inset: Dp = 0.dp,
): Modifier = drawBehind {
    val len = length.toPx()
    val sw = stroke.toPx()
    val off = inset.toPx()
    val l = off
    val t = off
    val r = size.width - off
    val b = size.height - off
    drawLine(color, Offset(l, t), Offset(l + len, t), sw, cap = StrokeCap.Square)
    drawLine(color, Offset(l, t), Offset(l, t + len), sw, cap = StrokeCap.Square)
    drawLine(color, Offset(r, t), Offset(r - len, t), sw, cap = StrokeCap.Square)
    drawLine(color, Offset(r, t), Offset(r, t + len), sw, cap = StrokeCap.Square)
    drawLine(color, Offset(l, b), Offset(l + len, b), sw, cap = StrokeCap.Square)
    drawLine(color, Offset(l, b), Offset(l, b - len), sw, cap = StrokeCap.Square)
    drawLine(color, Offset(r, b), Offset(r - len, b), sw, cap = StrokeCap.Square)
    drawLine(color, Offset(r, b), Offset(r, b - len), sw, cap = StrokeCap.Square)
}

/** 沉底小芯片：圆角 10，11sp。 */
@Composable
fun KitChip(text: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier
            .clip(shape)
            .background(kitSunk())
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text,
            color = kitInk2(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 开关配色：墨绿轨道 / 沉底轨道。 */
@Composable
fun kitSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = Color.White,
    checkedTrackColor = DemoAccent,
    checkedBorderColor = Color.Transparent,
    uncheckedThumbColor = Color.White,
    uncheckedTrackColor = DemoSunk,
    uncheckedBorderColor = DemoHairline,
    disabledCheckedThumbColor = Color.White,
    disabledCheckedTrackColor = DemoHairline,
    disabledUncheckedThumbColor = Color.White,
    disabledUncheckedTrackColor = DemoSunk,
    disabledUncheckedBorderColor = DemoHairline,
)

/** 圆形小工具键：沉底圆钮。 */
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
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(DemoSunk)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = desc,
            tint = if (enabled) tint else DemoInk2,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** 「当前」标记星芒（墨绿）。 */
@Composable
fun KitSpark(color: Color = kitAccent(), size: Dp = 12.dp) {
    Icon(Lucide.Sparkles, contentDescription = null, tint = color, modifier = Modifier.size(size))
}
