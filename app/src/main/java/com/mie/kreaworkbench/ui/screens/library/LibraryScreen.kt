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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.composables.icons.lucide.FolderOpen
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Share2
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.Trash2
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.data.workflows.BuiltinTemplates
import com.mie.kreaworkbench.data.workflows.ImportedWorkflowMeta
import com.mie.kreaworkbench.ui.components.GlassAlertDialog
import com.mie.kreaworkbench.ui.components.GlassBottomSheet
import com.mie.kreaworkbench.ui.components.GlassCard
import com.mie.kreaworkbench.ui.components.GlassDanger
import com.mie.kreaworkbench.ui.components.ImmersiveInk
import com.mie.kreaworkbench.ui.components.ImmersiveInkMuted
import com.mie.kreaworkbench.ui.components.KitSpark
import com.mie.kreaworkbench.ui.components.KitSectionLabel
import com.mie.kreaworkbench.ui.components.ScreenHeader
import com.mie.kreaworkbench.ui.components.glassTextFieldColors
import com.mie.kreaworkbench.ui.motion.LocalExtraBottom
import com.mie.kreaworkbench.ui.locale.knownText
import com.mie.kreaworkbench.ui.locale.workflowLabel
import com.mie.kreaworkbench.ui.nav.NavModel
import com.mie.kreaworkbench.ui.components.AppTab
import com.mie.kreaworkbench.ui.nav.Overlay
import com.mie.kreaworkbench.ui.theme.FujiGreen
import com.mie.kreaworkbench.ui.theme.isBrandKit
import com.mie.kreaworkbench.ui.theme.isClaude
import com.mie.kreaworkbench.ui.theme.isClassic
import com.mie.kreaworkbench.ui.theme.isFuji
import com.mie.kreaworkbench.ui.theme.kitAccent
import com.mie.kreaworkbench.ui.theme.kitHairline
import com.mie.kreaworkbench.ui.theme.kitInk
import com.mie.kreaworkbench.ui.theme.kitInk3
import com.mie.kreaworkbench.ui.theme.kitNumeric

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(vm: LibraryModel = viewModel(), nav: NavModel = viewModel()) {
    val s by vm.settings.collectAsState()
    val imported by vm.imported.collectAsState()
    val pickWorkflow = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            vm.importWorkflows(uris) { pathUris ->
                // 路 B：裸 API 工作流 → 进全屏配置页
                nav.push(Overlay.WorkflowImport(pathUris))
            }
        }
    }
    var confirmDeleteWf by remember { mutableStateOf<Pair<String, String>?>(null) }
    var renameWf by remember { mutableStateOf<Pair<String, String>?>(null) }
    // r35：长按工作流行 → 操作弹层
    var wfMenu by remember { mutableStateOf<ImportedWorkflowMeta?>(null) }
    // r1.4.0：排序（0=名称 1=导入时间 2=分组）、分组折叠、分组编辑
    var sortMode by remember { mutableIntStateOf(0) }
    var collapsedGroups by remember { mutableStateOf<Set<String>>(emptySet()) }
    var groupWf by remember { mutableStateOf<Pair<String, String>?>(null) }

    // r1.2：内置模板与提示词库整体下线，本页只保留导入工作流列表
    val userWfs = imported.filter { it.source != BuiltinTemplates.SOURCE }
    // r1.4.0：按选定方式排序。名称用拼音/字典序；时间新→旧；分组按组名再按名称。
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

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            stringResource(R.string.tab_library),
            ink = if (isBrandKit()) kitInk() else ImmersiveInk,
            onBack = { nav.tab = AppTab.T2I },
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
            GlassCard(padding = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.section_workflows),
                        fontSize = 13.sp,
                        color = ImmersiveInk,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = { pickWorkflow.launch(arrayOf("application/json", "*/*")) },
                        enabled = !vm.wfImporting,
                        colors = ButtonDefaults.textButtonColors(contentColor = ImmersiveInk),
                    ) { Text(stringResource(R.string.import_workflow), fontSize = 12.sp) }
                }
                Spacer(Modifier.height(6.dp))
                // r1.4.0：排序切换（名称 / 时间 / 分组）
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        0 to R.string.wf_sort_name,
                        1 to R.string.wf_sort_time,
                        2 to R.string.wf_sort_group,
                    ).forEach { (mode, labelRes) ->
                        val on = sortMode == mode
                        val chipShape = RoundedCornerShape(50)
                        Box(
                            Modifier
                                .clip(chipShape)
                                .background(if (on) ImmersiveInk.copy(alpha = 0.12f) else Color.Transparent)
                                .border(1.dp, if (on) ImmersiveInk.copy(alpha = 0.5f) else ImmersiveInk.copy(alpha = 0.18f), chipShape)
                                .clickable { sortMode = mode }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                stringResource(labelRes),
                                fontSize = 11.sp,
                                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                                color = ImmersiveInk,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                var rowIndex = 0
                groupedWfs.forEach { (groupName, list) ->
                    if (sortMode == 2) {
                        val key = groupName
                        val collapsed = key in collapsedGroups
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    collapsedGroups = if (collapsed) collapsedGroups - key else collapsedGroups + key
                                }
                                .padding(vertical = 7.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (collapsed) "▸" else "▾",
                                color = ImmersiveInkMuted,
                                fontSize = 12.sp,
                                modifier = Modifier.width(18.dp),
                            )
                            Text(
                                if (groupName.isBlank()) stringResource(R.string.wf_group_none) else groupName,
                                color = ImmersiveInk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            Text("${list.size}", color = ImmersiveInkMuted, fontSize = 11.sp)
                        }
                    }
                    if (sortMode != 2 || groupName !in collapsedGroups) {
                        list.forEach { wf ->
                            val idx = rowIndex++
                            WorkflowRow(
                                wf,
                                index = idx,
                                isCur = s.currentWorkflow == wf.id,
                                onSetCurrent = { vm.setWorkflow(wf.id) },
                                onMenu = { wfMenu = wf },
                            )
                        }
                    }
                }
                if (userWfs.isEmpty()) {
                    Text(
                        if (vm.wfImporting) stringResource(R.string.state_importing_long) else
                            stringResource(R.string.workflows_empty),
                        fontSize = 11.sp,
                        color = ImmersiveInkMuted,
                    )
                }
                if (vm.wfImporting) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ImmersiveInk)
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.state_importing), color = ImmersiveInkMuted, fontSize = 12.sp)
                    }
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
                    colors = ButtonDefaults.textButtonColors(contentColor = GlassDanger),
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

    // r1.4.0：设置分组弹窗（留空 = 移回未分组）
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

    // 长按工作流行 → 操作弹层
    wfMenu?.let { wf ->
        RowActionSheet(
            title = workflowLabel(wf),
            onDismiss = { wfMenu = null },
            actions = listOf(
                RowAction(stringResource(R.string.action_edit_params), Lucide.SlidersHorizontal) {
                    nav.push(Overlay.WorkflowCustomize(wf.id, Source.MODE_EDIT))
                },
                RowAction(stringResource(R.string.action_rename), Lucide.Pencil) { renameWf = wf.id to wf.displayName },
                RowAction(stringResource(R.string.wf_group_set), Lucide.FolderOpen) { groupWf = wf.id to wf.group },
                RowAction(stringResource(R.string.action_share), Lucide.Share2) { vm.exportWorkflow(wf.id) },
                RowAction(stringResource(R.string.action_delete), Lucide.Trash2, danger = true) { confirmDeleteWf = wf.id to wf.displayName },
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
                        Text(stringResource(R.string.skip_reasons), fontWeight = FontWeight.SemiBold, color = ImmersiveInk)
                        r.reasons.forEach { reason ->
                            Text("· $reason", fontSize = 12.sp, color = ImmersiveInkMuted)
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
 * 工作流列表行：
 * 点 = 设为当前，长按 = 操作弹层；行高/徽标样式沿用 r21 的紧凑规格。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorkflowRow(
    wf: ImportedWorkflowMeta,
    index: Int,
    isCur: Boolean,
    onSetCurrent: () -> Unit,
    onMenu: () -> Unit,
) {
    if (isBrandKit()) {
        val label = workflowLabel(wf)
        if (isFuji()) {
            // Fuji：帧号 01A… + 当前行绿对焦框 + ON
            val shape = RoundedCornerShape(2.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .clip(shape)
                    .then(
                        if (isCur) Modifier
                            .background(Color(0xFFEAF2EC))
                            .border(1.dp, FujiGreen, shape)
                        else Modifier,
                    )
                    .combinedClickable(onClick = onSetCurrent, onLongClick = onMenu)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    String.format(java.util.Locale.US, "%02dA", index + 1),
                    color = if (isCur) FujiGreen else kitInk3(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = kitNumeric(),
                    modifier = Modifier.width(36.dp),
                )
                Text(
                    label,
                    color = kitInk(),
                    fontWeight = if (isCur) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    if (isCur) "ON" else "·",
                    color = if (isCur) FujiGreen else kitInk3(),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = kitNumeric(),
                )
            }
        } else {
            // Claude：当前行 clay 星芒 + 宋体说明感的名字，其余行安静缩进
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .combinedClickable(onClick = onSetCurrent, onLongClick = onMenu)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isCur) {
                    KitSpark(size = 13.dp)
                    Spacer(Modifier.size(5.dp))
                    Text(
                        stringResource(R.string.badge_current),
                        color = kitAccent(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.size(7.dp))
                }
                Text(
                    label,
                    color = kitInk(),
                    fontWeight = if (isCur) FontWeight.SemiBold else FontWeight.Normal,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        return
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .combinedClickable(onClick = onSetCurrent, onLongClick = onMenu)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isCur) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        if (isClassic()) MaterialTheme.colorScheme.primaryContainer
                        else ImmersiveInk.copy(alpha = 0.10f),
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    stringResource(R.string.badge_current),
                    fontSize = 10.sp,
                    color = if (isClassic()) MaterialTheme.colorScheme.onPrimaryContainer else ImmersiveInk,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.size(6.dp))
        }
        Text(
            workflowLabel(wf),
            color = ImmersiveInk,
            fontWeight = if (isCur) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** 列表行长按后的操作弹层：标题 + 一列动作（危险操作用浅红）；点动作先关弹层再执行。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RowActionSheet(title: String, onDismiss: () -> Unit, actions: List<RowAction>) {
    GlassBottomSheet(onDismissRequest = onDismiss) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = ImmersiveInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
        Column(Modifier.navigationBarsPadding().padding(bottom = 8.dp)) {
            actions.forEach { a ->
                val tint = if (a.danger) GlassDanger else ImmersiveInkMuted
                ListItem(
                    headlineContent = { Text(a.label, color = if (a.danger) GlassDanger else ImmersiveInk) },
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
