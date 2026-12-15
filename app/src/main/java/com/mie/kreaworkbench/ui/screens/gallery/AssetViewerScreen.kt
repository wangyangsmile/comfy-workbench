package com.mie.kreaworkbench.ui.screens.gallery

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.Cpu
import com.composables.icons.lucide.Layers
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.MessageSquareText
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Trash2
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.data.assets.GenerationMeta
import com.mie.kreaworkbench.data.assets.RemoteAsset
import com.mie.kreaworkbench.ui.components.GlassAlertDialog
import com.mie.kreaworkbench.ui.components.GlassBottomSheet
import com.mie.kreaworkbench.ui.components.GlassDanger
import com.mie.kreaworkbench.ui.components.ImmersiveGlassFallback
import com.mie.kreaworkbench.ui.components.ImmersiveHairline
import com.mie.kreaworkbench.ui.components.ImmersiveInk
import com.mie.kreaworkbench.ui.components.ImmersiveInkMuted
import com.mie.kreaworkbench.ui.components.LocalGlassChrome
import com.mie.kreaworkbench.ui.components.LocalOverPhoto
import com.mie.kreaworkbench.ui.components.LocalToaster
import com.mie.kreaworkbench.ui.components.immersiveGlass
import com.mie.kreaworkbench.ui.components.notify
import com.mie.kreaworkbench.ui.theme.Jade
import com.mie.kreaworkbench.ui.theme.LocalIsDark
import com.mie.kreaworkbench.ui.theme.isClassic
import com.mie.kreaworkbench.ui.theme.pageBackground
import com.mie.kreaworkbench.ui.locale.str
import kotlinx.coroutines.launch

/**
 * 大图页：左右滑动翻页 + 缩放 + 生成参数 + 删除（移入待删除）。
 *
 * 参数不占地方：底部只留一条「基座 / LoRA n / 提示词」的玻璃细条，点开才是完整面板，
 * 提示词在细条上就有独立复制按钮（一键复制，不用先进面板）。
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
    var confirmDelete by remember { mutableStateOf(false) }

    val current = list.getOrNull(pager.currentPage)
    val meta = current?.let { vm.metaOf(it.id) }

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

    // r1.2.1（mockup ⑦）：整页 air 底（深色主题走暗底），不再用黑底 + OverPhoto 白字体系。
    val dark = LocalIsDark.current
    val pageBg = if (isClassic()) pageBackground() else MaterialTheme.colorScheme.background
    val stageBrush = if (dark) {
        Brush.linearGradient(listOf(Color(0xFF1B1D22), Color(0xFF14161A)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFE9EEF4), Color(0xFFD3DEE8), Color(0xFFE0E8E3)))
    }
    Box(Modifier.fillMaxSize().background(pageBg)) {
        Column(Modifier.fillMaxSize()) {
            // 顶栏：返回玻璃圆钮 + 居中页码；独立一行不压图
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
                    Row(
                        Modifier.weight(1f),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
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
                    Spacer(Modifier.size(40.dp))
                }
            }

            // 图片 stage 卡：圆角 22、四周留白；左右滑翻页 / 双指缩放
            val stageShape = RoundedCornerShape(22.dp)
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp)
                    .padding(top = 6.dp, bottom = 10.dp)
                    .clip(stageShape)
                    .background(stageBrush)
                    .border(1.dp, ImmersiveHairline, stageShape),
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

            // 参数条 + 底部操作（左「下载到手机」Jade 绿底白字 / 右「移入待删除」玻璃底 ember）
            AnimatedVisibility(
                visible = chrome && !zoomed,
                enter = fadeIn(tween(160)) + slideInVertically(tween(200)) { it / 3 },
                exit = fadeOut(tween(140)) + slideOutVertically(tween(160)) { it / 3 },
            ) {
                Column(Modifier.fillMaxWidth()) {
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
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(start = 13.dp, end = 13.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val pill = RoundedCornerShape(22.dp)
                        // 左：下载到手机 —— 标准绿底白字（Jade）
                        Row(
                            Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(pill)
                                .background(if (vm.busy) Jade.copy(alpha = 0.55f) else Jade)
                                .clickable(enabled = !vm.busy) {
                                    val target = current ?: return@clickable
                                    if (!vm.busy) {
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
                                },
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
                        // 右：移入待删除 —— 玻璃胶囊 + ember 文字/图标
                        Row(
                            Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(pill)
                                .immersiveGlass(22.dp, pill)
                                .border(1.dp, ImmersiveHairline, pill)
                                .clickable(enabled = !vm.busy) { confirmDelete = true },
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

    if (showMeta && current != null) {
        MetaSheet(meta = meta, asset = current, onDismiss = { showMeta = false })
    }

    if (confirmDelete && current != null) {
        val id = current.id
        GlassAlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.viewer_delete_title)) },
            text = { Text(stringResource(R.string.gallery_trash_body, 1)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    vm.moveOneToTrash(id) { ok ->
                        if (ok) {
                            notify(toaster, ctx, ctx.str(R.string.gallery_trashed, 1))
                            val rest = list.filterNot { it.id == id }
                            list = rest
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
                }) { Text(stringResource(R.string.gallery_trash_action), color = GlassDanger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

/** 参数细条（mockup ⑦）：玻璃胶囊 42dp 高 —— 基座 / LoRA × n / 提示词摘要 + 独立复制圆钮；整条可点开完整参数面板。 */
@Composable
private fun MetaStrip(
    meta: GenerationMeta?,
    onOpenSheet: () -> Unit,
    onCopyPrompt: () -> Unit,
) {
    val shape = RoundedCornerShape(21.dp)
    val modelLabel = meta?.checkpointName?.substringAfterLast('/')?.substringBeforeLast('.')
        ?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.viewer_meta_unknown)
    val promptSummary = meta?.prompt?.replace('\n', ' ')?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.viewer_meta_prompt)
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
        StripChip(icon = Lucide.Layers, label = stringResource(R.string.viewer_meta_lora_count, meta?.loras?.size ?: 0))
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

/** 完整参数面板：提示词 / 负向 / 基座 / LoRA / 采样参数。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MetaSheet(meta: GenerationMeta?, asset: RemoteAsset, onDismiss: () -> Unit) {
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

private fun copyToClipboard(ctx: Context, text: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("prompt", text))
}
