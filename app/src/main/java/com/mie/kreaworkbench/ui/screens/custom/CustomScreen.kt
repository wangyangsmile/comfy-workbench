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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.composables.icons.lucide.ArrowLeft
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.ClipboardPaste
import com.composables.icons.lucide.Cpu
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Maximize2
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.X
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Sparkles
import com.composables.icons.lucide.Video
import com.mie.kreaworkbench.data.workflows.Specs
import com.mie.kreaworkbench.data.workflows.ImportedWorkflowMeta
import com.mie.kreaworkbench.data.workflows.isTextToImageWorkflow
import com.mie.kreaworkbench.service.line
import com.mie.kreaworkbench.service.ForceClearOutcome
import com.mie.kreaworkbench.service.queuedLooksStuck
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.mie.kreaworkbench.data.db.ImageRow
import com.mie.kreaworkbench.ui.components.ImmersiveHairline
import com.mie.kreaworkbench.ui.components.KitIconKey
import com.mie.kreaworkbench.ui.components.KitKnurl
import com.mie.kreaworkbench.ui.components.KitStamp
import com.mie.kreaworkbench.ui.components.kitAfFrame
import com.mie.kreaworkbench.ui.components.kitBoxRule
import com.mie.kreaworkbench.ui.components.ImmersiveIcon
import com.mie.kreaworkbench.ui.components.ImmersiveInk
import com.mie.kreaworkbench.ui.components.ImmersiveInkMuted
import com.mie.kreaworkbench.ui.components.LocalOverPhoto
import com.mie.kreaworkbench.ui.components.ChromeFade
import com.mie.kreaworkbench.ui.components.GlassAlertDialog
import com.mie.kreaworkbench.ui.components.GlassBottomSheet
import com.mie.kreaworkbench.ui.components.GlassCard
import com.mie.kreaworkbench.ui.components.GlassDanger
import com.mie.kreaworkbench.ui.components.GlassPopup
import com.mie.kreaworkbench.ui.components.LocalGlassDismiss
import com.mie.kreaworkbench.ui.components.LocalGlassFields
import com.mie.kreaworkbench.ui.components.LocalToaster
import com.mie.kreaworkbench.ui.components.notify
import com.mie.kreaworkbench.ui.components.glassPopupPanel
import com.mie.kreaworkbench.ui.components.suppressIme
import com.mie.kreaworkbench.ui.components.glass
import com.mie.kreaworkbench.ui.components.immersiveGlass
import com.mie.kreaworkbench.ui.components.glassSwitchColors
import com.mie.kreaworkbench.ui.components.TextResultActions
import com.mie.kreaworkbench.ui.motion.ErrorHaptic
import com.mie.kreaworkbench.ui.motion.JobHaptics
import com.mie.kreaworkbench.ui.motion.LocalExtraBottom
import com.mie.kreaworkbench.ui.motion.buzz
import com.mie.kreaworkbench.service.jobProgress
import com.mie.kreaworkbench.service.pickProgressJob
import com.mie.kreaworkbench.ui.screens.gen.BatchPicker
import com.mie.kreaworkbench.ui.screens.gen.GenerateCapsule
import com.mie.kreaworkbench.ui.screens.gen.capsuleHint
import com.mie.kreaworkbench.ui.screens.gen.capsuleStatus
import com.mie.kreaworkbench.ui.theme.FujiEngraving
import com.mie.kreaworkbench.ui.theme.FujiGreen
import com.mie.kreaworkbench.ui.theme.FujiRed
import com.mie.kreaworkbench.ui.theme.FujiSilver
import com.mie.kreaworkbench.ui.theme.LocalIsDark
import com.mie.kreaworkbench.ui.theme.PhotoBackdrop
import com.mie.kreaworkbench.ui.theme.isBrandKit
import com.mie.kreaworkbench.ui.theme.isClaude
import com.mie.kreaworkbench.ui.theme.isClassic
import com.mie.kreaworkbench.ui.theme.isFuji
import com.mie.kreaworkbench.ui.theme.kitAccent
import com.mie.kreaworkbench.ui.theme.kitBody
import com.mie.kreaworkbench.ui.theme.kitBodyOn
import com.mie.kreaworkbench.ui.theme.kitCard
import com.mie.kreaworkbench.ui.theme.kitCardShape
import com.mie.kreaworkbench.ui.theme.kitHairline
import com.mie.kreaworkbench.ui.theme.kitInk
import com.mie.kreaworkbench.ui.theme.kitInk2
import com.mie.kreaworkbench.ui.theme.kitInk3
import com.mie.kreaworkbench.ui.theme.kitNumeric
import com.mie.kreaworkbench.ui.theme.kitPaper
import com.mie.kreaworkbench.ui.theme.kitSerif
import com.mie.kreaworkbench.ui.theme.kitSunk
import com.mie.kreaworkbench.ui.theme.PhotoOnBackdrop
import com.mie.kreaworkbench.ui.theme.SystemBarAppearance
import org.json.JSONObject
import com.mie.kreaworkbench.ui.screens.gen.VideoThumbCell
import com.mie.kreaworkbench.KreaApp
import com.mie.kreaworkbench.R
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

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
    val scheme = MaterialTheme.colorScheme
    val textToImage = isTextToImageWorkflow(vm.outputKind, vm.specs)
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
    var wfMenuOpen by remember { mutableStateOf(false) }
    var promptOpen by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }
    var promptExpanded by remember { mutableStateOf(false) }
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
    // 提示词和抽卡库收成底部条；负向、参考图/视频留在画面上方。
    val prompts = vm.specs.filter {
        Specs.type(it) in setOf("text", "prompt_pool") &&
            Specs.tier(it) != "advanced" && !it.optBoolean("kwb_negative")
    }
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
    val onPhoto = media.isNotEmpty()
    val mainKey = vm.mainPromptKey()
    val mainPromptSpec = prompts.firstOrNull { Specs.key(it) == mainKey } ?: prompts.firstOrNull()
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
    val clearAndPaste: () -> Unit = {
        val key = mainSpecKey
        if (key != null) {
            vm.setText(key, clipboard.getText()?.text.orEmpty(), Specs.maxChars(mainPromptSpec))
            vm.persist()
        }
    }

    Column(Modifier.fillMaxSize()) {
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
            modifier = Modifier.weight(1f),
        )
        // —— 固定底栏区（r1.3.0）：提示词独占一行 → [粘贴 | 生成 | 设置] 等高一行 ——
        // 删掉基座模型快捷胶囊；与导航条间距统一 10dp、左右外边距统一 13dp，省出的高度留给预览图。
        ChromeFade(visible = chromeVisible) {
        // r1.3.2：Claude / Fuji 的生成底栏是「输入卡 + 主操作」一体式，不走 Apple 的三件套。
        val brandKit = isBrandKit()
        if (brandKit) {
            val generatingNow = progressJob != null
            val canEnqueueNow = !vm.submitting && !overLimit && !vm.loading
            val genStatusText = progressJob?.let { capsuleStatus(it, queuedExtra, uiCtx) }.orEmpty()
            val genHintText = progressJob?.let { job ->
                if (queuedLooksStuck(job.phase, job.phaseSince, nowMs) || job.stalledSince > 0L) {
                    uiCtx.getString(R.string.queue_stuck_hint)
                } else {
                    capsuleHint(job, uiCtx)
                }
            }.orEmpty()
            val genTap: () -> Unit = {
                val job = progressJob
                when {
                    job?.phase == "paused" -> vm.resume(job.clientJobId)
                    job?.phase == "downloading" && job.downloadFailed -> vm.retryDownload(job.clientJobId)
                    job?.phase == "queued" -> cancelAsk = true
                    generatingNow -> cancelAsk = true
                    canEnqueueNow -> {
                        val app = vm.getApplication<android.app.Application>()
                        val need = Build.VERSION.SDK_INT >= 33 && s.notifyEnabled &&
                            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) !=
                            android.content.pm.PackageManager.PERMISSION_GRANTED
                        if (need) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else vm.generateFromButton()
                    }
                }
            }
            var brandError by remember { mutableStateOf<Triple<String, String?, String?>?>(null) }
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp)
                    .padding(bottom = (LocalExtraBottom.current - 14.dp).coerceAtLeast(0.dp)),
            ) {
                BrandBottomBar(
                    claude = isClaude(),
                    promptValue = if (mainSpecKey != null) vm.textValues[mainSpecKey].orEmpty() else "",
                    onPromptChange = { v ->
                        if (mainSpecKey != null && mainPromptSpec != null) {
                            vm.setText(mainSpecKey, v, Specs.maxChars(mainPromptSpec))
                            vm.persist()
                        }
                    },
                    placeholder = mainPromptSpec?.let { Specs.defaultText(it) }.orEmpty()
                        .ifBlank { uiCtx.getString(R.string.prompt_placeholder) },
                    onExpand = { if (mainSpecKey != null) promptExpanded = true },
                    onPaste = clearAndPaste,
                    onGear = { paramsOpen = true },
                    otherPrompts = otherPrompts.size,
                    onOtherPrompts = { promptOpen = true },
                    errorLine = failedJob?.line(uiCtx),
                    errorMessage = vm.message,
                    onErrorClick = {
                        failedJob?.let { j -> brandError = Triple(j.error, j.errorDetail, j.rawError) }
                    },
                    generating = generatingNow,
                    submitting = vm.submitting,
                    status = genStatusText,
                    hint = genHintText,
                    fraction = progressBar?.bar ?: -1f,
                    enabled = !vm.loading && (generatingNow || canEnqueueNow),
                    onGenerate = genTap,
                )
            }
            brandError?.let { (err, det, raw) ->
                ErrorDetailDialog(error = err, detail = det, raw = raw, onDismiss = { brandError = null })
            }
        } else {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp)
                .padding(bottom = (LocalExtraBottom.current - 14.dp).coerceAtLeast(0.dp)),
        ) {
            if (failedJob != null) {
                // 没有进行中任务时，最新一条若是失败，底栏显示醒目错误条（r43：带图标、最多两行、
                // 整条可点开完整报错——提交瞬间失败没有 errorDetail 也能看全 error 本身，
                // 不再是一行截断的小红字）。r44：弹窗只显示人话摘要，ComfyUI 原文折叠在「展开原文」里。
                var detailAsk by remember { mutableStateOf<Triple<String, String?, String?>?>(null) }
                val ctx = LocalContext.current
                val failedLine = failedJob.line(ctx)
                val openDetail = {
                    detailAsk = Triple(failedJob.error, failedJob.errorDetail, failedJob.rawError)
                }
                val barShape = RoundedCornerShape(16.dp)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                        .clip(barShape)
                        .background(scheme.errorContainer)
                        .clickable(onClick = openDetail)
                        .semantics(mergeDescendants = true) {}
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Lucide.CircleAlert,
                            null,
                            tint = scheme.onErrorContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            failedLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onErrorContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.err_detail_open),
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onErrorContainer,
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
                    color = scheme.error,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            // ① 提示词框（r1.0 Comfy，对标网页 v4）：多行提示词 + 底行 [工作流下拉] … [发送/停止圆钮]
            if (mainSpecKey != null && mainPromptSpec != null) {
                val generatingNow = progressJob != null
                val canEnqueueNow = !vm.submitting && !overLimit && !vm.loading
                ApplePromptBox(
                    value = vm.textValues[mainSpecKey].orEmpty(),
                    onValueChange = {
                        vm.setText(mainSpecKey, it, Specs.maxChars(mainPromptSpec))
                        vm.persist()
                    },
                    placeholder = Specs.defaultText(mainPromptSpec).ifBlank { stringResource(R.string.prompt_placeholder) },
                    workflowName = workflows.firstOrNull { it.id == workflowId }?.displayName?.takeIf { it.isNotBlank() }
                        ?: vm.displayName.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.apple_workflow_choose),
                    wfMenuOpen = wfMenuOpen,
                    onWfClick = { wfMenuOpen = true },
                    onWfDismiss = { wfMenuOpen = false },
                    workflows = workflows,
                    currentWorkflowId = workflowId,
                    onSwitchWorkflow = { id ->
                        onSwitchWorkflow(id)
                        wfMenuOpen = false
                    },
                    onAddWorkflow = {
                        wfMenuOpen = false
                        onAddWorkflow()
                    },
                    onEditWorkflow = {
                        wfMenuOpen = false
                        onEditWorkflow(workflowId)
                    },
                    generating = generatingNow,
                    submitting = vm.submitting,
                    enabled = !vm.loading && (generatingNow || canEnqueueNow),
                    dimmed = !generatingNow && !canEnqueueNow,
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
                        color = ImmersiveInkMuted,
                        modifier = Modifier
                            .align(Alignment.End)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { promptOpen = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            // ② [参数设置 weight] [LoRA 设置 weight]：各开各的独立弹层（r1.0 Comfy）
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val loraTotal = stackNodes.sumOf { node -> vm.rowsFor(node.nodeId).size } + loraExtra.size
                val loraOnCount = stackNodes.sumOf { node -> vm.rowsFor(node.nodeId).count { it.enabled } } +
                    loraExtra.count { entry -> vm.loraOn[entry.key] ?: entry.defaultOn }
                AppleSettingCard(
                    icon = Lucide.Settings,
                    title = stringResource(R.string.apple_param_settings),
                    subtitle = stringResource(R.string.apple_params_hint),
                    modifier = Modifier.weight(1f),
                    onClick = { paramsOpen = true },
                )
                AppleSettingCard(
                    icon = Lucide.Sparkles,
                    title = stringResource(R.string.apple_lora_settings),
                    subtitle = stringResource(R.string.apple_lora_hint, loraOnCount, loraTotal),
                    modifier = Modifier.weight(1f),
                    onClick = { loraOpen = true },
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
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = ImmersiveInk,
            )
            // 护栏（direct12）：只给图片行——文本行无文件、视频不能当参考图，都不进网格
            val pickerRows = vm.pickerImages()
            if (pickerRows.isEmpty()) {
                Text(stringResource(R.string.gallery_empty_short), modifier = Modifier.padding(16.dp), color = ImmersiveInkMuted)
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
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = ImmersiveInk,
            )
            // 护栏（round17）：只列还存在的视频行——文本行 / 图片行 / localPath 为空或文件已丢的行都不进网格
            val videoRows = vm.pickerVideos()
            if (videoRows.isEmpty()) {
                Text(stringResource(R.string.gallery_empty_videos), modifier = Modifier.padding(16.dp), color = ImmersiveInkMuted)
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
                }) { Text(stringResource(R.string.cancel_gen_confirm), color = GlassDanger) }
            },
            dismissButton = {
                if (stuck) {
                    Row {
                        TextButton(onClick = {
                            cancelAsk = false
                            forceClearAll()
                        }) { Text(stringResource(R.string.queue_stuck_force_clear), color = GlassDanger) }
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
                }) { Text(stringResource(R.string.queue_stuck_force_clear), color = GlassDanger) }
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
                    color = ImmersiveInk,
                )
                otherPrompts.forEach { spec ->
                    SpecRow(
                        vm, spec,
                        { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        { sheet = true },
                        cardTitle = R.string.label_prompt,
                        allowDraw = false,
                    )
                }
            }
        }
    }

    // 全屏编辑主提示词：46dp 胶囊只显示一行，点右侧放大按钮进这里（无提示词库入口）
    if (promptExpanded && mainSpecKey != null && mainPromptSpec != null) {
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
                    .padding(horizontal = 13.dp)
                    .padding(bottom = 16.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.prompt_edit_title),
                        color = ImmersiveInk,
                        fontSize = if (isClaude()) 21.sp else 19.sp,
                        fontWeight = if (isClaude()) FontWeight.Normal else FontWeight.Bold,
                        fontFamily = if (isClaude()) kitSerif() else FontFamily.Default,
                        letterSpacing = if (isClaude()) 0.sp else (-0.2).sp,
                        modifier = Modifier.weight(1f),
                    )
                    SheetCloseButton { closeEditor() }
                }
                GlassCard(padding = 12.dp) {
                    val current = vm.textValues[pKey].orEmpty()
                    BasicTextField(
                        value = current,
                        onValueChange = {
                            vm.setText(pKey, it, Specs.maxChars(pSpec))
                            vm.persist()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 180.dp, max = 320.dp)
                            .focusRequester(pFocus),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = ImmersiveInk,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                        ),
                        cursorBrush = SolidColor(ImmersiveInk),
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxWidth()) {
                                if (current.isEmpty()) {
                                    Text(
                                        Specs.defaultText(pSpec).ifBlank { stringResource(R.string.prompt_placeholder) },
                                        color = ImmersiveInkMuted,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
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
            CompositionLocalProvider(LocalGlassFields provides !isClassic()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 13.dp)
                        .padding(bottom = 18.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.more_settings),
                            color = ImmersiveInk,
                            fontSize = if (isClaude()) 21.sp else 19.sp,
                            fontWeight = if (isClaude()) FontWeight.Normal else FontWeight.Bold,
                            fontFamily = if (isClaude()) kitSerif() else FontFamily.Default,
                            letterSpacing = if (isClaude()) 0.sp else (-0.2).sp,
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
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = ImmersiveInk,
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
                            Text(stringResource(R.string.choice_cache_stale), fontSize = 11.sp, color = ImmersiveInkMuted)
                        }
                        if (vm.loading) {
                            Spacer(Modifier.height(6.dp))
                            ContainedLoadingIndicator(Modifier.size(28.dp))
                        }
                        if (vm.specs.isEmpty() && !vm.loading) {
                            Text(stringResource(R.string.workflows_empty), fontSize = 11.sp, color = ImmersiveInkMuted)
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
                            color = if (overLimit) GlassDanger else ImmersiveInkMuted,
                        )
                    }
                    if (genInts.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        GlassCard(padding = 12.dp) {
                            Text(stringResource(R.string.card_video), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = ImmersiveInk)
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
                            Text(stringResource(R.string.label_seed), style = MaterialTheme.typography.labelLarge, color = ImmersiveInk)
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
                                    color = ImmersiveInk,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    if (advOpen) stringResource(R.string.collapse) else stringResource(R.string.expand),
                                    fontSize = 12.sp,
                                    color = ImmersiveInkMuted,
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
                                color = ImmersiveInk,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(Lucide.ChevronRight, contentDescription = null, tint = ImmersiveInkMuted, modifier = Modifier.size(12.dp))
                        }
                    }
                    if (vm.message.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(vm.message, color = GlassDanger)
                    }
                }
            }
        }
    }

    // r1.0（Comfy）：LoRA 设置独立弹层（从「更多设置」拆出）；含 LoRA 栈与无对应加载器的单 LoRA 开关
    if (loraOpen) {
        GlassBottomSheet(onDismissRequest = { loraOpen = false }) {
            CompositionLocalProvider(LocalGlassFields provides !isClassic()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 13.dp)
                        .padding(bottom = 18.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.apple_lora_settings),
                            color = ImmersiveInk,
                            fontSize = if (isClaude()) 21.sp else 19.sp,
                            fontWeight = if (isClaude()) FontWeight.Normal else FontWeight.Bold,
                            fontFamily = if (isClaude()) kitSerif() else FontFamily.Default,
                            letterSpacing = if (isClaude()) 0.sp else (-0.2).sp,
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
                                fontSize = 12.sp,
                                color = ImmersiveInkMuted,
                            )
                        }
                    }
                    if (vm.message.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(vm.message, color = GlassDanger)
                    }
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
                        Text(visible, fontSize = 11.sp, color = ImmersiveInkMuted)
                        if (showRaw && !raw.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                raw,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = ImmersiveInkMuted,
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

/** r1.4.0：生成页顶部「工作流」键（原「流」钮），三套主题各一形态，统一放宽成带文字的胶囊/方键。
 *  中文不进等宽字体；这是从底栏移上来的唯一工作流入口。 */
@Composable
private fun GenFlowKey(onClick: () -> Unit) {
    val label = stringResource(R.string.tab_library)
    val keyW = 78.dp
    val keyH = 38.dp
    when {
        isClaude() -> {
            val shape = RoundedCornerShape(50)
            Box(
                Modifier
                    .size(width = keyW, height = keyH)
                    .clip(shape)
                    .background(kitSunk())
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = kitInk(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        isFuji() -> {
            val shape = RoundedCornerShape(3.dp)
            Box(
                Modifier
                    .size(width = keyW, height = keyH)
                    .clip(shape)
                    .background(Color.Transparent)
                    .border(1.dp, kitHairline(), shape)
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = kitInk(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        else -> {
            val shape = RoundedCornerShape(50)
            Box(
                Modifier
                    .padding(bottom = 1.dp)
                    .size(width = keyW, height = keyH)
                    .clip(shape)
                    .immersiveGlass(20.dp, shape)
                    .border(1.dp, ImmersiveHairline, shape)
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = ImmersiveInk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** 生成页主区（r1.3.3）：页头（大标题 + 「流」键；删掉「ComfyUI · 已连接」小字）+ 白卡预览
 *  （吃满剩余高度，最近成品可左右翻页、右上角 1/N、生成中底部细进度条）+ 卡下 meta 行；
 *  文本结果 / 负向词高度封顶内部滚动，不挤占预览。 */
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
    modifier: Modifier = Modifier,
) {
    val dark = LocalIsDark.current
    val slots = refSlots(vm, images, videos)
    val pages = remember(media) { media.take(12) }
    val pager = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val latest = media.firstOrNull()
    // 新成品到达（最新的 id 变化）时回到第一页
    LaunchedEffect(pages.firstOrNull()?.id) {
        if (pages.isNotEmpty() && pager.currentPage != 0) pager.scrollToPage(0)
    }
    Column(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 13.dp),
    ) {
        // 页头：Apple 大标题 + 玻璃「流」键；Claude 宋体标题 + 小圆键；Fuji 刻字标题 + 绿色盒面张数戳
        if (isBrandKit()) {
            val headCount = if (media.isEmpty()) vm.totalCount() else media.size.coerceAtMost(99)
            com.mie.kreaworkbench.ui.components.KitPageHeader(
                title = stringResource(R.string.tab_generate),
                kicker = if (isClaude()) "GENERATE · COMFYUI" else "GEN · COMFYUI",
                modifier = Modifier,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isFuji()) {
                            KitStamp(count = headCount.toString().padStart(2, '0'), unit = "EXP")
                        }
                        GenFlowKey(onClick = onOpenFlows)
                    }
                },
            )
        } else {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 2.dp, end = 2.dp, top = 4.dp, bottom = 10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                stringResource(R.string.tab_generate),
                color = ImmersiveInk,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                lineHeight = 30.sp,
                modifier = Modifier.weight(1f),
            )
            GenFlowKey(onClick = onOpenFlows)
        }
        }
        // 白卡：圆角预览（weight 吃满剩余高度）+ 卡下 meta 行
        GlassCard(modifier = Modifier.fillMaxWidth().weight(1f), padding = if (isClaude()) 9.dp else 11.dp) {
            val artShape = RoundedCornerShape(if (isFuji()) 3.dp else if (isClaude()) 10.dp else 12.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(artShape)
                    .background(artBrush(dark)),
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
                }
                // 多张成品：右上角 1/N 翻页角标
                if (liveFrame == null && pages.size > 1) {
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF111114).copy(alpha = 0.55f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            "${pager.currentPage + 1} / ${pages.size}",
                            color = Color.White,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                // 生成中：底部 3dp 细进度条（有分数走定长填充，否则不定长动画）
                if (progressing && liveFrame == null) {
                    // r1.0（Comfy）：Apple 浅色改玉色细条，与网页 v4 预览一致
                    val ink = Color(0xFF1A9E6F)
                    if (progressIndeterminate || progressFraction < 0f) {
                        LinearProgressIndicator(
                            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp),
                            color = ink,
                            trackColor = ink.copy(alpha = 0.14f),
                        )
                    } else {
                        Box(
                            Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(ink.copy(alpha = 0.14f)),
                        ) {
                            Box(
                                Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                                    .background(ink),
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
                // Fuji：预览四角绿色对焦框（压在最上层）
                if (isFuji()) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .kitAfFrame(color = FujiGreen, length = 16.dp, stroke = 1.5.dp, inset = 6.dp),
                    )
                }
            }
            // Fuji：接触印样条——最近帧缩略图，当前页墨框
            if (isFuji() && pages.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    pages.take(8).forEachIndexed { i, asset ->
                        val selected = pager.currentPage == i
                        val frameShape = RoundedCornerShape(2.dp)
                        Box(
                            Modifier
                                .size(28.dp)
                                .clip(frameShape)
                                .border(
                                    if (selected) 1.5.dp else 1.dp,
                                    if (selected) kitInk() else kitHairline(),
                                    frameShape,
                                )
                                .clickable {
                                    if (!selected) {
                                        scope.launch { pager.animateScrollToPage(i) }
                                    }
                                },
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(File(asset.localPath))
                                    .size(120)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        "${pages.size} FRAMES",
                        color = kitInk3(),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.12.em,
                        fontFamily = FontFamily.SansSerif,
                        maxLines = 1,
                    )
                }
            }
            // r1.0（Comfy）：Apple 浅色不再显示时间/尺寸/seed 灰色小字，预览区保持干净
            if (latest != null && isBrandKit()) {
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
                        .padding(start = 3.dp, end = 3.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        left,
                        color = if (isBrandKit()) kitInk3() else ImmersiveInkMuted,
                        fontSize = if (isClaude()) 12.sp else 10.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = if (isClaude()) kitSerif() else if (isFuji()) kitNumeric() else FontFamily.Default,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    if (latest.seed > 0L) {
                        Text(
                            "seed ${latest.seed}",
                            color = if (isBrandKit()) kitInk3() else ImmersiveInkMuted,
                            fontSize = if (isClaude()) 12.sp else 10.sp,
                            fontWeight = FontWeight.Medium,
                            fontFamily = if (isClaude()) kitSerif() else if (isFuji()) kitNumeric() else FontFamily.Default,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        // 文本结果 / 负向词 / 加载提示：封顶 240dp 内部滚动，不挤占预览卡
        val hasExtras = vm.loading || textRows.isNotEmpty() || negatives.isNotEmpty()
        if (hasExtras) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (vm.loading) {
                    Text(
                        stringResource(R.string.state_loading),
                        color = ImmersiveInkMuted,
                        fontSize = 12.sp,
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

/** 无预览图时的占位底：air 浅底线性渐变（深色主题用暗底）。 */
private fun artBrush(dark: Boolean): Brush =
    if (dark) {
        Brush.linearGradient(listOf(Color(0xFF1B1D22), Color(0xFF14161A)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFEBF0F6), Color(0xFFD5DFE8), Color(0xFFE3EBE7)))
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

/** 空槽是同样大小的毛玻璃方框，中间一个加号。有内容时点开全屏查看。 */
@Composable
private fun RefSlot(
    slot: RefSlotModel,
    onAlbum: () -> Unit,
    onGallery: () -> Unit,
    onRemove: () -> Unit,
) {
    var choosing by remember { mutableStateOf(false) }
    var viewing by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(16.dp)
    val desc = stringResource(if (slot.video) R.string.card_reference_video else R.string.card_reference)
    Box {
        Box(
            Modifier
                .size(76.dp)
                .clip(shape)
                .immersiveGlass(shape = shape)
                .border(1.dp, ImmersiveHairline, shape)
                .clickable { if (slot.filled) viewing = true else choosing = true },
            contentAlignment = Alignment.Center,
        ) {
            // 参考槽是实心小面：里面的加号跟主题字色，不跟「压图白字」。
            CompositionLocalProvider(LocalOverPhoto provides false) {
            when {
                slot.image != null -> AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current).data(slot.image).size(240).build(),
                    contentDescription = desc,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().padding(3.dp).clip(RoundedCornerShape(13.dp)),
                )
                slot.frame != null -> Image(
                    bitmap = slot.frame,
                    contentDescription = desc,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().padding(3.dp).clip(RoundedCornerShape(13.dp)),
                )
                slot.filled -> Icon(Lucide.Video, desc, tint = PhotoOnBackdrop)
                else -> ImmersiveIcon(Lucide.Plus, desc, size = 22.dp)
            }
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

/** 相册 / 图库选在槽位上方，不盖住方框。 */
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
                .glassPopupPanel(),
        ) {
            TextButton(onClick = onAlbum, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.ref_pick_album))
            }
            TextButton(onClick = onGallery, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.ref_pick_gallery))
            }
        }
    }
}

/** 全屏看参考图或视频首帧。底部是替换和移除，样式对齐图库查看器。 */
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
        SystemBarAppearance(dark = true)
        Box(Modifier.fillMaxSize().background(PhotoBackdrop)) {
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
                    tint = PhotoOnBackdrop,
                    modifier = Modifier.align(Alignment.Center).size(48.dp),
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.align(Alignment.TopStart).statusBarsPadding(),
            ) {
                Icon(Lucide.ArrowLeft, stringResource(R.string.action_back), tint = PhotoOnBackdrop)
            }
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .glass(Color.Black.copy(alpha = 0.45f), tint = Color.Black.copy(alpha = 0.35f))
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))))
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (replacing) {
                    TextButton(onClick = onAlbum) { Text(stringResource(R.string.ref_pick_album), color = PhotoOnBackdrop) }
                    TextButton(onClick = onGallery) { Text(stringResource(R.string.ref_pick_gallery), color = PhotoOnBackdrop) }
                } else {
                    TextButton(onClick = { replacing = true }) { Text(stringResource(R.string.ref_replace), color = PhotoOnBackdrop) }
                    TextButton(onClick = onRemove) { Text(stringResource(R.string.ref_remove), color = PhotoOnBackdrop) }
                }
            }
        }
    }
}

@Composable
private fun TextResultCards(rows: List<ImageRow>) {
    if (rows.isEmpty()) return
    val app = LocalContext.current.applicationContext as KreaApp
    rows.forEach { row ->
        Spacer(Modifier.height(10.dp))
        // 文本结果留在主列里整块可读：标题 + 正文（自带纵向滚动，封顶 220dp）+ 复制/存入提示词库
        GlassCard(padding = 14.dp) {
            Text(
                stringResource(R.string.text_result),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = ImmersiveInk,
            )
            Spacer(Modifier.height(8.dp))
            SelectionContainer {
                Text(
                    row.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ImmersiveInk,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                )
            }
            Spacer(Modifier.height(8.dp))
            TextResultActions(text = row.text, app = app)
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
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = ImmersiveInk)
            Spacer(Modifier.weight(1f))
            Text(if (open) stringResource(R.string.collapse) else stringResource(R.string.expand), fontSize = 12.sp, color = ImmersiveInkMuted)
        }
        if (open) {
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

/** 生成页主提示词输入（mockup ①）：46dp 高浅底毛玻璃胶囊，单行，右端是全屏编辑按钮。 */
@Composable
private fun PromptPill(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(23.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .height(46.dp)
            .clip(shape)
            .immersiveGlass(23.dp, shape)
            .border(1.dp, ImmersiveHairline, shape),
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = ImmersiveInk, fontSize = 12.5.sp),
        cursorBrush = SolidColor(ImmersiveInk),
        singleLine = true,
        decorationBox = { inner ->
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            color = ImmersiveInkMuted,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                }
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onExpand),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Lucide.Maximize2,
                        contentDescription = stringResource(R.string.prompt_expand),
                        tint = ImmersiveInkMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        },
    )
}

/** 弹层右上角关闭玻璃圆钮（mockup ②③：30dp 圆 + 13dp X）。 */
@Composable
private fun SheetCloseButton(onClick: () -> Unit) {
    val ring = RoundedCornerShape(50)
    Box(
        Modifier
            .size(30.dp)
            .clip(ring)
            .immersiveGlass(15.dp, ring)
            .border(1.dp, ImmersiveHairline, ring)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Lucide.X,
            contentDescription = stringResource(R.string.action_done),
            tint = ImmersiveInk,
            modifier = Modifier.size(13.dp),
        )
    }
}

/** 弹层分组标签（r1.3.0）：仅小号 titanium 文字，不再带黑底白字序号。 */
@Composable
private fun SheetGroupLabel(text: String) {
    if (isBrandKit()) {
        com.mie.kreaworkbench.ui.components.KitSectionLabel(text)
        return
    }
    Text(
        text,
        color = ImmersiveInkMuted,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 3.dp, end = 3.dp, top = 2.dp, bottom = 4.dp),
    )
}
/** 生成页 Apple 浅色提示词框（r1.0 Comfy）：多行输入 + 工作流下拉 + 发送/停止圆钮。 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ApplePromptBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    workflowName: String,
    wfMenuOpen: Boolean,
    onWfClick: () -> Unit,
    onWfDismiss: () -> Unit,
    workflows: List<ImportedWorkflowMeta>,
    currentWorkflowId: String,
    onSwitchWorkflow: (String) -> Unit,
    onAddWorkflow: () -> Unit,
    onEditWorkflow: () -> Unit,
    generating: Boolean,
    submitting: Boolean,
    enabled: Boolean,
    dimmed: Boolean,
    onSend: () -> Unit,
    onLongPress: (() -> Unit)?,
) {
    val shape = RoundedCornerShape(24.dp)
    val mute = ImmersiveInkMuted
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .immersiveGlass(24.dp, shape)
            .border(1.dp, ImmersiveHairline, shape)
            .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = ImmersiveInk, fontSize = 13.5.sp, lineHeight = 19.sp),
            cursorBrush = SolidColor(ImmersiveInk),
            minLines = 2,
            maxLines = 4,
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            color = mute,
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                }
            },
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box {
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onWfClick)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        workflowName,
                        color = ImmersiveInk,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 150.dp),
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(Lucide.ChevronDown, null, tint = ImmersiveInk, modifier = Modifier.size(14.dp))
                }
                DropdownMenu(
                    expanded = wfMenuOpen,
                    onDismissRequest = onWfDismiss,
                ) {
                    workflows.forEach { meta ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        meta.displayName.ifBlank { meta.id },
                                        color = ImmersiveInk,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    val sub = meta.group.ifBlank {
                                        if (meta.source == "builtin") stringResource(R.string.apple_workflow_builtin)
                                        else stringResource(R.string.apple_workflow_imported)
                                    }
                                    Text(sub, color = mute, fontSize = 11.sp)
                                }
                            },
                            trailingIcon = if (meta.id == currentWorkflowId) {
                                {
                                    Icon(Lucide.Check, null, tint = ImmersiveInk, modifier = Modifier.size(16.dp))
                                }
                            } else {
                                null
                            },
                            onClick = { onSwitchWorkflow(meta.id) },
                        )
                    }
                    HorizontalDivider(color = ImmersiveHairline)
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Lucide.Plus, null, tint = ImmersiveInk, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.apple_workflow_add),
                                    color = ImmersiveInk,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        },
                        onClick = onAddWorkflow,
                    )
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Lucide.Pencil, null, tint = ImmersiveInk, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.apple_workflow_edit),
                                    color = ImmersiveInk,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        },
                        onClick = onEditWorkflow,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        when {
                            generating -> ImmersiveInk
                            dimmed -> Color(0xFFB9BAC0)
                            else -> ImmersiveInk
                        },
                    )
                    .combinedClickable(
                        enabled = enabled,
                        onClick = onSend,
                        onLongClick = onLongPress,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    generating -> Box(
                        Modifier
                            .size(11.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White),
                    )
                    submitting -> Text(
                        "...",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    else -> Icon(
                        Lucide.Sparkles,
                        contentDescription = stringResource(R.string.action_generate),
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/** 生成页底部双卡（r1.0 Comfy）：左参数设置 / 右 LoRA 设置，点开各自独立弹层。 */
@Composable
private fun AppleSettingCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .immersiveGlass(20.dp, shape)
            .border(1.dp, ImmersiveHairline, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(ImmersiveInk.copy(alpha = 0.06f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = ImmersiveInk, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = ImmersiveInk,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                subtitle,
                color = ImmersiveInkMuted,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 生成页底栏（r1.3.2）：Claude 白卡 composer（宋体状态行 + 墨黑发送胶囊）；Fuji 哑黑机身条（滚花 + 绿盒面生成键）。 */
@Composable
private fun BrandBottomBar(
    claude: Boolean,
    promptValue: String,
    onPromptChange: (String) -> Unit,
    placeholder: String,
    onExpand: () -> Unit,
    onPaste: () -> Unit,
    onGear: () -> Unit,
    otherPrompts: Int,
    onOtherPrompts: () -> Unit,
    errorLine: String?,
    errorMessage: String,
    onErrorClick: () -> Unit,
    generating: Boolean,
    submitting: Boolean,
    status: String,
    hint: String,
    fraction: Float,
    enabled: Boolean,
    onGenerate: () -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        if (errorLine != null) {
            val errShape = RoundedCornerShape(if (claude) 14.dp else 3.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clip(errShape)
                    .background(if (claude) kitCard() else Color(0xFF2A1517))
                    .border(1.dp, if (claude) kitHairline() else Color(0x55E5002D), errShape)
                    .clickable(onClick = onErrorClick)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Lucide.CircleAlert,
                    contentDescription = null,
                    tint = if (claude) kitInk() else FujiRed,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    errorLine,
                    color = if (claude) kitInk() else Color(0xFFFFB3BC),
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.err_detail_open),
                    color = if (claude) kitInk2() else FujiRed,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                )
            }
        }
        if (errorMessage.isNotBlank()) {
            Text(
                errorMessage,
                color = if (claude) kitInk2() else FujiRed,
                fontSize = 11.5.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
            )
        }
        if (claude) {
            if (generating && (status.isNotBlank() || hint.isNotBlank())) {
                Column(Modifier.padding(start = 8.dp, bottom = 6.dp)) {
                    if (status.isNotBlank()) {
                        Text(
                            status,
                            color = kitInk2(),
                            fontSize = 12.5.sp,
                            fontFamily = kitSerif(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (hint.isNotBlank()) {
                        Text(
                            hint,
                            color = kitInk3(),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (otherPrompts > 0) {
                Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.End) {
                    Text(
                        stringResource(R.string.other_prompts, otherPrompts),
                        color = kitInk3(),
                        fontSize = 11.sp,
                        modifier = Modifier.clickable(onClick = onOtherPrompts),
                    )
                }
            }
            val shape = RoundedCornerShape(24.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(kitCard())
                    .border(1.dp, kitHairline(), shape)
                    .padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 10.dp),
            ) {
                BasicTextField(
                    value = promptValue,
                    onValueChange = onPromptChange,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 20.dp, max = 84.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = kitInk(),
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                    ),
                    cursorBrush = SolidColor(kitInk()),
                    decorationBox = { inner ->
                        Box {
                            if (promptValue.isEmpty()) {
                                Text(
                                    placeholder,
                                    color = kitInk3(),
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            inner()
                        }
                    },
                )
                if (generating && fraction >= 0f) {
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(kitSunk()),
                    ) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                                .background(kitInk()),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ClaudeMiniKey(Lucide.Maximize2, stringResource(R.string.prompt_expand), onExpand)
                    ClaudeMiniKey(Lucide.ClipboardPaste, stringResource(R.string.prompt_paste_clear), onPaste)
                    ClaudeMiniKey(Lucide.Settings, stringResource(R.string.more_settings), onGear)
                    Spacer(Modifier.weight(1f))
                    val sendShape = RoundedCornerShape(19.dp)
                    Row(
                        Modifier
                            .height(36.dp)
                            .clip(sendShape)
                            .background(kitBody().copy(alpha = if (enabled) 1f else 0.32f))
                            .clickable(enabled = enabled, onClick = onGenerate)
                            .padding(horizontal = 15.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (generating) {
                            Box(Modifier.size(9.dp).clip(RoundedCornerShape(2.dp)).background(kitBodyOn()))
                        } else {
                            Icon(Lucide.Sparkles, contentDescription = null, tint = kitBodyOn(), modifier = Modifier.size(13.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            when {
                                generating -> stringResource(R.string.action_cancel)
                                submitting -> stringResource(R.string.state_submitting)
                                else -> stringResource(R.string.action_generate)
                            },
                            color = kitBodyOn(),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        } else {
            // —— Fuji ——
            if (generating && (status.isNotBlank() || hint.isNotBlank())) {
                Row(
                    Modifier.padding(start = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "● LIVE",
                        color = kitAccent(),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.14.em,
                        fontFamily = FontFamily.SansSerif,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        status.ifBlank { hint },
                        color = kitInk3(),
                        fontSize = 10.sp,
                        fontFamily = kitNumeric(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (otherPrompts > 0) {
                Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.End) {
                    Text(
                        stringResource(R.string.other_prompts, otherPrompts),
                        color = kitInk3(),
                        fontSize = 10.5.sp,
                        modifier = Modifier.clickable(onClick = onOtherPrompts),
                    )
                }
            }
            val shape = RoundedCornerShape(14.dp)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(kitBody()),
            ) {
                KitKnurl()
                Column(Modifier.padding(start = 12.dp, end = 10.dp, top = 7.dp, bottom = 9.dp)) {
                    BasicTextField(
                        value = promptValue,
                        onValueChange = onPromptChange,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = FujiEngraving,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                        ),
                        cursorBrush = SolidColor(FujiEngraving),
                        singleLine = true,
                        decorationBox = { inner ->
                            Box {
                                if (promptValue.isEmpty()) {
                                    Text(
                                        placeholder,
                                        color = FujiSilver,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    if (generating && fraction >= 0f) {
                        Spacer(Modifier.height(6.dp))
                        Box(Modifier.fillMaxWidth().height(2.dp).background(Color(0xFF2E2E2C))) {
                            Box(
                                Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                                    .background(FujiGreen),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FujiSquareKey(Lucide.Maximize2, stringResource(R.string.prompt_expand), onExpand)
                        FujiSquareKey(Lucide.ClipboardPaste, stringResource(R.string.prompt_paste_clear), onPaste)
                        FujiSquareKey(Lucide.Settings, stringResource(R.string.more_settings), onGear)
                        Spacer(Modifier.weight(1f))
                        val boxShape = RoundedCornerShape(3.dp)
                        Box(
                            Modifier
                                .height(34.dp)
                                .clip(boxShape)
                                .background(if (enabled) FujiGreen else Color(0xFF2D5B46))
                                .kitBoxRule(inset = 8.dp, bottom = 4.dp)
                                .clickable(enabled = enabled, onClick = onGenerate)
                                .padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                when {
                                    generating -> stringResource(R.string.action_cancel)
                                    submitting -> stringResource(R.string.state_submitting)
                                    else -> stringResource(R.string.action_generate)
                                },
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.03.em,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClaudeMiniKey(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(50))
            .background(kitSunk())
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = kitInk2(), modifier = Modifier.size(14.dp))
    }
}

@Composable
private fun FujiSquareKey(icon: ImageVector, desc: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(3.dp)
    Box(
        Modifier
            .size(32.dp)
            .clip(shape)
            .background(Color(0xFF232323))
            .border(1.dp, Color(0x47BDBDB6), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = FujiEngraving, modifier = Modifier.size(14.dp))
    }
}
