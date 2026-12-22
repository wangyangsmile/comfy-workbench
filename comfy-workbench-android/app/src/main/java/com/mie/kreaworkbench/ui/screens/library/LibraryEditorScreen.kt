package com.mie.kreaworkbench.ui.screens.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Copy
import com.composables.icons.lucide.Images
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Star
import com.composables.icons.lucide.Trash2
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.data.library.LibraryEditorLoad
import com.mie.kreaworkbench.data.library.SaveTxtResult
import com.mie.kreaworkbench.data.workflows.ImportedWorkflowMeta
import com.mie.kreaworkbench.data.workflows.Specs
import com.mie.kreaworkbench.ui.components.GlassAlertDialog
import com.mie.kreaworkbench.ui.components.GlassCard
import com.mie.kreaworkbench.ui.components.LargeBarScaffold
import com.mie.kreaworkbench.ui.components.LocalToaster
import com.mie.kreaworkbench.ui.components.glassTextFieldColors
import com.mie.kreaworkbench.ui.components.notify
import com.mie.kreaworkbench.ui.locale.knownText
import com.mie.kreaworkbench.ui.locale.str
import com.mie.kreaworkbench.ui.locale.workflowLabel
import com.mie.kreaworkbench.ui.theme.DemoAccentWash
import com.mie.kreaworkbench.ui.theme.DemoWarm
import com.mie.kreaworkbench.ui.theme.DemoWarmWash
import com.mie.kreaworkbench.ui.theme.kitAccent
import com.mie.kreaworkbench.ui.theme.kitCard
import com.mie.kreaworkbench.ui.theme.kitDanger
import com.mie.kreaworkbench.ui.theme.kitHairline
import com.mie.kreaworkbench.ui.theme.kitInk
import com.mie.kreaworkbench.ui.theme.kitInk2
import com.mie.kreaworkbench.ui.theme.kitPaper
import com.mie.kreaworkbench.ui.theme.kitSunk
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File

/** 封面样式键存 definition.kwb_cover：空 = 墨绿浅底 + 首字，terra/sand = 色块，image = 自定义封面图。 */
@Composable
internal fun coverColor(cover: String): Color = when (cover) {
    "terra" -> DemoWarmWash
    "sand" -> kitSunk()
    else -> DemoAccentWash
}

/** 工作流封面块：有封面图显示图，否则色块 + 名称首字。列表卡与编辑页共用。 */
@Composable
internal fun WorkflowCover(
    wfId: String,
    name: String,
    cover: String,
    coverFile: File?,
    modifier: Modifier = Modifier,
    fontSize: Int = 17,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier.clip(shape).background(coverColor(cover)).border(1.dp, kitHairline(), shape),
        contentAlignment = Alignment.Center,
    ) {
        if (cover == "image" && coverFile != null && coverFile.isFile) {
            AsyncImage(
                model = coverFile,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                name.trim().take(1).ifBlank { "W" },
                color = if (cover == "terra") DemoWarm else kitAccent(),
                fontSize = fontSize.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

private data class SpecEdit(
    val index: Int,
    val label: String,
    val type: String,
    val isLora: Boolean,
)

/**
 * 工作流编辑页（v2.4.0，库页内全屏层，不走导航 overlay）：
 * 名称、备注/说明、封面（样式/图片）、默认参数、LoRA 栈概览、提示词模板、
 * 设为默认、复制、删除（确认弹窗）。保存走 LibraryModel.saveWorkflowEdit
 * （definition 附加键 + spec default），列表经 WorkflowStore 流自动同步。
 */
@Composable
fun WorkflowEditScreen(
    wf: ImportedWorkflowMeta,
    isCurrent: Boolean,
    vm: LibraryModel,
    onBack: () -> Unit,
    onEditParams: () -> Unit,
) {
    val toaster = LocalToaster.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var loading by remember(wf.id) { mutableStateOf(true) }
    var name by remember(wf.id) { mutableStateOf(wf.displayName) }
    var note by remember(wf.id) { mutableStateOf("") }
    var cover by remember(wf.id) { mutableStateOf("") }
    var group by remember(wf.id) { mutableStateOf(wf.group) }
    var specs by remember(wf.id) { mutableStateOf<List<SpecEdit>>(emptyList()) }
    val paramValues = remember(wf.id) { mutableStateMapOf<Int, String>() }
    var saving by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var coverVersion by remember { mutableStateOf(0) }

    LaunchedEffect(wf.id) {
        val def: JSONObject? = try {
            vm.workflowDefinition(wf.id)
        } catch (_: Exception) {
            null
        }
        if (def != null) {
            name = def.optString("display_name").ifBlank { wf.displayName }
            note = def.optString("kwb_note")
            cover = def.optString("kwb_cover")
            val arr = def.optJSONArray("user_facing_inputs")
            val list = mutableListOf<SpecEdit>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val spec = arr.optJSONObject(i) ?: continue
                    val type = Specs.type(spec)
                    val field = Specs.field(spec)
                    val cls = spec.optString("class_type")
                    val isLora = "lora" in cls.lowercase() || field == "lora_name"
                    list += SpecEdit(i, Specs.label(spec), type, isLora)
                    paramValues[i] = Specs.defaultText(spec)
                }
            }
            specs = list
        }
        loading = false
    }

    val pickCover = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            vm.saveCoverImage(wf.id, uri) { ok ->
                if (ok) {
                    cover = "image"
                    coverVersion++
                }
            }
        }
    }

    fun save() {
        if (saving || loading || name.isBlank()) return
        scope.launch {
            saving = true
            val ok = try {
                vm.saveWorkflowEdit(wf.id, name, note, cover, paramValues.toMap())
            } catch (_: Exception) {
                false
            }
            if (group.trim() != wf.group) vm.setWorkflowGroup(wf.id, group)
            saving = false
            if (ok) {
                notify(toaster, context, context.str(R.string.saved))
                onBack()
            } else {
                notify(toaster, context, context.str(R.string.lib_deleted))
                onBack()
            }
        }
    }

    Box(Modifier.fillMaxSize().background(kitPaper())) {
        LargeBarScaffold(
            title = stringResource(R.string.wf_edit_title),
            onBack = onBack,
            actions = {
                TextButton(
                    onClick = { save() },
                    enabled = !saving && !loading && name.isNotBlank(),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = kitAccent(),
                        disabledContentColor = kitInk2(),
                    ),
                ) {
                    Text(
                        if (saving) stringResource(R.string.state_saving) else stringResource(R.string.action_save),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
        ) { padding ->
            Column(
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 16.dp),
            ) {
                if (loading) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(Modifier.size(28.dp), color = kitAccent())
                    }
                } else {
                    // —— 封面 + 名称 ——
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            key(coverVersion) {
                                WorkflowCover(
                                    wfId = wf.id,
                                    name = name,
                                    cover = cover,
                                    coverFile = vm.coverFile(wf.id),
                                    modifier = Modifier.size(72.dp),
                                    fontSize = 22,
                                )
                            }
                            Spacer(Modifier.size(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.wf_cover),
                                    fontSize = 13.sp,
                                    color = kitInk2(),
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("", "terra", "sand").forEach { style ->
                                        val on = cover == style
                                        Box(
                                            Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(coverColor(style))
                                                .border(
                                                    if (on) 2.dp else 1.dp,
                                                    if (on) kitAccent() else kitHairline(),
                                                    CircleShape,
                                                )
                                                .clickable { cover = style },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (on) Icon(Lucide.Check, null, tint = kitAccent(), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Box(
                                        Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(kitCard())
                                            .border(
                                                if (cover == "image") 2.dp else 1.dp,
                                                if (cover == "image") kitAccent() else kitHairline(),
                                                CircleShape,
                                            )
                                            .clickable { pickCover.launch("image/*") },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Lucide.Images, stringResource(R.string.wf_cover_pick), tint = kitInk2(), modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (cover == "image") {
                                    TextButton(
                                        onClick = {
                                            vm.removeCoverImage(wf.id)
                                            cover = ""
                                            coverVersion++
                                        },
                                        colors = ButtonDefaults.textButtonColors(contentColor = kitDanger()),
                                    ) { Text(stringResource(R.string.wf_cover_remove), fontSize = 13.sp) }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.display_name)) },
                            singleLine = true,
                            colors = glassTextFieldColors(),
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = group,
                            onValueChange = { group = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.wf_group_label)) },
                            placeholder = { Text(stringResource(R.string.wf_group_hint)) },
                            singleLine = true,
                            colors = glassTextFieldColors(),
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
                            label = { Text(stringResource(R.string.wf_note)) },
                            placeholder = { Text(stringResource(R.string.wf_note_hint)) },
                            colors = glassTextFieldColors(),
                        )
                    }
                    Spacer(Modifier.height(16.dp))

                    // —— 设为默认 / 复制 ——
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Lucide.Star,
                                null,
                                tint = if (isCurrent) DemoWarm else kitInk2(),
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.size(10.dp))
                            Text(
                                if (isCurrent) stringResource(R.string.wf_is_default) else stringResource(R.string.wf_set_default),
                                fontSize = 15.sp,
                                color = kitInk(),
                                modifier = Modifier.weight(1f),
                            )
                            if (!isCurrent) {
                                OutlinedButton(
                                    onClick = { vm.setWorkflow(wf.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = kitAccent()),
                                ) { Text(stringResource(R.string.wf_set_default), fontSize = 13.sp) }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Lucide.Copy, null, tint = kitInk2(), modifier = Modifier.size(20.dp))
                            Spacer(Modifier.size(10.dp))
                            Text(
                                stringResource(R.string.action_copy),
                                fontSize = 15.sp,
                                color = kitInk(),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = {
                                    vm.copyWorkflow(wf.id) { ok ->
                                        notify(
                                            toaster, context,
                                            context.str(if (ok) R.string.copy_created else R.string.import_failed),
                                        )
                                        if (ok) onBack()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = kitAccent()),
                            ) { Text(stringResource(R.string.action_copy), fontSize = 13.sp) }
                        }
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = onEditParams) {
                            Text(stringResource(R.string.action_edit_params), fontSize = 13.sp, color = kitAccent())
                        }
                    }
                    Spacer(Modifier.height(16.dp))

                    // —— LoRA 栈概览（只读，改栈去生成页/参数配置） ——
                    GlassCard {
                        Text(
                            stringResource(R.string.wf_lora_stack),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = kitInk(),
                        )
                        Spacer(Modifier.height(8.dp))
                        val loras = specs.filter { it.isLora }
                        if (loras.isEmpty()) {
                            Text(stringResource(R.string.wf_no_lora), fontSize = 13.sp, color = kitInk2())
                        } else {
                            loras.forEach { spec ->
                                Row(
                                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        knownText(spec.label),
                                        fontSize = 13.sp,
                                        color = kitInk2(),
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        paramValues[spec.index].orEmpty().substringAfterLast('/'),
                                        fontSize = 13.sp,
                                        color = kitInk(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))

                    // —— 提示词模板 ——
                    val promptSpecs = specs.filter { it.type == "prompt_pool" }
                    if (promptSpecs.isNotEmpty()) {
                        GlassCard {
                            Text(
                                stringResource(R.string.wf_prompt_template),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = kitInk(),
                            )
                            promptSpecs.forEach { spec ->
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = paramValues[spec.index].orEmpty(),
                                    onValueChange = { paramValues[spec.index] = it },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 88.dp),
                                    label = { Text(knownText(spec.label)) },
                                    colors = glassTextFieldColors(),
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }

                    // —— 默认参数 ——
                    GlassCard {
                        Text(
                            stringResource(R.string.wf_default_params),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = kitInk(),
                        )
                        val editable = specs.filter {
                            it.type in setOf("text", "select", "model", "int", "float", "bool", "int_random") && !it.isLora
                        }
                        if (editable.isEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text(stringResource(R.string.wf_no_params), fontSize = 13.sp, color = kitInk2())
                        }
                        editable.forEach { spec ->
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = paramValues[spec.index].orEmpty(),
                                onValueChange = { paramValues[spec.index] = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text(knownText(spec.label)) },
                                singleLine = true,
                                colors = glassTextFieldColors(),
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))

                    // —— 删除 ——
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = kitDanger()),
                    ) {
                        Icon(Lucide.Trash2, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.action_delete), fontSize = 15.sp)
                    }
                    Spacer(Modifier.height(24.dp))
                    Spacer(Modifier.navigationBarsPadding())
                }
            }
        }
    }

    if (confirmDelete) {
        GlassAlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_workflow_title)) },
            text = { Text(stringResource(R.string.delete_workflow_body, workflowLabel(wf))) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        vm.deleteWorkflow(wf.id)
                        onBack()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = kitDanger()),
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

/**
 * txt 提示词库编辑器：顶部 取消（返回不落盘）/ 保存，正文可滚动大号文本框。
 * 预填 = 该库 entries 的 prompt 按 "\n\n" 拼接；保存走 saveTxtLibrary。
 * v2.4.0：暖纸底 + 白卡面板，墨字体系。
 */
@Composable
fun LibraryEditorScreen(
    libId: String,
    onBack: () -> Unit,
    vm: LibraryModel = viewModel(),
) {
    val toaster = LocalToaster.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var loading by remember { mutableStateOf(true) }
    var libName by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var inlineError by remember { mutableStateOf<String?>(null) }
    val editorTitle = stringResource(R.string.editor_title)

    LaunchedEffect(libId) {
        when (val r = vm.loadEditor(libId)) {
            is LibraryEditorLoad.Ready -> {
                libName = r.name
                text = r.text
            }
            LibraryEditorLoad.Missing -> {
                notify(toaster, context, context.str(R.string.editor_missing))
                onBack()
            }
            LibraryEditorLoad.TooBig -> {
                notify(toaster, context, context.str(R.string.editor_too_big))
                onBack()
            }
        }
        loading = false
    }

    fun save() {
        if (saving || loading) return
        scope.launch {
            saving = true
            val r = try {
                vm.saveTxtLibrary(libId, text)
            } catch (e: Exception) {
                SaveTxtResult.Error(e.message ?: e.javaClass.simpleName)
            }
            saving = false
            when (r) {
                SaveTxtResult.Ok -> {
                    notify(toaster, context, context.str(R.string.saved))
                    onBack()
                }
                is SaveTxtResult.TooLong -> inlineError = context.str(R.string.entry_too_long, r.index)
                SaveTxtResult.Missing -> {
                    notify(toaster, context, context.str(R.string.lib_deleted))
                    onBack()
                }
                is SaveTxtResult.Error -> inlineError = context.str(R.string.save_failed, r.message)
            }
        }
    }

    Box(Modifier.fillMaxSize().background(kitPaper())) {
        LargeBarScaffold(
            title = knownText(libName).ifBlank { editorTitle },
            onBack = onBack,
            actions = {
                TextButton(
                    onClick = { save() },
                    enabled = !saving && !loading,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = kitAccent(),
                        disabledContentColor = kitInk2(),
                    ),
                ) {
                    Text(
                        if (saving) stringResource(R.string.state_saving) else stringResource(R.string.action_save),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
        ) { padding ->
            Column(
                Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .imePadding(),
            ) {
                if (loading) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(Modifier.size(28.dp), color = kitAccent())
                    }
                } else {
                    inlineError?.let {
                        Text(
                            it,
                            color = kitDanger(),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                    }
                    val scroll = rememberScrollState()
                    val panelShape = RoundedCornerShape(16.dp)
                    CompositionLocalProvider(
                        LocalTextSelectionColors provides TextSelectionColors(
                            handleColor = kitAccent(),
                            backgroundColor = DemoAccentWash,
                        ),
                    ) {
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(panelShape)
                                .background(kitCard())
                                .border(1.dp, kitHairline(), panelShape)
                                .verticalScroll(scroll)
                                .navigationBarsPadding()
                                .padding(16.dp),
                        ) {
                            if (text.isEmpty()) {
                                Text(
                                    stringResource(R.string.editor_hint),
                                    color = kitInk2(),
                                    fontSize = 15.sp,
                                )
                            }
                            BasicTextField(
                                value = text,
                                onValueChange = {
                                    text = it
                                    inlineError = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = TextStyle(color = kitInk(), fontSize = 15.sp),
                                cursorBrush = SolidColor(kitAccent()),
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}
