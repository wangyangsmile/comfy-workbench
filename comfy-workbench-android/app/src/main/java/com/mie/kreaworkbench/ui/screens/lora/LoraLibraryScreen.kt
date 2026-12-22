package com.mie.kreaworkbench.ui.screens.lora

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.ArrowUpDown
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.Folder
import com.composables.icons.lucide.FolderOpen
import com.composables.icons.lucide.Library
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.ScanSearch
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import com.mie.kreaworkbench.KreaApp
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.data.api.baseUrl
import com.mie.kreaworkbench.data.loras.LmDetail
import com.mie.kreaworkbench.data.loras.LmFolder
import com.mie.kreaworkbench.data.loras.LmItem
import com.mie.kreaworkbench.data.workflows.loraManagerName
import com.mie.kreaworkbench.ui.components.GlassAlertDialog
import com.mie.kreaworkbench.ui.components.GlassBottomSheet
import com.mie.kreaworkbench.ui.components.LocalToaster
import com.mie.kreaworkbench.ui.components.notify
import com.mie.kreaworkbench.ui.screens.custom.CustomModel
import com.mie.kreaworkbench.ui.theme.DemoAccentWash
import com.mie.kreaworkbench.ui.theme.DemoWarm
import com.mie.kreaworkbench.ui.theme.DemoWarmWash
import com.mie.kreaworkbench.ui.theme.kitAccent
import com.mie.kreaworkbench.ui.theme.kitCard
import com.mie.kreaworkbench.ui.theme.kitDanger
import com.mie.kreaworkbench.ui.theme.kitHairline
import com.mie.kreaworkbench.ui.theme.kitInk
import com.mie.kreaworkbench.ui.theme.kitInk2
import com.mie.kreaworkbench.ui.theme.kitInk3
import com.mie.kreaworkbench.ui.theme.kitPaper
import com.mie.kreaworkbench.ui.theme.kitSunk

/**
 * LoRA 库页（LoRA Manager 插件的数据）。
 * 统一实心浅色：暖纸底 + 白卡 + 墨绿选中 + 暖陶点缀；列表（双列卡）+ 排序 + 搜索 +
 * 文件夹面包屑/抽屉 + 全屏详情页（备注卡靠前）+ 管理操作，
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

    Box(Modifier.fillMaxSize().background(kitPaper())) {
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            LoraTopBar(
                title = stringResource(R.string.lora_lib_title),
                onBack = onBack,
            ) {
                CircleIconButton(
                    icon = Lucide.ScanSearch,
                    desc = stringResource(R.string.lora_lib_scan),
                    enabled = !vm.scanning,
                    onClick = { vm.scanLibrary() },
                )
                Spacer(Modifier.width(8.dp))
                CircleIconButton(
                    icon = Lucide.RefreshCw,
                    desc = stringResource(R.string.lora_lib_refresh),
                    onClick = { vm.refresh() },
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SearchField(
                    value = vm.search,
                    onValueChange = { vm.onSearchChange(it) },
                    onSubmit = { vm.submitSearch() },
                    onClear = { vm.clearSearch() },
                    modifier = Modifier.weight(1f),
                )
                Pill(
                    text = stringResource(if (vm.usageAsc) R.string.lora_lib_sort_asc else R.string.lora_lib_sort_desc),
                    icon = Lucide.ArrowUpDown,
                    onClick = { vm.toggleUsageSort() },
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 2.dp),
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
                        onClick = { vm.openFolder("") },
                    )
                    val parts = vm.folder.split('/').filter { it.isNotBlank() }
                    var acc = ""
                    for (seg in parts) {
                        acc = if (acc.isEmpty()) seg else "$acc/$seg"
                        Icon(Lucide.ChevronRight, null, tint = kitInk3(), modifier = Modifier.size(14.dp))
                        Pill(
                            text = seg,
                            selected = acc == vm.folder,
                            onClick = { vm.openFolder(acc) },
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.lora_lib_total, vm.total),
                    color = kitInk3(),
                    fontSize = 11.sp,
                )
                Spacer(Modifier.width(8.dp))
                CircleIconButton(
                    icon = Lucide.Folder,
                    desc = stringResource(R.string.lora_lib_folders),
                    onClick = { folderTreeOpen = true },
                )
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val err = vm.error
                when {
                    vm.loading && vm.items.isEmpty() -> CenterLoading(stringResource(R.string.lora_lib_loading))
                    err != null && vm.items.isEmpty() -> LoraErrorBlock(
                        message = err,
                        onRetry = { vm.refresh() },
                    )
                    vm.items.isEmpty() -> CenterHint(
                        if (vm.search.isNotBlank()) stringResource(R.string.lora_lib_empty_search)
                        else stringResource(R.string.lora_lib_empty),
                    )
                    else -> LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                                    SolidButton(
                                        text = stringResource(R.string.lora_lib_load_more, vm.page, vm.totalPages),
                                        primary = false,
                                        enabled = !vm.loadingMore,
                                        onClick = { vm.loadMore() },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 详情是库页内的全屏页（覆盖列表），抽屉/弹窗排在它之后以保证盖在详情之上。
        val openedItem = detailItem
        if (openedItem != null) {
            LoraDetailPage(
                detail = vm.detail ?: LmDetail(openedItem),
                baseUrl = baseUrl,
                loading = vm.detailLoading,
                error = vm.detailError,
                busy = vm.busy,
                inStack = customVm.stackHasLora((vm.detail?.item ?: openedItem).stackName),
                hasStack = customVm.hasEditableLoraStack(),
                onBack = {
                    detailItem = null
                    vm.closeDetail()
                },
                onRetry = { vm.openDetail(openedItem) },
                onAdd = { addToStack(vm.detail?.item ?: openedItem) },
                onRemove = { removeFromStack(vm.detail?.item ?: openedItem) },
                onFavorite = { vm.toggleFavorite(vm.detail?.item ?: openedItem) },
                onRename = {
                    val item = vm.detail?.item ?: openedItem
                    renameTarget = item
                    renameInput = item.modelName
                },
                onMove = { moveTarget = vm.detail?.item ?: openedItem },
                onSaveNotes = { notes -> vm.saveNotes(vm.detail?.item ?: openedItem, notes) },
                onCopy = { copyText(it) },
            )
        }

        if (folderTreeOpen) {
            GlassBottomSheet(onDismissRequest = { folderTreeOpen = false }) {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp).padding(bottom = 18.dp),
                ) {
                    SheetTitleRow(
                        title = stringResource(R.string.lora_lib_folders),
                        onClose = { folderTreeOpen = false },
                    ) {
                        TextButton(
                            onClick = {
                                folderTreeOpen = false
                                newFolderInput = if (vm.folder.isBlank()) "" else vm.folder + "/"
                                newFolderOpen = true
                            },
                        ) {
                            Text(
                                stringResource(R.string.lora_lib_new_folder),
                                color = kitAccent(),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    if (vm.roots.isNotEmpty()) {
                        Text(
                            vm.roots.first(),
                            color = kitInk3(),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    if (vm.treeLoading && folderRows.isEmpty()) {
                        CenterLoading(stringResource(R.string.lora_lib_loading))
                    }
                    folderRows.forEach { (node, depth) ->
                        FolderRow(
                            node = node,
                            depth = depth,
                            current = node.relativePath == vm.folder,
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
                        .padding(horizontal = 16.dp).padding(bottom = 18.dp),
                ) {
                    SheetTitleRow(
                        title = stringResource(R.string.lora_lib_move),
                        onClose = { moveTarget = null },
                    )
                    Text(
                        stringResource(R.string.lora_lib_move_hint),
                        color = kitInk2(),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    folderRows.forEach { (node, depth) ->
                        FolderRow(
                            node = node,
                            depth = depth,
                            current = node.relativePath.equals(moveItem.folder, ignoreCase = true),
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
    }

    val renameItem = renameTarget
    if (renameItem != null) {
        GlassAlertDialog(
            onDismissRequest = {
                renameTarget = null
                renameInput = ""
            },
            title = { Text(stringResource(R.string.lora_lib_rename), color = kitInk(), fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                Column {
                    Text(stringResource(R.string.lora_lib_rename_hint), color = kitInk2(), fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    SolidTextField(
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
                ) {
                    Text(stringResource(R.string.action_ok), color = kitAccent(), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        renameTarget = null
                        renameInput = ""
                    },
                ) {
                    Text(stringResource(R.string.action_cancel), color = kitInk2(), fontSize = 15.sp)
                }
            },
        )
    }

    if (newFolderOpen) {
        GlassAlertDialog(
            onDismissRequest = {
                newFolderOpen = false
                newFolderInput = ""
            },
            title = { Text(stringResource(R.string.lora_lib_new_folder), color = kitInk(), fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                Column {
                    Text(stringResource(R.string.lora_lib_folder_hint), color = kitInk2(), fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    SolidTextField(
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
                ) {
                    Text(stringResource(R.string.action_ok), color = kitAccent(), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        newFolderOpen = false
                        newFolderInput = ""
                    },
                ) {
                    Text(stringResource(R.string.action_cancel), color = kitInk2(), fontSize = 15.sp)
                }
            },
        )
    }

    val folderToDelete = deleteFolderTarget
    if (folderToDelete != null) {
        GlassAlertDialog(
            onDismissRequest = { deleteFolderTarget = null },
            title = { Text(stringResource(R.string.lora_lib_delete_folder), color = kitInk(), fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    stringResource(R.string.lora_lib_delete_folder_confirm, folderToDelete),
                    color = kitInk2(),
                    fontSize = 13.sp,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.deleteFolder(folderToDelete)
                        deleteFolderTarget = null
                    },
                ) {
                    Text(stringResource(R.string.action_delete), color = kitDanger(), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteFolderTarget = null }) {
                    Text(stringResource(R.string.action_cancel), color = kitInk2(), fontSize = 15.sp)
                }
            },
        )
    }
}

/** 统一顶栏：白底圆钮返回 + 22sp 标题 + 右侧圆钮组。 */
@Composable
private fun LoraTopBar(
    title: String,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIconButton(
            icon = Lucide.ArrowLeft,
            desc = stringResource(R.string.action_back),
            onClick = onBack,
        )
        Text(
            title,
            color = kitInk(),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
        )
        actions()
    }
}

@Composable
private fun CircleIconButton(
    icon: ImageVector,
    desc: String?,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: Color? = null,
) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier.size(36.dp).clip(shape)
            .background(kitCard())
            .border(1.dp, kitHairline(), shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = desc,
            tint = tint ?: if (enabled) kitInk() else kitInk3(),
            modifier = Modifier.size(18.dp),
        )
    }
}

/** 实心按钮：主=墨绿实底白字，次=白卡底描边；圆角 12。 */
@Composable
private fun SolidButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    primary: Boolean = true,
    dangerText: Boolean = false,
    enabled: Boolean = true,
    height: Int = 48,
    fontSize: Int = 15,
) {
    val shape = RoundedCornerShape(12.dp)
    val bg = if (primary) kitAccent() else kitCard()
    val fg = when {
        primary -> Color.White
        dangerText -> kitDanger()
        else -> kitInk()
    }
    val alpha = if (enabled) 1f else 0.45f
    Box(
        modifier.height(height.dp).clip(shape)
            .background(bg.copy(alpha = alpha))
            .then(if (primary) Modifier else Modifier.border(1.dp, kitHairline(), shape))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg.copy(alpha = alpha), modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text,
                color = fg.copy(alpha = alpha),
                fontSize = fontSize.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 搜索框：实心沉底 + 放大镜 + 清除钮，圆角 12。 */
@Composable
private fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier.height(44.dp).clip(shape)
            .background(kitSunk())
            .border(1.dp, kitHairline(), shape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.Search, contentDescription = null, tint = kitInk3(), modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    stringResource(R.string.lora_lib_search_hint),
                    color = kitInk3(),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = kitInk(), fontSize = 15.sp),
                cursorBrush = SolidColor(kitAccent()),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            Box(
                Modifier.size(24.dp).clip(RoundedCornerShape(50)).clickable(onClick = onClear),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Lucide.X, contentDescription = stringResource(R.string.action_close), tint = kitInk3(), modifier = Modifier.size(14.dp))
            }
        }
    }
}

/** 单行实心输入（弹窗内）：沉底 + 描边，圆角 12。 */
@Composable
private fun SolidTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier.height(44.dp).clip(shape)
            .background(kitSunk())
            .border(1.dp, kitHairline(), shape)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = kitInk(), fontSize = 15.sp),
            cursorBrush = SolidColor(kitAccent()),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** 面包屑 / 排序药丸：选中墨绿实底白字，未选白卡描边。 */
@Composable
private fun Pill(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    selected: Boolean = false,
) {
    val shape = RoundedCornerShape(50)
    val fg = if (selected) Color.White else kitInk2()
    Row(
        Modifier.clip(shape)
            .background(if (selected) kitAccent() else kitCard())
            .border(1.dp, if (selected) kitAccent() else kitHairline(), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(14.dp))
        Text(text, color = fg, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun InfoChip(text: String) {
    val shape = RoundedCornerShape(50)
    Text(
        text,
        color = kitInk2(),
        fontSize = 11.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.clip(shape)
            .background(kitSunk())
            .border(1.dp, kitHairline(), shape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

@Composable
private fun CenterHint(text: String) {
    Box(Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
        Text(text, color = kitInk3(), fontSize = 13.sp)
    }
}

@Composable
private fun CenterLoading(text: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(color = kitAccent(), modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
        Spacer(Modifier.height(10.dp))
        Text(text, color = kitInk3(), fontSize = 13.sp)
    }
}

@Composable
private fun LoraErrorBlock(message: String, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Lucide.CircleAlert, null, tint = DemoWarm, modifier = Modifier.size(36.dp))
        Spacer(Modifier.height(10.dp))
        Text(message, color = kitInk(), fontSize = 15.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.lora_lib_error_hint),
            color = kitInk2(),
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(14.dp))
        SolidButton(
            text = stringResource(R.string.action_retry_download),
            primary = false,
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
    val context = LocalContext.current
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(kitCard())
            .border(1.dp, if (inStack) kitAccent() else kitHairline(), shape)
            .clickable(onClick = onOpen)
            .padding(10.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(12.dp))
                .background(kitSunk()),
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
                    Icon(Lucide.Library, null, tint = kitInk3(), modifier = Modifier.size(28.dp))
                }
            }
            if (item.favorite) {
                Box(
                    Modifier.align(Alignment.TopStart).padding(6.dp).size(24.dp)
                        .clip(RoundedCornerShape(50)).background(kitCard())
                        .border(1.dp, kitHairline(), RoundedCornerShape(50)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Lucide.Star, null, tint = DemoWarm, modifier = Modifier.size(14.dp))
                }
            }
            if (item.notes.isNotBlank()) {
                Text(
                    stringResource(R.string.lora_lib_notes),
                    color = DemoWarm,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.BottomStart).padding(6.dp)
                        .clip(RoundedCornerShape(50)).background(kitCard())
                        .border(1.dp, kitHairline(), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            // 已在工作流栈中 = 墨绿勾；未加入 = 白钮加号。
            Box(
                Modifier.align(Alignment.TopEnd).padding(6.dp).size(30.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (inStack) kitAccent() else kitCard())
                    .border(1.dp, if (inStack) kitAccent() else kitHairline(), RoundedCornerShape(50))
                    .clickable(enabled = hasStack, onClick = onToggleStack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (inStack) Lucide.Check else Lucide.Plus,
                    contentDescription = stringResource(if (inStack) R.string.lora_lib_in_stack else R.string.lora_lib_add),
                    tint = if (inStack) Color.White else kitInk(),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            item.modelName,
            color = kitInk(),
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
                color = kitInk2(),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                stringResource(R.string.lora_lib_usage_short, item.usageCount),
                color = kitInk3(),
                fontSize = 11.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SheetTitleRow(
    title: String,
    onClose: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            color = kitInk(),
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        actions()
        CircleIconButton(
            icon = Lucide.X,
            desc = stringResource(R.string.action_close),
            onClick = onClose,
        )
    }
}

@Composable
private fun FolderRow(
    node: LmFolder,
    depth: Int,
    current: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().padding(start = (depth * 14).dp, top = 3.dp).clip(shape)
            .background(if (current) DemoAccentWash else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (depth == 0) Lucide.FolderOpen else Lucide.Folder,
            contentDescription = null,
            tint = if (current) kitAccent() else kitInk3(),
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            if (depth == 0) stringResource(R.string.lora_lib_root) else node.name,
            color = kitInk(),
            fontSize = 15.sp,
            fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(node.count.toString(), color = kitInk3(), fontSize = 11.sp)
        if (current) {
            Spacer(Modifier.width(6.dp))
            Icon(Lucide.Check, null, tint = kitAccent(), modifier = Modifier.size(16.dp))
        }
        if (onDelete != null) {
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(50)).clickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Lucide.Trash2,
                    stringResource(R.string.lora_lib_delete_folder),
                    tint = kitInk3(),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/**
 * LoRA 详情全屏页：大预览 → 名称 → 基座/大小/次数标签 → 备注卡（靠前醒目）→
 * 触发词复制条 → 加入工作流/收藏/重命名/移动 → 文件路径/SHA256/修改时间。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LoraDetailPage(
    detail: LmDetail,
    baseUrl: String,
    loading: Boolean,
    error: String?,
    busy: Boolean,
    inStack: Boolean,
    hasStack: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onAdd: () -> Unit,
    onRemove: () -> Unit,
    onFavorite: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onSaveNotes: (String) -> Unit,
    onCopy: (String) -> Unit,
) {
    val item = detail.item
    val context = LocalContext.current
    BackHandler(onBack = onBack)
    Column(
        Modifier.fillMaxSize().background(kitPaper()).navigationBarsPadding(),
    ) {
        LoraTopBar(
            title = stringResource(R.string.lora_lib_detail),
            onBack = onBack,
        ) {
            CircleIconButton(
                icon = Lucide.Star,
                desc = stringResource(if (item.favorite) R.string.lora_lib_unfavorite else R.string.lora_lib_favorite),
                tint = if (item.favorite) DemoWarm else kitInk(),
                onClick = onFavorite,
            )
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp).padding(bottom = 24.dp),
        ) {
            if (loading) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = kitAccent(), modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.lora_lib_loading), color = kitInk3(), fontSize = 13.sp)
                }
                Spacer(Modifier.height(10.dp))
            }
            if (error != null && !loading) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(kitSunk())
                        .border(1.dp, kitHairline(), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.CircleAlert, null, tint = DemoWarm, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(error, color = kitInk2(), fontSize = 13.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = onRetry) {
                        Text(
                            stringResource(R.string.action_retry_download),
                            color = kitAccent(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            // 大预览
            Box(
                Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(16.dp))
                    .background(kitSunk())
                    .border(1.dp, kitHairline(), RoundedCornerShape(16.dp)),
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
                        Icon(Lucide.Library, null, tint = kitInk3(), modifier = Modifier.size(40.dp))
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                item.modelName,
                color = kitInk(),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.fileName.isNotBlank() && item.fileName != item.modelName) {
                Spacer(Modifier.height(2.dp))
                Text(item.fileName, color = kitInk3(), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (item.baseModel.isNotBlank()) InfoChip(item.baseModel)
                if (item.fileSize > 0) InfoChip(formatSize(item.fileSize))
                InfoChip(stringResource(R.string.lora_lib_usage_short, item.usageCount))
                if (item.folder.isNotBlank()) InfoChip(item.folder)
            }

            Spacer(Modifier.height(14.dp))
            NotesCard(item = item, busy = busy, onSaveNotes = onSaveNotes)

            if (detail.triggers.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                SectionLabel(stringResource(R.string.lora_lib_triggers))
                Spacer(Modifier.height(6.dp))
                CopyBar(
                    text = detail.triggers.joinToString(", "),
                    onCopy = { onCopy(detail.triggers.joinToString(", ")) },
                )
            }

            Spacer(Modifier.height(18.dp))
            if (inStack) {
                SolidButton(
                    text = stringResource(R.string.lora_lib_remove),
                    icon = Lucide.X,
                    primary = false,
                    dangerText = true,
                    modifier = Modifier.fillMaxWidth(),
                    height = 52,
                    onClick = onRemove,
                )
            } else {
                SolidButton(
                    text = stringResource(R.string.lora_lib_add),
                    icon = Lucide.Plus,
                    primary = true,
                    enabled = hasStack,
                    modifier = Modifier.fillMaxWidth(),
                    height = 52,
                    onClick = onAdd,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SolidButton(
                    text = stringResource(if (item.favorite) R.string.lora_lib_unfavorite else R.string.lora_lib_favorite),
                    icon = Lucide.Star,
                    primary = false,
                    modifier = Modifier.weight(1f),
                    fontSize = 13,
                    onClick = onFavorite,
                )
                SolidButton(
                    text = stringResource(R.string.action_rename),
                    icon = Lucide.Pencil,
                    primary = false,
                    modifier = Modifier.weight(1f),
                    fontSize = 13,
                    onClick = onRename,
                )
                SolidButton(
                    text = stringResource(R.string.lora_lib_move),
                    icon = Lucide.Folder,
                    primary = false,
                    modifier = Modifier.weight(1f),
                    fontSize = 13,
                    onClick = onMove,
                )
            }

            Spacer(Modifier.height(16.dp))
            CopyBar(
                text = "<lora:${item.stackName}:1.0>",
                onCopy = { onCopy("<lora:${item.stackName}:1.0>") },
            )
            if (item.civitaiModelId > 0) {
                Spacer(Modifier.height(10.dp))
                SolidButton(
                    text = stringResource(R.string.lora_lib_civitai),
                    icon = Lucide.ExternalLink,
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 13,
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

            Spacer(Modifier.height(16.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(kitCard())
                    .border(1.dp, kitHairline(), RoundedCornerShape(16.dp))
                    .padding(16.dp),
            ) {
                if (item.tags.isNotEmpty()) {
                    MetaLine(stringResource(R.string.lora_lib_tags), item.tags.joinToString(" · "))
                    Spacer(Modifier.height(12.dp))
                }
                MetaLine(stringResource(R.string.lora_lib_path), item.filePath)
                if (item.sha256.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    MetaLine("SHA256", item.sha256)
                }
                if (item.modified > 0) {
                    Spacer(Modifier.height(12.dp))
                    MetaLine(stringResource(R.string.lora_lib_modified), formatTime(item.modified))
                }
                if (item.creator.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    MetaLine("Civitai", item.creator)
                }
            }
        }
    }
}

/**
 * LoRA Manager 备注卡：白卡 + 暖陶标记，靠前展示；可直接编辑保存回 LoRA Manager。
 * 备注为空时显示「暂无备注」占位。
 */
@Composable
private fun NotesCard(item: LmItem, busy: Boolean, onSaveNotes: (String) -> Unit) {
    var editing by remember(item.filePath) { mutableStateOf(false) }
    var draft by remember(item.filePath) { mutableStateOf(item.notes) }
    LaunchedEffect(item.notes) {
        if (!editing) {
            draft = item.notes
        } else if (draft.trim() == item.notes) {
            editing = false
        }
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(DemoWarmWash)
            .border(1.dp, kitHairline(), RoundedCornerShape(16.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(width = 4.dp, height = 16.dp).clip(RoundedCornerShape(2.dp))
                    .background(DemoWarm),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.lora_lib_notes),
                color = kitInk(),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (!editing) {
                Row(
                    Modifier.clip(RoundedCornerShape(50)).clickable { editing = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.Pencil, null, tint = kitAccent(), modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.action_edit),
                        color = kitAccent(),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (editing) {
            val shape = RoundedCornerShape(12.dp)
            Box(
                Modifier.fillMaxWidth().heightIn(min = 96.dp).clip(shape)
                    .background(kitCard())
                    .border(1.dp, kitHairline(), shape)
                    .padding(12.dp),
            ) {
                if (draft.isEmpty()) {
                    Text(
                        stringResource(R.string.lora_lib_notes_hint),
                        color = kitInk3(),
                        fontSize = 13.sp,
                    )
                }
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    textStyle = TextStyle(color = kitInk(), fontSize = 15.sp, lineHeight = 22.sp),
                    cursorBrush = SolidColor(kitAccent()),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SolidButton(
                    text = stringResource(R.string.action_cancel),
                    primary = false,
                    modifier = Modifier.weight(1f),
                    fontSize = 13,
                    onClick = {
                        draft = item.notes
                        editing = false
                    },
                )
                SolidButton(
                    text = stringResource(R.string.action_save),
                    primary = true,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    fontSize = 13,
                    onClick = { onSaveNotes(draft) },
                )
            }
        } else if (item.notes.isNotBlank()) {
            SelectionContainer {
                Text(item.notes, color = kitInk(), fontSize = 15.sp, lineHeight = 22.sp)
            }
        } else {
            Text(
                stringResource(R.string.lora_lib_notes_empty),
                color = kitInk3(),
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        color = kitInk(),
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

/** 沉底复制条：文本 + 右侧复制钮。 */
@Composable
private fun CopyBar(text: String, onCopy: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(kitSunk())
            .border(1.dp, kitHairline(), RoundedCornerShape(12.dp))
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SelectionContainer(Modifier.weight(1f)) {
            Text(text, color = kitInk2(), fontSize = 13.sp, lineHeight = 19.sp)
        }
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(36.dp).clip(RoundedCornerShape(50))
                .background(kitCard())
                .border(1.dp, kitHairline(), RoundedCornerShape(50))
                .clickable(onClick = onCopy),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Lucide.Copy,
                contentDescription = stringResource(R.string.action_copy),
                tint = kitAccent(),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun MetaLine(label: String, value: String) {
    Text(label, color = kitInk3(), fontSize = 11.sp)
    Spacer(Modifier.height(2.dp))
    SelectionContainer {
        Text(value, color = kitInk(), fontSize = 13.sp, lineHeight = 19.sp)
    }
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
