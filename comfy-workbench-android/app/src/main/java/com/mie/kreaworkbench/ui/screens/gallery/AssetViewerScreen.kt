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
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.Layers2
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.Cpu
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Layers
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.data.assets.GenerationMeta
import com.mie.kreaworkbench.data.assets.RemoteAsset
import com.mie.kreaworkbench.ui.components.GlassBottomSheet
import com.mie.kreaworkbench.ui.components.GlassDanger
import com.mie.kreaworkbench.ui.components.ImmersiveHairline
import com.mie.kreaworkbench.ui.components.ImmersiveInk
import com.mie.kreaworkbench.ui.components.ImmersiveInkMuted
import com.mie.kreaworkbench.ui.components.KitBlackPlate
import com.mie.kreaworkbench.ui.components.KitButton
import com.mie.kreaworkbench.ui.components.KitCard
import com.mie.kreaworkbench.ui.components.KitChip
import com.mie.kreaworkbench.ui.components.KitIconKey
import com.mie.kreaworkbench.ui.components.KitKnurl
import com.mie.kreaworkbench.ui.components.KitSectionLabel
import com.mie.kreaworkbench.ui.components.LocalGlassChrome
import com.mie.kreaworkbench.ui.components.LocalOverPhoto
import com.mie.kreaworkbench.ui.components.LocalToaster
import com.mie.kreaworkbench.ui.components.immersiveGlass
import com.mie.kreaworkbench.ui.components.kitAfFrame
import com.mie.kreaworkbench.ui.components.notify
import com.mie.kreaworkbench.ui.locale.str
import com.mie.kreaworkbench.ui.theme.FujiEngraving
import com.mie.kreaworkbench.ui.theme.FujiGreen
import com.mie.kreaworkbench.ui.theme.FujiRed
import com.mie.kreaworkbench.ui.theme.FujiSilver
import com.mie.kreaworkbench.ui.theme.Jade
import com.mie.kreaworkbench.ui.theme.LocalIsDark
import com.mie.kreaworkbench.ui.theme.isBrandKit
import com.mie.kreaworkbench.ui.theme.isClaude
import com.mie.kreaworkbench.ui.theme.isClassic
import com.mie.kreaworkbench.ui.theme.isFuji
import com.mie.kreaworkbench.ui.theme.kitBody
import com.mie.kreaworkbench.ui.theme.kitCard
import com.mie.kreaworkbench.ui.theme.kitHairline
import com.mie.kreaworkbench.ui.theme.kitInk
import com.mie.kreaworkbench.ui.theme.kitInk2
import com.mie.kreaworkbench.ui.theme.kitInk3
import com.mie.kreaworkbench.ui.theme.kitNumeric
import com.mie.kreaworkbench.ui.theme.kitPaper
import com.mie.kreaworkbench.ui.theme.kitSerif
import com.mie.kreaworkbench.ui.theme.kitSunk
import com.mie.kreaworkbench.ui.theme.pageBackground
import kotlinx.coroutines.launch

/**
 * 大图页：左右滑动翻页 + 缩放 + 生成参数 + 移入待删除。
 *
 * r1.3.2：Claude（纸面 + 宋体参数 + 墨黑下载）与 Fuji（相纸 + 绿色对焦框 + 哑黑 EVF 参数板）各自成一套；
 * Apple 保留原玻璃版式。
 * 另外：点「移入待删除」直接移入 output/_trash（回收站兜底，不再二次确认）。
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    var showMeta by remember { mutableStateOf(false) }

    val current = list.getOrNull(pager.currentPage)
    val meta = current?.let { vm.metaOf(it.id) }
    // r1.4.1：传进来的是同一版本组的成员 → 进入「多版本」浏览态（下方版本条 + 心型封面）
    val groupMode = list.size > 1 &&
        list.all { it.groupId.isNotBlank() } &&
        list.map { it.groupId }.toSet().size == 1

    LaunchedEffect(current?.id) {
        current?.let { vm.ensureMeta(it.id) }
    }
    // 邻页预取元数据 + 相邻 ±1 页图片预取：翻过去时参数和图都已在（r1.3.0 补上 -1 页与图片预取）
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

    BackHandler { onBack() }

    val dark = LocalIsDark.current
    val brand = isBrandKit()
    val claude = isClaude()
    val fuji = isFuji()
    val pageBg = if (brand || isClassic()) pageBackground() else MaterialTheme.colorScheme.background
    val stageBrush = if (dark) {
        Brush.linearGradient(listOf(Color(0xFF1B1D22), Color(0xFF14161A)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFE9EEF4), Color(0xFFD3DEE8), Color(0xFFE0E8E3)))
    }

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

    // 移入待删除：不做二次确认——文件只是移到电脑 output/_trash，回收站就是兜底；误删可在相册「待删除」移回。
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

    Box(Modifier.fillMaxSize().background(pageBg)) {
        Column(Modifier.fillMaxSize()) {
            // 顶栏：返回 + 居中页码；独立一行不压图
            AnimatedVisibility(
                visible = chrome && !zoomed,
                enter = fadeIn(tween(160)) + slideInVertically(tween(200)) { -it / 3 },
                exit = fadeOut(tween(140)) + slideOutVertically(tween(160)) { -it / 3 },
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 13.dp, end = 13.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (brand) {
                        KitIconKey(
                            icon = Lucide.ArrowLeft,
                            desc = stringResource(R.string.action_back),
                            onClick = onBack,
                            size = 34.dp,
                            iconSize = 16.dp,
                        )
                    } else {
                        val ring = RoundedCornerShape(50)
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(ring)
                                .immersiveGlass(20.dp, ring)
                                .border(1.dp, ImmersiveHairline, ring)
                                .clickable(onClick = onBack),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Lucide.ArrowLeft,
                                contentDescription = stringResource(R.string.action_back),
                                tint = ImmersiveInk,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                    Row(
                        Modifier.weight(1f),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        when {
                            claude -> {
                                Text(
                                    "${pager.currentPage + 1}",
                                    color = kitInk(),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Normal,
                                    fontFamily = kitSerif(),
                                )
                                Text(
                                    " / ${list.size}",
                                    color = kitInk3(),
                                    fontSize = 12.sp,
                                    fontFamily = kitSerif(),
                                )
                            }
                            fuji -> {
                                Canvas(Modifier.size(7.dp, 4.dp).padding(end = 0.dp)) {
                                    val p = Path().apply {
                                        moveTo(0f, size.height)
                                        lineTo(size.width / 2f, 0f)
                                        lineTo(size.width, size.height)
                                        close()
                                    }
                                    drawPath(p, FujiRed)
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    String.format(java.util.Locale.US, "%02d", pager.currentPage + 1),
                                    color = kitInk(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = kitNumeric(),
                                )
                                Text(
                                    " / ${String.format(java.util.Locale.US, "%02d", list.size)}",
                                    color = kitInk3(),
                                    fontSize = 12.sp,
                                    fontFamily = kitNumeric(),
                                )
                            }
                            else -> {
                                Text(
                                    "${pager.currentPage + 1}",
                                    color = ImmersiveInk,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    " / ${list.size}",
                                    color = ImmersiveInkMuted,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                    // 版本组保留「心型 = 设为封面」（红实心 = 当前封面）；评分统一放在大图下方评分条
                    if (groupMode) {
                        val target = current
                        val isCover = target?.isCover == true
                        KitIconKey(
                            icon = Lucide.Heart,
                            desc = stringResource(R.string.gal_versions_set_cover),
                            onClick = {
                                if (target == null || isCover || vm.busy) return@KitIconKey
                                vm.setCover(target.groupId, target.id) { ok ->
                                    if (ok) {
                                        list = list.map { it.copy(isCover = it.id == target.id) }
                                        notify(toaster, ctx, ctx.str(R.string.gal_versions_cover_set))
                                    }
                                }
                            },
                            size = 34.dp,
                            iconSize = 16.dp,
                            tint = if (isCover) FujiRed else ImmersiveInk,
                        )
                    }
                }
            }

            // 图片 stage
            val stageShape = when {
                claude -> RoundedCornerShape(16.dp)
                fuji -> RoundedCornerShape(3.dp)
                else -> RoundedCornerShape(22.dp)
            }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp)
                    .padding(top = 6.dp, bottom = 10.dp)
                    .clip(stageShape)
                    .then(
                        when {
                            claude -> Modifier.background(kitCard())
                            fuji -> Modifier.background(kitPaper())
                            else -> Modifier.background(stageBrush)
                        },
                    )
                    .border(1.dp, if (brand) kitHairline() else ImmersiveHairline, stageShape)
                    .padding(if (brand) 8.dp else 0.dp),
            ) {
                val imageShape = when {
                    claude -> RoundedCornerShape(10.dp)
                    fuji -> RoundedCornerShape(2.dp)
                    else -> RoundedCornerShape(0.dp)
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .then(if (brand) Modifier.clip(imageShape) else Modifier),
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
                }
                // Fuji：绿色对焦框压在预览四角
                if (fuji) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .kitAfFrame(color = FujiGreen, length = 16.dp, stroke = 1.5.dp, inset = 4.dp),
                    )
                }
            }

            // r1.4.1：版本组 → 大预览下方是其他版本缩略图条；左右滑动/点缩略图切换
            if (groupMode && chrome && !zoomed) {
                VersionStrip(
                    list = list,
                    current = pager.currentPage,
                    vm = vm,
                    onPick = { i -> scope.launch { pager.animateScrollToPage(i) } },
                )
            }

            // 参数条 + 底部操作
            AnimatedVisibility(
                visible = chrome && !zoomed,
                enter = fadeIn(tween(160)) + slideInVertically(tween(200)) { it / 3 },
                exit = fadeOut(tween(140)) + slideOutVertically(tween(160)) { it / 3 },
            ) {
                Column(Modifier.fillMaxWidth()) {
                    current?.let { asset ->
                        RatingStrip(
                            rating = asset.rating,
                            onRate = { stars ->
                                vm.rate(asset, stars) { updated ->
                                    if (updated != null) {
                                        list = list.map { if (it.id == updated.id) it.copy(rating = updated.rating) else it }
                                        notify(toaster, ctx, ctx.str(R.string.gallery_rated, updated.rating))
                                    } else {
                                        notify(toaster, ctx, ctx.str(R.string.gallery_rate_failed))
                                    }
                                }
                            },
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    MetaStrip(
                        meta = meta,
                        onOpenSheet = { showMeta = true },
                        onCopyPrompt = {
                            val text = meta?.prompt
                            if (text.isNullOrBlank()) {
                                notify(toaster, ctx, ctx.str(R.string.viewer_meta_empty))
                            } else {
                                copyToClipboard(ctx, text)
                                notify(toaster, ctx, ctx.str(R.string.viewer_meta_copied))
                            }
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                    if (brand) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(start = 13.dp, end = 13.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KitButton(
                                text = stringResource(R.string.gallery_download_action),
                                icon = Lucide.Download,
                                primary = true,
                                enabled = !vm.busy,
                                modifier = Modifier.weight(1.35f),
                                onClick = downloadCurrent,
                            )
                            KitButton(
                                text = stringResource(R.string.gallery_trash_action),
                                icon = Lucide.Trash2,
                                primary = false,
                                danger = true,
                                enabled = !vm.busy,
                                modifier = Modifier.weight(1f),
                                onClick = trashCurrent,
                            )
                        }
                    } else {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(start = 13.dp, end = 13.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val pill = RoundedCornerShape(22.dp)
                            Row(
                                Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(pill)
                                    .background(if (vm.busy) Jade.copy(alpha = 0.55f) else Jade)
                                    .clickable(enabled = !vm.busy, onClick = downloadCurrent),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Lucide.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.gallery_download_action),
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                            Row(
                                Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(pill)
                                    .immersiveGlass(22.dp, pill)
                                    .border(1.dp, ImmersiveHairline, pill)
                                    .clickable(enabled = !vm.busy, onClick = trashCurrent),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Lucide.Trash2, contentDescription = null, tint = GlassDanger, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.gallery_trash_action),
                                    color = GlassDanger,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMeta && current != null) {
        MetaSheet(meta = meta, asset = current, onDismiss = { showMeta = false })
    }
}

/**
 * 相册大图评分条：5 颗星，与服务端 /houtai/assets/rating 同步（PC 相册读同一份分值）。
 * 点第 n 颗 = 打 n 星；0 星（未评分）不提供手动清空入口，由服务端决定是否清除。
 */
@Composable
private fun RatingStrip(rating: Int, onRate: (Int) -> Unit) {
    val brand = isBrandKit()
    val claude = isClaude()
    val fuji = isFuji()
    val ink = if (brand) kitInk() else ImmersiveInk
    val muted = if (brand) kitInk3() else ImmersiveInkMuted
    val hairline = if (brand) kitHairline() else ImmersiveHairline
    val gold = Color(0xFFE3A21A)
    val shape = RoundedCornerShape(if (fuji) 3.dp else 16.dp)
    val rowModifier = when {
        claude -> Modifier
            .fillMaxWidth()
            .padding(horizontal = 13.dp)
            .clip(shape)
            .background(kitCard())
            .border(1.dp, kitHairline(), shape)
        fuji -> Modifier
            .fillMaxWidth()
            .padding(horizontal = 13.dp)
            .clip(shape)
            .background(kitPaper())
            .border(1.dp, kitHairline(), shape)
        else -> Modifier
            .fillMaxWidth()
            .padding(horizontal = 13.dp)
            .clip(shape)
            .immersiveGlass(18.dp, shape)
            .border(1.dp, hairline, shape)
    }
    Row(
        rowModifier.padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.gal_rating),
            color = muted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.width(4.dp))
        for (i in 1..5) {
            val lit = i <= rating
            Box(
                Modifier
                    .clip(CircleShape)
                    .clickable { onRate(i) }
                    .padding(5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Lucide.Star,
                    contentDescription = stringResource(R.string.gallery_rate_star, i),
                    tint = if (lit) gold else muted.copy(alpha = 0.45f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Text(
            if (rating > 0) "$rating / 5" else stringResource(R.string.gal_rating_unrated),
            color = if (rating > 0) ink else muted,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** 参数细条：Apple 玻璃胶囊；Claude 白卡芯片条；Fuji 哑黑 EVF 条。 */
@Composable
private fun MetaStrip(
    meta: GenerationMeta?,
    onOpenSheet: () -> Unit,
    onCopyPrompt: () -> Unit,
) {
    val modelLabel = meta?.checkpoints?.firstOrNull()?.displayName?.takeIf { it.isNotBlank() }
        ?: meta?.checkpointName?.substringAfterLast('/')?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.viewer_meta_unknown)
    val promptSummary = meta?.prompt?.replace('\n', ' ')?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.viewer_meta_prompt)
    val loraCount = meta?.loras?.size ?: 0

    if (isClaude()) {
        val shape = RoundedCornerShape(14.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp)
                .clip(shape)
                .background(kitCard())
                .border(1.dp, kitHairline(), shape)
                .clickable(onClick = onOpenSheet)
                .padding(start = 10.dp, end = 5.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KitChip(modelLabel)
            if (loraCount > 0) {
                Spacer(Modifier.width(5.dp))
                KitChip(stringResource(R.string.viewer_meta_lora_count, loraCount))
            }
            Text(
                promptSummary,
                color = kitInk2(),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(kitSunk())
                    .clickable(onClick = onCopyPrompt),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Lucide.Copy, contentDescription = stringResource(R.string.viewer_meta_copy), tint = kitInk(), modifier = Modifier.size(13.dp))
            }
        }
        return
    }

    if (isFuji()) {
        val shape = RoundedCornerShape(10.dp)
        KitBlackPlate(
            radius = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp)
                .clip(shape)
                .clickable(onClick = onOpenSheet),
        ) {
            Row(
                Modifier.padding(start = 11.dp, end = 6.dp, top = 7.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "EVF · META / SPEC",
                        color = FujiSilver,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.16.em,
                        fontFamily = FontFamily.SansSerif,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            modelLabel,
                            color = FujiEngraving,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = kitNumeric(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 120.dp),
                        )
                        Text(
                            "LoRA × $loraCount",
                            color = FujiSilver,
                            fontSize = 10.sp,
                            fontFamily = kitNumeric(),
                            maxLines = 1,
                        )
                    }
                }
                val keyShape = RoundedCornerShape(3.dp)
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(keyShape)
                        .background(Color(0xFF232323))
                        .border(1.dp, Color(0x47BDBDB6), keyShape)
                        .clickable(onClick = onCopyPrompt),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Lucide.Copy, contentDescription = stringResource(R.string.viewer_meta_copy), tint = FujiEngraving, modifier = Modifier.size(13.dp))
                }
            }
        }
        return
    }

    val shape = RoundedCornerShape(21.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 13.dp)
            .height(42.dp)
            .clip(shape)
            .immersiveGlass(21.dp, shape)
            .border(1.dp, ImmersiveHairline, shape)
            .clickable(onClick = onOpenSheet)
            .padding(start = 11.dp, end = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StripChip(icon = Lucide.Cpu, label = modelLabel)
        StripSep()
        StripChip(icon = Lucide.Layers, label = stringResource(R.string.viewer_meta_lora_count, loraCount))
        StripSep()
        Text(
            promptSummary,
            color = ImmersiveInkMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(5.dp))
        val ring = RoundedCornerShape(50)
        Box(
            Modifier
                .size(30.dp)
                .clip(ring)
                .immersiveGlass(15.dp, ring)
                .clickable(onClick = onCopyPrompt),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Lucide.Copy,
                contentDescription = stringResource(R.string.viewer_meta_copy),
                tint = ImmersiveInk,
                modifier = Modifier.size(13.dp),
            )
        }
    }
}

@Composable
private fun StripSep() {
    Box(
        Modifier
            .padding(horizontal = 7.dp)
            .width(0.5.dp)
            .height(14.dp)
            .background(ImmersiveHairline),
    )
}

@Composable
private fun StripChip(icon: ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = ImmersiveInkMuted, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            label,
            color = ImmersiveInk,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 110.dp),
        )
    }
}

/** 完整参数面板：Apple 原版；Claude / Fuji 走 [BrandMetaSheet]。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MetaSheet(meta: GenerationMeta?, asset: RemoteAsset, onDismiss: () -> Unit) {
    if (isBrandKit()) {
        BrandMetaSheet(meta = meta, asset = asset, onDismiss = onDismiss)
        return
    }
    val ctx = LocalContext.current
    val toaster = LocalToaster.current
    val glass = LocalGlassChrome.current
    val content: @Composable () -> Unit = {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                asset.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = if (glass) ImmersiveInk else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta == null) {
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.viewer_meta_loading),
                    color = if (glass) ImmersiveInkMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            } else if (meta.isEmpty) {
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.viewer_meta_empty),
                    color = if (glass) ImmersiveInkMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
            } else {
                meta.prompt?.let { text ->
                    SectionLabel(stringResource(R.string.viewer_meta_prompt), glass)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        Text(
                            text,
                            modifier = Modifier.weight(1f),
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = if (glass) ImmersiveInk else MaterialTheme.colorScheme.onSurface,
                        )
                        IconButton(onClick = {
                            copyToClipboard(ctx, text)
                            notify(toaster, ctx, ctx.str(R.string.viewer_meta_copied))
                        }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Lucide.Copy,
                                stringResource(R.string.viewer_meta_copy),
                                tint = if (glass) ImmersiveInk else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                meta.negative?.takeIf { it.isNotBlank() }?.let { text ->
                    SectionLabel(stringResource(R.string.viewer_meta_negative), glass)
                    Text(
                        text,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        color = if (glass) ImmersiveInkMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (meta.checkpoints.isNotEmpty()) {
                    SectionLabel(stringResource(R.string.viewer_meta_checkpoint), glass)
                    meta.checkpoints.forEach { c ->
                        Text(
                            c.name,
                            fontSize = 12.sp,
                            color = if (glass) ImmersiveInk else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                if (meta.loras.isNotEmpty()) {
                    SectionLabel(stringResource(R.string.viewer_meta_loras), glass)
                    meta.loras.forEach { l ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                l.displayName,
                                modifier = Modifier.weight(1f),
                                fontSize = 12.sp,
                                color = if (glass) ImmersiveInk else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            l.weight?.let {
                                Text(
                                    String.format(java.util.Locale.US, "%.2f", it),
                                    fontSize = 11.sp,
                                    color = if (glass) ImmersiveInkMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                meta.params?.let { p ->
                    SectionLabel(stringResource(R.string.viewer_meta_params), glass)
                    val parts = buildList {
                        p.steps?.let { add(stringResource(R.string.viewer_meta_steps) + " $it") }
                        p.cfg?.let { add("CFG " + String.format(java.util.Locale.US, "%.1f", it)) }
                        p.seed?.let { add(stringResource(R.string.viewer_meta_seed) + " $it") }
                        p.sampler?.let { add(it) }
                        if (p.width != null && p.height != null) add("${p.width}×${p.height}")
                    }
                    Text(
                        parts.joinToString("  ·  "),
                        fontSize = 11.sp,
                        color = if (glass) ImmersiveInkMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
    if (glass) {
        GlassBottomSheet(onDismissRequest = onDismiss) { content() }
    } else {
        ModalBottomSheet(onDismissRequest = onDismiss) { content() }
    }
}

/**
 * Claude / Fuji 的参数弹层：
 * - Claude：宋体提示词正文 + 衬线强度 + 账本式采样参数（细线分隔的键值行）。
 * - Fuji：哑黑顶盖「SPEC SHEET」+ 等宽读数行（左刻字标签 / 右等宽值）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BrandMetaSheet(meta: GenerationMeta?, asset: RemoteAsset, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val toaster = LocalToaster.current
    val claude = isClaude()
    val copy: (String) -> Unit = { text ->
        copyToClipboard(ctx, text)
        notify(toaster, ctx, ctx.str(R.string.viewer_meta_copied))
    }
    GlassBottomSheet(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 22.dp),
        ) {
            if (!claude) {
                // Fuji：哑黑顶盖 + 滚花 + 刻字标题
                Column(Modifier.fillMaxWidth().background(kitBody())) {
                    KitKnurl()
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "SPEC SHEET",
                            color = FujiEngraving,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.16.em,
                            fontFamily = FontFamily.SansSerif,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            asset.displayName,
                            color = FujiSilver,
                            fontSize = 9.sp,
                            fontFamily = kitNumeric(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Column(Modifier.padding(horizontal = if (claude) 20.dp else 18.dp)) {
                if (claude) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.viewer_meta_params),
                        color = kitInk(),
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = kitSerif(),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        asset.displayName,
                        color = kitInk3(),
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                when {
                    meta == null -> {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            stringResource(R.string.viewer_meta_loading),
                            color = kitInk3(),
                            fontSize = 12.sp,
                        )
                    }
                    meta.isEmpty -> {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            stringResource(R.string.viewer_meta_empty),
                            color = kitInk3(),
                            fontSize = 12.sp,
                        )
                    }
                    else -> {
                        val p = meta.params
                        val seedText = p?.seed?.toString()
                        val sizeText = if (p?.width != null && p.height != null) "${p.width} × ${p.height}" else null
                        val cfgText = p?.cfg?.let { String.format(java.util.Locale.US, "%.1f", it) }

                        if (claude) {
                            // —— Claude：宋体提示词 + 账本参数 ——
                            meta.prompt?.takeIf { it.isNotBlank() }?.let { text ->
                                KitSectionLabel(stringResource(R.string.viewer_meta_prompt))
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                    Text(
                                        text,
                                        color = kitInk(),
                                        fontSize = 13.5.sp,
                                        lineHeight = 24.sp,
                                        fontFamily = kitSerif(),
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(kitSunk())
                                            .clickable { copy(text) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Lucide.Copy,
                                            contentDescription = stringResource(R.string.viewer_meta_copy),
                                            tint = kitInk(),
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                            meta.negative?.takeIf { it.isNotBlank() }?.let { text ->
                                KitSectionLabel(stringResource(R.string.viewer_meta_negative))
                                Text(
                                    text,
                                    color = kitInk2(),
                                    fontSize = 12.5.sp,
                                    lineHeight = 21.sp,
                                    fontFamily = kitSerif(),
                                )
                            }
                            if (meta.checkpoints.isNotEmpty()) {
                                KitSectionLabel(stringResource(R.string.viewer_meta_checkpoint))
                                meta.checkpoints.forEach { c ->
                                    Text(
                                        c.name,
                                        color = kitInk(),
                                        fontSize = 13.sp,
                                        fontFamily = kitSerif(),
                                    )
                                }
                            }
                            if (meta.loras.isNotEmpty()) {
                                KitSectionLabel(stringResource(R.string.viewer_meta_loras))
                                meta.loras.forEach { l ->
                                    Row(
                                        Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            l.displayName,
                                            color = kitInk(),
                                            fontSize = 12.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        l.weight?.let {
                                            Text(
                                                String.format(java.util.Locale.US, "%.2f", it),
                                                color = kitInk2(),
                                                fontSize = 14.sp,
                                                fontFamily = kitSerif(),
                                            )
                                        }
                                    }
                                }
                            }
                            val ledger = buildList {
                                p?.steps?.let { add(stringResource(R.string.viewer_meta_steps) to "$it") }
                                cfgText?.let { add("CFG" to it) }
                                p?.sampler?.let { add("采样器" to it) }
                                p?.scheduler?.let { add("调度器" to it) }
                                sizeText?.let { add("尺寸" to it) }
                                seedText?.let { add(stringResource(R.string.viewer_meta_seed) to it) }
                            }
                            if (ledger.isNotEmpty()) {
                                KitSectionLabel(stringResource(R.string.viewer_meta_params))
                                KitCard(padding = 0.dp) {
                                    ledger.forEachIndexed { i, (k, v) ->
                                        if (i > 0) {
                                            HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp), thickness = 1.dp, color = kitHairline())
                                        }
                                        Row(
                                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(k, color = kitInk3(), fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                                            Text(
                                                v,
                                                color = kitInk(),
                                                fontSize = 14.sp,
                                                fontFamily = kitSerif(),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            // —— Fuji：刻字标签 + 等宽读数 ——
                            meta.prompt?.takeIf { it.isNotBlank() }?.let { text ->
                                Spacer(Modifier.height(14.dp))
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "PROMPT",
                                        color = kitInk3(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 0.14.em,
                                        fontFamily = FontFamily.SansSerif,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Box(
                                        Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .border(1.dp, kitHairline(), RoundedCornerShape(3.dp))
                                            .clickable { copy(text) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Lucide.Copy,
                                            contentDescription = stringResource(R.string.viewer_meta_copy),
                                            tint = kitInk(),
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(text, color = kitInk(), fontSize = 12.5.sp, lineHeight = 20.sp)
                                Spacer(Modifier.height(4.dp))
                                HorizontalDivider(thickness = 1.dp, color = kitHairline())
                            }
                            meta.negative?.takeIf { it.isNotBlank() }?.let { text ->
                                Spacer(Modifier.height(12.dp))
                                SpecLabel("NEGATIVE")
                                Spacer(Modifier.height(5.dp))
                                Text(text, color = kitInk2(), fontSize = 12.sp, lineHeight = 19.sp)
                                Spacer(Modifier.height(4.dp))
                                HorizontalDivider(thickness = 1.dp, color = kitHairline())
                            }
                            if (meta.checkpoints.isNotEmpty()) {
                                meta.checkpoints.forEachIndexed { i, c ->
                                    if (i == 0) Spacer(Modifier.height(12.dp))
                                    SpecLine("BASE MODEL", c.name)
                                }
                            }
                            if (meta.loras.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                SpecLabel("LORA STACK")
                                meta.loras.forEach { l ->
                                    val w = l.weight?.let { String.format(java.util.Locale.US, "%.2f", it) }
                                    Row(
                                        Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            l.displayName,
                                            color = kitInk(),
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (w != null) {
                                            Text(w, color = kitInk2(), fontSize = 11.5.sp, fontFamily = kitNumeric())
                                        }
                                    }
                                    HorizontalDivider(thickness = 1.dp, color = kitHairline())
                                }
                            }
                            val specs = buildList {
                                p?.steps?.let { add("STEPS" to "$it") }
                                cfgText?.let { add("CFG" to it) }
                                p?.sampler?.let { add("SAMPLER" to it) }
                                p?.scheduler?.let { add("SCHEDULER" to it) }
                                sizeText?.let { add("SIZE" to it.replace(" ", "")) }
                                seedText?.let { add("SEED" to it) }
                            }
                            if (specs.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                SpecLabel("PARAMETERS")
                                Spacer(Modifier.height(4.dp))
                                specs.forEach { (k, v) -> SpecLine(k, v) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecLabel(text: String) {
    Text(
        text,
        color = kitInk3(),
        fontSize = 9.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.14.em,
        fontFamily = FontFamily.SansSerif,
    )
}

@Composable
private fun SpecLine(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = kitInk3(),
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.14.em,
            fontFamily = FontFamily.SansSerif,
            modifier = Modifier.width(92.dp),
        )
        Text(
            value,
            color = kitInk(),
            fontSize = 11.5.sp,
            fontFamily = kitNumeric(),
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
    HorizontalDivider(thickness = 1.dp, color = kitHairline())
}

@Composable
private fun SectionLabel(text: String, glass: Boolean) {
    Spacer(Modifier.height(14.dp))
    Text(
        text,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (glass) ImmersiveInkMuted else MaterialTheme.colorScheme.primary,
    )
    Spacer(Modifier.height(4.dp))
}

/** r1.4.1：版本组缩略图条。当前页高亮描边，封面带绿色「封面」角标。 */
@Composable
private fun VersionStrip(
    list: List<RemoteAsset>,
    current: Int,
    vm: AssetGalleryModel,
    onPick: (Int) -> Unit,
) {
    val fuji = isFuji()
    val claude = isClaude()
    val brand = isBrandKit()
    val ctx = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 13.dp)
            .padding(top = 6.dp, bottom = 2.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        list.forEachIndexed { i, a ->
            val active = i == current
            val shape = RoundedCornerShape(
                when {
                    fuji -> 3.dp
                    claude -> 9.dp
                    else -> 11.dp
                },
            )
            val ink = if (brand) kitInk() else ImmersiveInk
            Box(
                Modifier
                    .size(width = 60.dp, height = 78.dp)
                    .clip(shape)
                    .background(if (brand) kitCard() else Color.Transparent)
                    .border(
                        width = if (active) 2.dp else 1.dp,
                        color = if (active) ink else if (brand) kitHairline() else ImmersiveHairline,
                        shape = shape,
                    )
                    .clickable { onPick(i) },
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(ctx)
                        .data(vm.viewUrl(a, thumb = true))
                        .size(260)
                        .crossfade(100)
                        .build(),
                    contentDescription = a.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (a.isCover) {
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(FujiGreen)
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
