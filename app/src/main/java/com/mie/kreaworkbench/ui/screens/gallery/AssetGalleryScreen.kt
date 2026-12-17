@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)

package com.mie.kreaworkbench.ui.screens.gallery

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import com.mie.kreaworkbench.ui.components.glassTextFieldColors
import com.mie.kreaworkbench.ui.theme.kitAccent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Folder
import com.composables.icons.lucide.Images
import com.composables.icons.lucide.Layers2
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.RotateCcw
import com.composables.icons.lucide.SquareCheck
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.data.assets.GalleryAvailability
import com.mie.kreaworkbench.data.assets.RemoteAsset
import com.mie.kreaworkbench.ui.components.GlassAlertDialog
import com.dokar.sonner.ToasterState
import com.mie.kreaworkbench.ui.components.KitButton
import com.mie.kreaworkbench.ui.components.KitChip
import com.mie.kreaworkbench.ui.components.KitStamp
import com.mie.kreaworkbench.ui.components.GlassDanger
import com.mie.kreaworkbench.ui.components.ImmersiveHairline
import com.mie.kreaworkbench.ui.components.ImmersiveInk
import com.mie.kreaworkbench.ui.components.ImmersiveInkMuted
import com.mie.kreaworkbench.ui.components.LocalToaster
import com.mie.kreaworkbench.ui.components.immersiveGlass
import com.mie.kreaworkbench.ui.components.notify
import com.mie.kreaworkbench.ui.motion.LocalExtraBottom
import com.mie.kreaworkbench.ui.motion.pressScale
import com.mie.kreaworkbench.ui.theme.ClaudeInk
import com.mie.kreaworkbench.ui.theme.FujiGreen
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
import com.mie.kreaworkbench.ui.theme.kitPaper
import com.mie.kreaworkbench.ui.theme.kitSerif
import com.mie.kreaworkbench.ui.theme.kitSunk
import com.mie.kreaworkbench.ui.theme.pageBackground
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * 相册 tab：ComfyUI output 目录的瀑布流。
 *
 * 与「已下载」的本地相册不同，这里的每张图都在电脑上，App 只负责浏览与「移入待删除」。
 * 数据来自 Waxa-Studio 的资产接口；插件不在时给一页说明，不假装目录为空。
 *
 * r1.3.0：按日期分组（今天 / 昨天 / 具体日期）；缩略图走本地小图缓存；页头加「待删除」抽屉入口
 * （output/_trash 可浏览并逐张移回原目录）。
 */
@Composable
fun AssetGalleryScreen(
    onOpen: (List<RemoteAsset>, Int) -> Unit,
    vm: AssetGalleryModel = viewModel(),
) {
    val ctx = LocalContext.current
    val toaster = LocalToaster.current
    var confirmTrash by remember { mutableStateOf(false) }
    var showGroupDialog by remember { mutableStateOf(false) }
    val state = rememberLazyStaggeredGridState()
    val bottomInset = LocalExtraBottom.current

    LaunchedEffect(Unit) { vm.ensureLoaded() }
    BackHandler(enabled = vm.selecting || vm.trashMode) {
        if (vm.selecting) vm.clearSelection() else vm.closeTrash()
    }
    val heading = when {
        vm.trashMode -> stringResource(R.string.gallery_trash_shelf)
        vm.selection.isNotEmpty() -> stringResource(R.string.gallery_remote_selected, vm.selection.size)
        // 进了多选但还没点：显示模式名，而不是「已选 0」
        vm.selecting -> stringResource(R.string.gallery_pick_mode)
        else -> stringResource(R.string.tab_gallery)
    }

    // 滚到倒数第 6 格就开始拉下一页：瀑布流高度不一，留点余量才不会看见空白。
    val nearEnd by remember {
        derivedStateOf {
            val last = state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            last >= vm.items.size - 6
        }
    }
    LaunchedEffect(nearEnd, vm.items.size, vm.trashMode) {
        if (nearEnd && !vm.trashMode) vm.loadMore()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(if (isClassic()) pageBackground() else MaterialTheme.colorScheme.background),
    ) {
        Column(Modifier.fillMaxSize()) {
            // 页头：小字 + 大标题；右侧玻璃圆钮（待删除 / 多选 / 刷新）
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 15.dp, end = 13.dp, top = 4.dp, bottom = 10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(if (vm.trashMode) R.string.gallery_trash_subtitle else R.string.gallery_subtitle),
                        color = if (isBrandKit()) kitInk3() else ImmersiveInkMuted,
                        fontSize = if (isFuji()) 9.5.sp else 10.5.sp,
                        fontWeight = if (isBrandKit()) FontWeight.SemiBold else FontWeight.Medium,
                        letterSpacing = if (isFuji()) 0.14.em else 0.sp,
                        fontFamily = if (isFuji()) FontFamily.SansSerif else FontFamily.Default,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        heading,
                        color = if (isBrandKit()) kitInk() else ImmersiveInk,
                        fontSize = if (isClaude()) 29.sp else 26.sp,
                        fontWeight = if (isClaude()) FontWeight.Normal else FontWeight.Bold,
                        fontFamily = if (isClaude()) kitSerif() else FontFamily.Default,
                        letterSpacing = if (isClaude()) 0.005.em else (-0.5).sp,
                        lineHeight = if (isClaude()) 36.sp else 30.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    if (isFuji() && !vm.trashMode && !vm.selecting) {
                        Box(Modifier.align(Alignment.CenterVertically).padding(end = 2.dp)) {
                            KitStamp(count = vm.items.size.toString(), unit = "EXP", compact = true)
                        }
                    }
                    if (vm.selecting) {
                        GalleryCircleButton(
                            icon = Lucide.SquareCheck,
                            desc = stringResource(R.string.gallery_select_all),
                            onClick = { vm.selectAll() },
                        )
                        GalleryCircleButton(
                            icon = Lucide.X,
                            desc = stringResource(R.string.action_cancel),
                            onClick = { vm.clearSelection() },
                        )
                    } else if (vm.trashMode) {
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
                    } else {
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

            // r1.4.0：文件夹 / 评分 / 分组 / 搜索 导航条
            if (!vm.trashMode) {
                GalleryNavBar(vm = vm, toaster = toaster, ctx = ctx)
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
                    else -> LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(2),
                        state = state,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 13.dp,
                            end = 13.dp,
                            top = 2.dp,
                            bottom = bottomInset + 16.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalItemSpacing = 8.dp,
                    ) {
                        // r1.3.0：按日期分组（服务端 sort=generated&order=desc，列表已按时间倒序）
                        var lastDay: String? = null
                        vm.items.forEachIndexed { index, item ->
                            val day = dayKey(item.createdAt)
                            if (day != lastDay) {
                                item(
                                    key = "day-$day",
                                    span = StaggeredGridItemSpan.FullLine,
                                ) {
                                    DayHeader(item.createdAt)
                                }
                                lastDay = day
                            }
                            item(key = item.id) {
                                val model = vm.thumbModel(item)
                                AssetCell(
                                    asset = item,
                                    model = model,
                                    ratio = vm.ratioOf(item.id),
                                    selecting = vm.selecting,
                                    checked = vm.isSelected(item.id),
                                    onLoaded = { w, h -> vm.setRatio(item.id, w, h) },
                                    onThumb = { bmp -> vm.cacheThumb(item, bmp) },
                                    onClick = {
                                        if (vm.selecting) {
                                            vm.toggle(item.id)
                                        } else {
                                            onOpen(vm.items, index)
                                        }
                                    },
                                    onLong = { vm.toggle(item.id) },
                                )
                            }
                        }
                        if (vm.loadingMore) {
                            item(span = StaggeredGridItemSpan.FullLine) {
                                Box(Modifier.fillMaxWidth().padding(10.dp), contentAlignment = Alignment.Center) {
                                    ContainedLoadingIndicator(Modifier.size(24.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 只有真选中了才浮出工具条：空选中时按钮点了也是空操作，不如不出现
        AnimatedVisibility(
            visible = vm.selection.isNotEmpty() && !vm.trashMode,
            enter = fadeIn(tween(160)) + slideInVertically(tween(160)) { it / 2 },
            exit = fadeOut(tween(140)) + slideOutVertically(tween(140)) { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomInset + 4.dp),
        ) {
            if (isBrandKit()) {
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
                if (isClaude()) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 13.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KitButton(
                            text = stringResource(R.string.gallery_download_action),
                            icon = Lucide.Download,
                            primary = true,
                            enabled = !vm.busy,
                            modifier = Modifier.weight(1f),
                            onClick = doDownload,
                        )
                        KitButton(
                            text = stringResource(R.string.gallery_trash_action) + " · " + vm.selection.size,
                            icon = Lucide.Trash2,
                            primary = false,
                            danger = true,
                            enabled = !vm.busy,
                            modifier = Modifier.weight(1f),
                            onClick = { confirmTrash = true },
                        )
                    }
                } else {
                    // Fuji：哑黑片条工具条 + 绿色张数戳 + 绿色盒面下载键
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 13.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(kitBody())
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KitStamp(count = vm.selection.size.toString(), unit = "SEL", compact = true)
                        KitButton(
                            text = stringResource(R.string.gallery_download_action),
                            icon = Lucide.Download,
                            primary = true,
                            enabled = !vm.busy,
                            modifier = Modifier.weight(1f),
                            onClick = doDownload,
                        )
                        KitButton(
                            text = stringResource(R.string.gallery_trash_action) + " · " + vm.selection.size,
                            primary = false,
                            danger = true,
                            enabled = !vm.busy,
                            modifier = Modifier.weight(1f),
                            onClick = { confirmTrash = true },
                        )
                    }
                }
            } else {
            // 多选工具条（mockup ⑥）：左「下载到手机」玻璃胶囊，右「移入待删除 · N」玻璃胶囊 + ember
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val pill = RoundedCornerShape(22.dp)
                Row(
                    Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(pill)
                        .immersiveGlass(22.dp, pill)
                        .border(1.dp, ImmersiveHairline, pill)
                        .clickable(enabled = !vm.busy) {
                            notify(toaster, ctx, ctx.getString(R.string.gallery_downloading))
                            vm.downloadSelected { ok, fail ->
                                val msg = if (fail == 0) {
                                    ctx.getString(R.string.gallery_download_done, ok)
                                } else {
                                    ctx.getString(R.string.gallery_download_partial, ok, fail)
                                }
                                notify(toaster, ctx, msg)
                            }
                        },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.Download, contentDescription = null, tint = ImmersiveInk, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.gallery_download_action),
                        color = ImmersiveInk,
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
                        .clickable(enabled = !vm.busy) { confirmTrash = true },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.Trash2, contentDescription = null, tint = GlassDanger, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        stringResource(R.string.gallery_trash_action) + " · " + vm.selection.size,
                        color = GlassDanger,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
            // r1.4.0：评分 / 合并快捷条（三套主题共用）
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(1, 3, 5).forEach { n ->
                    NavChip(icon = Lucide.Star, desc = "$n 星", active = false) {
                        vm.rateSelected(n) { changed ->
                            notify(toaster, ctx, ctx.getString(R.string.gal_rate_set) + " $changed")
                        }
                    }
                }
                NavChip(icon = Lucide.Layers2, desc = stringResource(R.string.gal_group_create), active = false) {
                    showGroupDialog = true
                }
            }
            }
        }
    }

    if (showGroupDialog) {
        var name by remember { mutableStateOf("") }
        GlassAlertDialog(
            onDismissRequest = { showGroupDialog = false },
            title = { Text(stringResource(R.string.gal_group_create)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.gal_group_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = glassTextFieldColors(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.createGroup(name) { g ->
                        notify(toaster, ctx, ctx.getString(if (g != null) R.string.action_ok else R.string.action_cancel))
                        if (g != null) showGroupDialog = false
                    }
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showGroupDialog = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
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
                }) { Text(stringResource(R.string.gallery_trash_action), color = GlassDanger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmTrash = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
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
                start = 13.dp,
                end = 13.dp,
                top = 2.dp,
                bottom = bottomInset + 16.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalItemSpacing = 8.dp,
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

@Composable
private fun DayHeader(createdAt: Long?) {
    if (isBrandKit()) {
        val label = dayLabel(createdAt)
        if (isFuji()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, top = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label,
                    color = kitInk2(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.08.em,
                    maxLines = 1,
                )
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f).height(1.dp).background(kitHairline()))
            }
        } else {
            Text(
                label,
                color = kitInk2(),
                fontSize = 15.sp,
                fontFamily = kitSerif(),
                modifier = Modifier.padding(start = 3.dp, top = 6.dp, bottom = 2.dp),
            )
        }
        return
    }
    Text(
        dayLabel(createdAt),
        color = ImmersiveInkMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 3.dp, top = 4.dp, bottom = 1.dp),
    )
}

/** 日期分组键（本地时区的 yyyy-MM-dd；时间缺失归入 unknown）。 */
private fun dayKey(ms: Long?): String =
    if (ms == null) "unknown" else Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate().toString()

@Composable
private fun dayLabel(ms: Long?): String {
    if (ms == null) return stringResource(R.string.gallery_date_unknown)
    val zone = ZoneId.systemDefault()
    val date = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    val today = LocalDate.now(zone)
    return when (date) {
        today -> stringResource(R.string.gallery_today)
        today.minusDays(1) -> stringResource(R.string.gallery_yesterday)
        else -> date.format(
            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()),
        )
    }
}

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
    onClick: () -> Unit,
    onLong: () -> Unit,
) {
    val press = remember { MutableInteractionSource() }
    val ctx = LocalContext.current
    val fromNetwork = model is String
    Box(
        Modifier
            .fillMaxWidth()
            .pressScale(press)
            .aspectRatio(ratio)
            .clip(
                RoundedCornerShape(
                    when {
                        isFuji() -> 3.dp
                        isClaude() -> 12.dp
                        else -> 16.dp
                    },
                ),
            )
            .then(
                if (isFuji()) Modifier.border(1.dp, Color(0x1F121212), RoundedCornerShape(3.dp)) else Modifier,
            )
            .combinedClickable(
                interactionSource = press,
                indication = null,
                onClick = onClick,
                onLongClick = onLong,
            ),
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
                // r1.3.0：首次从网络拉到的图压一份本地小缩略图，下次直接读本地
                if (fromNetwork && w > 0 && h > 0) {
                    runCatching {
                        s.result.drawable?.let { d -> onThumb(d.toBitmap(w, h)) }
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        // 多选角标：Apple/Fuji 方形（Fuji 绿方章），Claude 墨色圆
        if (selecting) {
            if (isFuji()) {
                val sq = RoundedCornerShape(2.dp)
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(18.dp)
                        .clip(sq)
                        .background(if (checked) FujiGreen else kitPaper())
                        .border(1.dp, if (checked) FujiGreen else Color(0x59121212), sq),
                    contentAlignment = Alignment.Center,
                ) {
                    if (checked) {
                        Icon(Lucide.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                    }
                }
            } else if (isClaude()) {
                val ring = RoundedCornerShape(50)
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(20.dp)
                        .clip(ring)
                        .background(if (checked) ClaudeInk else Color.White)
                        .border(1.5.dp, if (checked) ClaudeInk else Color(0xFFC9C5BA), ring),
                    contentAlignment = Alignment.Center,
                ) {
                    if (checked) {
                        Icon(Lucide.Check, contentDescription = null, tint = Color(0xFAF9F5), modifier = Modifier.size(11.dp))
                    }
                }
            } else {
                val ring = RoundedCornerShape(50)
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .size(18.dp)
                        .clip(ring)
                        .background(if (checked) Color(0xFF111114) else Color(0xFF111114).copy(alpha = 0.16f))
                        .border(1.3.dp, if (checked) Color(0xFF111114) else Color.White.copy(alpha = 0.95f), ring),
                    contentAlignment = Alignment.Center,
                ) {
                    if (checked) {
                        Icon(Lucide.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(10.dp))
                    }
                }
            }
        }
    }
}

/** 待删除格：缩略图 + 底部「移回」玻璃胶囊。 */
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
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .clip(RoundedCornerShape(if (isFuji()) 3.dp else if (isClaude()) 12.dp else 16.dp))
            .then(if (isFuji()) Modifier.border(1.dp, Color(0x1F121212), RoundedCornerShape(3.dp)) else Modifier),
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
        val pill = if (isBrandKit()) RoundedCornerShape(if (isFuji()) 2.dp else 10.dp) else RoundedCornerShape(15.dp)
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(8.dp)
                .height(30.dp)
                .clip(pill)
                .background(if (isFuji()) kitPaper() else if (isClaude()) Color.White else Color.Transparent)
                .border(1.dp, if (isBrandKit()) kitHairline() else ImmersiveHairline, pill)
                .then(if (isBrandKit()) Modifier else Modifier.immersiveGlass(15.dp, pill))
                .clickable(enabled = !busy, onClick = onRestore)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Lucide.RotateCcw,
                contentDescription = null,
                tint = if (isBrandKit()) kitInk() else ImmersiveInk,
                modifier = Modifier.size(13.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                stringResource(R.string.gallery_trash_restore),
                color = if (isBrandKit()) kitInk() else ImmersiveInk,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

/** 页头玻璃圆钮（mockup ⑥：40dp 圆，17dp 图标）。 */
@Composable
private fun GalleryCircleButton(
    icon: ImageVector,
    desc: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    if (isBrandKit()) {
        val shape = if (isFuji()) RoundedCornerShape(3.dp) else RoundedCornerShape(50)
        Box(
            Modifier
                .padding(bottom = 1.dp)
                .size(36.dp)
                .clip(shape)
                .background(if (isFuji()) Color.Transparent else kitSunk())
                .then(if (isFuji()) Modifier.border(1.dp, kitHairline(), shape) else Modifier)
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                ContainedLoadingIndicator(Modifier.size(15.dp))
            } else {
                Icon(icon, contentDescription = desc, tint = kitInk().copy(alpha = if (enabled) 1f else 0.4f), modifier = Modifier.size(16.dp))
            }
        }
        return
    }
    val ring = RoundedCornerShape(50)
    Box(
        Modifier
            .padding(bottom = 1.dp)
            .size(40.dp)
            .clip(ring)
            .immersiveGlass(20.dp, ring)
            .border(1.dp, ImmersiveHairline, ring)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            ContainedLoadingIndicator(Modifier.size(16.dp))
        } else {
            Icon(icon, contentDescription = desc, tint = ImmersiveInk, modifier = Modifier.size(17.dp))
        }
    }
}

/** 插件缺失：说清装在哪、装完要重启，并给出可走的替代（已下载相册还在）。 */
@Composable
private fun PluginMissingCard() {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(if (isFuji()) 3.dp else if (isClaude()) 16.dp else 18.dp))
            .background(if (isBrandKit()) kitCard() else MaterialTheme.colorScheme.surface)
            .border(1.dp, if (isBrandKit()) kitHairline() else ImmersiveHairline, RoundedCornerShape(if (isFuji()) 3.dp else if (isClaude()) 16.dp else 18.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.Images, null, tint = ImmersiveInk, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(8.dp))
            Text(
                stringResource(R.string.gallery_remote_no_plugin_title),
                color = ImmersiveInk,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleSmall,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.gallery_remote_no_plugin_body),
            color = ImmersiveInkMuted,
            fontSize = 12.sp,
            lineHeight = 18.sp,
        )
    }
}

@Composable
private fun MessageCard(title: String, body: String, action: String, onAction: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(if (isFuji()) 3.dp else if (isClaude()) 16.dp else 18.dp))
            .background(if (isBrandKit()) kitCard() else MaterialTheme.colorScheme.surface)
            .padding(16.dp),
    ) {
        Text(title, color = ImmersiveInk, fontWeight = FontWeight.SemiBold)
        if (body.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(body, color = ImmersiveInkMuted, fontSize = 12.sp, lineHeight = 18.sp, maxLines = 6, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = onAction, colors = ButtonDefaults.textButtonColors(contentColor = ImmersiveInk)) {
            Text(action)
        }
    }
}

/**
 * r1.4.0：相册导航条——文件夹面包屑 + 评分筛选 + 分组 + 搜索。
 * 放在页头与网格之间；只在非待删除页显示。
 */
@Composable
private fun GalleryNavBar(vm: AssetGalleryModel, toaster: ToasterState?, ctx: android.content.Context) {
    var showGroups by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }
    var groupNameDraft by remember { mutableStateOf("") }

    Column(Modifier.fillMaxWidth().padding(horizontal = 13.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // 面包屑：有路径/分组时点一下回根
            val crumb = when {
                vm.activeGroup != null -> vm.activeGroup!!.name
                vm.folderPath.isNotBlank() -> vm.folderPath
                else -> stringResource(R.string.gal_root)
            }
            Text(
                crumb,
                color = if (isBrandKit()) kitInk() else ImmersiveInk,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .clickable {
                        when {
                            vm.activeGroup != null -> vm.closeGroup()
                            vm.folderPath.isNotBlank() -> vm.goUp()
                        }
                    },
            )
            NavChip(icon = Lucide.Folder, desc = stringResource(R.string.gal_folders), active = vm.folderPath.isNotBlank()) {
                if (vm.folders.folders.isEmpty()) {
                    notify(toaster, ctx, ctx.getString(R.string.gal_root))
                } else {
                    vm.openFolder(vm.folders.folders.first().path)
                }
            }
            NavChip(
                icon = Lucide.Star,
                desc = when (vm.ratingFilter) {
                    0 -> stringResource(R.string.gal_rating_all)
                    -1 -> stringResource(R.string.gal_rating_unrated)
                    else -> stringResource(R.string.gal_rating_min, vm.ratingFilter)
                },
                active = vm.ratingFilter != 0,
            ) {
                vm.applyRatingFilter(when (vm.ratingFilter) { 0 -> 5; 5 -> 4; 4 -> 3; 3 -> 2; 2 -> 1; 1 -> -1; else -> 0 })
            }
            NavChip(icon = Lucide.Layers2, desc = stringResource(R.string.gal_groups), active = vm.activeGroup != null) {
                showGroups = true
            }
            NavChip(icon = Lucide.Search, desc = stringResource(R.string.gal_search), active = showSearch || vm.searchQuery.isNotBlank()) {
                showSearch = !showSearch
            }
        }
        // 文件夹快捷格：点进下一级
        if (vm.folders.folders.isNotEmpty() && vm.activeGroup == null) {
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                vm.folders.folders.forEach { f ->
                    val shape = RoundedCornerShape(if (isFuji()) 2.dp else 10.dp)
                    Row(
                        Modifier
                            .clip(shape)
                            .background(if (isBrandKit()) kitSunk() else ImmersiveInk.copy(alpha = 0.06f))
                            .border(1.dp, if (isBrandKit()) kitHairline() else ImmersiveInk.copy(alpha = 0.15f), shape)
                            .clickable { vm.openFolder(f.path) }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(f.name, color = if (isBrandKit()) kitInk() else ImmersiveInk, fontSize = 11.sp, maxLines = 1)
                        Text("${f.files}", color = if (isBrandKit()) kitInk3() else ImmersiveInkMuted, fontSize = 9.sp)
                    }
                }
            }
        }
        if (showSearch) {
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.gal_search), fontSize = 11.sp) },
                    modifier = Modifier.weight(1f),
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
                    colors = glassTextFieldColors(),
                )
                TextButton(onClick = {
                    vm.setSearch(searchText)
                    vm.submitSearch()
                    showSearch = false
                }) { Text(stringResource(R.string.action_ok)) }
            }
        }
    }

    if (showGroups) {
        GlassAlertDialog(
            onDismissRequest = { showGroups = false },
            title = { Text(stringResource(R.string.gal_groups)) },
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.gal_group_hint), fontSize = 11.sp,
                        color = if (isBrandKit()) kitInk3() else ImmersiveInkMuted)
                    Spacer(Modifier.height(8.dp))
                    vm.groups.forEach { g ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    vm.openGroup(g)
                                    showGroups = false
                                }
                                .padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(g.name, fontSize = 13.sp, color = ImmersiveInk, modifier = Modifier.weight(1f))
                            TextButton(onClick = { vm.deleteGroup(g.id) { ok ->
                                notify(toaster, ctx, ctx.getString(if (ok) R.string.action_ok else R.string.action_cancel))
                            } }) { Text(stringResource(R.string.gal_group_delete), fontSize = 10.sp) }
                        }
                    }
                    if (vm.selection.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = groupNameDraft,
                            onValueChange = { groupNameDraft = it },
                            singleLine = true,
                            placeholder = { Text(stringResource(R.string.gal_group_name), fontSize = 11.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = glassTextFieldColors(),
                        )
                        TextButton(onClick = {
                            vm.createGroup(groupNameDraft) { g ->
                                notify(toaster, ctx, ctx.getString(if (g != null) R.string.action_ok else R.string.action_cancel))
                                if (g != null) { groupNameDraft = ""; showGroups = false }
                            }
                        }) { Text(stringResource(R.string.gal_group_create)) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGroups = false }) { Text(stringResource(R.string.action_done)) }
            },
        )
    }
}

@Composable
private fun NavChip(icon: ImageVector, desc: String, active: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(if (isFuji()) 2.dp else 50.dp)
    Box(
        Modifier
            .clip(shape)
            .background(
                if (active) (if (isBrandKit()) kitAccent() else ImmersiveInk.copy(alpha = 0.15f))
                else (if (isBrandKit()) kitSunk() else ImmersiveInk.copy(alpha = 0.06f))
            )
            .border(1.dp, if (isBrandKit()) kitHairline() else ImmersiveInk.copy(alpha = 0.15f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = desc,
            tint = if (isBrandKit()) kitInk() else ImmersiveInk,
            modifier = Modifier.size(15.dp),
        )
    }
}
