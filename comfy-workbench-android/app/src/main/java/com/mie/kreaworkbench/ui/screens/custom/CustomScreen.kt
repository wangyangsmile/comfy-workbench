@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.mie.kreaworkbench.ui.screens.custom

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.ArrowUp
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.ClipboardCopy
import com.composables.icons.lucide.ClipboardPaste
import com.composables.icons.lucide.Images
import com.composables.icons.lucide.Layers2
import com.composables.icons.lucide.Library
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Maximize2
import com.composables.icons.lucide.X
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.Video
import com.mie.kreaworkbench.data.workflows.Specs
import com.mie.kreaworkbench.data.workflows.ImportedWorkflowMeta
import com.mie.kreaworkbench.service.line
import com.mie.kreaworkbench.service.ForceClearOutcome
import com.mie.kreaworkbench.service.queuedLooksStuck
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.mie.kreaworkbench.data.db.ImageRow
import com.mie.kreaworkbench.ui.components.ChromeFade
import com.mie.kreaworkbench.ui.components.GlassAlertDialog
import com.mie.kreaworkbench.ui.components.GlassBottomSheet
import com.mie.kreaworkbench.ui.components.GlassCard
import com.mie.kreaworkbench.ui.components.GlassDropdownMenu
import com.mie.kreaworkbench.ui.components.GlassPopup
import com.mie.kreaworkbench.ui.components.LocalToaster
import com.mie.kreaworkbench.ui.components.notify
import com.mie.kreaworkbench.ui.components.suppressIme
import com.mie.kreaworkbench.ui.components.glassSwitchColors
import com.mie.kreaworkbench.ui.motion.ErrorHaptic
import com.mie.kreaworkbench.ui.motion.JobHaptics
import com.mie.kreaworkbench.ui.motion.LocalExtraBottom
import com.mie.kreaworkbench.ui.motion.buzz
import com.mie.kreaworkbench.service.jobProgress
import com.mie.kreaworkbench.service.pickProgressJob
import com.mie.kreaworkbench.ui.screens.gen.BatchPicker
import com.mie.kreaworkbench.ui.screens.gen.capsuleHint
import com.mie.kreaworkbench.ui.screens.gen.capsuleStatus
import com.mie.kreaworkbench.ui.theme.kitAccent
import com.mie.kreaworkbench.ui.theme.kitCard
import com.mie.kreaworkbench.ui.theme.kitDanger
import com.mie.kreaworkbench.ui.theme.kitHairline
import com.mie.kreaworkbench.ui.theme.kitInk
import com.mie.kreaworkbench.ui.theme.kitInk2
import com.mie.kreaworkbench.ui.theme.kitInk3
import com.mie.kreaworkbench.ui.theme.kitPaper
import com.mie.kreaworkbench.ui.theme.kitSunk
import com.mie.kreaworkbench.ui.theme.SystemBarAppearance
import org.json.JSONObject
import com.mie.kreaworkbench.ui.screens.gen.VideoThumbCell
import com.mie.kreaworkbench.KreaApp
import com.mie.kreaworkbench.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 生成页的分工：text/prompt_pool/image_sizes/int_random/file:image/file:video；model/select/int/float/bool 在设置页。 */
private val GEN_TYPES = setOf("text", "prompt_pool", "image_sizes", "int_random", "file:image", "file:video")

@Composable
fun CustomScreen(
    workflowId: String,
    pendingPath: String?,
    pendingWorkflowId: String?,
    onConsumePending: () -> Unit,
    onPreviewClick: (Int) -> Unit = {},
    /** r1.3.3：生成页顶部「流」按钮——进入工作流/库页（原刷新钮位置）。 */
    onOpenFlows: () -> Unit = {},
    /** 底栏四 tab 已覆盖设置/相册入口，顶栏不再重复；参数保留兼容导航调用。 */
    onOpenSettings: () -> Unit = {},
    onOpenGallery: () -> Unit = {},
    /** v2.2.0：LoRA 库入口（顶栏相册左侧）。 */
    onOpenLora: () -> Unit = {},
    /** r1.0（Comfy）：提示词框内的工作流下拉——列表、切换、增加（去库页导入）、修改（编辑参数）。 */
    workflows: List<ImportedWorkflowMeta> = emptyList(),
    onSwitchWorkflow: (String) -> Unit = {},
    onAddWorkflow: () -> Unit = {},
    onEditWorkflow: (String) -> Unit = {},
    vm: CustomModel = viewModel(),
    // r55：生成页 chrome（底栏生成/齿轮/胶囊/摘要 + 顶部表单区）显隐。即时预览大图态
    // 单击根背景时由 AppNav 切换；false = 全藏（对标图库看大图，但不进 Viewer）。默认 true。
    chromeVisible: Boolean = true,
) {
    // 「用于图生图」：pending 往往比 currentWorkflow 先到。id 还没对上时不消费，
    // 否则紧接着的 bind() 会把刚填的参考图清掉。对上之后先 bind 再填。
    LaunchedEffect(workflowId, pendingPath, pendingWorkflowId) {
        val path = pendingPath
        if (!path.isNullOrBlank() && workflowId == pendingWorkflowId) {
            vm.bind(workflowId)
            vm.usePath(path)
            onConsumePending()
        } else {
            vm.bind(workflowId)
        }
    }
    val s by vm.settings.collectAsState()
    val jobs by vm.live.collectAsState()
    val mine = jobs.filter { it.mode == "custom" }
    // r21 队列进度修：snapshot 按 createdAt 降序，最新排队任务排在最前；旧写法
    // firstOrNull{非终态} 会先命中 queued，把仍在跑的 running 进度盖成「排队中」。
    // r51：选取规则抽到 service.pickProgressJob，与 AppNav 根背景预览盖层共用同一条。
    val progressJob = pickProgressJob(mine)
    val progressBar = progressJob?.jobProgress()
    val progressIndeterminate = progressBar?.indeterminate == true || progressJob?.phase == "queued"
    // 进度跟的之外还有几个在排队（跑一张时再点生成的场景），供底栏给短提示
    // （排队不是终态，对 mine 直接计数与旧的 active 过滤等价）
    val queuedExtra = if (progressJob != null) mine.count { it.clientJobId != progressJob.clientJobId && it.phase == "queued" } else 0
    // 提交 400 等失败原先被滤掉，服务随即停、界面没有任何提示。没有进行中任务时，
    // 最新一条若是失败就在底栏留一行错误状态（r21 前是顶部大卡片）。
    val failedJob = if (progressJob == null) mine.firstOrNull()?.takeIf { it.phase == "failed" } else null
    val haptic = LocalHapticFeedback.current
    JobHaptics(mine)
    ErrorHaptic(vm.message)
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.generateFromButton() }
    var sheet by remember { mutableStateOf(false) }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.useUri(uri)
    }
    // 参考视频（round17）：系统选择器只显示视频；图库来源走底部弹窗 videoSheet
    val pickVideo = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.useVideoUri(uri)
    }
    var videoSheet by remember { mutableStateOf(false) }
    val total = vm.totalCount()
    // r1.2：高级抽卡下线，单次张数上限固定 8（旧的 10 张设置被夹回 8）。
    val overLimit = total > 8
    LaunchedEffect(vm.batchSize) {
        if (vm.batchSize > 8) {
            vm.setBatch(8)
            vm.persist()
        }
    }
    var paramsOpen by remember { mutableStateOf(false) }
    var loraOpen by remember { mutableStateOf(false) }
    var promptOpen by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }
    var promptExpanded by remember { mutableStateOf(false) }
    // v2.1.3：没有文本节点的工作流（如放大器/图生图）也显示输入框；文本只留在本层，不提交。
    var freePrompt by rememberSaveable { mutableStateOf("") }
    var cancelAsk by remember { mutableStateOf(false) }
    // r44：排队/运行太久的一次性「卡住了」提示（同一任务只弹一次）+ 卡住判定的定时时间源
    var stallAsk by remember { mutableStateOf<String?>(null) }
    val stallNotified = remember { HashSet<String>() }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(progressJob?.clientJobId) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(15_000)
        }
    }
    val stalledJob = progressJob?.takeIf { it.stalledSince > 0L }
    LaunchedEffect(stalledJob?.clientJobId) {
        val id = stalledJob?.clientJobId ?: return@LaunchedEffect
        if (id !in stallNotified) {
            stallNotified.add(id)
            stallAsk = id
        }
    }
    val uiCtx = LocalContext.current
    val appCtx = uiCtx.applicationContext as KreaApp
    val toaster = LocalToaster.current
    // 「强制清空队列」共用出口：本地全部收掉 + 清当前服务器队列，结果 toast（文案复用设置页那三条）
    val forceClearAll: () -> Unit = {
        appCtx.container.engine.forceCancelAll(clearServerQueue = true) { outcome ->
            val msg = when (outcome) {
                ForceClearOutcome.CLEARED -> uiCtx.getString(R.string.force_clear_done)
                ForceClearOutcome.SERVER_UNREACHABLE -> uiCtx.getString(R.string.force_clear_unreachable)
                ForceClearOutcome.SERVER_STILL_BUSY -> uiCtx.getString(R.string.force_clear_still_busy)
            }
            notify(toaster, uiCtx, msg)
        }
    }
    val focus = LocalFocusManager.current
    val view = LocalView.current
    // 参数类（尺寸/种子/张数/视频参数/进阶）进「更多设置」。
    // 提示词卡固定在底部一屏内；负向、参考图/视频留在预览区。
    // v2.0.1：主提示词候选不按 tier 排除（图生图等导入定义里 prompt 可能被标成 advanced，
    // 之前会把唯一提示词槽过滤掉 → 没有输入框也没有生图按钮）；次级提示词仍排除 advanced。
    val promptPool = vm.specs.filter {
        Specs.type(it) in setOf("text", "prompt_pool") && !it.optBoolean("kwb_negative")
    }
    val prompts = promptPool.filter { Specs.tier(it) != "advanced" }
    val negatives = vm.specs.filter { it.optBoolean("kwb_negative") }
    val images = vm.specs.filter { Specs.type(it) == "file:image" && Specs.tier(it) != "advanced" }
    val videos = vm.specs.filter { Specs.type(it) == "file:video" && Specs.tier(it) != "advanced" }
    val sizes = vm.specs.filter { Specs.type(it) == "image_sizes" && Specs.tier(it) != "advanced" }
    val genInts = vm.specs.filter { Specs.type(it) in setOf("int", "float") && it.optBoolean("kwb_gen") }
    val seeds = vm.specs.filter { Specs.type(it) == "int_random" && Specs.tier(it) != "advanced" }
    val advanced = vm.specs.filter {
        Specs.tier(it) == "advanced" && Specs.type(it) in GEN_TYPES && !it.optBoolean("kwb_negative")
    }
    val media = vm.mediaResults()
    val mainKey = vm.mainPromptKey()
    val mainPromptSpec = promptPool.firstOrNull { Specs.key(it) == mainKey }
        ?: promptPool.firstOrNull { Specs.exampleKey(it) == "prompt" }
        ?: promptPool.firstOrNull()
    val mainSpecKey = mainPromptSpec?.let { Specs.key(it) }
    val otherPrompts = prompts.filter { Specs.key(it) != mainSpecKey }
    // 模型卡（齿轮弹层 ②）：复用设置页同一套 model spec 规则。r1.3.0 起不再有底部快捷胶囊。
    val modelSpecs = vm.specs.filter { Specs.type(it) == "model" }.sortedBy { Specs.modelTier(it) }
    val modelHead = modelSpecs.filter { Specs.modelTier(it) < 4 }
    val modelTail = modelSpecs.filter { Specs.modelTier(it) >= 4 }
    // LoRA 单加载器（无对应 model spec 的）+ 所有 LoRA 开关
    val loraExtra = vm.loraEntries.filter { entry -> vm.specs.none { vm.loraEntryForSpec(it) == entry } }
    val stackNodes = vm.stackNodes
    // 采样参数（select/int/float/bool，非视频参数、非自动接管的 LoRA 强度）
    val paramSpecs = vm.specs.filter {
        Specs.type(it) in setOf("select", "int", "float", "bool") && !it.optBoolean("kwb_gen") &&
            Specs.key(it) !in vm.loraManaged
    }
    val clipboard = LocalClipboardManager.current
    // 「粘贴替换」：一键清空主提示词并粘入系统剪贴板；剪贴板为空时不清空已有提示词，只提示。
    val clearAndPaste: () -> Unit = {
        val key = mainSpecKey
        val clip = clipboard.getText()?.text.orEmpty()
        if (clip.isBlank()) {
            notify(toaster, uiCtx, uiCtx.getString(R.string.prompt_paste_empty))
        } else {
            if (key != null) {
                vm.setText(key, clip, Specs.maxChars(mainPromptSpec))
                vm.persist()
            } else {
                freePrompt = clip
            }
            notify(toaster, uiCtx, uiCtx.getString(R.string.prompt_paste_done))
        }
    }

    // 统一实心浅色：暖纸底整页固定布局（一屏不滚动，预览区 weight 吃剩余高度）
    Column(Modifier.fillMaxSize().background(kitPaper())) {
        GenStage(
            vm = vm,
            media = media,
            textRows = vm.textResults(),
            negatives = negatives,
            images = images,
            videos = videos,
            liveFrame = if (s.livePreviewEnabled) {
                progressJob?.takeIf { it.phase == "running" || it.phase == "downloading" }?.preview
            } else {
                null
            },
            progressing = progressJob != null,
            progressFraction = progressBar?.bar ?: -1f,
            progressIndeterminate = progressIndeterminate,
            onPreviewClick = onPreviewClick,
            onPickImage = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onPickGallery = { sheet = true },
            onPickVideo = { pickVideo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
            onPickVideoGallery = { videoSheet = true },
            onOpenFlows = onOpenFlows,
            workflowId = workflowId,
            displayName = vm.displayName,
            workflows = workflows,
            onSwitchWorkflow = onSwitchWorkflow,
            onOpenLora = onOpenLora,
            modifier = Modifier.weight(1f),
        )
        // —— 底部固定区：状态行 + 提示词卡（边距 16），页面本身不滚动 ——
        ChromeFade(visible = chromeVisible) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = LocalExtraBottom.current + 8.dp),
            ) {
                if (failedJob != null) {
                    // 没有进行中任务时，最新一条若是失败，提示词卡上方显示错误条（整条可点开完整报错）。
                    var detailAsk by remember { mutableStateOf<Triple<String, String?, String?>?>(null) }
                    val ctx = LocalContext.current
                    val failedLine = failedJob.line(ctx)
                    val barShape = RoundedCornerShape(12.dp)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clip(barShape)
                            .background(kitCard())
                            .border(1.dp, kitDanger(), barShape)
                            .clickable {
                                detailAsk = Triple(failedJob.error, failedJob.errorDetail, failedJob.rawError)
                            }
                            .semantics(mergeDescendants = true) {}
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Lucide.CircleAlert,
                                null,
                                tint = kitDanger(),
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                failedLine,
                                fontSize = 13.sp,
                                color = kitInk(),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(R.string.err_detail_open),
                                fontSize = 11.sp,
                                color = kitDanger(),
                                maxLines = 1,
                            )
                        }
                    }
                    detailAsk?.let { (err, det, raw) ->
                        ErrorDetailDialog(error = err, detail = det, raw = raw, onDismiss = { detailAsk = null })
                    }
                }
                if (vm.message.isNotBlank()) {
                    Text(
                        vm.message,
                        color = kitDanger(),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                // 生成中状态行（进度百分比 + 轻点/长按说明），固定一行不挤占预览太多
                if (progressJob != null) {
                    val statusText = capsuleStatus(progressJob, queuedExtra, uiCtx)
                    val hintText = if (
                        queuedLooksStuck(progressJob.phase, progressJob.phaseSince, nowMs) ||
                        progressJob.stalledSince > 0L
                    ) {
                        uiCtx.getString(R.string.queue_stuck_hint)
                    } else {
                        capsuleHint(progressJob, uiCtx)
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            statusText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = kitAccent(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (hintText.isNotBlank()) {
                            Text(
                                hintText,
                                fontSize = 11.sp,
                                color = kitInk3(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                // 提示词卡（无论工作流有没有文本槽都显示）+ 操作行，全部一屏内可见
                run {
                    val generatingNow = progressJob != null
                    val canEnqueueNow = !vm.submitting && !overLimit && !vm.loading
                    PromptCard(
                        value = if (mainSpecKey != null) vm.textValues[mainSpecKey].orEmpty() else freePrompt,
                        onValueChange = {
                            if (mainSpecKey != null && mainPromptSpec != null) {
                                vm.setText(mainSpecKey, it, Specs.maxChars(mainPromptSpec))
                                vm.persist()
                            } else {
                                freePrompt = it
                            }
                        },
                        placeholder = mainPromptSpec?.let { Specs.defaultText(it) }.orEmpty()
                            .ifBlank { stringResource(R.string.prompt_placeholder) },
                        submitting = vm.submitting,
                        enabled = !vm.loading && (generatingNow || canEnqueueNow),
                        dimmed = !generatingNow && !canEnqueueNow,
                        onExpand = { promptExpanded = true },
                        onPaste = clearAndPaste,
                        onParams = { paramsOpen = true },
                        onLora = { loraOpen = true },
                        onSend = {
                            val job = progressJob
                            if (job?.phase == "paused") {
                                vm.resume(job.clientJobId)
                            } else if (job?.phase == "downloading" && job.downloadFailed) {
                                vm.retryDownload(job.clientJobId)
                            } else if (job?.phase == "queued") {
                                cancelAsk = true
                            } else if (canEnqueueNow) {
                                val app = vm.getApplication<android.app.Application>()
                                val need = Build.VERSION.SDK_INT >= 33 && s.notifyEnabled &&
                                    ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                                if (need) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else vm.generateFromButton()
                            }
                        },
                        onLongPress = if (generatingNow) {
                            {
                                haptic.buzz(HapticFeedbackType.LongPress)
                                cancelAsk = true
                            }
                        } else {
                            null
                        },
                    )
                    if (otherPrompts.isNotEmpty()) {
                        Text(
                            stringResource(R.string.other_prompts, otherPrompts.size),
                            fontSize = 11.sp,
                            color = kitInk2(),
                            modifier = Modifier
                                .align(Alignment.End)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { promptOpen = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }

    // 满 10 秒且上传还在跑：继续 / 压缩。上传已经失败：压缩 / 取消。点外面分别等于继续、取消。
    val askJob = mine.firstOrNull { it.phase == "upload_ask" || it.phase == "upload_fail_ask" }
    if (askJob != null) {
        val running = askJob.phase == "upload_ask"
        GlassAlertDialog(
            onDismissRequest = { vm.answerUploadAsk(askJob.clientJobId, false) },
            title = { Text(if (running) stringResource(R.string.upload_slow_title) else stringResource(R.string.upload_fail_title)) },
            text = {
                Text(
                    if (running) {
                        stringResource(R.string.upload_slow_body)
                    } else {
                        askJob.error.ifBlank { stringResource(R.string.upload_fail_body) }
                    },
                )
            },
            confirmButton = {
                if (running) {
                    TextButton(onClick = { vm.answerUploadAsk(askJob.clientJobId, false) }) { Text(stringResource(R.string.action_keep_upload)) }
                } else {
                    TextButton(onClick = { vm.answerUploadAsk(askJob.clientJobId, true) }) { Text(stringResource(R.string.action_compress)) }
                }
            },
            dismissButton = {
                if (running) {
                    TextButton(onClick = { vm.answerUploadAsk(askJob.clientJobId, true) }) { Text(stringResource(R.string.action_compress)) }
                } else {
                    TextButton(onClick = { vm.answerUploadAsk(askJob.clientJobId, false) }) { Text(stringResource(R.string.action_cancel)) }
                }
            },
        )
    }

    if (sheet) {
        GlassBottomSheet(onDismissRequest = { sheet = false }) {
            Text(
                stringResource(R.string.pick_from_gallery),
                modifier = Modifier.padding(16.dp),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = kitInk(),
            )
            // 护栏（direct12）：只给图片行——文本行无文件、视频不能当参考图，都不进网格
            val pickerRows = vm.pickerImages()
            if (pickerRows.isEmpty()) {
                Text(stringResource(R.string.gallery_empty_short), modifier = Modifier.padding(16.dp), color = kitInk2())
            }
            LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.height(360.dp).padding(8.dp)) {
                items(pickerRows, key = { it.id }) { img ->
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current).data(File(img.localPath)).size(360).crossfade(true).build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .animateItem()
                            .padding(4.dp)
                            .size(110.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                vm.usePath(img.localPath)
                                sheet = false
                            },
                    )
                }
            }
        }
    }

    if (videoSheet) {
        GlassBottomSheet(onDismissRequest = { videoSheet = false }) {
            Text(
                stringResource(R.string.pick_video_from_gallery),
                modifier = Modifier.padding(16.dp),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = kitInk(),
            )
            // 护栏（round17）：只列还存在的视频行——文本行 / 图片行 / localPath 为空或文件已丢的行都不进网格
            val videoRows = vm.pickerVideos()
            if (videoRows.isEmpty()) {
                Text(stringResource(R.string.gallery_empty_videos), modifier = Modifier.padding(16.dp), color = kitInk2())
            }
            LazyVerticalGrid(columns = GridCells.Fixed(3), modifier = Modifier.height(360.dp).padding(8.dp)) {
                items(videoRows, key = { it.id }) { img ->
                    // 点格子只选中不播放；VideoThumbCell 原样复用（画廊 / 任务卡同款首帧 + 时长角标）
                    Box(
                        Modifier
                            .animateItem()
                            .padding(4.dp)
                            .size(110.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                vm.useVideoPath(img.localPath)
                                videoSheet = false
                            },
                    ) {
                        VideoThumbCell(img)
                    }
                }
            }
        }
    }

    if (cancelAsk && progressJob != null) {
        val jobId = progressJob.clientJobId
        // r44：卡住（排队太久或长时间无进展）时弹窗多一段说明 + 一个「强制清空队列」；未卡住与 r43 一致
        val stuck = queuedLooksStuck(progressJob.phase, progressJob.phaseSince, nowMs) || progressJob.stalledSince > 0L
        GlassAlertDialog(
            onDismissRequest = { cancelAsk = false },
            title = { Text(stringResource(R.string.cancel_gen_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.cancel_gen_body))
                    if (stuck) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (progressJob.stalledSince > 0L) {
                                stringResource(R.string.queue_stuck_dialog_body)
                            } else {
                                stringResource(R.string.queue_stuck_hint)
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    cancelAsk = false
                    vm.cancel(jobId)
                }) { Text(stringResource(R.string.cancel_gen_confirm), color = kitDanger()) }
            },
            dismissButton = {
                if (stuck) {
                    Row {
                        TextButton(onClick = {
                            cancelAsk = false
                            forceClearAll()
                        }) { Text(stringResource(R.string.queue_stuck_force_clear), color = kitDanger()) }
                        TextButton(onClick = { cancelAsk = false }) { Text(stringResource(R.string.cancel_gen_dismiss)) }
                    }
                } else {
                    TextButton(onClick = { cancelAsk = false }) { Text(stringResource(R.string.cancel_gen_dismiss)) }
                }
            },
        )
    }

    // r44 看门狗：长时间无进展只提示一次，强制清空或继续等待都由用户决定（不自动动手）
    stallAsk?.let {
        GlassAlertDialog(
            onDismissRequest = { stallAsk = null },
            title = { Text(stringResource(R.string.queue_stuck_dialog_title)) },
            text = { Text(stringResource(R.string.queue_stuck_dialog_body)) },
            confirmButton = {
                TextButton(onClick = {
                    stallAsk = null
                    forceClearAll()
                }) { Text(stringResource(R.string.queue_stuck_force_clear), color = kitDanger()) }
            },
            dismissButton = {
                TextButton(onClick = { stallAsk = null }) { Text(stringResource(R.string.queue_stuck_wait)) }
            },
        )
    }

    // 其他提示词（非主提示词槽）：小入口进底部弹层逐项编辑
    if (promptOpen && otherPrompts.isNotEmpty()) {
        GlassBottomSheet(onDismissRequest = { promptOpen = false }) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    stringResource(R.string.prompt_edit_title),
                    modifier = Modifier.padding(vertical = 8.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = kitInk(),
                )
                otherPrompts.forEach { spec ->
                    SpecRow(
                        vm, spec,
                        { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        { sheet = true },
                        cardTitle = R.string.label_prompt,
                    )
                }
            }
        }
    }

    // 全屏编辑主提示词：提示词卡右上角放大按钮进这里（无提示词库入口）
    if (promptExpanded) {
        val pKey = mainSpecKey
        val pSpec = mainPromptSpec
        val pFocus = remember { FocusRequester() }
        val closeEditor = {
            focus.clearFocus(force = true)
            promptExpanded = false
        }
        GlassBottomSheet(onDismissRequest = { closeEditor() }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.prompt_edit_title),
                        color = kitInk(),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    PasteReplaceChip(onClick = clearAndPaste)
                    Spacer(Modifier.width(8.dp))
                    SheetCloseButton { closeEditor() }
                }
                GlassCard(padding = 12.dp) {
                    val current = if (pKey != null) vm.textValues[pKey].orEmpty() else freePrompt
                    BasicTextField(
                        value = current,
                        onValueChange = {
                            if (pKey != null && pSpec != null) {
                                vm.setText(pKey, it, Specs.maxChars(pSpec))
                                vm.persist()
                            } else {
                                freePrompt = it
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 320.dp)
                            .focusRequester(pFocus),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = kitInk(),
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                        ),
                        cursorBrush = SolidColor(kitAccent()),
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxWidth()) {
                                if (current.isEmpty()) {
                                    Text(
                                        pSpec?.let { Specs.defaultText(it) }.orEmpty()
                                            .ifBlank { stringResource(R.string.prompt_placeholder) },
                                        color = kitInk2(),
                                        fontSize = 15.sp,
                                        lineHeight = 22.sp,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                }
            }
        }
        LaunchedEffect(Unit) { runCatching { pFocus.requestFocus() } }
    }

    // 更多设置（mockup ②）：实色面板 + 标题/关闭 X + 五组小标签（r1.3.0 删掉黑底白字序号），每组内嵌白卡
    if (paramsOpen) {
        GlassBottomSheet(onDismissRequest = { paramsOpen = false }) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 18.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.more_settings),
                            color = kitInk(),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        SheetCloseButton { paramsOpen = false }
                    }
                    // 即时预览
                    SheetGroupLabel(stringResource(R.string.settings_live_preview))
                    GlassCard(padding = 12.dp) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                stringResource(R.string.settings_live_preview),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = kitInk(),
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = s.livePreviewEnabled,
                                onCheckedChange = { vm.setLivePreview(it) },
                                colors = glassSwitchColors(),
                            )
                        }
                    }
                    // 模型：扩散模型 → 文本编码器 → VAE → LoRA 开关 → 其它模型
                    Spacer(Modifier.height(8.dp))
                    SheetGroupLabel(stringResource(R.string.label_model))
                    GlassCard(padding = 12.dp) {
                        if (vm.choicesFromCache) {
                            Text(stringResource(R.string.choice_cache_stale), fontSize = 11.sp, color = kitInk2())
                        }
                        if (vm.loading) {
                            Spacer(Modifier.height(6.dp))
                            ContainedLoadingIndicator(Modifier.size(28.dp))
                        }
                        if (vm.specs.isEmpty() && !vm.loading) {
                            Text(stringResource(R.string.workflows_empty), fontSize = 11.sp, color = kitInk2())
                        }
                        modelHead.forEach { spec -> SpecRow(vm, spec, {}, {}) }
                        modelTail.forEach { spec -> SpecRow(vm, spec, {}, {}) }
                    }
                    // 尺寸和张数
                    Spacer(Modifier.height(8.dp))
                    SheetGroupLabel(stringResource(R.string.card_size_batch))
                    GlassCard(padding = 12.dp) {
                        sizes.forEach { spec ->
                            SpecRow(
                                vm, spec,
                                { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                { sheet = true },
                                cardTitle = R.string.card_size_batch,
                            )
                        }
                        BatchPicker(vm.batchSize, showTen = false, onChange = { vm.setBatch(it); vm.persist() })
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (overLimit) stringResource(R.string.over_limit, total) else pluralStringResource(R.plurals.image_total, total, total),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (overLimit) kitDanger() else kitInk2(),
                        )
                    }
                    if (genInts.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        GlassCard(padding = 12.dp) {
                            Text(stringResource(R.string.card_video), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = kitInk())
                            genInts.forEach { spec ->
                                SpecRow(
                                    vm, spec,
                                    { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    { sheet = true },
                                    cardTitle = R.string.card_video,
                                )
                            }
                        }
                    }
                    // 其他内容：采样参数 → 种子 → 高级（折叠）→ 恢复默认
                    Spacer(Modifier.height(8.dp))
                    SheetGroupLabel(stringResource(R.string.card_more_options))
                    GlassCard(padding = 12.dp) {
                        paramSpecs.forEach { spec -> SpecRow(vm, spec, {}, {}) }
                        if (seeds.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(stringResource(R.string.label_seed), fontSize = 15.sp, color = kitInk())
                            seeds.forEach { spec -> SpecRow(vm, spec, {}, {}) }
                        }
                        if (advanced.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            var advOpen by remember { mutableStateOf(false) }
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { advOpen = !advOpen }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stringResource(R.string.label_advanced),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = kitInk(),
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    if (advOpen) stringResource(R.string.collapse) else stringResource(R.string.expand),
                                    fontSize = 13.sp,
                                    color = kitInk2(),
                                )
                            }
                            if (advOpen) {
                                advanced.forEach { spec ->
                                    SpecRow(
                                        vm, spec,
                                        {
                                            suppressIme(view) {
                                                focus.clearFocus(force = true)
                                                paramsOpen = false
                                            }
                                            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        {
                                            suppressIme(view) {
                                                focus.clearFocus(force = true)
                                                paramsOpen = false
                                            }
                                            sheet = true
                                        },
                                        onPickVideo = {
                                            suppressIme(view) {
                                                focus.clearFocus(force = true)
                                                paramsOpen = false
                                            }
                                            pickVideo.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                        },
                                        onPickVideoGallery = {
                                            suppressIme(view) {
                                                focus.clearFocus(force = true)
                                                paramsOpen = false
                                            }
                                            videoSheet = true
                                        },
                                        cardTitle = R.string.label_advanced,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { confirmRestore = true }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                stringResource(R.string.restore_defaults),
                                style = MaterialTheme.typography.labelLarge,
                                color = kitInk(),
                                modifier = Modifier.weight(1f),
                            )
                            Icon(Lucide.ChevronRight, contentDescription = null, tint = kitInk2(), modifier = Modifier.size(12.dp))
                        }
                    }
                    if (vm.message.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(vm.message, color = kitDanger(), fontSize = 13.sp)
                    }
                }
        }
    }

    // r1.0（Comfy）：LoRA 设置独立弹层（从「更多设置」拆出）；含 LoRA 栈与无对应加载器的单 LoRA 开关
    if (loraOpen) {
        GlassBottomSheet(onDismissRequest = { loraOpen = false }) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 18.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.apple_lora_settings),
                            color = kitInk(),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        SheetCloseButton { loraOpen = false }
                    }
                    if (stackNodes.isNotEmpty()) {
                        SheetGroupLabel(stringResource(R.string.lora_stack_title))
                        GlassCard(padding = 12.dp) {
                            stackNodes.forEach { node -> LoraStackSection(vm, node) }
                        }
                    }
                    if (loraExtra.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        SheetGroupLabel(stringResource(R.string.apple_lora_settings))
                        GlassCard(padding = 12.dp) {
                            loraExtra.forEach { entry -> LoraToggleRow(vm, entry) }
                        }
                    }
                    if (stackNodes.isEmpty() && loraExtra.isEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        GlassCard(padding = 12.dp) {
                            Text(
                                stringResource(R.string.lora_stack_empty_rows),
                                fontSize = 13.sp,
                                color = kitInk2(),
                            )
                        }
                    }
                    if (vm.message.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(vm.message, color = kitDanger(), fontSize = 13.sp)
                    }
                }
        }
    }

    if (confirmRestore) {
        GlassAlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text(stringResource(R.string.restore_defaults)) },
            text = { Text(stringResource(R.string.restore_body)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmRestore = false
                    vm.restoreDefaults()
                }) { Text(stringResource(R.string.restore_defaults)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRestore = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

/**
 * r43：失败详情弹窗（r42 的内联版抽出来复用）。标题/样式/复制行为与 r42 一致：
 * 内容可长按选中、可复制。r44：默认只显示人话摘要（error）与 r42 详情（detail）；
 * ComfyUI 原文（raw）非空时折叠在「展开原文」里，展开后小号等宽字、可选中；
 * 「复制」始终带「摘要 + 详情 + 原文」全部，不受折叠状态影响。
 */
@Composable
private fun ErrorDetailDialog(error: String, detail: String?, raw: String?, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val toaster = LocalToaster.current
    var showRaw by remember { mutableStateOf(false) }
    val visible = errorDialogText(error, detail).ifBlank { stringResource(R.string.err_unknown_reason) }
    val copyText = errorCopyText(error, detail, raw).ifBlank { visible }
    GlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.err_detail_title)) },
        text = {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(max = 320.dp),
            ) {
                SelectionContainer {
                    Column {
                        Text(visible, fontSize = 13.sp, color = kitInk())
                        if (showRaw && !raw.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                raw,
                                fontSize = 11.sp, // 特例：报错原文等宽小字
                                fontFamily = FontFamily.Monospace,
                                color = kitInk2(),
                            )
                        }
                    }
                }
                if (!raw.isNullOrBlank()) {
                    TextButton(onClick = { showRaw = !showRaw }) {
                        Text(
                            stringResource(if (showRaw) R.string.err_model_hide_raw else R.string.err_model_show_raw),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                runCatching {
                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE)
                        as? android.content.ClipboardManager
                    cm?.setPrimaryClip(android.content.ClipData.newPlainText("detail", copyText))
                }
                notify(toaster, ctx, ctx.getString(R.string.err_detail_copied))
            }) {
                Text(stringResource(R.string.err_detail_copy))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_done))
            }
        },
    )
}

/** 生成页顶栏：工作流快速切换（白卡选择器 + 下拉）+ LoRA 库 / 工作流库实心白圆钮。
 *  设置/相册入口已由底栏四 tab 覆盖，顶栏不再重复。 */
@Composable
private fun GenTopBar(
    workflowId: String,
    displayName: String,
    workflows: List<ImportedWorkflowMeta>,
    onOpenFlows: () -> Unit,
    onSwitchWorkflow: (String) -> Unit,
    onOpenLora: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.weight(1f)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(shape)
                    .background(kitCard())
                    .border(1.dp, kitHairline(), shape)
                    .clickable { menu = true }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    displayName.ifBlank { stringResource(R.string.tab_library) },
                    color = kitInk(),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    Lucide.ChevronDown,
                    contentDescription = null,
                    tint = kitInk2(),
                    modifier = Modifier.size(16.dp),
                )
            }
            GlassDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                workflows.forEach { w ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                w.displayName,
                                color = if (w.id == workflowId) kitAccent() else kitInk(),
                                fontSize = 15.sp,
                                fontWeight = if (w.id == workflowId) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        onClick = {
                            menu = false
                            if (w.id != workflowId) onSwitchWorkflow(w.id)
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.gen_workflow_manage), color = kitInk(), fontSize = 15.sp) },
                    onClick = {
                        menu = false
                        onOpenFlows()
                    },
                )
            }
        }
        GenCircleKey(Lucide.Library, stringResource(R.string.lora_lib_title), onOpenLora)
        GenCircleKey(Lucide.Layers2, stringResource(R.string.gen_workflow_manage), onOpenFlows)
    }
}

/** 生成页顶栏实心白圆钮（LoRA 库 / 工作流库）。 */
@Composable
private fun GenCircleKey(icon: ImageVector, desc: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .size(44.dp)
            .clip(shape)
            .background(kitCard())
            .border(1.dp, kitHairline(), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = kitInk(), modifier = Modifier.size(19.dp))
    }
}

/** 生成页主区：顶栏 + 白卡预览（weight 吃满剩余高度，约屏高 55%，最近成品可左右翻页、
 *  右上角 1/N、生成中底部细进度条）+ 卡下 meta 行；文本结果 / 负向词封顶内部滚动，不挤占预览。 */
@Composable
private fun GenStage(
    vm: CustomModel,
    media: List<ImageRow>,
    textRows: List<ImageRow>,
    negatives: List<JSONObject>,
    images: List<JSONObject>,
    videos: List<JSONObject>,
    liveFrame: Bitmap?,
    progressing: Boolean,
    progressFraction: Float,
    progressIndeterminate: Boolean,
    onPreviewClick: (Int) -> Unit,
    onPickImage: () -> Unit,
    onPickGallery: () -> Unit,
    onPickVideo: () -> Unit,
    onPickVideoGallery: () -> Unit,
    onOpenFlows: () -> Unit,
    workflowId: String,
    displayName: String,
    workflows: List<ImportedWorkflowMeta>,
    onSwitchWorkflow: (String) -> Unit,
    onOpenLora: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val slots = refSlots(vm, images, videos)
    val pages = remember(media) { media.take(12) }
    val pager = rememberPagerState(pageCount = { pages.size })
    val latest = media.firstOrNull()
    // 新成品到达（最新的 id 变化）时回到第一页
    LaunchedEffect(pages.firstOrNull()?.id) {
        if (pages.isNotEmpty() && pager.currentPage != 0) pager.scrollToPage(0)
    }
    Column(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        GenTopBar(
            workflowId = workflowId,
            displayName = displayName,
            workflows = workflows,
            onOpenFlows = onOpenFlows,
            onSwitchWorkflow = onSwitchWorkflow,
            onOpenLora = onOpenLora,
        )
        // 白卡预览：圆角 16 卡 + 沉底图区（weight 自适应剩余高度）
        GlassCard(modifier = Modifier.fillMaxWidth().weight(1f), padding = 12.dp) {
            val artShape = RoundedCornerShape(12.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(artShape)
                    .background(kitSunk()),
            ) {
                when {
                    liveFrame != null -> Image(
                        bitmap = liveFrame.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                    pages.isNotEmpty() -> HorizontalPager(
                        state = pager,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        val asset = pages.getOrNull(page) ?: return@HorizontalPager
                        Box(
                            Modifier
                                .fillMaxSize()
                                .clickable { onPreviewClick(page) },
                        ) {
                            if (asset.kind == "video") {
                                VideoThumbCell(asset)
                            } else {
                                AsyncImage(
                                    model = ImageRequest.Builder(LocalContext.current)
                                        .data(File(asset.localPath))
                                        .size(1080)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = stringResource(R.string.gacha_hero_open),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                    else -> Icon(
                        Lucide.Images,
                        contentDescription = null,
                        tint = kitInk3(),
                        modifier = Modifier.align(Alignment.Center).size(40.dp),
                    )
                }
                // 多张成品：右上角 1/N 翻页角标（实心墨底白字）
                if (liveFrame == null && pages.size > 1) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(kitInk())
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            "${pager.currentPage + 1} / ${pages.size}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                // 生成中：底部 3dp 墨绿细进度条（有分数走定长填充，否则不定长动画）
                if (progressing && liveFrame == null) {
                    if (progressIndeterminate || progressFraction < 0f) {
                        LinearProgressIndicator(
                            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp),
                            color = kitAccent(),
                            trackColor = kitHairline(),
                        )
                    } else {
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(kitHairline()),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                                    .background(kitAccent()),
                            )
                        }
                    }
                }
                // 参考图 / 参考视频槽：仅在存在对应输入的工作流（图生图）里出现，放在图片区左下角
                if (slots.isNotEmpty()) {
                    RefSlotRow(
                        slots = slots,
                        onAlbum = { slot -> if (slot.video) onPickVideo() else onPickImage() },
                        onGallery = { slot -> if (slot.video) onPickVideoGallery() else onPickGallery() },
                        onRemove = { slot -> if (slot.video) vm.clearVideo() else vm.clearSource() },
                        modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                    )
                }
            }
            // meta 行：时间 · 尺寸 · 张数 / seed
            if (latest != null) {
                val time = remember(latest.id, latest.createdAt) {
                    runCatching {
                        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(latest.createdAt))
                    }.getOrDefault("")
                }
                val left = buildList {
                    if (time.isNotBlank()) add(time)
                    if (latest.width > 0 && latest.height > 0) add("${latest.width} × ${latest.height}")
                    add(stringResource(R.string.gen_meta_count, vm.totalCount()))
                }.joinToString(" · ")
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        left,
                        color = kitInk2(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    if (latest.seed > 0L) {
                        Text(
                            "seed ${latest.seed}",
                            color = kitInk2(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        // 文本结果 / 负向词 / 加载提示：封顶 180dp 内部滚动，不挤占预览卡
        val hasExtras = vm.loading || textRows.isNotEmpty() || negatives.isNotEmpty()
        if (hasExtras) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 180.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (vm.loading) {
                    Text(
                        stringResource(R.string.state_loading),
                        color = kitInk2(),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(start = 2.dp, top = 8.dp),
                    )
                }
                TextResultCards(textRows)
                if (negatives.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    CollapsibleCard(stringResource(R.string.label_negative)) {
                        negatives.forEach { spec ->
                            SpecRow(vm, spec, onPickImage, onPickGallery, cardTitle = R.string.label_negative)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        } else {
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** 左下角一排参考槽。现在每个输入一个槽；以后多图只往这个列表里加。 */
private fun refSlots(vm: CustomModel, images: List<JSONObject>, videos: List<JSONObject>): List<RefSlotModel> {
    val image = vm.sourceUri?.let { Uri.parse(it) } ?: vm.sourcePath?.let { File(it) }
    val frame = vm.videoThumb?.asImageBitmap()
    val videoFilled = vm.videoUri != null || vm.videoPath != null
    return buildList {
        images.forEach { spec ->
            add(RefSlotModel(Specs.key(spec), video = false, filled = image != null, image = image, frame = null))
        }
        videos.forEach { spec ->
            add(RefSlotModel(Specs.key(spec), video = true, filled = videoFilled, image = null, frame = frame))
        }
    }
}

private data class RefSlotModel(
    val key: String,
    val video: Boolean,
    val filled: Boolean,
    val image: Any?,
    val frame: androidx.compose.ui.graphics.ImageBitmap?,
)

@Composable
private fun RefSlotRow(
    slots: List<RefSlotModel>,
    onAlbum: (RefSlotModel) -> Unit,
    onGallery: (RefSlotModel) -> Unit,
    onRemove: (RefSlotModel) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        slots.forEach { slot ->
            key(slot.key) {
                RefSlot(
                    slot = slot,
                    onAlbum = { onAlbum(slot) },
                    onGallery = { onGallery(slot) },
                    onRemove = { onRemove(slot) },
                )
            }
        }
    }
}

/** 参考槽：实心白卡方框，空槽中间加号；有内容时点开全屏查看。 */
@Composable
private fun RefSlot(
    slot: RefSlotModel,
    onAlbum: () -> Unit,
    onGallery: () -> Unit,
    onRemove: () -> Unit,
) {
    var choosing by remember { mutableStateOf(false) }
    var viewing by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    val desc = stringResource(if (slot.video) R.string.card_reference_video else R.string.card_reference)
    Box {
        Box(
            Modifier
                .size(76.dp)
                .clip(shape)
                .background(kitCard())
                .border(1.dp, kitHairline(), shape)
                .clickable { if (slot.filled) viewing = true else choosing = true },
            contentAlignment = Alignment.Center,
        ) {
            when {
                slot.image != null -> AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current).data(slot.image).size(240).build(),
                    contentDescription = desc,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().padding(3.dp).clip(RoundedCornerShape(8.dp)),
                )
                slot.frame != null -> Image(
                    bitmap = slot.frame,
                    contentDescription = desc,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().padding(3.dp).clip(RoundedCornerShape(8.dp)),
                )
                slot.filled -> Icon(Lucide.Video, desc, tint = kitInk2(), modifier = Modifier.size(22.dp))
                else -> Icon(Lucide.Plus, desc, tint = kitInk2(), modifier = Modifier.size(22.dp))
            }
        }
        if (choosing) {
            RefSourcePopup(
                onAlbum = {
                    choosing = false
                    onAlbum()
                },
                onGallery = {
                    choosing = false
                    onGallery()
                },
                onDismiss = { choosing = false },
            )
        }
    }
    if (viewing) {
        RefViewer(
            slot = slot,
            onClose = { viewing = false },
            onAlbum = {
                viewing = false
                onAlbum()
            },
            onGallery = {
                viewing = false
                onGallery()
            },
            onRemove = {
                viewing = false
                onRemove()
            },
        )
    }
}

/** 相册 / 图库选在槽位上方，不盖住方框。实心白卡菜单。 */
@Composable
private fun RefSourcePopup(onAlbum: () -> Unit, onGallery: () -> Unit, onDismiss: () -> Unit) {
    val density = LocalDensity.current
    GlassPopup(
        alignment = Alignment.TopStart,
        offset = IntOffset(0, -with(density) { 96.dp.roundToPx() }),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            Modifier
                .width(112.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(kitCard())
                .border(1.dp, kitHairline(), RoundedCornerShape(12.dp))
                .padding(4.dp),
        ) {
            TextButton(onClick = onAlbum, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.ref_pick_album), color = kitInk(), fontSize = 15.sp)
            }
            TextButton(onClick = onGallery, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.ref_pick_gallery), color = kitInk(), fontSize = 15.sp)
            }
        }
    }
}

/** 全屏看参考图或视频首帧：暖纸底 + 实心白底操作条（替换 / 移除）。 */
@Composable
private fun RefViewer(
    slot: RefSlotModel,
    onClose: () -> Unit,
    onAlbum: () -> Unit,
    onGallery: () -> Unit,
    onRemove: () -> Unit,
) {
    var replacing by remember { mutableStateOf(false) }
    val desc = stringResource(if (slot.video) R.string.card_reference_video else R.string.card_reference)
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        SystemBarAppearance(dark = false)
        Box(Modifier.fillMaxSize().background(kitPaper())) {
            when {
                slot.image != null -> AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current).data(slot.image).size(1600).build(),
                    contentDescription = desc,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                slot.frame != null -> Image(
                    bitmap = slot.frame,
                    contentDescription = desc,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                else -> Icon(
                    Lucide.Video,
                    desc,
                    tint = kitInk3(),
                    modifier = Modifier.align(Alignment.Center).size(48.dp),
                )
            }
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(16.dp)
                    .size(44.dp)
                    .clip(RoundedCornerShape(50))
                    .background(kitCard())
                    .border(1.dp, kitHairline(), RoundedCornerShape(50))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Lucide.ArrowLeft, stringResource(R.string.action_back), tint = kitInk(), modifier = Modifier.size(19.dp))
            }
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(kitCard())
                    .border(1.dp, kitHairline())
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (replacing) {
                    TextButton(onClick = onAlbum) { Text(stringResource(R.string.ref_pick_album), color = kitInk(), fontSize = 15.sp) }
                    TextButton(onClick = onGallery) { Text(stringResource(R.string.ref_pick_gallery), color = kitInk(), fontSize = 15.sp) }
                } else {
                    TextButton(onClick = { replacing = true }) { Text(stringResource(R.string.ref_replace), color = kitInk(), fontSize = 15.sp) }
                    TextButton(onClick = onRemove) { Text(stringResource(R.string.ref_remove), color = kitDanger(), fontSize = 15.sp) }
                }
            }
        }
    }
}

@Composable
private fun TextResultCards(rows: List<ImageRow>) {
    if (rows.isEmpty()) return
    val ctx = LocalContext.current
    val toaster = LocalToaster.current
    rows.forEach { row ->
        Spacer(Modifier.height(10.dp))
        // 文本结果留在主列里整块可读：标题 + 正文（自带纵向滚动，封顶 220dp）+ 复制。
        // 提示词库入口已删除：不再提供「存入提示词库」（原 TextResultActions 的存库按钮）。
        GlassCard(padding = 16.dp) {
            Text(
                stringResource(R.string.text_result),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = kitInk(),
            )
            Spacer(Modifier.height(8.dp))
            SelectionContainer {
                Text(
                    row.text,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = kitInk(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE)
                        as? android.content.ClipboardManager
                    cm?.setPrimaryClip(android.content.ClipData.newPlainText("caption", row.text))
                    notify(toaster, ctx, ctx.getString(R.string.copied))
                },
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = kitInk()),
                border = BorderStroke(1.dp, kitHairline()),
            ) {
                Icon(Lucide.ClipboardCopy, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_copy), fontSize = 15.sp)
            }
        }
    }
}

@Composable
private fun CollapsibleCard(
    title: String,
    content: @Composable () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    GlassCard {
        Row(
            Modifier.fillMaxWidth().clickable { open = !open },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = kitInk())
            Spacer(Modifier.weight(1f))
            Text(if (open) stringResource(R.string.collapse) else stringResource(R.string.expand), fontSize = 13.sp, color = kitInk2())
        }
        if (open) {
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

/** 弹层右上角关闭圆钮：沉底实心圆 + X。 */
@Composable
private fun SheetCloseButton(onClick: () -> Unit) {
    val ring = RoundedCornerShape(50)
    Box(
        Modifier
            .size(36.dp)
            .clip(ring)
            .background(kitSunk())
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Lucide.X,
            contentDescription = stringResource(R.string.action_done),
            tint = kitInk(),
            modifier = Modifier.size(16.dp),
        )
    }
}

/** 弹层分组标签：11sp 次要字。 */
@Composable
private fun SheetGroupLabel(text: String) {
    Text(
        text,
        color = kitInk2(),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 2.dp, bottom = 4.dp),
    )
}

/** 「粘贴替换」显眼入口：墨绿实心胶囊（图标 + 文字），一键清空提示词并粘入剪贴板。 */
@Composable
private fun PasteReplaceChip(onClick: () -> Unit) {
    Row(
        Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(kitAccent())
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            Lucide.ClipboardPaste,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp),
        )
        Text(
            stringResource(R.string.prompt_paste_clear),
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/**
 * 生成页提示词卡（统一实心版）：白卡圆角 16，标题行（提示词 + 粘贴替换 + 全屏编辑），
 * 固定高度 72dp 输入框内部滚动，操作行（参数 / LoRA / 墨绿生成主按钮）一屏内可见。
 * 生成中轻点主按钮继续排队、长按取消（逻辑与旧版一致）。
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun PromptCard(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    submitting: Boolean,
    enabled: Boolean,
    dimmed: Boolean,
    onExpand: () -> Unit,
    onPaste: () -> Unit,
    onParams: () -> Unit,
    onLora: () -> Unit,
    onSend: () -> Unit,
    onLongPress: (() -> Unit)?,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(kitCard())
            .border(1.dp, kitHairline(), shape)
            .padding(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.label_prompt),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = kitInk(),
                modifier = Modifier.weight(1f),
            )
            PasteReplaceChip(onClick = onPaste)
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(50))
                    .background(kitSunk())
                    .clickable(onClick = onExpand),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Lucide.Maximize2,
                    contentDescription = stringResource(R.string.prompt_expand),
                    tint = kitInk(),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(kitSunk())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = kitInk(),
                fontSize = 15.sp,
                lineHeight = 21.sp,
            ),
            cursorBrush = SolidColor(kitAccent()),
            minLines = 3,
            maxLines = 3,
            decorationBox = { inner ->
                Box(Modifier.fillMaxSize()) {
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            color = kitInk3(),
                            fontSize = 15.sp,
                            lineHeight = 21.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                }
            },
        )
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PromptActionButton(Lucide.SlidersHorizontal, stringResource(R.string.apple_param_settings), onParams)
            PromptActionButton(Lucide.Sparkles, stringResource(R.string.apple_lora_settings), onLora)
            Spacer(Modifier.weight(1f))
            // 生成主按钮：墨绿实心圆角 12；不可用时沉底灰字（不降透明度）
            Row(
                Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (dimmed) kitSunk() else kitAccent())
                    .combinedClickable(
                        enabled = enabled,
                        onClick = onSend,
                        onLongClick = onLongPress,
                    )
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    Lucide.ArrowUp,
                    contentDescription = null,
                    tint = if (dimmed) kitInk3() else Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    if (submitting) stringResource(R.string.state_submitting) else stringResource(R.string.action_generate),
                    color = if (dimmed) kitInk3() else Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

/** 提示词卡操作行次按钮：沉底实心圆角 12，图标 + 文字。 */
@Composable
private fun PromptActionButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(kitSunk())
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = kitInk(), modifier = Modifier.size(17.dp))
        Text(label, color = kitInk(), fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}
