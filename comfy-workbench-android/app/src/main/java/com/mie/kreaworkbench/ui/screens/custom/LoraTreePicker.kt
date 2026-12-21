package com.mie.kreaworkbench.ui.screens.custom

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Folder
import com.composables.icons.lucide.FolderOpen
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RefreshCw
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.data.workflows.LoraDir
import com.mie.kreaworkbench.data.workflows.LoraFile
import com.mie.kreaworkbench.data.workflows.LoraTreeRow
import com.mie.kreaworkbench.data.workflows.buildLoraTree
import com.mie.kreaworkbench.data.workflows.defaultExpandedDirs
import com.mie.kreaworkbench.data.workflows.flattenLoraTree
import com.mie.kreaworkbench.data.workflows.searchLoraFiles
import com.mie.kreaworkbench.ui.components.CompactTextField
import com.mie.kreaworkbench.ui.components.GlassBottomSheet
import com.mie.kreaworkbench.ui.components.ImmersiveInk
import com.mie.kreaworkbench.ui.components.ImmersiveInkMuted
import com.mie.kreaworkbench.ui.components.LocalGlassChrome

/**
 * LoRA 文件选择器：**目录逐级展开** + 搜索。
 * 数据是 `/object_info/LoraLoader` 的 `lora_name`，树上按 `/` 拆目录。
 * 选中回传服务器原始名（含扩展名），由 ViewModel 按节点方言转换
 * （AusBoss 用原名；LoraManager 去扩展名、正斜杠）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoraTreePickerSheet(
    files: List<String>,
    loading: Boolean,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onPick: (String) -> Unit,
) {
    val content: @Composable () -> Unit = {
        LoraTreePickerBody(
            files = files,
            loading = loading,
            onRefresh = onRefresh,
            onPick = onPick,
        )
    }
    if (LocalGlassChrome.current) {
        GlassBottomSheet(onDismissRequest = onDismiss) { content() }
    } else {
        ModalBottomSheet(onDismissRequest = onDismiss) { content() }
    }
}

@Composable
private fun LoraTreePickerBody(
    files: List<String>,
    loading: Boolean,
    onRefresh: () -> Unit,
    onPick: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val glassy = LocalGlassChrome.current
    val metaInk = if (glassy) ImmersiveInkMuted else scheme.onSurfaceVariant
    val rowInk = if (glassy) ImmersiveInk else scheme.onSurface
    val tree = remember(files) { buildLoraTree(files) }
    var expanded by remember(tree) { mutableStateOf(defaultExpandedDirs(tree)) }
    var query by remember { mutableStateOf("") }
    val results = remember(tree, query) { searchLoraFiles(tree, query) }
    val treeRows = remember(tree, expanded) { flattenLoraTree(tree, expanded) }

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.lora_stack_pick), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.lora_stack_total, tree.totalFiles),
                    fontSize = 11.sp,
                    color = metaInk,
                )
            }
            TextButton(onClick = onRefresh) {
                Icon(Lucide.RefreshCw, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text(stringResource(R.string.action_refresh))
            }
        }
        CompactTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = stringResource(R.string.lora_stack_search),
        )
        Spacer(Modifier.height(6.dp))
        when {
            files.isEmpty() -> Text(
                if (loading) stringResource(R.string.lora_stack_loading) else stringResource(R.string.lora_stack_empty),
                fontSize = 12.sp,
                color = metaInk,
                modifier = Modifier.padding(vertical = 16.dp),
            )
            query.isNotBlank() && results.isEmpty() -> Text(
                stringResource(R.string.lora_tree_no_match),
                fontSize = 12.sp,
                color = metaInk,
                modifier = Modifier.padding(vertical = 16.dp),
            )
            query.isNotBlank() -> LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
                items(results, key = { "f-${it.raw}" }) { file ->
                    FileLine(
                        file = file,
                        depth = 0,
                        showDir = true,
                        ink = rowInk,
                        meta = metaInk,
                    ) { onPick(file.raw) }
                }
            }
            else -> LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
                items(treeRows) { row ->
                    when (row) {
                        is LoraTreeRow.DirRow -> DirLine(
                            dir = row.dir,
                            depth = row.depth,
                            expanded = row.expanded,
                            ink = rowInk,
                            meta = metaInk,
                            onToggle = {
                                expanded = if (row.expanded) expanded - row.dir.path else expanded + row.dir.path
                            },
                        )
                        is LoraTreeRow.FileRow -> FileLine(
                            file = row.file,
                            depth = row.depth,
                            showDir = false,
                            ink = rowInk,
                            meta = metaInk,
                        ) { onPick(row.file.raw) }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun DirLine(
    dir: LoraDir,
    depth: Int,
    expanded: Boolean,
    ink: androidx.compose.ui.graphics.Color,
    meta: androidx.compose.ui.graphics.Color,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onToggle)
            .padding(start = (depth * 14).dp, top = 9.dp, bottom = 9.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            if (expanded) Lucide.ChevronDown else Lucide.ChevronRight,
            contentDescription = if (expanded) {
                stringResource(R.string.lora_tree_collapse)
            } else {
                stringResource(R.string.lora_tree_expand)
            },
            tint = meta,
            modifier = Modifier.size(16.dp),
        )
        Icon(
            if (expanded) Lucide.FolderOpen else Lucide.Folder,
            null,
            tint = meta,
            modifier = Modifier.size(16.dp),
        )
        Text(
            dir.name,
            fontSize = 13.sp,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text("${dir.totalFiles}", fontSize = 11.sp, color = meta)
    }
}

@Composable
private fun FileLine(
    file: LoraFile,
    depth: Int,
    showDir: Boolean,
    ink: androidx.compose.ui.graphics.Color,
    meta: androidx.compose.ui.graphics.Color,
    onPick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onPick)
            .padding(start = (depth * 14 + 22).dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
    ) {
        Text(
            file.displayName,
            fontSize = 13.sp,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (showDir && file.dirPath.isNotBlank()) {
            Text(
                file.dirPath,
                fontSize = 11.sp,
                color = meta,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
