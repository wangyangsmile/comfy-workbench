package com.mie.kreaworkbench.ui.screens.lora

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.composables.icons.lucide.ArrowUpDown
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.Folder
import com.composables.icons.lucide.FolderOpen
import com.composables.icons.lucide.Library
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.ScanSearch
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import com.mie.kreaworkbench.KreaApp
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.data.api.baseUrl
import com.mie.kreaworkbench.data.loras.LmDetail
import com.mie.kreaworkbench.data.loras.LmFolder
import com.mie.kreaworkbench.data.loras.LmItem
import com.mie.kreaworkbench.data.workflows.loraManagerName
import com.mie.kreaworkbench.ui.components.CompactTextField
import com.mie.kreaworkbench.ui.components.GlassAlertDialog
import com.mie.kreaworkbench.ui.components.GlassBottomSheet
import com.mie.kreaworkbench.ui.components.GlassCard
import com.mie.kreaworkbench.ui.components.ImmersiveHairline
import com.mie.kreaworkbench.ui.components.ImmersiveInk
import com.mie.kreaworkbench.ui.components.ImmersiveInkMuted
import com.mie.kreaworkbench.ui.components.KitButton
import com.mie.kreaworkbench.ui.components.LocalGlassChrome
import com.mie.kreaworkbench.ui.components.LocalGlassFields
import com.mie.kreaworkbench.ui.components.LocalToaster
import com.mie.kreaworkbench.ui.components.ScreenHeader
import com.mie.kreaworkbench.ui.components.notify
import com.mie.kreaworkbench.ui.screens.custom.CustomModel
import com.mie.kreaworkbench.ui.screens.settings.SettingsPageVeil
import com.mie.kreaworkbench.ui.theme.LocalIsDark
import com.mie.kreaworkbench.ui.theme.isBrandKit
import com.mie.kreaworkbench.ui.theme.isClassic
import com.mie.kreaworkbench.ui.theme.isClaude
import com.mie.kreaworkbench.ui.theme.kitCard
import com.mie.kreaworkbench.ui.theme.kitCardShape
import com.mie.kreaworkbench.ui.theme.kitHairline
import com.mie.kreaworkbench.ui.theme.kitInk
import com.mie.kreaworkbench.ui.theme.kitInk2
import com.mie.kreaworkbench.ui.theme.kitSerif

/**
 * v2.2.0：LoRA 库页（LoRA Manager 插件的数据）。
 * 列表（缩略图 / 名称 / 基础模型 / 大小 / 收藏 / 使用次数）+ 排序 + 搜索 + 文件夹树 + 详情 + 管理操作，
 * 并可直接把 LoRA 加进 / 移出当前工作流的 LoRA 栈。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoraLibraryScreen(
    onBack: () -> Unit,
    vm: LoraLibraryModel = viewModel(),
    customVm: CustomModel = viewModel(),
) {
    val context = LocalContext.current
    val toaster = LocalToaster.current
    val clipboard = LocalClipboardManager.current
    val appCtx = context.applicationContext as KreaApp
    var baseUrl by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        vm.start()
        baseUrl = appCtx.container.settings.baseUrl().trimEnd('/')
        if (customVm.hasEditableLoraStack() && customVm.loraFiles.isEmpty()) customVm.refreshLoraFiles()
    }
    LaunchedEffect(vm.notice) {
        val n = vm.notice ?: return@LaunchedEffect
        val msg = when {
            !n.text.isNullOrBlank() -> n.text
            n.resId != null -> if (n.arg != null) context.getString(n.resId, n.arg) else context.getString(n.resId)
            else -> ""
        }
        if (msg.isNotBlank()) notify(toaster, context, msg)
        vm.clearNotice()
    }

    val ink = if (isBrandKit()) kitInk() else ImmersiveInk
    val muted = if (isBrandKit()) kitInk2() else ImmersiveInkMuted
    val hairline = if (isBrandKit()) kitHairline() else ImmersiveHairline
    val folderRows = remember(vm.tree) { flattenFolders(vm.tree) }

    var folderTreeOpen by remember { mutableStateOf(false) }
    var detailItem by remember { mutableStateOf<LmItem?>(null) }
    var renameTarget by remember { mutableStateOf<LmItem?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var moveTarget by remember { mutableStateOf<LmItem?>(null) }
    var newFolderOpen by remember { mutableStateOf(false) }
    var newFolderInput by remember { mutableStateOf("") }
    var deleteFolderTarget by remember { mutableStateOf<String?>(null) }

    fun copyText(text: String) {
        clipboard.setText(AnnotatedString(text))
        notify(toaster, context, context.getString(R.string.lora_lib_copied))
    }

    fun addToStack(item: LmItem) {
        if (!customVm.hasEditableLoraStack()) {
            notify(toaster, context, context.getString(R.string.lora_lib_no_stack))
            return
        }
        val rawName = customVm.loraFiles.firstOrNull { loraManagerName(it).equals(item.stackName, ignoreCase = true) }
            ?: if (item.folder.isBlank()) item.fileName else item.folder.replace('/', '\\') + "\\" + item.fileName
        val added = customVm.addLoraToStacks(item.stackName, rawName)
        notify(
            toaster,
            context,
            if (added > 0) context.getString(R.string.lora_lib_added, added) else context.getString(R.string.lora_lib_already),
        )
    }

    fun removeFromStack(item: LmItem) {
        val removed = customVm.removeLoraFromStacks(item.stackName)
        notify(
            toaster,
            context,
            if (removed > 0) context.getString(R.string.lora_lib_removed, removed) else context.getString(R.string.lora_lib_already),
        )
    }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(SettingsPageVeil()))
        CompositionLocalProvider(
            LocalGlassChrome provides !isClassic(),
            LocalGlassFields provides !isClassic(),
        ) {
            Column(Modifier.fillMaxSize().navigationBarsPadding()) {
                ScreenHeader(
                    title = stringResource(R.string.lora_lib_title),
                    ink = ink,
                    onBack = onBack,
                    actions = {
                        Row {
                            IconButton(onClick = { vm.scanLibrary() }, enabled = !vm.scanning) {
                                Icon(
                                    Lucide.ScanSearch,
                                    stringResource(R.string.lora_lib_scan),
                                    tint = ink,
                                )
                            }
                            IconButton(onClick = { vm.refresh() }) {
                                Icon(Lucide.RefreshCw, stringResource(R.string.lora_lib_refresh), tint = ink)
                            }
                        }
                    },
                )
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CompactTextField(
                        value = vm.search,
                        onValueChange = { vm.onSearchChange(it) },
                        modifier = Modifier.weight(1f),
                        placeholder = stringResource(R.string.lora_lib_search_hint),
                    )
                    Pill(
                        text = stringResource(if (vm.usageAsc) R.string.lora_lib_sort_asc else R.string.lora_lib_sort_desc),
                        icon = Lucide.ArrowUpDown,
                        tint = ink,
                        hairline = hairline,
                        onClick = { vm.toggleUsageSort() },
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Pill(
                            text = stringResource(R.string.lora_lib_root),
                            icon = Lucide.FolderOpen,
                            selected = vm.folder.isBlank(),
                            tint = ink,
                            hairline = hairline,
                            onClick = { vm.openFolder("") },
                        )
                        val parts = vm.folder.split('/').filter { it.isNotBlank() }
                        var acc = ""
                        for (seg in parts) {
                            acc = if (acc.isEmpty()) seg else "$acc/$seg"
                            Icon(Lucide.ChevronRight, null, tint = muted, modifier = Modifier.size(14.dp))
                            Pill(
                                text = seg,
                                selected = acc == vm.folder,
                                tint = ink,
                                hairline = hairline,
                                onClick = { vm.openFolder(acc) },
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.lora_lib_total, vm.total),
                        color = muted,
                        fontSize = 12.sp,
                    )
                    IconButton(onClick = { folderTreeOpen = true }) {
                        Icon(Lucide.Folder, stringResource(R.string.lora_lib_folders), tint = ink)
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    val err = vm.error
                    when {
                        vm.loading && vm.items.isEmpty() -> CenterHint(stringResource(R.string.lora_lib_loading), muted)
                        err != null && vm.items.isEmpty() -> LoraErrorBlock(
                            message = err,
                            ink = ink,
                            muted = muted,
                            onRetry = { vm.refresh() },
                        )
                        vm.items.isEmpty() -> CenterHint(
                            if (vm.search.isNotBlank()) stringResource(R.string.lora_lib_empty_search) else stringResource(R.string.lora_lib_empty),
                            muted,
                        )
                        else -> LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(vm.items, key = { it.filePath }) { item ->
                                val inStack = customVm.stackHasLora(item.stackName)
                                LoraCard(
                                    item = item,
                                    baseUrl = baseUrl,
                                    inStack = inStack,
                                    hasStack = customVm.hasEditableLoraStack(),
                                    onOpen = {
                                        detailItem = item
                                        vm.openDetail(item)
                                    },
                                    onToggleStack = {
                                        if (inStack) removeFromStack(item) else addToStack(item)
                                    },
                                )
                            }
                            if (vm.page < vm.totalPages) {
                                item(key = "more", span = { GridItemSpan(maxLineSpan) }) {
                                    Box(
                                        Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        KitButton(
                                            text = stringResource(R.string.lora_lib_load_more, vm.page, vm.totalPages),
                                            primary = false,
                                            enabled = !vm.loadingMore,
                                            bgColor = Color.White,
                                            fgColor = Color.Black,
                                            borderColor = Color(0xFFD0D0D0),
                                            onClick = { vm.loadMore() },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (folderTreeOpen) {
            GlassBottomSheet(onDismissRequest = { folderTreeOpen = false }) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(horizontal = 13.dp).padding(bottom = 18.dp),
                ) {
                    SheetTitleRow(
                        title = stringResource(R.string.lora_lib_folders),
                        ink = ink,
                        onClose = { folderTreeOpen = false },
                    ) {
                        TextButton(
                            onClick = {
                                folderTreeOpen = false
                                newFolderInput = if (vm.folder.isBlank()) "" else vm.folder + "/"
                                newFolderOpen = true
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = Color.Black),
                        ) { Text(stringResource(R.string.lora_lib_new_folder)) }
                    }
                    if (vm.roots.isNotEmpty()) {
                        Text(
                            vm.roots.first(),
                            color = muted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    if (vm.treeLoading && folderRows.isEmpty()) {
                        CenterHint(stringResource(R.string.lora_lib_loading), muted)
                    }
                    folderRows.forEach { (node, depth) ->
                        FolderRow(
                            node = node,
                            depth = depth,
                            current = node.relativePath == vm.folder,
                            ink = ink,
                            muted = muted,
                            onClick = {
                                vm.openFolder(node.relativePath)
                                folderTreeOpen = false
                            },
                            onDelete = if (depth > 0) ({ deleteFolderTarget = node.relativePath }) else null,
                        )
                    }
                }
            }
        }

        val moveItem = moveTarget
        if (moveItem != null) {
            GlassBottomSheet(onDismissRequest = { moveTarget = null }) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(horizontal = 13.dp).padding(bottom = 18.dp),
                ) {
                    SheetTitleRow(
                        title = stringResource(R.string.lora_lib_move),
                        ink = ink,
                        onClose = { moveTarget = null },
                    )
                    Text(
                        stringResource(R.string.lora_lib_move_hint),
                        color = muted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    folderRows.forEach { (node, depth) ->
                        FolderRow(
                            node = node,
                            depth = depth,
                            current = node.relativePath.equals(moveItem.folder, ignoreCase = true),
                            ink = ink,
                            muted = muted,
                            onClick = {
                                vm.moveTo(moveItem, node.relativePath)
                                detailItem = null
                                moveTarget = null
                            },
                            onDelete = null,
                        )
                    }
                }
            }
        }

        val openedItem = detailItem
        if (openedItem != null) {
            GlassBottomSheet(onDismissRequest = {
                detailItem = null
                vm.closeDetail()
            }) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(horizontal = 13.dp).padding(bottom = 18.dp),
                ) {
                    SheetTitleRow(
                        title = stringResource(R.string.lora_lib_detail),
                        ink = ink,
                        onClose = {
                            detailItem = null
                            vm.closeDetail()
                        },
                    )
                    val d = vm.detail
                    when {
                        vm.detailLoading && d == null -> CenterHint(stringResource(R.string.lora_lib_loading), muted)
                        vm.detailError != null && d == null -> Column(
                            Modifier.fillMaxWidth().padding(vertical = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(vm.detailError ?: "", color = ink, fontSize = 14.sp)
                            Spacer(Modifier.height(10.dp))
                            KitButton(
                                text = stringResource(R.string.action_retry_download),
                                primary = false,
                                bgColor = Color.White,
                                fgColor = Color.Black,
                                borderColor = Color(0xFFD0D0D0),
                                onClick = { vm.openDetail(openedItem) },
                            )
                        }
                        d != null -> DetailBody(
                            detail = d,
                            baseUrl = baseUrl,
                            ink = ink,
                            muted = muted,
                            inStack = customVm.stackHasLora(d.item.stackName),
                            hasStack = customVm.hasEditableLoraStack(),
                            onAdd = { addToStack(d.item) },
                            onRemove = { removeFromStack(d.item) },
                            onFavorite = { vm.toggleFavorite(d.item) },
                            onRename = {
                                renameTarget = d.item
                                renameInput = d.item.modelName
                            },
                            onMove = { moveTarget = d.item },
                            onCopy = { copyText(it) },
                        )
                    }
                }
            }
        }
    }

    val renameItem = renameTarget
    if (renameItem != null) {
        GlassAlertDialog(
            onDismissRequest = {
                renameTarget = null
                renameInput = ""
            },
            title = { Text(stringResource(R.string.lora_lib_rename)) },
            text = {
                Column {
                    Text(stringResource(R.string.lora_lib_rename_hint), color = muted, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    CompactTextField(
                        value = renameInput,
                        onValueChange = { renameInput = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (renameInput.isNotBlank()) {
                            vm.rename(renameItem, renameInput)
                            detailItem = null
                        }
                        renameTarget = null
                        renameInput = ""
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Black),
                ) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        renameTarget = null
                        renameInput = ""
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Black),
                ) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    if (newFolderOpen) {
        GlassAlertDialog(
            onDismissRequest = {
                newFolderOpen = false
                newFolderInput = ""
            },
            title = { Text(stringResource(R.string.lora_lib_new_folder)) },
            text = {
                Column {
                    Text(stringResource(R.string.lora_lib_folder_hint), color = muted, fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    CompactTextField(
                        value = newFolderInput,
                        onValueChange = { newFolderInput = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newFolderInput.isNotBlank()) vm.createFolder(newFolderInput)
                        newFolderOpen = false
                        newFolderInput = ""
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Black),
                ) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        newFolderOpen = false
                        newFolderInput = ""
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Black),
                ) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    val folderToDelete = deleteFolderTarget
    if (folderToDelete != null) {
        GlassAlertDialog(
            onDismissRequest = { deleteFolderTarget = null },
            title = { Text(stringResource(R.string.lora_lib_delete_folder)) },
            text = { Text(stringResource(R.string.lora_lib_delete_folder_confirm, folderToDelete)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.deleteFolder(folderToDelete)
                        deleteFolderTarget = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Black),
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteFolderTarget = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Black),
                ) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun Pill(
    text: String,
    tint: Color,
    hairline: Color,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    selected: Boolean = false,
) {
    val bg = when {
        isBrandKit() -> kitCard()
        isClassic() -> MaterialTheme.colorScheme.surfaceBright
        LocalIsDark.current -> Color(0x33000000)
        else -> Color.White.copy(alpha = 0.92f)
    }
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, if (selected) tint else hairline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Text(text, color = tint, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun InfoChip(text: String, tint: Color, hairline: Color) {
    val bg = when {
        isBrandKit() -> kitCard()
        isClassic() -> MaterialTheme.colorScheme.surfaceBright
        LocalIsDark.current -> Color(0x33000000)
        else -> Color.White.copy(alpha = 0.92f)
    }
    val shape = RoundedCornerShape(50)
    Text(
        text,
        color = tint,
        fontSize = 11.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, hairline, shape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
private fun CenterHint(text: String, muted: Color, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
        Text(text, color = muted, fontSize = 14.sp)
    }
}

@Composable
private fun LoraErrorBlock(message: String, ink: Color, muted: Color, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Lucide.CircleAlert, null, tint = muted, modifier = Modifier.size(36.dp))
        Spacer(Modifier.height(10.dp))
        Text(message, color = ink, fontSize = 14.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.lora_lib_error_hint),
            color = muted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        KitButton(
            text = stringResource(R.string.action_retry_download),
            primary = false,
            bgColor = Color.White,
            fgColor = Color.Black,
            borderColor = Color(0xFFD0D0D0),
            onClick = onRetry,
        )
    }
}

@Composable
private fun LoraCard(
    item: LmItem,
    baseUrl: String,
    inStack: Boolean,
    hasStack: Boolean,
    onOpen: () -> Unit,
    onToggleStack: () -> Unit,
) {
    val ink = if (isBrandKit()) kitInk() else ImmersiveInk
    val muted = if (isBrandKit()) kitInk2() else ImmersiveInkMuted
    val context = LocalContext.current
    val shape = if (isBrandKit()) kitCardShape() else MaterialTheme.shapes.large
    Box(Modifier.fillMaxWidth().clip(shape).clickable(onClick = onOpen)) {
        GlassCard(modifier = Modifier.fillMaxWidth(), padding = 8.dp) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp))
                    .background(Color(0x14000000)),
            ) {
                val url = absUrl(baseUrl, item.previewUrl)
                if (url.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(url).crossfade(true).build(),
                        contentDescription = item.modelName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Lucide.Library, null, tint = muted, modifier = Modifier.size(28.dp))
                    }
                }
                if (item.favorite) {
                    Box(
                        Modifier.align(Alignment.TopStart).padding(6.dp).size(24.dp)
                            .clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Lucide.Star, null, tint = Color(0xFFFFC107), modifier = Modifier.size(14.dp))
                    }
                }
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(30.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (inStack) Color(0xFF2E7D32) else Color.Black.copy(alpha = 0.55f))
                        .clickable(enabled = hasStack, onClick = onToggleStack),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (inStack) Lucide.Check else Lucide.Plus,
                        contentDescription = stringResource(if (inStack) R.string.lora_lib_in_stack else R.string.lora_lib_add),
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                item.modelName,
                color = ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    listOfNotNull(
                        item.baseModel.ifBlank { null },
                        formatSize(item.fileSize).ifBlank { null },
                    ).joinToString(" · "),
                    color = muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    stringResource(R.string.lora_lib_usage_short, item.usageCount),
                    color = muted,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SheetTitleRow(
    title: String,
    ink: Color,
    onClose: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            color = ink,
            fontSize = if (isClaude()) 21.sp else 19.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = if (isClaude()) kitSerif() else null,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        actions()
        IconButton(onClick = onClose) {
            Icon(Lucide.X, stringResource(R.string.action_close), tint = ink, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun FolderRow(
    node: LmFolder,
    depth: Int,
    current: Boolean,
    ink: Color,
    muted: Color,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val shape = RoundedCornerShape(12.dp)
    val bg = if (current) {
        if (LocalIsDark.current) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)
    } else {
        Color.Transparent
    }
    Row(
        Modifier.fillMaxWidth().padding(start = (depth * 14).dp, top = 3.dp).clip(shape)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (depth == 0) Lucide.FolderOpen else Lucide.Folder,
            contentDescription = null,
            tint = if (current) ink else muted,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            if (depth == 0) stringResource(R.string.lora_lib_root) else node.name,
            color = ink,
            fontSize = 14.sp,
            fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(node.count.toString(), color = muted, fontSize = 12.sp)
        if (onDelete != null) {
            IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                Icon(
                    Lucide.Trash2,
                    stringResource(R.string.lora_lib_delete_folder),
                    tint = muted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String, ink: Color) {
    Text(
        text,
        color = ink,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
    )
}

@Composable
private fun MetaLine(label: String, value: String, ink: Color, muted: Color) {
    Text(
        label,
        color = muted,
        fontSize = 11.sp,
        modifier = Modifier.padding(top = 8.dp),
    )
    Text(
        value,
        color = ink,
        fontSize = 12.sp,
        maxLines = 4,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun DetailBody(
    detail: LmDetail,
    baseUrl: String,
    ink: Color,
    muted: Color,
    inStack: Boolean,
    hasStack: Boolean,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    onFavorite: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onCopy: (String) -> Unit,
) {
    // LoRA 查看器里的所有文字按钮统一白底黑字（部分主题下默认配色与底色撞成黑底黑字）
    val btnBg = Color.White
    val btnFg = Color.Black
    val btnBorder = Color(0xFFD0D0D0)
    val item = detail.item
    val context = LocalContext.current
    if (item.previewUrl.isNotBlank()) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(absUrl(baseUrl, item.previewUrl))
                .crossfade(true)
                .build(),
            contentDescription = item.modelName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(14.dp))
                .background(Color(0x14000000)),
        )
        Spacer(Modifier.height(10.dp))
    }
    Text(
        item.modelName,
        color = ink,
        fontSize = 18.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.height(6.dp))
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (item.baseModel.isNotBlank()) InfoChip(item.baseModel, ink, ImmersiveHairline)
        if (item.fileSize > 0) InfoChip(formatSize(item.fileSize), ink, ImmersiveHairline)
        InfoChip(stringResource(R.string.lora_lib_usage_short, item.usageCount), ink, ImmersiveHairline)
    }
    if (item.tags.isNotEmpty()) {
        Spacer(Modifier.height(6.dp))
        Text(item.tags.joinToString(" · "), color = muted, fontSize = 12.sp)
    }
    Spacer(Modifier.height(10.dp))
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (inStack) {
            KitButton(
                text = stringResource(R.string.lora_lib_remove),
                icon = Lucide.X,
                primary = false,
                bgColor = btnBg,
                fgColor = btnFg,
                borderColor = btnBorder,
                onClick = onRemove,
            )
        } else {
            KitButton(
                text = stringResource(R.string.lora_lib_add),
                icon = Lucide.Plus,
                primary = false,
                enabled = hasStack,
                bgColor = btnBg,
                fgColor = btnFg,
                borderColor = btnBorder,
                onClick = onAdd,
            )
        }
        KitButton(
            text = stringResource(if (item.favorite) R.string.lora_lib_unfavorite else R.string.lora_lib_favorite),
            icon = Lucide.Star,
            primary = false,
            bgColor = btnBg,
            fgColor = btnFg,
            borderColor = btnBorder,
            onClick = onFavorite,
        )
        KitButton(
            text = stringResource(R.string.action_rename),
            icon = Lucide.Pencil,
            primary = false,
            bgColor = btnBg,
            fgColor = btnFg,
            borderColor = btnBorder,
            onClick = onRename,
        )
        KitButton(
            text = stringResource(R.string.lora_lib_move),
            icon = Lucide.Folder,
            primary = false,
            bgColor = btnBg,
            fgColor = btnFg,
            borderColor = btnBorder,
            onClick = onMove,
        )
    }
    if (detail.triggers.isNotEmpty()) {
        SectionLabel(stringResource(R.string.lora_lib_triggers), ink)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                detail.triggers.joinToString(", "),
                color = muted,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = { onCopy(detail.triggers.joinToString(", ")) },
                colors = ButtonDefaults.textButtonColors(contentColor = btnFg),
            ) {
                Text(stringResource(R.string.action_copy), fontSize = 13.sp)
            }
        }
    }
    if (item.notes.isNotBlank()) {
        SectionLabel(stringResource(R.string.lora_lib_notes), ink)
        Text(item.notes, color = muted, fontSize = 13.sp)
    }
    Spacer(Modifier.height(10.dp))
    KitButton(
        text = "<lora:${item.stackName}:1.0>",
        modifier = Modifier.fillMaxWidth(),
        icon = Lucide.Copy,
        primary = false,
        bgColor = btnBg,
        fgColor = btnFg,
        borderColor = btnBorder,
        onClick = { onCopy("<lora:${item.stackName}:1.0>") },
    )
    if (item.civitaiModelId > 0) {
        Spacer(Modifier.height(8.dp))
        KitButton(
            text = stringResource(R.string.lora_lib_civitai),
            modifier = Modifier.fillMaxWidth(),
            icon = Lucide.ExternalLink,
            primary = false,
            bgColor = btnBg,
            fgColor = btnFg,
            borderColor = btnBorder,
            onClick = {
                try {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://civitai.com/models/${item.civitaiModelId}")),
                    )
                } catch (_: Exception) {
                }
            },
        )
    }
    MetaLine(stringResource(R.string.lora_lib_path), item.filePath, ink, muted)
    if (item.sha256.isNotBlank()) MetaLine("SHA256", item.sha256, ink, muted)
    if (item.modified > 0) MetaLine(stringResource(R.string.lora_lib_modified), formatTime(item.modified), ink, muted)
}

private fun flattenFolders(
    node: LmFolder?,
    depth: Int = 0,
    out: MutableList<Pair<LmFolder, Int>> = ArrayList(),
): List<Pair<LmFolder, Int>> {
    if (node == null) return out
    out += node to depth
    for (child in node.folders) flattenFolders(child, depth + 1, out)
    return out
}

private fun absUrl(base: String, preview: String?): String {
    val p = preview?.trim().orEmpty()
    if (p.isBlank()) return ""
    if (p.startsWith("http://") || p.startsWith("https://")) return p
    if (p.startsWith("/")) return base + p
    return "$base/$p"
}

private fun formatSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = 1024.0
    return when {
        bytes < kb * kb -> String.format(java.util.Locale.US, "%.0f KB", bytes / kb)
        bytes < kb * kb * kb -> String.format(java.util.Locale.US, "%.1f MB", bytes / (kb * kb))
        else -> String.format(java.util.Locale.US, "%.2f GB", bytes / (kb * kb * kb))
    }
}

private fun formatTime(sec: Double): String {
    if (sec <= 0.0) return ""
    return java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault())
        .format(java.util.Date((sec * 1000).toLong()))
}
