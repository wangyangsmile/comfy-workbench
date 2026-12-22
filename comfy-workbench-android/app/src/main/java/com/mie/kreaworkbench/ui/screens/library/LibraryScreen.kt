package com.mie.kreaworkbench.ui.screens.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.FolderOpen
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Share2
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.Trash2
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.data.workflows.BuiltinTemplates
import com.mie.kreaworkbench.data.workflows.ImportedWorkflowMeta
import com.mie.kreaworkbench.ui.components.AppTab
import com.mie.kreaworkbench.ui.components.GlassAlertDialog
import com.mie.kreaworkbench.ui.components.GlassBottomSheet
import com.mie.kreaworkbench.ui.components.ScreenHeader
import com.mie.kreaworkbench.ui.components.glassTextFieldColors
import com.mie.kreaworkbench.ui.locale.knownText
import com.mie.kreaworkbench.ui.locale.workflowLabel
import com.mie.kreaworkbench.ui.motion.LocalExtraBottom
import com.mie.kreaworkbench.ui.nav.NavModel
import com.mie.kreaworkbench.ui.nav.Overlay
import com.mie.kreaworkbench.ui.theme.DemoAccentWash
import com.mie.kreaworkbench.ui.theme.kitAccent
import com.mie.kreaworkbench.ui.theme.kitCard
import com.mie.kreaworkbench.ui.theme.kitDanger
import com.mie.kreaworkbench.ui.theme.kitHairline
import com.mie.kreaworkbench.ui.theme.kitInk
import com.mie.kreaworkbench.ui.theme.kitInk2
import com.mie.kreaworkbench.ui.theme.kitPaper
import com.mie.kreaworkbench.ui.theme.kitSunk

/**
 * 工作流库（不在底栏，从生成页入口进，页头返回明确）：
 * 暖纸底 + 白卡列表；卡片点选设为当前，长按菜单，每张卡有明确「编辑」入口
 * 进 [WorkflowEditScreen]。排序（名称/时间/分组）与分组折叠保留。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(vm: LibraryModel = viewModel(), nav: NavModel = viewModel()) {
    val s by vm.settings.collectAsState()
    val imported by vm.imported.collectAsState()
    val pickWorkflow = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            vm.importWorkflows(uris) { pathUris ->
                nav.push(Overlay.WorkflowImport(pathUris))
            }
        }
    }
    var confirmDeleteWf by remember { mutableStateOf<Pair<String, String>?>(null) }
    var renameWf by remember { mutableStateOf<Pair<String, String>?>(null) }
    var wfMenu by remember { mutableStateOf<ImportedWorkflowMeta?>(null) }
    var editingWf by remember { mutableStateOf<ImportedWorkflowMeta?>(null) }
    var sortMode by remember { mutableIntStateOf(0) }
    var collapsedGroups by remember { mutableStateOf<Set<String>>(emptySet()) }
    var groupWf by remember { mutableStateOf<Pair<String, String>?>(null) }

    val userWfs = imported.filter { it.source != BuiltinTemplates.SOURCE }
    // 卡片副信息（备注/封面）存在 definition 附加键里，列表变化时批量读一次。
    var cardInfo by remember { mutableStateOf<Map<String, Pair<String, String>>>(emptyMap()) }
    LaunchedEffect(userWfs.map { it.id }, editingWf == null) {
        val map = mutableMapOf<String, Pair<String, String>>()
        for (wf in userWfs) {
            val def = try {
                vm.workflowDefinition(wf.id)
            } catch (_: Exception) {
                null
            }
            if (def != null) map[wf.id] = def.optString("kwb_note") to def.optString("kwb_cover")
        }
        cardInfo = map
    }

    val sortedWfs = remember(userWfs, sortMode) {
        when (sortMode) {
            1 -> userWfs.sortedByDescending { it.importedAt }
            2 -> userWfs.sortedWith(
                compareBy<ImportedWorkflowMeta> { it.group.ifBlank { "\uffff" } }
                    .thenBy { it.displayName.lowercase() },
            )
            else -> userWfs.sortedBy { it.displayName.lowercase() }
        }
    }
    val groupedWfs = remember(sortedWfs, sortMode) {
        if (sortMode != 2) listOf("" to sortedWfs)
        else sortedWfs.groupBy { it.group }
            .toList()
            .sortedBy { (name, _) -> name.ifBlank { "\uffff" } }
    }

    // 编辑页是库页内全屏层：保存/删除/复制后回到列表，数据经流自动同步。
    editingWf?.let { wf ->
        WorkflowEditScreen(
            wf = wf,
            isCurrent = s.currentWorkflow == wf.id,
            vm = vm,
            onBack = { editingWf = null },
            onEditParams = {
                editingWf = null
                nav.push(Overlay.WorkflowCustomize(wf.id, Source.MODE_EDIT))
            },
        )
        return
    }

    Column(Modifier.fillMaxSize().background(kitPaper())) {
        ScreenHeader(
            stringResource(R.string.tab_library),
            ink = kitInk(),
            onBack = { nav.tab = AppTab.T2I },
            actions = {
                TextButton(
                    onClick = { pickWorkflow.launch(arrayOf("application/json", "*/*")) },
                    enabled = !vm.wfImporting,
                    colors = ButtonDefaults.textButtonColors(contentColor = kitAccent()),
                ) {
                    Text(stringResource(R.string.import_workflow), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            },
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        ) {
            // 排序分段：沉底轨道 + 墨绿选中
            Row(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(kitSunk())
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                listOf(
                    0 to R.string.wf_sort_name,
                    1 to R.string.wf_sort_time,
                    2 to R.string.wf_sort_group,
                ).forEach { (mode, labelRes) ->
                    val on = sortMode == mode
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (on) kitAccent() else Color.Transparent)
                            .clickable { sortMode = mode }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            stringResource(labelRes),
                            fontSize = 13.sp,
                            fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (on) Color.White else kitInk2(),
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            groupedWfs.forEach { (groupName, list) ->
                if (sortMode == 2) {
                    val collapsed = groupName in collapsedGroups
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                collapsedGroups = if (collapsed) collapsedGroups - groupName else collapsedGroups + groupName
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(if (collapsed) "▸" else "▾", color = kitInk2(), fontSize = 13.sp)
                        Spacer(Modifier.size(6.dp))
                        Text(
                            if (groupName.isBlank()) stringResource(R.string.wf_group_none) else groupName,
                            color = kitInk(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        Text("${list.size}", color = kitInk2(), fontSize = 11.sp)
                    }
                }
                if (sortMode != 2 || groupName !in collapsedGroups) {
                    list.forEach { wf ->
                        WorkflowCard(
                            wf = wf,
                            note = cardInfo[wf.id]?.first.orEmpty(),
                            cover = cardInfo[wf.id]?.second.orEmpty(),
                            coverFile = vm.coverFile(wf.id),
                            isCur = s.currentWorkflow == wf.id,
                            onSetCurrent = { vm.setWorkflow(wf.id) },
                            onEdit = { editingWf = wf },
                            onMenu = { wfMenu = wf },
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }
            if (userWfs.isEmpty()) {
                Text(
                    if (vm.wfImporting) stringResource(R.string.state_importing_long) else
                        stringResource(R.string.workflows_empty),
                    fontSize = 13.sp,
                    color = kitInk2(),
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            }
            if (vm.wfImporting) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = kitAccent())
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.state_importing), color = kitInk2(), fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(16.dp + LocalExtraBottom.current))
        }
    }

    confirmDeleteWf?.let { (id, name) ->
        GlassAlertDialog(
            onDismissRequest = { confirmDeleteWf = null },
            title = { Text(stringResource(R.string.delete_workflow_title)) },
            text = {
                val label = imported.firstOrNull { it.id == id }?.let { workflowLabel(it) } ?: knownText(name)
                Text(stringResource(R.string.delete_workflow_body, label))
            },
            confirmButton = {
                TextButton(
                    onClick = { vm.deleteWorkflow(id); confirmDeleteWf = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = kitDanger()),
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteWf = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    renameWf?.let { (id, name) ->
        var text by remember(id) { mutableStateOf(name) }
        GlassAlertDialog(
            onDismissRequest = { renameWf = null },
            title = { Text(stringResource(R.string.rename_workflow)) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = glassTextFieldColors(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.renameWorkflow(id, text)
                        renameWf = null
                    },
                    enabled = text.trim().isNotBlank(),
                ) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { renameWf = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    groupWf?.let { (id, oldGroup) ->
        var text by remember(id) { mutableStateOf(oldGroup) }
        GlassAlertDialog(
            onDismissRequest = { groupWf = null },
            title = { Text(stringResource(R.string.wf_group_set)) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.wf_group_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = glassTextFieldColors(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.setWorkflowGroup(id, text)
                    if (sortMode != 2) sortMode = 2
                    groupWf = null
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { groupWf = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    wfMenu?.let { wf ->
        RowActionSheet(
            title = workflowLabel(wf),
            onDismiss = { wfMenu = null },
            actions = listOf(
                RowAction(stringResource(R.string.action_edit), Lucide.Pencil) { editingWf = wf },
                RowAction(stringResource(R.string.action_edit_params), Lucide.SlidersHorizontal) {
                    nav.push(Overlay.WorkflowCustomize(wf.id, Source.MODE_EDIT))
                },
                RowAction(stringResource(R.string.action_copy), Lucide.Copy) { vm.copyWorkflow(wf.id) },
                RowAction(stringResource(R.string.action_rename), Lucide.Pencil) { renameWf = wf.id to wf.displayName },
                RowAction(stringResource(R.string.wf_group_set), Lucide.FolderOpen) { groupWf = wf.id to wf.group },
                RowAction(stringResource(R.string.action_share), Lucide.Share2) { vm.exportWorkflow(wf.id) },
                RowAction(stringResource(R.string.action_delete), Lucide.Trash2, danger = true) {
                    confirmDeleteWf = wf.id to wf.displayName
                },
            ),
        )
    }

    vm.wfOutcome?.let { r ->
        GlassAlertDialog(
            onDismissRequest = { vm.dismissWfOutcome() },
            title = { Text(r.title) },
            text = {
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    Text(r.detail)
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.dismissWfOutcome() }) { Text(stringResource(R.string.action_got_it)) }
            },
        )
    }

    vm.result?.let { r ->
        GlassAlertDialog(
            onDismissRequest = { vm.dismissResult() },
            title = { Text(if (r.ok) stringResource(R.string.import_done) else stringResource(R.string.import_failed)) },
            text = {
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    if (r.ok) {
                        Text(stringResource(R.string.import_summary, knownText(r.name), r.imported, r.skipped))
                    } else {
                        Text(r.error ?: stringResource(R.string.import_failed))
                    }
                    if (r.reasons.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(R.string.skip_reasons), fontWeight = FontWeight.SemiBold, color = kitInk())
                        r.reasons.forEach { reason ->
                            Text("· $reason", fontSize = 13.sp, color = kitInk2())
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.dismissResult() }) { Text(stringResource(R.string.action_got_it)) }
            },
        )
    }
}

private class RowAction(
    val label: String,
    val icon: ImageVector,
    val danger: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * 工作流卡片：封面 + 名称 + 备注/分组 + 当前徽标 + 明确「编辑」按钮。
 * 点卡 = 设为当前，长按 = 操作菜单。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorkflowCard(
    wf: ImportedWorkflowMeta,
    note: String,
    cover: String,
    coverFile: java.io.File,
    isCur: Boolean,
    onSetCurrent: () -> Unit,
    onEdit: () -> Unit,
    onMenu: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(kitCard())
            .border(1.dp, if (isCur) kitAccent() else kitHairline(), shape)
            .combinedClickable(onClick = onSetCurrent, onLongClick = onMenu)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WorkflowCover(
            wfId = wf.id,
            name = workflowLabel(wf),
            cover = cover,
            coverFile = coverFile,
            modifier = Modifier.size(52.dp),
        )
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    workflowLabel(wf),
                    color = kitInk(),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isCur) {
                    Spacer(Modifier.size(6.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(DemoAccentWash)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            stringResource(R.string.badge_current),
                            fontSize = 11.sp,
                            color = kitAccent(),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            val sub = note.ifBlank { wf.group }
            if (sub.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    sub,
                    color = kitInk2(),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.size(8.dp))
        OutlinedButton(
            onClick = onEdit,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = kitAccent()),
        ) {
            Icon(Lucide.Pencil, null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.size(4.dp))
            Text(stringResource(R.string.action_edit), fontSize = 13.sp)
        }
    }
}

/** 列表行长按后的操作弹层：标题 + 一列动作（危险操作陶红）；点动作先关弹层再执行。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RowActionSheet(title: String, onDismiss: () -> Unit, actions: List<RowAction>) {
    GlassBottomSheet(onDismissRequest = onDismiss) {
        Text(
            title,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = kitInk(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        Column(Modifier.navigationBarsPadding().padding(bottom = 8.dp)) {
            actions.forEach { a ->
                val tint = if (a.danger) kitDanger() else kitInk2()
                ListItem(
                    headlineContent = { Text(a.label, color = if (a.danger) kitDanger() else kitInk()) },
                    leadingContent = { Icon(a.icon, contentDescription = null, tint = tint) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable {
                        onDismiss()
                        a.onClick()
                    },
                )
            }
        }
    }
}
