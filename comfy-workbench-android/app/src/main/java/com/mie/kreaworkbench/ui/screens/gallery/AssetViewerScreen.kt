package com.mie.kreaworkbench.ui.screens.gallery

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.Trash2
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.data.assets.GenerationMeta
import com.mie.kreaworkbench.data.assets.RemoteAsset
import com.mie.kreaworkbench.ui.components.LocalToaster
import com.mie.kreaworkbench.ui.components.notify
import com.mie.kreaworkbench.ui.locale.str
import com.mie.kreaworkbench.ui.theme.SystemBarAppearance
import kotlinx.coroutines.launch

/**
 * 大图页：左右滑动翻页 + 缩放 + 星级评分 + 生图参数 + 移入待删除。
 *
 * 改版（与 PC 相册 demo / 相册列表同一样式）：浅色暖纸底、白卡、墨绿/暖陶点缀；
 * 窄屏布局为「大图在上、信息区在大图下方可滚动」——基座模型完整文件名、
 * LoRA 逐条名称+强度（两位小数）、Seed/Steps/CFG/Denoise/Sampler/Scheduler/尺寸、
 * 正向提示词全文+复制、负向提示词折叠+复制，数据走既有
 * `GET /houtai/assets/meta?id=`（[AssetGalleryModel.ensureMeta]）。
 *
 * 既有功能不回退：版本组缩略图条与心型设封面、下载到手机、
 * 移入待删除只挪 output/_trash（不真删、不二次确认，回收站兜底）。
 */
@Composable
fun AssetViewerScreen(
    assets: List<RemoteAsset>,
    start: Int,
    onBack: () -> Unit,
    vm: AssetGalleryModel = viewModel(),
) {
    val ctx = LocalContext.current
    val toaster = LocalToaster.current
    val scope = rememberCoroutineScope()
    // 打开时的快照：删除就地收缩，不回列表也能连续删（删到空自动返回）。
    var list by remember { mutableStateOf(assets) }
    val pager = rememberPagerState(start.coerceIn(0, assets.lastIndex.coerceAtLeast(0))) { list.size }
    var chrome by remember { mutableStateOf(true) }
    var zoomed by remember { mutableStateOf(false) }

    val current = list.getOrNull(pager.currentPage)
    val meta = current?.let { vm.metaOf(it.id) }
    // 传进来的是同一版本组的成员 → 进入「多版本」浏览态（版本条 + 心型封面）
    val groupMode = list.size > 1 &&
        list.all { it.groupId.isNotBlank() } &&
        list.map { it.groupId }.toSet().size == 1

    LaunchedEffect(current?.id) {
        current?.let { vm.ensureMeta(it.id) }
    }
    // 邻页预取元数据 + 相邻 ±1 页图片预取：翻过去时参数和图都已在
    LaunchedEffect(pager.currentPage, list.size) {
        list.getOrNull(pager.currentPage + 1)?.let { vm.ensureMeta(it.id) }
        list.getOrNull(pager.currentPage - 1)?.let { vm.ensureMeta(it.id) }
        // 只把原图写进 Coil 的磁盘缓存，不占内存缓存（大图 × 2 张容易把内存顶爆）
        listOf(pager.currentPage - 1, pager.currentPage + 1).forEach { i ->
            val asset = list.getOrNull(i) ?: return@forEach
            val url = vm.viewUrl(asset, thumb = false)
            if (url.isNotBlank()) {
                ctx.imageLoader.enqueue(
                    ImageRequest.Builder(ctx)
                        .data(url)
                        .memoryCachePolicy(CachePolicy.DISABLED)
                        .build(),
                )
            }
        }
    }

    // 相册固定浅色底：状态栏/导航栏图标也要深色，深色模式下才看得见
    SystemBarAppearance(dark = false)
    BackHandler { onBack() }

    // 下载当前这张到手机相册
    val downloadCurrent: () -> Unit = {
        val target = current
        if (target != null && !vm.busy) {
            vm.downloadOne(target) { ok ->
                notify(
                    toaster,
                    ctx,
                    ctx.str(
                        if (ok) R.string.gallery_download_done else R.string.gallery_download_failed,
                        1,
                    ),
                )
            }
        }
    }

    // 移入待删除：不做二次确认——文件只是移到电脑 output/_trash，回收站就是兜底。
    val trashCurrent: () -> Unit = {
        val target = current
        if (target != null && !vm.busy) {
            val id = target.id
            vm.moveOneToTrash(id) { ok ->
                if (ok) {
                    notify(toaster, ctx, ctx.str(R.string.gallery_trashed, 1))
                    // 组内删掉一张：剩 1 张时服务端自动解散版本组，这里同步成普通单图；
                    // 删的是封面且还剩 ≥2 张时，服务端把第一张提为封面。
                    val rest = list.filterNot { it.id == id }
                    list = when {
                        rest.size < 2 -> rest.map {
                            it.copy(groupId = "", groupName = "", groupCount = 0, isCover = false)
                        }
                        target.isCover -> rest.mapIndexed { i, a -> a.copy(isCover = i == 0) }
                        else -> rest
                    }
                    vm.refresh()
                    if (rest.isEmpty()) {
                        onBack()
                    } else {
                        scope.launch {
                            pager.animateScrollToPage(pager.currentPage.coerceAtMost(rest.lastIndex))
                        }
                    }
                } else {
                    notify(toaster, ctx, ctx.str(R.string.gallery_remote_delete_failed))
                }
            }
        }
    }

    val showInfo = chrome && !zoomed

    Box(Modifier.fillMaxSize().background(GalleryPalette.Paper)) {
        Column(Modifier.fillMaxSize()) {
            // 顶栏：返回 + 居中页码 +（版本组）设封面；独立一行不压图
            AnimatedVisibility(
                visible = showInfo,
                enter = fadeIn(tween(160)) + slideInVertically(tween(200)) { -it / 3 },
                exit = fadeOut(tween(140)) + slideOutVertically(tween(160)) { -it / 3 },
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ViewerCircleButton(
                        icon = Lucide.ArrowLeft,
                        desc = stringResource(R.string.action_back),
                        onClick = onBack,
                    )
                    Row(
                        Modifier.weight(1f),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${pager.currentPage + 1}",
                            color = GalleryPalette.Ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            " / ${list.size}",
                            color = GalleryPalette.Ink3,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (groupMode) {
                        val target = current
                        val isCover = target?.isCover == true
                        ViewerCircleButton(
                            icon = Lucide.Heart,
                            desc = stringResource(R.string.gal_versions_set_cover),
                            tint = if (isCover) GalleryPalette.Danger else GalleryPalette.Ink,
                            onClick = {
                                if (target == null || isCover || vm.busy) return@ViewerCircleButton
                                vm.setCover(target.groupId, target.id) { ok ->
                                    if (ok) {
                                        list = list.map { it.copy(isCover = it.id == target.id) }
                                        notify(toaster, ctx, ctx.str(R.string.gal_versions_cover_set))
                                    }
                                }
                            },
                        )
                    } else {
                        Spacer(Modifier.size(38.dp))
                    }
                }
            }

            // 图片 stage：信息区展开时占上半屏，隐藏 chrome / 放大时占满
            val stageShape = RoundedCornerShape(22.dp)
            Box(
                Modifier
                    .weight(if (showInfo) 1.05f else 1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .padding(top = 6.dp, bottom = 10.dp)
                    .clip(stageShape)
                    .background(GalleryPalette.Card)
                    .border(1.dp, GalleryPalette.Hairline, stageShape),
            ) {
                HorizontalPager(
                    state = pager,
                    userScrollEnabled = !zoomed,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    val asset = list.getOrNull(page) ?: return@HorizontalPager
                    RemoteZoomImage(
                        url = vm.viewUrl(asset, thumb = false),
                        active = pager.currentPage == page,
                        onToggleChrome = { chrome = !chrome },
                        onZoomed = { if (pager.currentPage == page) zoomed = it },
                    )
                }
                // 模型徽标（与列表卡片同一识别规则）
                current?.let { asset ->
                    val kind = detectGalleryModel(asset.filename)
                    val (kindFg, kindBg) = galleryModelColors(kind)
                    Box(
                        Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(kindBg.copy(alpha = 0.92f))
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text(
                            if (kind == GalleryModelKind.OTHER) {
                                stringResource(R.string.gallery_model_other)
                            } else {
                                kind.label
                            },
                            color = kindFg,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }

            if (showInfo) {
                // 信息区：大图下方可滚动（版本条 / 评分 / 生图参数）
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                ) {
                    if (groupMode) {
                        VersionStrip(
                            list = list,
                            current = pager.currentPage,
                            vm = vm,
                            onPick = { i -> scope.launch { pager.animateScrollToPage(i) } },
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    current?.let { asset ->
                        RatingStrip(
                            rating = asset.rating,
                            onRate = { stars ->
                                val target = if (stars == asset.rating) 0 else stars
                                vm.rate(asset, target) { updated ->
                                    if (updated != null) {
                                        list = list.map {
                                            if (it.id == updated.id) {
                                                it.copy(rating = updated.rating)
                                            } else {
                                                it
                                            }
                                        }
                                        notify(
                                            toaster,
                                            ctx,
                                            if (updated.rating > 0) {
                                                ctx.str(R.string.gallery_rated, updated.rating)
                                            } else {
                                                ctx.str(R.string.gal_rating_unrated)
                                            },
                                        )
                                    } else {
                                        notify(toaster, ctx, ctx.str(R.string.gallery_rate_failed))
                                    }
                                }
                            },
                        )
                        Spacer(Modifier.height(10.dp))
                        GenerationInfoCard(
                            meta = meta,
                            asset = asset,
                            onCopy = { text, copiedRes ->
                                copyToClipboard(ctx, text)
                                notify(toaster, ctx, ctx.str(copiedRes))
                            },
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                }

                // 底部操作：下载到手机（墨绿）/ 移入待删除（白底陶红）
                Row(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ViewerActionPill(
                        icon = Lucide.Download,
                        text = stringResource(R.string.gallery_download_action),
                        bg = GalleryPalette.DeepGreen,
                        fg = Color.White,
                        border = GalleryPalette.DeepGreen,
                        enabled = !vm.busy,
                        modifier = Modifier.weight(1.25f),
                        onClick = downloadCurrent,
                    )
                    ViewerActionPill(
                        icon = Lucide.Trash2,
                        text = stringResource(R.string.gallery_trash_action),
                        bg = GalleryPalette.Card,
                        fg = GalleryPalette.Danger,
                        border = GalleryPalette.Danger,
                        enabled = !vm.busy,
                        modifier = Modifier.weight(1f),
                        onClick = trashCurrent,
                    )
                }
            } else {
                Spacer(Modifier.navigationBarsPadding().height(6.dp))
            }
        }
    }
}

@Composable
private fun ViewerCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    desc: String,
    tint: Color = GalleryPalette.Ink,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(GalleryPalette.Card)
            .border(1.dp, GalleryPalette.Hairline, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun ViewerActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    bg: Color,
    fg: Color,
    border: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val pill = RoundedCornerShape(50)
    val alpha = if (enabled) 1f else 0.5f
    Row(
        modifier
            .height(46.dp)
            .clip(pill)
            .background(bg.copy(alpha = alpha), pill)
            .border(1.dp, border.copy(alpha = alpha), pill)
            .clickable(enabled = enabled, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = fg.copy(alpha = alpha), modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            color = fg.copy(alpha = alpha),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/**
 * 大图评分条：5 颗星，与服务端 /houtai/assets/rating 同步（PC 相册读同一份分值）。
 * 点第 n 颗 = 打 n 星；再点当前分值 = 清除（0 星）。
 */
@Composable
private fun RatingStrip(rating: Int, onRate: (Int) -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GalleryPalette.Card)
            .border(1.dp, GalleryPalette.Hairline, shape)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.gal_rating),
            color = GalleryPalette.Ink2,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.width(6.dp))
        for (i in 1..5) {
            val lit = i <= rating
            Box(
                Modifier
                    .clip(CircleShape)
                    .clickable(
                        onClickLabel = stringResource(R.string.gallery_rate_star, i),
                        onClick = { onRate(i) },
                    )
                    .padding(5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Lucide.Star,
                    contentDescription = stringResource(R.string.gallery_rate_star, i),
                    tint = if (lit) GalleryPalette.Star else GalleryPalette.Ink3.copy(alpha = 0.45f),
                    modifier = Modifier.size(21.dp),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Text(
            if (rating > 0) "$rating / 5" else stringResource(R.string.gal_rating_unrated),
            color = if (rating > 0) GalleryPalette.Terracotta else GalleryPalette.Ink3,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

/**
 * 生图参数信息卡（大图下方滚动区）：
 * 基座模型完整文件名、LoRA 逐条名称+强度、采样参数网格、
 * 正向提示词全文+复制、负向提示词折叠+复制。
 */
@Composable
private fun GenerationInfoCard(
    meta: GenerationMeta?,
    asset: RemoteAsset,
    onCopy: (String, Int) -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    var negativeExpanded by remember(asset.id) { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GalleryPalette.Card)
            .border(1.dp, GalleryPalette.Hairline, shape)
            .padding(horizontal = 14.dp, vertical = 13.dp),
    ) {
        Text(
            asset.filename,
            color = GalleryPalette.Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        when {
            meta == null -> {
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.viewer_meta_loading),
                    color = GalleryPalette.Ink3,
                    fontSize = 12.sp,
                )
            }
            meta.isEmpty -> {
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.viewer_meta_empty),
                    color = GalleryPalette.Ink3,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
            }
            else -> {
                // —— 基座模型（type=checkpoint，完整文件名）——
                InfoSectionLabel(stringResource(R.string.viewer_meta_checkpoint))
                if (meta.checkpoints.isEmpty()) {
                    Text(
                        stringResource(R.string.viewer_meta_no_checkpoint),
                        color = GalleryPalette.Ink3,
                        fontSize = 12.sp,
                    )
                } else {
                    meta.checkpoints.forEach { checkpoint ->
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(GalleryPalette.DeepGreenWash)
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                        ) {
                            SelectionContainer {
                                Text(
                                    checkpoint.name,
                                    color = GalleryPalette.DeepGreen,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 17.sp,
                                )
                            }
                        }
                    }
                }

                // —— LoRA 逐条：名称 + 强度（两位小数）——
                InfoSectionLabel(stringResource(R.string.viewer_meta_loras))
                if (meta.loras.isEmpty()) {
                    Text(
                        stringResource(R.string.viewer_meta_no_lora),
                        color = GalleryPalette.Ink3,
                        fontSize = 12.sp,
                    )
                } else {
                    meta.loras.forEachIndexed { index, lora ->
                        if (index > 0) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(GalleryPalette.Hairline),
                            )
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    lora.displayName,
                                    color = GalleryPalette.Ink,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (lora.name != lora.displayName) {
                                    Text(
                                        lora.name,
                                        color = GalleryPalette.Ink3,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(Modifier.width(9.dp))
                            Box(
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(GalleryPalette.TerracottaWash)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    lora.weight?.let { formatWeight2(it) } ?: "—",
                                    color = GalleryPalette.Terracotta,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // —— 采样参数网格 ——
                val params = meta.params
                val seedLabel = stringResource(R.string.viewer_meta_seed)
                val stepsLabel = stringResource(R.string.viewer_meta_steps)
                val cfgLabel = stringResource(R.string.viewer_meta_cfg)
                val denoiseLabel = stringResource(R.string.viewer_meta_denoise)
                val samplerLabel = stringResource(R.string.viewer_meta_sampler)
                val schedulerLabel = stringResource(R.string.viewer_meta_scheduler)
                val sizeLabel = stringResource(R.string.viewer_meta_size)
                val cells = buildList {
                    params?.seed?.let { add(seedLabel to it.toString()) }
                    params?.steps?.let { add(stepsLabel to it.toString()) }
                    params?.cfg?.let { add(cfgLabel to formatParamNumber(it)) }
                    params?.denoise?.let { add(denoiseLabel to formatParamNumber(it)) }
                    params?.sampler?.let { add(samplerLabel to it) }
                    params?.scheduler?.let { add(schedulerLabel to it) }
                    if (params?.width != null && params.height != null) {
                        add(sizeLabel to "${params.width} × ${params.height}")
                    }
                }
                if (cells.isNotEmpty()) {
                    InfoSectionLabel(stringResource(R.string.viewer_meta_params))
                    cells.chunked(2).forEach { rowCells ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowCells.forEach { (label, value) ->
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(GalleryPalette.Sunk)
                                        .padding(horizontal = 11.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        label,
                                        color = GalleryPalette.Ink3,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        value,
                                        color = GalleryPalette.Ink,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (rowCells.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                // —— 正向提示词全文 + 复制 ——
                meta.prompt?.takeIf { it.isNotBlank() }?.let { text ->
                    InfoSectionLabel(stringResource(R.string.viewer_meta_prompt))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(GalleryPalette.Sunk)
                            .padding(horizontal = 11.dp, vertical = 10.dp),
                    ) {
                        SelectionContainer {
                            Text(
                                text,
                                color = GalleryPalette.Ink,
                                fontSize = 12.5.sp,
                                lineHeight = 19.sp,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    CopyPill(
                        label = stringResource(R.string.viewer_meta_copy),
                        onClick = { onCopy(text, R.string.viewer_meta_copied) },
                    )
                }

                // —— 负向提示词：默认折叠，展开后全文 + 复制 ——
                meta.negative?.takeIf { it.isNotBlank() }?.let { text ->
                    Spacer(Modifier.height(14.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { negativeExpanded = !negativeExpanded }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.viewer_meta_negative),
                            color = GalleryPalette.Ink3,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            if (negativeExpanded) Lucide.ChevronDown else Lucide.ChevronRight,
                            contentDescription = stringResource(
                                if (negativeExpanded) {
                                    R.string.gallery_section_collapse
                                } else {
                                    R.string.gallery_section_expand
                                },
                            ),
                            tint = GalleryPalette.Ink3,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    AnimatedVisibility(visible = negativeExpanded) {
                        Column {
                            Spacer(Modifier.height(6.dp))
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GalleryPalette.Sunk)
                                    .padding(horizontal = 11.dp, vertical = 10.dp),
                            ) {
                                SelectionContainer {
                                    Text(
                                        text,
                                        color = GalleryPalette.Ink2,
                                        fontSize = 12.5.sp,
                                        lineHeight = 19.sp,
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            CopyPill(
                                label = stringResource(R.string.viewer_meta_copy_negative),
                                onClick = { onCopy(text, R.string.viewer_meta_negative_copied) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoSectionLabel(text: String) {
    Spacer(Modifier.height(14.dp))
    Text(
        text,
        color = GalleryPalette.Ink3,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
    )
    Spacer(Modifier.height(6.dp))
}

/** 复制胶囊：墨绿浅底 + 复制图标，点击复制并由调用方弹 Toast 反馈。 */
@Composable
private fun CopyPill(label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(GalleryPalette.DeepGreenWash)
            .clickable(onClickLabel = label, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Lucide.Copy,
            contentDescription = null,
            tint = GalleryPalette.DeepGreen,
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            label,
            color = GalleryPalette.DeepGreen,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

/** 版本组缩略图条：当前页墨绿描边，封面带墨绿「封面」角标。 */
@Composable
private fun VersionStrip(
    list: List<RemoteAsset>,
    current: Int,
    vm: AssetGalleryModel,
    onPick: (Int) -> Unit,
) {
    val ctx = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        list.forEachIndexed { i, asset ->
            val active = i == current
            val shape = RoundedCornerShape(12.dp)
            Box(
                Modifier
                    .size(width = 58.dp, height = 76.dp)
                    .clip(shape)
                    .background(GalleryPalette.Card)
                    .border(
                        width = if (active) 2.dp else 1.dp,
                        color = if (active) GalleryPalette.DeepGreen else GalleryPalette.Hairline,
                        shape = shape,
                    )
                    .clickable { onPick(i) },
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(ctx)
                        .data(vm.viewUrl(asset, thumb = true))
                        .size(260)
                        .crossfade(100)
                        .build(),
                    contentDescription = asset.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (asset.isCover) {
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(GalleryPalette.DeepGreen)
                            .padding(vertical = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            stringResource(R.string.gal_versions_cover),
                            color = Color.White,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(ctx: Context, text: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("prompt", text))
}
