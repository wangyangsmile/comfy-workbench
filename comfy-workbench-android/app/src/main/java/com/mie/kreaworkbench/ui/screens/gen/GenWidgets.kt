@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.mie.kreaworkbench.ui.screens.gen

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Play
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.data.db.ImageRow
import com.mie.kreaworkbench.service.LiveJob
import com.mie.kreaworkbench.service.downloadCapsule
import com.mie.kreaworkbench.service.jobProgress
import com.mie.kreaworkbench.service.line
import com.mie.kreaworkbench.ui.locale.str
import com.mie.kreaworkbench.ui.theme.kitAccent
import com.mie.kreaworkbench.ui.theme.kitInk
import com.mie.kreaworkbench.ui.theme.kitInk2
import com.mie.kreaworkbench.ui.theme.kitPaper
import com.mie.kreaworkbench.ui.theme.kitSunk
import com.mie.kreaworkbench.util.VideoThumb
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 生成页共用小件（统一实心浅色版）。
 * 沉浸大图背景 / 玻璃浮层已删除：背景恒为暖纸实心，预览只在生成页白卡内呈现。
 */

/**
 * 按钮主行。正在跑且算得出进度时是「生成中 42%」，另外还有排队就再接「排队 N」。
 * 暂停、纯排队、下载失败仍用各自的短句。算不出百分比时不写 0%。
 */
fun capsuleStatus(job: LiveJob, queuedExtra: Int, context: Context): String {
    val special = when {
        job.phase == "paused" -> job.line(context)
        job.phase == "queued" -> job.line(context)
        job.phase == "downloading" && job.downloadFailed -> context.str(R.string.phase_download_retry)
        job.phase == "upload_ask" || job.phase == "upload_fail_ask" -> job.line(context)
        else -> null
    }
    if (special != null) {
        if (queuedExtra <= 0 || job.phase == "paused") return special
        return special + " · " + context.str(R.string.queue_badge, queuedExtra)
    }
    job.downloadCapsule(context, queuedExtra)?.let { return it }
    val bar = job.jobProgress().bar
    val pct = if (bar >= 0f) (bar * 100).toInt().coerceIn(0, 100) else null
    return when {
        pct != null && queuedExtra > 0 -> context.str(R.string.gen_capsule_running, pct, queuedExtra)
        pct != null -> context.str(R.string.gen_capsule_pct, pct)
        queuedExtra > 0 -> context.str(R.string.phase_running_plain) + " · " + context.str(R.string.queue_badge, queuedExtra)
        else -> context.str(R.string.phase_running_plain)
    }
}

/** 胶囊副行：告诉这颗按钮现在轻点和长按分别干什么。 */
fun capsuleHint(job: LiveJob, context: Context): String = when {
    job.phase == "paused" -> context.str(R.string.gen_hint_resume)
    job.phase == "downloading" && job.downloadFailed -> context.str(R.string.gen_hint_retry)
    else -> context.str(R.string.gen_hint_queue)
}

/**
 * 整页背景（兼容旧导航调用）：统一实心暖纸，不再铺成品大图、不再加暗角/玻璃。
 * [onOpen] 保留原点击语义（生成页 chrome 显隐切换由调用方决定），其余参数保留兼容签名。
 */
@Composable
fun ImmersiveBackdrop(
    image: ImageRow?,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    slideInKey: Long? = null,
    cacheKey: String? = null,
    awaitingMedia: Boolean = false,
    livePreview: Bitmap? = null,
) {
    val tap = remember { MutableInteractionSource() }
    Box(
        modifier
            .fillMaxSize()
            .background(kitPaper())
            .clickable(interactionSource = tap, indication = null, onClick = onOpen),
    )
}

/** 页面底（兼容旧调用）：实心暖纸。 */
@Composable
fun AirBackdrop(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(kitPaper()))
}

/** 视频缩略格：首帧 + 墨绿实心播放钮 + 实心时长角标；首帧取不到时沉底占位。 */
@Composable
fun VideoThumbCell(img: ImageRow) {
    val ctx = LocalContext.current
    var thumb by remember(img.id) { mutableStateOf<File?>(null) }
    var duration by remember(img.id) { mutableStateOf(0L) }
    LaunchedEffect(img.id, img.localPath) {
        withContext(Dispatchers.IO) {
            thumb = VideoThumb.thumbFile(img.localPath)
            duration = VideoThumb.durationMs(img.localPath)
        }
    }
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp))) {
        val t = thumb
        if (t != null) {
            AsyncImage(
                model = ImageRequest.Builder(ctx).data(t).size(480).build(),
                contentDescription = stringResource(R.string.video_index, img.idx),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            // 首帧取不到（文件还没写完等）不给 Coil 喂 mp4，用沉底占位
            Box(
                Modifier
                    .fillMaxSize()
                    .background(kitSunk()),
            )
        }
        Box(
            Modifier
                .align(Alignment.Center)
                .size(40.dp)
                .clip(RoundedCornerShape(50))
                .background(kitAccent()),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Lucide.Play,
                stringResource(R.string.action_play),
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
        val label = VideoThumb.durationLabel(duration)
        if (label.isNotBlank()) {
            Text(
                label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .background(kitInk(), RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

/** 单次张数选择：1–8 连排切换钮，选中墨绿实心、未选沉底。 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BatchPicker(
    value: Int,
    modifier: Modifier = Modifier,
    showTen: Boolean = false,
    onChange: (Int) -> Unit,
) {
    // material3 1.5.0-alpha09 ButtonGroup(overflowIndicator) 曾在测量时崩溃，用连排 ToggleButton 代替。
    val nums = if (showTen) (1..8).toList() + 10 else (1..8).toList()
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        nums.forEachIndexed { index, n ->
            ToggleButton(
                checked = value == n,
                onCheckedChange = { on -> if (on) onChange(n) },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    nums.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                contentPadding = PaddingValues(0.dp),
                colors = ToggleButtonDefaults.toggleButtonColors(
                    containerColor = kitSunk(),
                    contentColor = kitInk2(),
                    checkedContainerColor = kitAccent(),
                    checkedContentColor = Color.White,
                ),
                modifier = Modifier.weight(1f),
            ) {
                Text("$n", maxLines = 1, softWrap = false, fontSize = 15.sp)
            }
        }
    }
}
