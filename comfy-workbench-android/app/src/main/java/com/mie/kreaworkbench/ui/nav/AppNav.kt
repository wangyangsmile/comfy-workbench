package com.mie.kreaworkbench.ui.nav

import android.graphics.Bitmap
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.Job
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.KreaApp
import com.mie.kreaworkbench.data.net.urlTargetsLocalNetwork
import com.mie.kreaworkbench.data.settings.UserSettings
import com.mie.kreaworkbench.service.pickProgressJob
import com.mie.kreaworkbench.data.workflows.ImportedWorkflowMeta
import com.mie.kreaworkbench.ui.components.AppTab
import com.mie.kreaworkbench.ui.components.BottomDock
import com.mie.kreaworkbench.ui.components.ChromeFade
import com.mie.kreaworkbench.ui.components.dockTabPosition
import com.mie.kreaworkbench.ui.components.GlassAlertDialog
import com.mie.kreaworkbench.ui.components.GlassHostOverlay
import com.mie.kreaworkbench.ui.components.GlassHostProvider
import com.mie.kreaworkbench.ui.components.ImmersiveInk
import com.mie.kreaworkbench.ui.components.LocalNetworkGlobalPrompt
import com.mie.kreaworkbench.ui.components.ScreenHeader
import com.mie.kreaworkbench.ui.components.UpdateDialog
import com.mie.kreaworkbench.ui.components.rememberLocalNetworkGuard
import com.mie.kreaworkbench.ui.motion.HERO_MS
import com.mie.kreaworkbench.ui.motion.HeroEasing
import com.mie.kreaworkbench.ui.motion.LocalAnimScope
import com.mie.kreaworkbench.ui.motion.LocalExtraBottom
import com.mie.kreaworkbench.ui.locale.workflowLabel
import com.mie.kreaworkbench.ui.screens.gallery.AssetGalleryScreen
import com.mie.kreaworkbench.ui.screens.gallery.AssetViewerScreen
import com.mie.kreaworkbench.ui.screens.gallery.GalleryScreen
import com.mie.kreaworkbench.ui.screens.custom.CustomModel
import com.mie.kreaworkbench.ui.screens.custom.CustomScreen
import com.mie.kreaworkbench.ui.screens.custom.WorkflowEmptyState
import com.mie.kreaworkbench.ui.screens.gen.AirBackdrop
import com.mie.kreaworkbench.ui.screens.gen.ImmersiveBackdrop
import com.mie.kreaworkbench.ui.theme.LocalIsDark
import com.mie.kreaworkbench.ui.theme.isBrandKit
import com.mie.kreaworkbench.ui.theme.isClaude
import com.mie.kreaworkbench.ui.theme.isClassic
import com.mie.kreaworkbench.ui.theme.isFuji
import com.mie.kreaworkbench.ui.theme.pageBackground
import com.mie.kreaworkbench.ui.screens.library.LibraryEditorScreen
import com.mie.kreaworkbench.ui.screens.library.LibraryScreen
import com.mie.kreaworkbench.ui.screens.library.Source
import com.mie.kreaworkbench.ui.screens.library.WorkflowImportScreen
import com.mie.kreaworkbench.ui.screens.lora.LoraLibraryScreen
import com.mie.kreaworkbench.ui.screens.onboarding.OnboardingScreen
import com.mie.kreaworkbench.ui.screens.settings.AboutScreen
import com.mie.kreaworkbench.ui.screens.settings.AppearancePage
import com.mie.kreaworkbench.ui.screens.settings.BackgroundPage
import com.mie.kreaworkbench.ui.screens.settings.ConnectionPage
import com.mie.kreaworkbench.ui.screens.settings.FeedbackPage
import com.mie.kreaworkbench.ui.screens.settings.SettingsHome
import com.mie.kreaworkbench.ui.screens.viewer.ViewerScreen
import android.net.Uri
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

private sealed interface Scene {
    val depth: Int

    data object Home : Scene {
        override val depth = 0
    }

    data object Gallery : Scene {
        override val depth = 1
    }

    data class Viewer(val ids: List<Long>, val index: Int, val origin: String) : Scene {
        override val depth = 2
    }

    /** 服务器图库的大图页（URL + 生成参数 + 删除），与本地 [Viewer] 分开。 */
    data class AssetViewer(
        val assets: List<com.mie.kreaworkbench.data.assets.RemoteAsset>,
        val index: Int,
    ) : Scene {
        override val depth = 2
    }

    data class WorkflowImport(val uris: List<Uri>) : Scene {
        override val depth = 1
    }

    /** r38 E4/E5：库内工作流的参数配置页，复用 WorkflowImportScreen。 */
    data class WorkflowCustomize(val sourceId: String, val mode: String) : Scene {
        override val depth = 1
    }

    data class LibraryEditor(val libId: String) : Scene {
        override val depth = 1
    }

    data object LoraLibrary : Scene {
        override val depth = 1
    }

    data object About : Scene {
        override val depth = 1
    }

    data object SettingsConnection : Scene {
        override val depth = 1
    }

    data object SettingsBackground : Scene {
        override val depth = 1
    }

    data object SettingsAppearance : Scene {
        override val depth = 1
    }

    data object SettingsFeedback : Scene {
        override val depth = 1
    }

    /** r36：全新安装引导页。depth = 0（与主界面平级，从它 push 设置子页走正常滑入）。 */
    data object Onboarding : Scene {
        override val depth = 0
    }
}

private fun sceneOf(stack: List<Overlay>): Scene = when (val top = stack.lastOrNull()) {
    null -> Scene.Home
    Overlay.Gallery -> Scene.Gallery
    is Overlay.Viewer -> Scene.Viewer(top.ids, top.index, top.origin)
    is Overlay.AssetViewer -> Scene.AssetViewer(top.assets, top.index)
    is Overlay.WorkflowImport -> Scene.WorkflowImport(top.uris)
    is Overlay.WorkflowCustomize -> Scene.WorkflowCustomize(top.sourceId, top.mode)
    is Overlay.LibraryEditor -> Scene.LibraryEditor(top.libId)
    Overlay.LoraLibrary -> Scene.LoraLibrary
    Overlay.About -> Scene.About
    Overlay.SettingsConnection -> Scene.SettingsConnection
    Overlay.SettingsBackground -> Scene.SettingsBackground
    Overlay.SettingsAppearance -> Scene.SettingsAppearance
    Overlay.SettingsFeedback -> Scene.SettingsFeedback
    Overlay.Onboarding -> Scene.Onboarding
}

/** r47：该场景在经典风格下是否整页实心（生成页要看壁纸、看图页是黑底照片，都不算）。 */
private fun solidSceneFor(scene: Scene, tab: AppTab): Boolean = when (scene) {
    is Scene.Viewer -> false
    is Scene.AssetViewer -> false
    is Scene.Home -> tab != AppTab.T2I
    else -> true
}

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun AppNav(nav: NavModel) {
    val holder = rememberSaveableStateHolder()
    val stack = nav.stack.toList()
    val scene = sceneOf(stack)
    val scope = rememberCoroutineScope()

    // r27.2：全 App 唯一一份背景的数据源。CustomModel 是 Activity 级 ViewModel，
    // 和 HomeLayer 里拿到的是同一个实例。
    val rootVm: CustomModel = viewModel()
    val rootMedia = rootVm.mediaResults()
    val rootNewResultId by rootVm.lastResultId.collectAsState()
    val rootWorkflow by nav.workflow.collectAsState()
    val rootAwaitingMedia = !rootVm.mediaLoaded
    // 背景在这些场景显示：生成页 / 图库 / 看图页，以及 r29 玻璃化的设置二级页与关于页。
    // 设置子页原先不挂背景（怕透出图片），但那样玻璃卡没有东西可模糊、只剩一块均匀暗底，
    // 真机看着还是素皮；现在跟设置 tab 一样透背景 + 薄纱。
    // 导入、词库编辑仍不显示，避免编辑长文本时背后有图。
    // 看图页也挂着（被它自己的黑底盖住）：进/出看图页的淡入淡出期间不会突然露出窗口白底。
    val showRootBackdrop = when (scene) {
        Scene.Home, Scene.Gallery, is Scene.Viewer, is Scene.AssetViewer,
        Scene.LoraLibrary,
        Scene.About, Scene.SettingsConnection, Scene.SettingsBackground, Scene.SettingsAppearance,
        Scene.SettingsFeedback,
        -> true
        else -> false
    }

    // E4: ONE seekable transition drives every overlay change. Button back / push animate it with
    // animateTo(); the predictive back gesture seeks the very same pop transition with the finger
    // (exiting page on top slides right + shrinks, previous page underneath scales/fades in), then on
    // release continues from the current fraction, or on cancel animates back to 0.
    // Previously the gesture drew a separate "preview" copy of the previous page and on release swapped
    // it out and popped with a None transition, so the destination could flash before the exit anim.
    val transitionState = remember { SeekableTransitionState<Scene>(scene) }
    val transition = rememberTransition(transitionState, label = "overlay")
    var gesture by remember { mutableStateOf(false) }
    val cancelJob = remember { arrayOfNulls<Job>(1) }

    // r41：安卓 17 局域网权限——已保存服务器指向局域网且未授权时，每次进程启动最多引导一次。
    // runEvenIfDenied = true、action 为空：只负责说明，不拦截任何已有流程。
    val lanGuard = rememberLocalNetworkGuard()
    val navApp = androidx.compose.ui.platform.LocalContext.current.applicationContext as KreaApp
    val bootSettings by navApp.container.settings.flow.collectAsState(initial = UserSettings())
    // r51：即时预览盖层数据源。与生成页底栏（CustomScreen）共用同一条进度任务选取规则；
    // 开关开 + 选中任务 phase==running|downloading 时把引擎内存里的中间帧交给根背景盖层，
    // 其余一律传 null。r55：下载期也保留最后一帧（引擎在首个成品入库后才清 preview），
    // 慢网时不再「闪回上一张成品」；取消/失败/成功后引擎侧已清 preview，壁纸自动回滚/换新成图。
    // 中间帧只过内存，不进图库/相册/磁盘/HeroBackdropCache。
    val liveJobs by navApp.container.engine.snapshot.collectAsState()
    val livePreviewFrame: Bitmap? = if (bootSettings.livePreviewEnabled) {
        pickProgressJob(liveJobs, mode = "custom")
            ?.takeIf { it.phase == "running" || it.phase == "downloading" }?.preview
    } else {
        null
    }
    // r55：生成页 chrome 显隐。仅当即时预览盖层可见（livePreviewFrame != null，即「预览大图态」）
    // 时，单击根背景可切换；预览结束（帧变 null）或离开生成页时强制复位为可见，避免卡在全藏 UI。
    // 只作用于生成页自己的 chrome（BottomDock + 表单/胶囊），图库/看图页的 chrome 不受影响。
    var genChromeVisible by remember { mutableStateOf(true) }
    val toastContext = androidx.compose.ui.platform.LocalContext.current
    var lastBackAt by remember { mutableLongStateOf(0L) }
    LaunchedEffect(nav.tab) { lastBackAt = 0L }
    LaunchedEffect(livePreviewFrame, scene) {
        if (livePreviewFrame == null || scene != Scene.Home) genChromeVisible = true
    }
    LaunchedEffect(bootSettings.serverUrl, bootSettings.advGachaUrl, bootSettings.advGacha) {
        if (LocalNetworkGlobalPrompt.shown) return@LaunchedEffect
        val s = bootSettings
        val target = when {
            s.advGacha && s.advGachaUrl.isNotBlank() -> s.advGachaUrl
            else -> s.serverUrl
        }
        // 只在确实指向局域网时才消耗「一次」的额度；公网地址不弹也不占额度
        if (target.isNotBlank() && urlTargetsLocalNetwork(target)) {
            LocalNetworkGlobalPrompt.shown = true
            lanGuard.ensure(target, runEvenIfDenied = true) {}
        }
    }

    LaunchedEffect(scene) {
        if (transitionState.currentState != scene || transitionState.targetState != scene) {
            transitionState.animateTo(scene)
        }
        gesture = false
    }

    PredictiveBackHandler(enabled = true) { flow ->
        val current = scene
        if (stack.isEmpty()) {
            val action = BackPolicy.decide(
                stackEmpty = true,
                tab = nav.tab,
                nowMs = SystemClock.uptimeMillis(),
                lastBackAtMs = lastBackAt,
            )
            try {
                flow.collect { }
            } catch (_: CancellationException) {
                return@PredictiveBackHandler
            }
            when (action) {
                BackPolicy.Action.GO_GENERATE -> nav.tab = AppTab.T2I
                BackPolicy.Action.WARN_EXIT -> {
                    lastBackAt = SystemClock.uptimeMillis()
                    Toast.makeText(
                        toastContext,
                        toastContext.getString(R.string.back_exit_hint),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                BackPolicy.Action.EXIT -> {
                    lastBackAt = 0L
                    toastContext.findHostActivity()?.finish()
                }
                BackPolicy.Action.POP_OVERLAY -> Unit
            }
            return@PredictiveBackHandler
        }
        val previous = sceneOf(stack.dropLast(1))
        // Fullscreen image: keep the E3 behaviour (wait for commit, then the normal hero pop) — confirmed OK.
        // 服务器图库的大图页同款处理（没有 hero，但要等手势提交再 pop，避免滑到一半被截断）。
        if (current is Scene.Viewer || current is Scene.AssetViewer) {
            try {
                flow.collect { }
                nav.pop()
            } catch (_: CancellationException) {
            }
            return@PredictiveBackHandler
        }
        // r36.2：引导页不直接 pop（不能让返回绕过逃生窗）。等手势提交后走统一出口：
        // 做完两步 → 正常收尾；没做完 → 弹「还没完成」。无 seek 动画（同 Viewer 分支）。
        if (current is Scene.Onboarding) {
            try {
                flow.collect { }
                nav.requestOnboardingExit()
            } catch (_: CancellationException) {
            }
            return@PredictiveBackHandler
        }
        cancelJob[0]?.cancel()
        try {
            flow.collect { event ->
                if (!gesture) gesture = true
                transitionState.seekTo(event.progress.coerceIn(0f, 1f), targetState = previous)
            }
            // Commit: popping changes `scene` to `previous`; LaunchedEffect(scene) then animateTo()s
            // from the current seek fraction to the end. If no progress events were delivered (some
            // ROMs only send the final back), this is just the normal pop animation.
            nav.pop()
        } catch (e: CancellationException) {
            cancelJob[0] = scope.launch {
                val from = transitionState.fraction
                val totalMs = (transition.totalDurationNanos / 1_000_000L).coerceAtLeast(1L)
                val durNanos = (from * totalMs * 1_000_000L).toLong().coerceAtLeast(1L)
                val start = withFrameNanos { it }
                while (from > 0f) {
                    val now = withFrameNanos { it }
                    val p = ((now - start).toFloat() / durNanos).coerceIn(0f, 1f)
                    if (p >= 1f) break
                    transitionState.seekTo(from * (1f - FastOutSlowInEasing.transform(p)))
                }
                transitionState.snapTo(current)
                gesture = false
            }
        }
    }

    GlassHostProvider {
    Box(Modifier.fillMaxSize()) {
        // r27.2：背景只有这一份，并且画在 AnimatedContent 下面（z 更低）。
        // 进出图库、进出看图页、切 tab 都不会拆它，所以背景图不会「先消失再冲出来」。
        // r1.2.1：GLASS（air）主题不再把生图当全 App 壁纸——页面底统一不透明 air mesh；
        // 经典主题保留原照片壁纸行为。
        if (isBrandKit()) {
            // r1.3.2：Claude（象牙纸）/ Fuji（相纸）都是平铺纸面，不挂照片壁纸，也不做玻璃底图。
            Box(Modifier.fillMaxSize().background(pageBackground()))
        } else if (!isClassic()) {
            AirBackdrop(Modifier.fillMaxSize())
        }
        if (showRootBackdrop && isClassic() && !isBrandKit()) {
            ImmersiveBackdrop(
                image = rootMedia.firstOrNull(),
                onOpen = {
                    // 只有生成页的沉浸态，点空白才进看图。图库/看图页里背景不响应点击。
                    // r55：即时预览盖层可见时单击改为藏/显生成页 chrome——不进看图（旧行为看的是
                    // 上一张成品）、不进图库、不换图；再点恢复。无预览时保持原 openViewer 行为。
                    if (scene == Scene.Home && nav.tab == AppTab.T2I) {
                        if (livePreviewFrame != null) {
                            genChromeVisible = !genChromeVisible
                        } else if (rootWorkflow.isNotBlank()) {
                            val ids = rootMedia.take(20).map { it.id }
                            if (ids.isNotEmpty()) nav.openViewer(ids, 0)
                        }
                    }
                },
                slideInKey = rootNewResultId,
                cacheKey = "root",
                awaitingMedia = rootAwaitingMedia,
                livePreview = livePreviewFrame,
            )
        }
        // r47：经典风格下，进/出二级页的过渡动画带淡入淡出，实心底跟着半透明，
        // 会把生成页壁纸透出来。两端都是「整页实心」的场景（设置/库/模型等一级页与各二级页，
        // 非生成页、非看图页）时，在壁纸上、场景内容下垫一层不透明页底。
        // 毛玻璃透壁纸是正常效果，不动；任一端是生成页（T2I tab）或看图页时也不垫。
        if (!isBrandKit() && isClassic() &&
            solidSceneFor(transition.targetState, nav.tab) &&
            solidSceneFor(transition.currentState, nav.tab)
        ) {
            Box(Modifier.fillMaxSize().background(pageBackground()))
        }
        transition.AnimatedContent(
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                when {
                    // E3: leaving the viewer — list/home sits UNDER the viewer and is visible at once,
                    // the viewer's black backdrop + bars fade out while the hero image shrinks into the
                    // thumbnail (shared bounds, same duration/easing). All in parallel.
                    initialState is Scene.Viewer ->
                        (EnterTransition.None togetherWith fadeOut(tween(HERO_MS, easing = HeroEasing)))
                            .apply { targetContentZIndex = -1f }
                    // Entering the viewer — keep the list in place underneath while the viewer fades in
                    // on top and the hero image grows out of the thumbnail.
                    targetState is Scene.Viewer ->
                        fadeIn(tween(HERO_MS, easing = HeroEasing)) togetherWith
                            ExitTransition.KeepUntilTransitionsFinished
                    targetState.depth > initialState.depth ->
                        slideInHorizontally(tween(380, easing = EmphasizedDecelerate)) { it } togetherWith
                            (slideOutHorizontally(tween(380)) { -it / 4 } +
                                scaleOut(tween(380), targetScale = 0.92f) +
                                fadeOut(tween(250)))
                    // E4: gesture pop — linear so the page tracks the finger 1:1 while seeking; the
                    // remainder after release is played by animateTo() with the same spec.
                    gesture ->
                        ((slideInHorizontally(tween(320, easing = LinearEasing)) { -it / 4 } +
                            scaleIn(tween(320, easing = LinearEasing), initialScale = 0.92f) +
                            fadeIn(tween(320, easing = LinearEasing), initialAlpha = 0.4f)) togetherWith
                            (slideOutHorizontally(tween(320, easing = LinearEasing)) { it } +
                                scaleOut(tween(320, easing = LinearEasing), targetScale = 0.94f)))
                            .apply { targetContentZIndex = -1f }
                    // E3: button pop — the exiting page stays ON TOP and slides out while the previous
                    // page scales/slides in underneath at the same time.
                    else ->
                        ((slideInHorizontally(tween(350, easing = EmphasizedDecelerate)) { -it / 4 } +
                            scaleIn(tween(350, easing = EmphasizedDecelerate), initialScale = 0.92f) +
                            fadeIn(tween(200))) togetherWith
                            slideOutHorizontally(tween(350, easing = EmphasizedDecelerate)) { it })
                            .apply { targetContentZIndex = -1f }
                }
            },
        ) { target ->
            CompositionLocalProvider(LocalAnimScope provides this) {
                SceneBody(target, nav, holder, genChromeVisible)
            }
        }
        GlassHostOverlay()
    }

    // 「用于图生图」有多个带参考图工作流时弹列表选择（决策 5）
    nav.i2iChooser?.let { targets ->
        GlassAlertDialog(
            onDismissRequest = { nav.dismissI2iChooser() },
            title = { Text(stringResource(R.string.i2i_title)) },
            text = {
                Column {
                    Text(
                        stringResource(R.string.i2i_body),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    targets.forEach { t ->
                        TextButton(onClick = { nav.chooseForI2i(t.id) }) {
                            Text(workflowLabel(t), color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { nav.dismissI2iChooser() }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }

    // r36.1：引导页②步挑工作流弹窗（照 i2iChooser 模式）。列表可能比 i2i 多，包一层滚动；
    // 空列表（播种未完）只显示提示 + 取消，不出空弹窗。
    nav.wfChooser?.let { targets ->
        GlassAlertDialog(
            onDismissRequest = { nav.dismissWfChooser() },
            title = { Text(stringResource(R.string.onboarding_wf_title)) },
            text = {
                if (targets.isEmpty()) {
                    Text(
                        stringResource(R.string.onboarding_wf_empty),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        targets.forEach { t ->
                            TextButton(onClick = { nav.chooseWf(t.id) }) {
                                Text(workflowLabel(t), color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { nav.dismissWfChooser() }) { Text(stringResource(R.string.action_cancel)) } },
        )
    }

    // r36.2：引导页逃生窗（返回手势与「开始生成」共用，状态在 NavModel）。
    // 「继续配置」留下；「仍要进入」置位 onboarded 收引导，此后不再自动弹（设置可复看）。
    if (nav.showOnboardingSkip) {
        GlassAlertDialog(
            onDismissRequest = { nav.dismissOnboardingSkip() },
            title = { Text(stringResource(R.string.onboarding_skip_title)) },
            text = {
                Text(
                    stringResource(R.string.onboarding_skip_body),
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = { nav.confirmOnboardingSkip() }) {
                    Text(stringResource(R.string.onboarding_skip_go))
                }
            },
            dismissButton = {
                TextButton(onClick = { nav.dismissOnboardingSkip() }) {
                    Text(stringResource(R.string.onboarding_skip_stay))
                }
            },
        )
    }

    // r29：新版本对话框改成玻璃弹层，必须挂在 GlassHostProvider 里才画得出来
    // （以前在 MainActivity 用系统 AlertDialog，现在跟着玻璃宿主走）。
    UpdateDialog()

    // r41：局域网权限的说明弹窗与被拒弹窗（全局检查用；ConnectionPage 另有自己的实例）
    lanGuard.Dialogs()
    }
}
@Composable
private fun SceneBody(scene: Scene, nav: NavModel, holder: SaveableStateHolder, genChromeVisible: Boolean) {
    when (scene) {
        Scene.Home -> HomeLayer(nav, holder, genChromeVisible)
        Scene.Gallery -> holder.SaveableStateProvider("gallery") {
            GalleryScreen(
                onBack = { nav.pop() },
                onOpen = { ids, index -> nav.openViewer(ids, index, "gal") },
            )
        }
        is Scene.Viewer -> ViewerScreen(
            heroPrefix = scene.origin,
            ids = scene.ids,
            start = scene.index,
            onBack = { nav.pop() },
            onUseForI2i = { nav.useForI2i(it) },
        )
        is Scene.AssetViewer -> AssetViewerScreen(
            assets = scene.assets,
            start = scene.index,
            onBack = { nav.pop() },
        )
        is Scene.WorkflowImport -> WorkflowImportScreen(
            uris = scene.uris,
            onBack = { nav.pop() },
        )
        is Scene.WorkflowCustomize -> WorkflowImportScreen(
            source = Source.Stored(scene.sourceId, scene.mode),
            onBack = { nav.pop() },
        )
        is Scene.LibraryEditor -> LibraryEditorScreen(
            libId = scene.libId,
            onBack = { nav.pop() },
        )
        Scene.LoraLibrary -> LoraLibraryScreen(onBack = { nav.pop() })
        Scene.About -> AboutScreen(
            onBack = { nav.pop() },
            onQuickStart = { nav.openOnboarding() },
        )
        Scene.SettingsConnection -> ConnectionPage(
            onBack = { nav.pop() },
            autoScan = nav.pendingAutoScan,
            onAutoScanConsumed = { nav.pendingAutoScan = null },
        )
        Scene.SettingsBackground -> BackgroundPage(onBack = { nav.pop() })
        Scene.SettingsAppearance -> AppearancePage(onBack = { nav.pop() })
        Scene.SettingsFeedback -> FeedbackPage(onBack = { nav.pop() })
        Scene.Onboarding -> {
            // r36.1：步骤完成判定从 settings 读，①=地址已配、②=工作流已选
            val serverReady by nav.serverReady.collectAsState()
            val wf by nav.workflow.collectAsState()
            OnboardingScreen(
                s1Done = serverReady,
                s2Done = wf.isNotBlank(),
                onConnect = { nav.push(Overlay.SettingsConnection) },
                onAutoScan = {
                    nav.pendingAutoScan = com.mie.kreaworkbench.data.discovery.LanHit.Kind.COMFY
                    nav.push(Overlay.SettingsConnection)
                },
                onWorkflows = { nav.openWfChooser() },
                onHelp = { nav.push(Overlay.About) },
                onStart = { nav.requestOnboardingExit() },
            )
        }
    }
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

@Composable
private fun HomeLayer(nav: NavModel, holder: SaveableStateHolder, genChromeVisible: Boolean) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val wf by nav.workflow.collectAsState()
    val immersive = nav.tab == AppTab.T2I && wf.isNotBlank()
    // v2.1.3：底部导航栏整体移除，各页只给系统导航条留位（+10dp 舒适边距）。
    CompositionLocalProvider(LocalExtraBottom provides navBottom + 10.dp) {
        Box(Modifier.fillMaxSize()) {
            // r27.2：共享背景已提到 AppNav 根，这里只留非沉浸页的遮罩和内容。
            // r28：工作流/库、模型两页改成玻璃卡，遮罩要薄一点，否则背景被糊死、玻璃看不出来。
            // r29：设置页也玻璃化了，跟着走同一套薄纱；生成空态仍用厚遮罩。
            if (!immersive) {
                if (isClassic()) {
                    // 经典主题：不铺薄纱，直接实心页底（保留吃点击，防止点穿到背景图）。
                    ClassicPageVeil()
                } else {
                    // GLASS：底色已是不透明 air mesh，薄纱只负责吃掉空白点击
                    if (isClassic()) {
                        ReadabilityScrim(
                            thin = nav.tab == AppTab.WORKFLOWS || nav.tab == AppTab.SETTINGS || nav.tab == AppTab.GALLERY,
                        )
                    } else {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {},
                                ),
                        )
                    }
                }
            }
            TabPager(nav, holder, genChromeVisible)
        }
    }
}

/** 非生成页压一层遮罩，卡片和文字才看得清。点空白不进看图。
 *  厚遮罩（默认）：生成空态用，保持原来的样子。
 *  薄遮罩（[thin]）：工作流/库、模型、设置页用——这几页的卡片/列表是玻璃的，遮罩太厚背景透不出来，
 *  玻璃等于白做。薄遮罩两个主题都用深色底：页内文字是白字体系，浅色主题若用白遮罩，
 *  白字会直接糊在浅色背景上。α 数值 r28 已定，别再动。 */
@Composable
private fun ReadabilityScrim(thin: Boolean = false) {
    val dark = LocalIsDark.current
    // 浅色毛玻璃：页内是 ink 字 + 白卡，遮罩用 air 白纱；深色/经典仍是深纱。
    val glassLight = !isClassic() && !dark
    val veil = when {
        !thin -> if (dark) Color.Black.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.85f)
        glassLight -> Color.White.copy(alpha = 0.82f)
        dark -> Color.Black.copy(alpha = 0.48f)
        else -> Color.Black.copy(alpha = 0.52f)
    }
    val eat = remember { MutableInteractionSource() }
    Box(
        Modifier
            .fillMaxSize()
            .background(veil)
            .clickable(interactionSource = eat, indication = null, onClick = {}),
    )
}

/** 经典主题里顶替 ReadabilityScrim 的实心页底，同样吃掉空白处的点击。 */
@Composable
private fun ClassicPageVeil() {
    val eat = remember { MutableInteractionSource() }
    Box(
        Modifier
            .fillMaxSize()
            .background(pageBackground())
            .clickable(interactionSource = eat, indication = null, onClick = {}),
    )
}

/** r54：Tab 切换方向滑入。非 classic 按底栏视觉顺序（图库→生成→设置）算方向——向右新页从右进、
 *  旧页向左出，向左相反；偏移全宽，比 Overlay 栈的 1/4 幅度更有方向感。classic 仍只做淡入淡出
 *  （低端机档，零回归）；同位置（生成 ↔ 流是同一视觉格）走轻 fade，避免空滑。 */
private fun tabContentTransform(initial: AppTab, target: AppTab, classic: Boolean): ContentTransform {
    if (classic) {
        // 经典主题：低端机档，只留淡入淡出（r54 略加长到可感知）。
        return fadeIn(tween(260, delayMillis = 90)) togetherWith fadeOut(tween(140))
    }
    val from = dockTabPosition(initial)
    val to = dockTabPosition(target)
    if (from == to) {
        return fadeIn(tween(210, delayMillis = 90)) togetherWith fadeOut(tween(90))
    }
    val toRight = to > from
    val enter = slideInHorizontally(tween(300, easing = EmphasizedDecelerate)) { if (toRight) it else -it } +
        fadeIn(tween(300))
    val exit = slideOutHorizontally(tween(220, easing = EmphasizedAccelerate)) { if (toRight) -it else it } +
        fadeOut(tween(220))
    return enter togetherWith exit
}

@Composable
private fun TabPager(nav: NavModel, holder: SaveableStateHolder, genChromeVisible: Boolean) {
    // transitionSpec 不是 composable，先在外层取好。
    val classic = isClassic()
    // 与 CustomScreen 同一个 Activity 级实例：预览卡点击时取最近成品开大图
    val customVm: CustomModel = viewModel()
    // r1.0（Comfy）：生成页内的工作流下拉菜单需要完整列表与切换/导入/编辑回调
    val appCtx = androidx.compose.ui.platform.LocalContext.current.applicationContext as KreaApp
    val allWorkflows by appCtx.container.workflowStore.workflows.collectAsState()
    AnimatedContent(
        targetState = nav.tab,
        transitionSpec = {
            // r54：方向滑入（classic 只 fade），细节见 tabContentTransform。
            tabContentTransform(initialState, targetState, classic)
        },
        label = "tabs",
    ) { tab ->
        holder.SaveableStateProvider(tab.name) {
            when (tab) {
                AppTab.T2I -> {
                    // 「生成」tab 按当前工作流渲染：无工作流 → 空状态；非空 → 导入工作流的表单页
                    val wf by nav.workflow.collectAsState()
                    val serverReady by nav.serverReady.collectAsState()
                    if (wf.isBlank()) {
                        GenEmptyTab(
                            serverReady = serverReady,
                            onConfigureServer = { nav.openOnboarding() },
                            onImport = { nav.tab = AppTab.WORKFLOWS },
                        )
                    } else {
                        CustomScreen(
                            workflowId = wf,
                            pendingPath = nav.pendingI2iPath,
                            pendingWorkflowId = nav.pendingI2iWorkflowId,
                            onConsumePending = {
                                nav.pendingI2iPath = null
                                nav.pendingI2iWorkflowId = null
                            },
                            // r1.2.1：生成页预览卡点击 → 进大图查看器（最近成品起，最多 20 张）
                            // r1.3.0：预览卡支持左右翻页，点第几页就从第几张打开
                            onPreviewClick = { page ->
                                val ids = customVm.mediaResults().take(20).map { it.id }
                                if (ids.isNotEmpty()) nav.openViewer(ids, page.coerceIn(0, ids.lastIndex))
                            },
                            chromeVisible = genChromeVisible,
                            // r1.3.3：底栏「工作流/库」已移出，生成页顶部「流」键从这里进入。
                            onOpenFlows = { nav.tab = AppTab.WORKFLOWS },
                            // v2.1.2：顶部左侧设置入口 / 右侧相册入口
                            onOpenSettings = { nav.tab = AppTab.SETTINGS },
                            onOpenGallery = { nav.tab = AppTab.GALLERY },
                            onOpenLora = { nav.push(Overlay.LoraLibrary) },
                            // r1.0（Comfy）：提示词框内的工作流下拉 + 增加/修改工作流
                            workflows = allWorkflows,
                            onSwitchWorkflow = { nav.pickWorkflow(it) },
                            onAddWorkflow = { nav.tab = AppTab.WORKFLOWS },
                            onEditWorkflow = { id -> nav.push(Overlay.WorkflowCustomize(id, Source.MODE_EDIT)) },
                        )
                    }
                }
                AppTab.WORKFLOWS -> LibraryScreen()
                AppTab.SETTINGS -> SettingsHome(onAbout = { nav.push(Overlay.About) })
                // 相册 tab：ComfyUI output 整目录（不只是 App 生成的），瀑布流 + 多选 + 大图
                AppTab.GALLERY -> AssetGalleryScreen(
                    onOpen = { assets, index -> nav.openAssetViewer(assets, index) },
                )
            }
        }
    }
}

/** 生成 tab 的空状态（无可用工作流时）：按配置进度引导。
 *  r1.2：内置模板已下线，不再列模板；空态只引导配置服务器 / 去「库」导入自己的工作流。 */
@Composable
private fun GenEmptyTab(
    serverReady: Boolean,
    onConfigureServer: () -> Unit,
    onImport: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(if (isClassic()) pageBackground() else MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(stringResource(R.string.tab_generate), ink = ImmersiveInk)
            Column(
                Modifier.weight(1f).padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.weight(1f))
                WorkflowEmptyState(
                    serverReady = serverReady,
                    onConfigureServer = onConfigureServer,
                    onGoImport = onImport,
                    immersive = false,
                )
                Spacer(Modifier.weight(1.2f))
            }
        }
    }
}
