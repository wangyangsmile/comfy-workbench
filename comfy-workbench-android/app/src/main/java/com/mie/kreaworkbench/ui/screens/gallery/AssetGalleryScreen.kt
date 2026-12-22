@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)

package com.mie.kreaworkbench.ui.screens.gallery

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.ChevronUp
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Images
import com.composables.icons.lucide.Layers2
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.RotateCcw
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.SquareCheck
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.data.assets.GalleryAvailability
import com.mie.kreaworkbench.data.assets.RemoteAsset
import com.mie.kreaworkbench.ui.components.AppTab
import com.mie.kreaworkbench.ui.components.GlassAlertDialog
import com.mie.kreaworkbench.ui.components.LocalToaster
import com.mie.kreaworkbench.ui.components.notify
import com.mie.kreaworkbench.ui.motion.LocalExtraBottom
import com.mie.kreaworkbench.ui.motion.pressScale
import com.mie.kreaworkbench.ui.nav.NavModel
import com.mie.kreaworkbench.ui.theme.SystemBarAppearance
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * 相册 tab：ComfyUI output 目录的图片（只认 output 图片，视频不进相册）。
 *
 * 改版（与 PC 相册 demo 同一样式）：浅色 Apple 风暖纸底 + 白卡，墨绿/暖陶点缀、不用蓝色；
 * 顶部统计条（总张数 / 各模型数 / 已评分 / 平均分，可展开评分分布）；
 * 分组切换按日期（created_at UTC → Asia/Shanghai）/ 按模型（文件名识别）/ 按评分（5 星 → 未评分）；
 * 文件名搜索 + 最新/评分排序；卡片带模型徽标与可点星级（沿用 /houtai/assets/rating）。
 *
 * 既有功能不回退：版本组封面与合并、多选下载、移入待删除（只挪 output/_trash）、
 * 待删除抽屉移回、缩略图本地缓存。分组/搜索/统计的纯逻辑在 [GalleryGrouping.kt]。
 */
@Composable
fun AssetGalleryScreen(
    onOpen: (List<RemoteAsset>, Int) -> Unit,
    vm: AssetGalleryModel = viewModel(),
    nav: NavModel = viewModel(),
) {
    val ctx = LocalContext.current
    val toaster = LocalToaster.current
    var confirmTrash by remember { mutableStateOf(false) }
    val state = rememberLazyStaggeredGridState()
    val bottomInset = LocalExtraBottom.current

    var groupMode by rememberSaveable { mutableStateOf(GalleryGroupMode.DATE) }
    var sort by rememberSaveable { mutableStateOf(GallerySort.NEWEST) }
    var query by rememberSaveable { mutableStateOf("") }
    var statsExpanded by rememberSaveable { mutableStateOf(false) }
    // 被折叠的分组键（date-… / model-… / rating-…，带模式前缀互不串扰）
    var collapsedSections by rememberSaveable { mutableStateOf(arrayListOf<String>()) }

    // 相册固定浅色底：状态栏/导航栏图标也要深色，深色模式下才看得见
    SystemBarAppearance(dark = false)
    LaunchedEffect(Unit) { vm.ensureLoaded() }
    BackHandler(enabled = vm.selecting || vm.trashMode) {
        if (vm.selecting) vm.clearSelection() else vm.closeTrash()
    }
    val heading = when {
        vm.trashMode -> stringResource(R.string.gallery_trash_shelf)
        vm.selection.isNotEmpty() -> stringResource(R.string.gallery_remote_selected, vm.selection.size)
        vm.selecting -> stringResource(R.string.gallery_pick_mode)
        else -> stringResource(R.string.tab_gallery)
    }

    val stats = remember(vm.items) { galleryStats(vm.items) }
    val filtered = remember(vm.items, query) { filterGalleryAssets(vm.items, query) }
    val sections = remember(filtered, groupMode, sort) {
        groupGalleryAssets(filtered, groupMode, sort)
    }
    // 大图页的翻页序列与当前分组/排序一致（折叠的组也算在内，点开哪张就从哪张翻）
    val flatItems = remember(sections) { sections.flatMap { it.items } }

    // 滚到倒数第 6 格就开始拉下一页（仅当一次拉全被上限截断时才有下一页）
    val visibleCount = remember(sections, collapsedSections) {
        sections.sumOf { if (it.key in collapsedSections) 0 else it.items.size }
    }
    val gridCount = visibleCount + sections.size
    val nearEnd by remember(gridCount) {
        derivedStateOf {
            val last = state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            last >= gridCount - 6
        }
    }
    LaunchedEffect(nearEnd, vm.items.size, vm.trashMode, collapsedSections.size) {
        if (nearEnd && !vm.trashMode) vm.loadMore()
    }

    val rateAsset: (RemoteAsset, Int) -> Unit = { asset, stars ->
        // 点当前分值 = 清除评分（接口 rating=0）；其余直接打分
        val target = if (stars == asset.rating) 0 else stars
        vm.rate(asset, target) { updated ->
            if (updated != null) {
                notify(
                    toaster,
                    ctx,
                    if (updated.rating > 0) {
                        ctx.getString(R.string.gallery_rated, updated.rating)
                    } else {
                        ctx.getString(R.string.gal_rating_unrated)
                    },
                )
            } else {
                notify(toaster, ctx, ctx.getString(R.string.gallery_rate_failed))
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(GalleryPalette.Paper),
    ) {
        Column(Modifier.fillMaxSize()) {
            // 页头：小字 + 大标题；右侧白底圆钮（返回 / 待删除 / 多选 / 刷新）
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 14.dp, top = 6.dp, bottom = 8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(
                            if (vm.trashMode) R.string.gallery_trash_subtitle else R.string.gallery_subtitle,
                        ),
                        color = GalleryPalette.Ink3,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        heading,
                        color = GalleryPalette.Ink,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                        lineHeight = 31.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    when {
                        vm.selecting -> {
                            GalleryCircleButton(
                                icon = Lucide.SquareCheck,
                                desc = stringResource(R.string.gallery_select_all),
                                onClick = { vm.selectIds(filtered.map { it.id }) },
                            )
                            GalleryCircleButton(
                                icon = Lucide.X,
                                desc = stringResource(R.string.action_cancel),
                                onClick = { vm.clearSelection() },
                            )
                        }
                        vm.trashMode -> {
                            GalleryCircleButton(
                                icon = Lucide.RefreshCw,
                                desc = stringResource(R.string.action_refresh),
                                loading = vm.trashLoading,
                                enabled = !vm.trashLoading,
                                onClick = { vm.refreshTrash() },
                            )
                            GalleryCircleButton(
                                icon = Lucide.X,
                                desc = stringResource(R.string.action_back),
                                onClick = { vm.closeTrash() },
                            )
                        }
                        else -> {
                            GalleryCircleButton(
                                icon = Lucide.ArrowLeft,
                                desc = stringResource(R.string.action_back),
                                onClick = { nav.tab = AppTab.T2I },
                            )
                            if (vm.availability == GalleryAvailability.READY) {
                                GalleryCircleButton(
                                    icon = Lucide.Trash2,
                                    desc = stringResource(R.string.gallery_trash_browse),
                                    onClick = { vm.openTrash() },
                                )
                            }
                            if (vm.items.isNotEmpty()) {
                                GalleryCircleButton(
                                    icon = Lucide.SquareCheck,
                                    desc = stringResource(R.string.gallery_pick_mode),
                                    onClick = { vm.startPicking() },
                                )
                            }
                            GalleryCircleButton(
                                icon = Lucide.RefreshCw,
                                desc = stringResource(R.string.action_refresh),
                                loading = vm.loading,
                                enabled = !vm.loading,
                                onClick = { vm.refresh() },
                            )
                        }
                    }
                }
            }

            if (vm.trashMode) {
                TrashPane(vm = vm)
            } else {
                when {
                    vm.availability == GalleryAvailability.NO_PLUGIN -> PluginMissingCard()
                    vm.availability == GalleryAvailability.FAILED && vm.items.isEmpty() -> MessageCard(
                        title = stringResource(R.string.gallery_remote_load_failed),
                        body = vm.error.orEmpty(),
                        action = stringResource(R.string.gallery_remote_retry),
                        onAction = { vm.refresh() },
                    )
                    vm.loading && vm.items.isEmpty() -> Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) { ContainedLoadingIndicator(Modifier.size(36.dp)) }
                    vm.items.isEmpty() -> MessageCard(
                        title = stringResource(R.string.gallery_remote_empty),
                        body = stringResource(R.string.gallery_remote_empty_body),
                        action = stringResource(R.string.action_refresh),
                        onAction = { vm.refresh() },
                    )
                    else -> {
                        // 统计条 + 搜索/排序 + 分组分段
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            GalleryStatsCard(
                                stats = stats,
                                expanded = statsExpanded,
                                onToggle = { statsExpanded = !statsExpanded },
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                GallerySearchField(
                                    query = query,
                                    onQuery = { query = it },
                                    modifier = Modifier.weight(1f),
                                )
                                GallerySortToggle(sort = sort, onSort = { sort = it })
                            }
                            GalleryGroupSegment(mode = groupMode, onMode = { groupMode = it })
                        }
                        Spacer(Modifier.height(6.dp))
                        if (filtered.isEmpty()) {
                            MessageCard(
                                title = stringResource(R.string.gallery_search_no_result, query.trim()),
                                body = stringResource(R.string.gallery_search_no_result_body),
                                action = stringResource(R.string.gallery_search_clear),
                                onAction = { query = "" },
                            )
                        } else {
                            LazyVerticalStaggeredGrid(
                                columns = StaggeredGridCells.Fixed(2),
                                state = state,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    start = 14.dp,
                                    end = 14.dp,
                                    top = 2.dp,
                                    bottom = bottomInset + 16.dp,
                                ),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalItemSpacing = 10.dp,
                            ) {
                                sections.forEach { section ->
                                    val collapsed = section.key in collapsedSections
                                    item(
                                        key = "section-${section.key}",
                                        span = StaggeredGridItemSpan.FullLine,
                                    ) {
                                        GallerySectionHeader(
                                            section = section,
                                            collapsed = collapsed,
                                            onToggle = {
                                                collapsedSections =
                                                    ArrayList<String>(collapsedSections).apply {
                                                        if (collapsed) remove(section.key) else add(section.key)
                                                    }
                                            },
                                        )
                                    }
                                    if (!collapsed) {
                                        itemsIndexed(
                                            section.items,
                                            key = { _, item -> item.id },
                                        ) { _, item ->
                                            AssetCell(
                                                asset = item,
                                                model = vm.thumbModel(item),
                                                ratio = vm.ratioOf(item.id),
                                                selecting = vm.selecting,
                                                checked = vm.isSelected(item.id),
                                                onLoaded = { w, h -> vm.setRatio(item.id, w, h) },
                                                onThumb = { bmp -> vm.cacheThumb(item, bmp) },
                                                onRate = { stars -> rateAsset(item, stars) },
                                                onClick = {
                                                    if (vm.selecting) {
                                                        vm.toggle(item.id)
                                                    } else if (item.groupId.isNotBlank() && item.groupCount > 1) {
                                                        // 版本组封面：只把这组几张交给大图页
                                                        vm.openGroupMembers(item) { members, start ->
                                                            onOpen(members, start)
                                                        }
                                                    } else {
                                                        val index = flatItems.indexOfFirst { it.id == item.id }
                                                        onOpen(flatItems, index.coerceAtLeast(0))
                                                    }
                                                },
                                                onLong = { vm.toggle(item.id) },
                                            )
                                        }
                                    }
                                }
                                if (vm.loadingMore) {
                                    item(span = StaggeredGridItemSpan.FullLine) {
                                        Box(
                                            Modifier.fillMaxWidth().padding(10.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
ContainedLoadingIndicator(Modifier.size(24.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 多选工具条：合并版本（暖陶）/ 下载到手机（墨绿）/ 移入待删除（白底陶红）
        AnimatedVisibility(
            visible = vm.selection.isNotEmpty() && !vm.trashMode,
            enter = fadeIn(tween(160)) + slideInVertically(tween(160)) { it / 2 },
            exit = fadeOut(tween(140)) + slideOutVertically(tween(140)) { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomInset),
        ) {
            val mergeNeedTwo = stringResource(R.string.gal_merge_need_two)
            val doMerge: () -> Unit = {
                if (vm.selection.size < 2) {
                    notify(toaster, ctx, mergeNeedTwo)
                } else {
                    vm.mergeSelection { ok ->
                        notify(
                            toaster,
                            ctx,
                            ctx.getString(
                                if (ok) R.string.gal_versions_merged else R.string.gal_versions_merge_failed,
                            ),
                        )
                    }
                }
            }
            val doDownload: () -> Unit = {
                notify(toaster, ctx, ctx.getString(R.string.gallery_downloading))
                vm.downloadSelected { ok, fail ->
                    val msg = if (fail == 0) {
                        ctx.getString(R.string.gallery_download_done, ok)
                    } else {
                        ctx.getString(R.string.gallery_download_partial, ok, fail)
                    }
                    notify(toaster, ctx, msg)
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MultiSelectPill(
                    icon = Lucide.Layers2,
                    text = stringResource(R.string.gal_group_create),
                    bg = GalleryPalette.Terracotta,
                    fg = Color.White,
                    border = GalleryPalette.Terracotta,
                    enabled = !vm.busy,
                    modifier = Modifier.weight(1f),
                    onClick = doMerge,
                )
                MultiSelectPill(
                    icon = Lucide.Download,
                    text = stringResource(R.string.gallery_download_action),
                    bg = GalleryPalette.DeepGreen,
                    fg = Color.White,
                    border = GalleryPalette.DeepGreen,
                    enabled = !vm.busy,
                    modifier = Modifier.weight(1f),
                    onClick = doDownload,
                )
                MultiSelectPill(
                    icon = Lucide.Trash2,
                    text = stringResource(R.string.gallery_trash_action) + " · " + vm.selection.size,
                    bg = GalleryPalette.Card,
                    fg = GalleryPalette.Danger,
                    border = GalleryPalette.Danger,
                    enabled = !vm.busy,
                    modifier = Modifier.weight(1f),
                    onClick = { confirmTrash = true },
                )
            }
        }
    }

    if (confirmTrash) {
        GlassAlertDialog(
            onDismissRequest = { confirmTrash = false },
            title = { Text(stringResource(R.string.gallery_trash_title)) },
            text = { Text(stringResource(R.string.gallery_trash_body, vm.selection.size)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmTrash = false
                    vm.moveSelectedToTrash { msg -> notify(toaster, ctx, msg) }
                }) { Text(stringResource(R.string.gallery_trash_action), color = GalleryPalette.Danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmTrash = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

/**
 * 顶部统计条：总张数 / 已评分 / 平均分 + 模型分布条（墨绿 Moss、暖陶 Krea2、
 * 鼠尾草 Qwen2.1、暖灰其他）；点开再看评分分布（5 星 → 未评分）。
 * 数据是整个相册（本地已拉全），不受搜索过滤影响。
 */
@Composable
private fun GalleryStatsCard(stats: GalleryStats, expanded: Boolean, onToggle: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GalleryPalette.Card)
            .border(1.dp, GalleryPalette.Hairline, shape)
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GalleryStatNumber(
                value = stats.total.toString(),
                label = stringResource(R.string.gallery_stat_total),
                color = GalleryPalette.Ink,
                modifier = Modifier.weight(1f),
            )
            GalleryStatNumber(
                value = stats.rated.toString(),
                label = stringResource(R.string.gallery_stat_rated),
                color = GalleryPalette.DeepGreen,
                modifier = Modifier.weight(1f),
            )
            GalleryStatNumber(
                value = stats.averageRating?.let { formatParamNumber(it) } ?: "—",
                label = stringResource(R.string.gallery_stat_average),
                color = GalleryPalette.Terracotta,
                modifier = Modifier.weight(1f),
            )
            val toggleDesc = stringResource(
                if (expanded) R.string.gallery_stat_collapse else R.string.gallery_stat_expand,
            )
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(GalleryPalette.Sunk)
                    .clickable(onClickLabel = toggleDesc, onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (expanded) Lucide.ChevronUp else Lucide.ChevronDown,
                    contentDescription = toggleDesc,
                    tint = GalleryPalette.Ink2,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        // 模型分布条：按张数占比分段
        Row(
            Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
                .background(GalleryPalette.Sunk),
        ) {
            GalleryModelKind.entries.forEach { kind ->
                val count = stats.countOf(kind)
                if (count > 0 && stats.total > 0) {
                    Box(
                        Modifier
                            .weight(count.toFloat())
                            .height(7.dp)
                            .background(galleryModelColors(kind).first),
                    )
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GalleryModelKind.entries.forEach { kind ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(galleryModelColors(kind).first),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        modelLabel(kind) + " " + stats.countOf(kind),
                        color = GalleryPalette.Ink2,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
        AnimatedVisibility(visible = expanded) {
            Column {
                Spacer(Modifier.height(11.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(GalleryPalette.Hairline))
                Spacer(Modifier.height(9.dp))
                Text(
                    stringResource(R.string.gallery_stat_rating_dist),
                    color = GalleryPalette.Ink3,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                val maxCount = (stats.byRating.values.maxOrNull() ?: 0).coerceAtLeast(1)
                (5 downTo 0).forEach { stars ->
                    val count = stats.byRating[stars] ?: 0
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (stars > 0) {
                                stringResource(R.string.gallery_rating_stars, stars)
                            } else {
                                stringResource(R.string.gal_rating_unrated)
                            },
                            color = GalleryPalette.Ink2,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(52.dp),
                            maxLines = 1,
                        )
                        Box(
                            Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(GalleryPalette.Sunk),
                        ) {
                            if (count > 0) {
                                Box(
                                    Modifier
                                        .fillMaxWidth(count.toFloat() / maxCount.toFloat())
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (stars > 0) GalleryPalette.Star else GalleryPalette.WarmGray,
                                        ),
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            count.toString(),
                            color = GalleryPalette.Ink,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryStatNumber(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            value,
            color = color,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.4).sp,
            maxLines = 1,
        )
        Text(
            label,
            color = GalleryPalette.Ink3,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun modelLabel(kind: GalleryModelKind): String =
    if (kind == GalleryModelKind.OTHER) stringResource(R.string.gallery_model_other) else kind.label

/** 文件名搜索框：沉底胶囊 + 放大镜 + 清除钮（不用 Material 文本框，避免蓝色焦点环）。 */
@Composable
private fun GallerySearchField(query: String, onQuery: (String) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .height(38.dp)
            .clip(shape)
            .background(GalleryPalette.Sunk)
            .padding(start = 12.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Lucide.Search,
            contentDescription = null,
            tint = GalleryPalette.Ink3,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(7.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    stringResource(R.string.gallery_search_hint),
                    color = GalleryPalette.Ink3,
                    fontSize = 13.sp,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = TextStyle(color = GalleryPalette.Ink, fontSize = 13.sp),
                cursorBrush = SolidColor(GalleryPalette.DeepGreen),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Box(
                Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .clickable(
                        onClickLabel = stringResource(R.string.gallery_search_clear),
                        onClick = { onQuery("") },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Lucide.X,
                    contentDescription = stringResource(R.string.gallery_search_clear),
                    tint = GalleryPalette.Ink2,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

/** 排序切换：最新 / 评分 两档小分段。 */
@Composable
private fun GallerySortToggle(sort: GallerySort, onSort: (GallerySort) -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .height(38.dp)
            .clip(shape)
            .background(GalleryPalette.Sunk)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GallerySegmentItem(
            label = stringResource(R.string.gallery_sort_newest),
            selected = sort == GallerySort.NEWEST,
            onClick = { onSort(GallerySort.NEWEST) },
        )
        GallerySegmentItem(
            label = stringResource(R.string.gallery_sort_rating),
            selected = sort == GallerySort.RATING,
            onClick = { onSort(GallerySort.RATING) },
        )
    }
}

/** 分组切换：按日期 / 按模型 / 按评分 三档分段（选中墨绿胶囊白字）。 */
@Composable
private fun GalleryGroupSegment(mode: GalleryGroupMode, onMode: (GalleryGroupMode) -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(shape)
            .background(GalleryPalette.Sunk)
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GallerySegmentItem(
            label = stringResource(R.string.gallery_group_date),
            selected = mode == GalleryGroupMode.DATE,
            modifier = Modifier.weight(1f),
            onClick = { onMode(GalleryGroupMode.DATE) },
        )
        GallerySegmentItem(
            label = stringResource(R.string.gallery_group_model),
            selected = mode == GalleryGroupMode.MODEL,
            modifier = Modifier.weight(1f),
            onClick = { onMode(GalleryGroupMode.MODEL) },
        )
        GallerySegmentItem(
            label = stringResource(R.string.gallery_group_rating),
            selected = mode == GalleryGroupMode.RATING,
            modifier = Modifier.weight(1f),
            onClick = { onMode(GalleryGroupMode.RATING) },
        )
    }
}

@Composable
private fun GallerySegmentItem(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .height(32.dp)
            .clip(shape)
            .background(if (selected) GalleryPalette.DeepGreen else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) Color.White else GalleryPalette.Ink2,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/** 分组标题行：日期（上海时区）/ 模型（带色点）/ 评分 + 张数 + 折叠箭头。 */
@Composable
private fun GallerySectionHeader(section: GallerySection, collapsed: Boolean, onToggle: () -> Unit) {
    val toggleDesc = stringResource(
        if (collapsed) R.string.gallery_section_expand else R.string.gallery_section_collapse,
    )
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 3.dp, end = 2.dp, top = 8.dp, bottom = 1.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClickLabel = toggleDesc, onClick = onToggle)
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val model = section.model
        val rating = section.rating
        when {
            model != null -> {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(galleryModelColors(model).first),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    modelLabel(model),
                    color = GalleryPalette.Ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
            rating != null -> {
                if (rating > 0) {
                    Icon(
                        Lucide.Star,
                        contentDescription = null,
                        tint = GalleryPalette.Star,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    if (rating > 0) {
                        stringResource(R.string.gallery_rating_stars, rating)
                    } else {
                        stringResource(R.string.gal_rating_unrated)
                    },
                    color = GalleryPalette.Ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
            else -> Text(
                sectionDateLabel(section),
                color = GalleryPalette.Ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(R.string.gallery_day_count, section.items.size),
            color = GalleryPalette.Ink3,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        Icon(
            if (collapsed) Lucide.ChevronRight else Lucide.ChevronDown,
            contentDescription = toggleDesc,
            tint = GalleryPalette.Ink3,
            modifier = Modifier.size(16.dp),
        )
    }
}

/** 日期组标题：今天 / 昨天（上海时区）/ 具体日期；时间缺失为「更早」。 */
@Composable
private fun sectionDateLabel(section: GallerySection): String {
    val date: LocalDate = section.date ?: return stringResource(R.string.gallery_date_unknown)
    val today = galleryToday()
    return when (date) {
        today -> stringResource(R.string.gallery_today)
        today.minusDays(1) -> stringResource(R.string.gallery_yesterday)
        else -> date.format(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()),
        )
    }
}

/**
 * 相册卡片：白卡 + 图片 + 底栏（模型徽标 + 星级评分 + 文件名）。
 * 星星可直接点（沿用服务端评分接口）；多选态下星星不响应，避免和选中手势打架。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AssetCell(
    asset: RemoteAsset,
    model: Any,
    ratio: Float,
    selecting: Boolean,
    checked: Boolean,
    onLoaded: (Int, Int) -> Unit,
    onThumb: (Bitmap) -> Unit,
    onRate: (Int) -> Unit,
    onClick: () -> Unit,
    onLong: () -> Unit,
) {
    val press = remember { MutableInteractionSource() }
    val ctx = LocalContext.current
    val fromNetwork = model is String
    val cardShape = RoundedCornerShape(18.dp)
    val kind = remember(asset.filename) { detectGalleryModel(asset.filename) }
    val (kindFg, kindBg) = galleryModelColors(kind)
    Column(
        Modifier
            .fillMaxWidth()
            .pressScale(press)
            .clip(cardShape)
            .background(GalleryPalette.Card)
            .border(1.dp, GalleryPalette.Hairline, cardShape)
            .combinedClickable(
                interactionSource = press,
                indication = null,
                onClick = onClick,
                onLongClick = onLong,
            ),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
                .background(GalleryPalette.Sunk),
        ) {
            AsyncImage(
                model = ImageRequest.Builder(ctx)
                    .data(model)
                    // 缩略图按格子宽度解码，避免把 2K 原图整张塞进内存
                    .size(540)
                    .crossfade(120)
                    .allowHardware(false)
                    .build(),
                contentDescription = asset.displayName,
                contentScale = ContentScale.Crop,
                onSuccess = { s ->
                    val size = s.painter.intrinsicSize
                    val w = size.width.toInt()
                    val h = size.height.toInt()
                    onLoaded(w, h)
                    // 首次从网络拉到的图压一份本地小缩略图，下次直接读本地
                    if (fromNetwork && w > 0 && h > 0) {
                        runCatching {
                            s.result.drawable?.let { d -> onThumb(d.toBitmap(w, h)) }
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            // 版本组封面标注
            if (asset.groupCount > 1) {
                Row(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(GalleryPalette.DeepGreen)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Lucide.Layers2,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.gal_versions_badge, asset.groupCount),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
            // 多选角标：墨绿圆 + 白勾
            if (selecting) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(
                            if (checked) GalleryPalette.DeepGreen else Color.White.copy(alpha = 0.85f),
                        )
                        .border(
                            1.3.dp,
                            if (checked) GalleryPalette.DeepGreen else GalleryPalette.Hairline,
                            CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (checked) {
                        Icon(
                            Lucide.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(11.dp),
                        )
                    }
                }
            }
        }
        // 底栏：模型徽标 + 星级
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 9.dp, end = 7.dp, top = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(kindBg)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text(
                    modelLabel(kind),
                    color = kindFg,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.weight(1f))
            for (i in 1..5) {
                val lit = i <= asset.rating
                Box(
                    Modifier
                        .clip(CircleShape)
                        .then(
                            if (selecting) {
                                Modifier
                            } else {
                                Modifier.clickable(
                                    onClickLabel = stringResource(R.string.gallery_rate_star, i),
                                    onClick = { onRate(i) },
                                )
                            },
                        )
                        .padding(1.5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Lucide.Star,
                        contentDescription = stringResource(R.string.gallery_rate_star, i),
                        tint = if (lit) GalleryPalette.Star else GalleryPalette.Ink3.copy(alpha = 0.45f),
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
        Text(
            asset.filename,
            color = GalleryPalette.Ink2,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 9.dp, end = 9.dp, top = 3.dp, bottom = 8.dp),
        )
    }
}

/** 待删除抽屉：列 output/_trash，逐张可移回（优先回原目录）。 */
@Composable
private fun TrashPane(vm: AssetGalleryModel) {
    val ctx = LocalContext.current
    val toaster = LocalToaster.current
    val bottomInset = LocalExtraBottom.current
    val state = rememberLazyStaggeredGridState()
    when {
        vm.trashLoading && vm.trashItems.isEmpty() -> Box(
            Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) { ContainedLoadingIndicator(Modifier.size(36.dp)) }
        vm.trashError != null && vm.trashItems.isEmpty() -> MessageCard(
            title = stringResource(R.string.gallery_remote_load_failed),
            body = vm.trashError.orEmpty(),
            action = stringResource(R.string.gallery_remote_retry),
            onAction = { vm.refreshTrash() },
        )
        vm.trashItems.isEmpty() -> MessageCard(
            title = stringResource(R.string.gallery_trash_empty),
            body = stringResource(R.string.gallery_trash_empty_body),
            action = stringResource(R.string.action_refresh),
            onAction = { vm.refreshTrash() },
        )
        else -> LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(2),
            state = state,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = 2.dp,
                bottom = bottomInset + 16.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalItemSpacing = 10.dp,
        ) {
            itemsIndexed(vm.trashItems, key = { _, item -> item.id }) { _, item ->
                TrashCell(
                    asset = item,
                    model = vm.thumbModel(item),
                    ratio = vm.ratioOf(item.id),
                    busy = vm.busy,
                    onLoaded = { w, h -> vm.setRatio(item.id, w, h) },
                    onThumb = { bmp -> vm.cacheThumb(item, bmp) },
                    onRestore = {
                        vm.restoreFromTrash(item) { ok ->
                            val msg = if (ok) {
                                ctx.getString(R.string.gallery_trash_restored, 1)
                            } else {
                                ctx.getString(R.string.gallery_trash_restore_failed)
                            }
                            notify(toaster, ctx, msg)
                        }
                    },
                )
            }
        }
    }
}

/** 待删除卡：缩略图 + 文件名 + 「移回」墨绿胶囊。 */
@Composable
private fun TrashCell(
    asset: RemoteAsset,
    model: Any,
    ratio: Float,
    busy: Boolean,
    onLoaded: (Int, Int) -> Unit,
    onThumb: (Bitmap) -> Unit,
    onRestore: () -> Unit,
) {
    val ctx = LocalContext.current
    val fromNetwork = model is String
    val cardShape = RoundedCornerShape(18.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(GalleryPalette.Card)
            .border(1.dp, GalleryPalette.Hairline, cardShape),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
                .background(GalleryPalette.Sunk),
        ) {
            AsyncImage(
                model = ImageRequest.Builder(ctx)
                    .data(model)
                    .size(540)
                    .crossfade(120)
                    .allowHardware(false)
                    .build(),
                contentDescription = asset.displayName,
                contentScale = ContentScale.Crop,
                onSuccess = { s ->
                    val size = s.painter.intrinsicSize
                    val w = size.width.toInt()
                    val h = size.height.toInt()
                    onLoaded(w, h)
                    if (fromNetwork && w > 0 && h > 0) {
                        runCatching {
                            s.result.drawable?.let { d -> onThumb(d.toBitmap(w, h)) }
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        Text(
            asset.filename,
            color = GalleryPalette.Ink2,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 9.dp, end = 9.dp, top = 7.dp),
        )
        Row(
            Modifier
                .padding(start = 9.dp, end = 9.dp, top = 6.dp, bottom = 9.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(50))
                .background(if (busy) GalleryPalette.DeepGreen.copy(alpha = 0.5f) else GalleryPalette.DeepGreen)
                .clickable(enabled = !busy, onClick = onRestore)
                .padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Lucide.RotateCcw,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                stringResource(R.string.gallery_trash_restore),
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

/** 页头白底圆钮。 */
@Composable
private fun GalleryCircleButton(
    icon: ImageVector,
    desc: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    Box(
        Modifier
            .padding(bottom = 1.dp)
            .size(38.dp)
            .clip(CircleShape)
            .background(GalleryPalette.Card)
            .border(1.dp, GalleryPalette.Hairline, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            ContainedLoadingIndicator(Modifier.size(15.dp))
        } else {
            Icon(
                icon,
                contentDescription = desc,
                tint = GalleryPalette.Ink.copy(alpha = if (enabled) 1f else 0.4f),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** 插件缺失：说清装在哪、装完要重启。 */
@Composable
private fun PluginMissingCard() {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .clip(shape)
            .background(GalleryPalette.Card)
            .border(1.dp, GalleryPalette.Hairline, shape)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.Images, null, tint = GalleryPalette.DeepGreen, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(8.dp))
            Text(
                stringResource(R.string.gallery_remote_no_plugin_title),
                color = GalleryPalette.Ink,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.gallery_remote_no_plugin_body),
            color = GalleryPalette.Ink2,
            fontSize = 12.sp,
            lineHeight = 18.sp,
        )
    }
}

@Composable
private fun MessageCard(title: String, body: String, action: String, onAction: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .clip(shape)
            .background(GalleryPalette.Card)
            .border(1.dp, GalleryPalette.Hairline, shape)
            .padding(16.dp),
    ) {
        Text(title, color = GalleryPalette.Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        if (body.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                body,
                color = GalleryPalette.Ink2,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = onAction,
            colors = ButtonDefaults.textButtonColors(contentColor = GalleryPalette.DeepGreen),
        ) {
            Text(action, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** 多选工具条胶囊：三枚等宽并排。 */
@Composable
private fun MultiSelectPill(
    icon: ImageVector,
    text: String,
    bg: Color,
    fg: Color,
    border: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val pill = RoundedCornerShape(50)
    val alpha = if (enabled) 1f else 0.45f
    Row(
        modifier
            .height(46.dp)
            .clip(pill)
            .background(bg.copy(alpha = alpha), pill)
            .border(1.dp, border.copy(alpha = alpha), pill)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = fg.copy(alpha = alpha), modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text,
            color = fg.copy(alpha = alpha),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
