package com.mie.kreaworkbench.ui.screens.onboarding

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lock
import com.composables.icons.lucide.Lucide
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.data.discovery.LanScanner
import com.mie.kreaworkbench.ui.components.ScreenHeader
import com.mie.kreaworkbench.ui.motion.pressScale
import com.mie.kreaworkbench.ui.theme.DemoAccentWash
import com.mie.kreaworkbench.ui.theme.kitAccent
import com.mie.kreaworkbench.ui.theme.kitCard
import com.mie.kreaworkbench.ui.theme.kitHairline
import com.mie.kreaworkbench.ui.theme.kitInk
import com.mie.kreaworkbench.ui.theme.kitInk2
import com.mie.kreaworkbench.ui.theme.kitPaper
import com.mie.kreaworkbench.ui.theme.kitSunk

/**
 * 「快速开始」引导页：我是谁 → 两步开始 → 需要帮助 → 开始生成。
 * 出口只有 [onStart]（返回手势也汇入同一出口）；步骤判定唯一真源在 settings
 * （① = serverUrl 非空，② = currentWorkflow 非空，AppNav 接线传入）；
 * ①永远不锁；②只在①完成后解锁。
 * v2.4.0：单一实心浅色（暖纸底 + 白卡 + 墨绿主按钮），无黑纱/玻璃/品牌分支。
 */
@Composable
fun OnboardingScreen(
    s1Done: Boolean,
    s2Done: Boolean,
    onConnect: () -> Unit,
    onAutoScan: () -> Unit,
    onWorkflows: () -> Unit,
    onHelp: () -> Unit,
    onStart: () -> Unit,
) {
    val context = LocalContext.current
    val lanOk = remember { LanScanner.available(context) }
    Box(Modifier.fillMaxSize().background(kitPaper())) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            ScreenHeader(stringResource(R.string.onboarding_title), ink = kitInk())
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(R.string.onboarding_hi),
                color = kitInk(),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(14.dp))
            OnboardingPoint(stringResource(R.string.onboarding_point1))
            Spacer(Modifier.height(4.dp))
            OnboardingPoint(stringResource(R.string.onboarding_point2))
            Spacer(Modifier.height(4.dp))
            OnboardingPoint(stringResource(R.string.onboarding_point3))
            Spacer(Modifier.height(28.dp))
            Text(
                stringResource(R.string.onboarding_how_title),
                color = kitInk2(),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(12.dp))
            StepRow(
                state = if (s1Done) StepState.Done else StepState.Active,
                num = 1,
                label = stringResource(R.string.onboarding_s1_chip),
                hint = stringResource(R.string.onboarding_s1_hint),
                onClick = onConnect,
                secondary = {
                    SolidChip(stringResource(R.string.scan_action), enabled = lanOk, onClick = onAutoScan)
                },
            )
            Spacer(Modifier.height(8.dp))
            StepRow(
                state = when {
                    s2Done -> StepState.Done
                    s1Done -> StepState.Active
                    else -> StepState.Locked
                },
                num = 2,
                label = stringResource(R.string.onboarding_s2_chip),
                hint = stringResource(R.string.onboarding_s2_hint),
                onClick = onWorkflows,
            )
            Spacer(Modifier.height(16.dp))
            HelpRow(onHelp)
            Spacer(Modifier.weight(1f))
            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = kitAccent(),
                    contentColor = Color.White,
                ),
            ) {
                Text(
                    stringResource(R.string.onboarding_start),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(
                Modifier
                    .navigationBarsPadding()
                    .height(16.dp),
            )
        }
    }
}

/** 步骤行三态：Done 可点（重做）、Active 可点、Locked 整行置灰不可点。 */
private enum class StepState { Done, Active, Locked }

/** 简介一条：圆点 + 一句话。 */
@Composable
private fun OnboardingPoint(text: String) {
    Row {
        Text("•", color = kitInk2(), fontSize = 15.sp)
        Spacer(Modifier.width(10.dp))
        Text(text, color = kitInk(), fontSize = 15.sp)
    }
}

/**
 * 一条步骤：序号徽章 + 白卡 + 右侧状态。
 * Done = 右侧打勾；Active = hint + 箭头；Locked = 锁形 + 整行置灰、无点击。
 */
@Composable
private fun StepRow(
    state: StepState,
    num: Int,
    label: String,
    hint: String,
    onClick: () -> Unit,
    secondary: (@Composable () -> Unit)? = null,
) {
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(16.dp)
    val locked = state == StepState.Locked
    val base = Modifier
        .fillMaxWidth()
        .then(if (locked) Modifier.alpha(0.45f) else Modifier)
        .clip(shape)
        .background(kitCard())
        .border(1.dp, kitHairline(), shape)
    Column(base) {
        Row(
            if (locked) {
                Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            } else {
                Modifier
                    .pressScale(src)
                    .clickable(interactionSource = src, indication = LocalIndication.current, onClick = onClick)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepBadge(num, done = state == StepState.Done)
            Spacer(Modifier.width(12.dp))
            Text(
                label,
                color = kitInk(),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.weight(1f))
            when (state) {
                StepState.Done -> {
                    Icon(Lucide.Check, contentDescription = null, tint = kitAccent(), modifier = Modifier.size(18.dp))
                }
                StepState.Active -> {
                    Text(hint, color = kitInk2(), fontSize = 13.sp)
                    Spacer(Modifier.width(6.dp))
                    Icon(Lucide.ChevronRight, contentDescription = null, tint = kitInk2(), modifier = Modifier.size(18.dp))
                }
                StepState.Locked -> {
                    Icon(Lucide.Lock, contentDescription = null, tint = kitInk2(), modifier = Modifier.size(16.dp))
                }
            }
        }
        if (secondary != null && !locked) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                secondary()
            }
        }
    }
}

/** 小实心 chip 按钮。enabled=false 时置灰不可点。 */
@Composable
private fun SolidChip(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(12.dp)
    Text(
        label,
        color = if (enabled) kitAccent() else kitInk2(),
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .pressScale(src)
            .clip(shape)
            .background(if (enabled) DemoAccentWash else kitSunk())
            .clickable(interactionSource = src, indication = LocalIndication.current, enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** 序号徽章：圆形描边 + 数字；完成态墨绿浅底。 */
@Composable
private fun StepBadge(num: Int, done: Boolean) {
    Box(
        Modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (done) DemoAccentWash else kitSunk())
            .border(1.dp, kitHairline(), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            num.toString(),
            color = if (done) kitAccent() else kitInk(),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** 帮助行：需要帮助？ [关于] 仓库与反馈都在这 —— 点「关于」进关于页。 */
@Composable
private fun HelpRow(onHelp: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.onboarding_help_pre),
            color = kitInk2(),
            fontSize = 15.sp,
        )
        Spacer(Modifier.width(10.dp))
        SolidChip(stringResource(R.string.onboarding_help_chip), onClick = onHelp)
        Spacer(Modifier.width(10.dp))
        Text(
            stringResource(R.string.onboarding_help_hint),
            color = kitInk2(),
            fontSize = 13.sp,
        )
    }
}
