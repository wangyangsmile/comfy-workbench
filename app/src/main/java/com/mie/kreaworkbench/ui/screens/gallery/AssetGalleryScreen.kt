@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)

package com.mie.kreaworkbench.ui.screens.gallery

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Images
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.SquareCheck
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.data.assets.GalleryAvailability
import com.mie.kreaworkbench.data.assets.RemoteAsset
import com.mie.kreaworkbench.ui.components.GlassAlertDialog
import com.mie.kreaworkbench.ui.components.GlassDanger
import com.mie.kreaworkbench.ui.components.ImmersiveGlassFallback
import com.mie.kreaworkbench.ui.components.ImmersiveHairline
import com.mie.kreaworkbench.ui.components.ImmersiveInk
import com.mie.kreaworkbench.ui.components.ImmersiveInkMuted
import com.mie.kreaworkbench.ui.components.LocalOverPhoto
import com.mie.kreaworkbench.ui.components.LocalToaster
import com.mie.kreaworkbench.ui.components.ScreenHeader
import com.mie.kreaworkbench.ui.components.notify
import com.mie.kreaworkbench.ui.motion.pressScale
import com.mie.kreaworkbench.ui.motion.LocalExtraBottom
import com.mie.kreaworkbench.ui.theme.isClassic
import com.mie.kreaworkbench.ui.theme.pageBackground

/**
 * 相册 tab：ComfyUI output 目录的瀑布流。
 *
 * 与「已下载」的本地相册不同，这里的每张图都在电脑上，App 只负责浏览与「移入待删除」。
 * 数据来自 Waxa-Studio 的资产接口；插件不在时给一页说明，不假装目录为空。
 */
@Composable
fun AssetGalleryScreen(
    onOpen: (List<RemoteAsset>, Int) -> Unit,
    onOpenDownloaded: () -> Unit,
    vm: AssetGalleryModel = viewModel(),
) {
    val ctx = LocalContext.current
    val toaster = LocalToaster.current
    var confirmTrash by remember { mutableStateOf(false) }
    val state = rememberLazyStaggeredGridState()
    val bottomInset = LocalExtraBottom.current

    LaunchedEffect(Unit) { vm.ensureLoaded() }
    BackHandler(enabled = vm.selecting) { vm.clearSelection() }

    // 滚到倒数第 6 格就开始拉下一页：瀑布流高度不一，留点余量才不会看见空白。
    val nearEnd by remember {
        derivedStateOf {
            val last = state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            last >= vm.items.size - 6
        }
    }
    LaunchedEffect(nearEnd, vm.items.size) {
        if (nearEnd) vm.loadMore()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(if (isClassic()) pageBackground() else MaterialTheme.colorScheme.background),
    ) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(
                title = when {
                    vm.selection.isNotEmpty() ->
                        stringResource(R.string.gallery_remote_selected, vm.selection.size)
                    // 进了多选但还没点：显示模式名，而不是「已选 0」
                    vm.selecting -> stringResource(R.string.gallery_pick_mode)
                    else -> stringResource(R.string.tab_gallery)
                },
                ink = ImmersiveInk,
                actions = {
                    if (vm.selecting) {
                        IconButton(onClick = { vm.selectAll() }) {
                            Icon(
                                Lucide.SquareCheck,
                                stringResource(R.string.gallery_select_all),
                                tint = ImmersiveInk,
                            )
                        }
                        IconButton(onClick = { vm.clearSelection() }) {
                            Icon(Lucide.X, stringResource(R.string.action_cancel), tint = ImmersiveInk)
                        }
                    } else {
                        IconButton(onClick = onOpenDownloaded) {
                            Icon(
                                Lucide.Download,
                                stringResource(R.string.gallery_downloaded),
                                tint = ImmersiveInk,
                            )
                        }
                        if (vm.items.isNotEmpty()) {
                            IconButton(onClick = { vm.startPicking() }) {
                                Icon(
                                    Lucide.SquareCheck,
                                    stringResource(R.string.gallery_pick_mode),
                                    tint = ImmersiveInk,
                                )
                            }
                        }
                        IconButton(onClick = { vm.refresh() }, enabled = !vm.loading) {
                            if (vm.loading) {
                                ContainedLoadingIndicator(Modifier.size(22.dp))
                            } else {
                                Icon(
                                    Lucide.RefreshCw,
                                    stringResource(R.string.action_refresh),
                                    tint = ImmersiveInk,
                                )
                            }
                        }
                    }
                },
            )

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
                        start = 10.dp,
                        end = 10.dp,
                        top = 2.dp,
                        bottom = bottomInset + 16.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalItemSpacing = 6.dp,
                ) {
                    itemsIndexed(vm.items, key = { _, item -> item.id }) { index, item ->
                        AssetCell(
                            asset = item,
                            vmViewUrl = vm.viewUrl(item, thumb = true),
                            ratio = vm.ratioOf(item.id),
                            selecting = vm.selecting,
                            checked = vm.isSelected(item.id),
                            onLoaded = { w, h -> vm.setRatio(item.id, w, h) },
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
                    if (vm.loadingMore) {
                        item(span = androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan.FullLine) {
                            Box(Modifier.fillMaxWidth().padding(10.dp), contentAlignment = Alignment.Center) {
                                ContainedLoadingIndicator(Modifier.size(24.dp))
                            }
                        }
                    }
                }
            }
        }

        // 只有真选中了才浮出工具条：空选中时按钮点了也是空操作，不如不出现
        AnimatedVisibility(
            visible = vm.selection.isNotEmpty(),
            enter = fadeIn(tween(160)) + slideInVertically(tween(160)) { it / 2 },
            exit = fadeOut(tween(140)) + slideOutVertically(tween(140)) { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = bottomInset + 4.dp),
        ) {
            HorizontalFloatingToolbar(
                expanded = true,
                colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                    toolbarContainerColor = ImmersiveGlassFallback,
                    toolbarContentColor = ImmersiveInk,
                ),
            ) {
                TextButton(
                    onClick = {
                        if (!vm.busy) {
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
                    },
                    enabled = !vm.busy,
                    colors = ButtonDefaults.textButtonColors(contentColor = ImmersiveInk),
                ) {
                    Icon(Lucide.Download, null, modifier = Modifier.padding(end = 4.dp), tint = ImmersiveInk)
                    Text(stringResource(R.string.gallery_download_action))
                }
                TextButton(
                    onClick = { confirmTrash = true },
                    enabled = !vm.busy,
                    colors = ButtonDefaults.textButtonColors(contentColor = ImmersiveInk),
                ) {
                    Icon(Lucide.Trash2, null, modifier = Modifier.padding(end = 4.dp), tint = ImmersiveInk)
                    Text(stringResource(R.string.gallery_trash_action))
                }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AssetCell(
    asset: RemoteAsset,
    vmViewUrl: String,
    ratio: Float,
    selecting: Boolean,
    checked: Boolean,
    onLoaded: (Int, Int) -> Unit,
    onClick: () -> Unit,
    onLong: () -> Unit,
) {
    val press = remember { MutableInteractionSource() }
    val ctx = LocalContext.current
    CompositionLocalProvider(LocalOverPhoto provides true) {
        Box(
            Modifier
                .fillMaxWidth()
                .pressScale(press)
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(14.dp))
                .combinedClickable(
                    interactionSource = press,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLong,
                ),
        ) {
            AsyncImage(
                model = ImageRequest.Builder(ctx)
                    .data(vmViewUrl)
                    // 缩略图按格子宽度解码，避免把 2K 原图整张塞进内存
                    .size(540)
                    .crossfade(120)
                    .build(),
                contentDescription = asset.displayName,
                contentScale = ContentScale.Crop,
                onSuccess = { s ->
                    val size = s.painter.intrinsicSize
                    onLoaded(size.width.toInt(), size.height.toInt())
                },
                modifier = Modifier.fillMaxSize(),
            )
            if (checked) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.32f)),
                )
            }
            if (selecting) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = { onClick() },
                    colors = CheckboxDefaults.colors(
                        checkedColor = ImmersiveInk,
                        checkmarkColor = Color.Black,
                        uncheckedColor = ImmersiveInk,
                    ),
                    modifier = Modifier.align(Alignment.TopEnd),
                )
            }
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
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, ImmersiveHairline, RoundedCornerShape(18.dp))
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
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surface)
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
