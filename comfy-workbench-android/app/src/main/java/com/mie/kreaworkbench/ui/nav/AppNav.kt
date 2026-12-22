package com.mie.kreaworkbench.ui.nav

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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.Job
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.KreaApp
import com.mie.kreaworkbench.data.net.urlTargetsLocalNetwork
import com.mie.kreaworkbench.data.settings.UserSettings
import com.mie.kreaworkbench.ui.components.AppTab
import com.mie.kreaworkbench.ui.components.BottomDock
import com.mie.kreaworkbench.ui.components.DockItem
import com.mie.kreaworkbench.ui.components.dockTabPosition
import com.mie.kreaworkbench.ui.components.GlassAlertDialog
import com.mie.kreaworkbench.ui.components.GlassHostOverlay
import com.mie.kreaworkbench.ui.components.GlassHostProvider
import com.mie.kreaworkbench.ui.components.LocalNetworkGlobalPrompt
import com.mie.kreaworkbench.ui.components.ScreenHeader
import com.mie.kreaworkbench.ui.components.UpdateDialog
import com.mie.kreaworkbench.ui.components.rememberLocalNetworkGuard
import com.mie.kreaworkbench.ui.motion.HERO_MS
import com.mie.kreaworkbench.ui.motion.HeroEasing
import com.mie.kreaworkbench.ui.motion.LocalAnimScope
import com.mie.kreaworkbench.ui.motion.LocalExtraBottom
import com.mie.kreaworkbench.ui.theme.DemoInk
import com.mie.kreaworkbench.ui.theme.DemoPaper
import com.mie.kreaworkbench.ui.locale.workflowLabel
import com.mie.kreaworkbench.ui.screens.gallery.AssetGalleryScreen
import com.mie.kreaworkbench.ui.screens.gallery.AssetViewerScreen
import com.mie.kreaworkbench.ui.screens.gallery.GalleryScreen
import com.mie.kreaworkbench.ui.screens.custom.CustomModel
import com.mie.kreaworkbench.ui.screens.custom.CustomScreen
import com.mie.kreaworkbench.ui.screens.custom.WorkflowEmptyState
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

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun AppNav(nav: NavModel) {
    val holder = rememberSaveableStateHolder()
    val stack = nav.stack.toList()
    val scene = sceneOf(stack)
    val scope = rememberCoroutineScope()

    // v2.4.0：根背景恒暖纸实心，不再挂共享大图/壁纸/遮罩；生成页预览图在页面内。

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
    val toastContext = androidx.compose.ui.platform.LocalContext.current
    var lastBackAt by remember { mutableLongStateOf(0L) }
    LaunchedEffect(nav.tab) { lastBackAt = 0L }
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

    // 底栏：主 tab 页与 LoRA overlay 显示，其余 overlay 隐藏（页头返回由各页提供）。
    val showDock = scene == Scene.Home || scene == Scene.LoraLibrary
    val dockSelected = BackPolicy.dockSelection(nav.tab, loraOpen = scene == Scene.LoraLibrary)

    GlassHostProvider {
    Box(Modifier.fillMaxSize().background(DemoPaper)) {
        Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f)) {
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
                SceneBody(target, nav, holder)
            }
        }
        }
        if (showDock) {
            BottomDock(
                selected = dockSelected,
                onSelect = { item ->
                    when (item) {
                        // LoRA 是 overlay：打开时底栏高亮 LoRA，返回弹栈恢复原 tab。
                        DockItem.LORA -> if (scene != Scene.LoraLibrary) {
                            nav.push(Overlay.LoraLibrary)
                        }
                        DockItem.T2I -> {
                            if (scene == Scene.LoraLibrary) nav.pop()
                            nav.tab = AppTab.T2I
                        }
                        DockItem.GALLERY -> {
                            if (scene == Scene.LoraLibrary) nav.pop()
                            nav.tab = AppTab.GALLERY
                        }
                        DockItem.SETTINGS -> {
                            if (scene == Scene.LoraLibrary) nav.pop()
                            nav.tab = AppTab.SETTINGS
                        }
                    }
                },
            )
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

    // 新版本对话框是实心弹窗，挂在 GlassHostProvider 里
    // （以前在 MainActivity 用系统 AlertDialog，现在跟着玻璃宿主走）。
    UpdateDialog()

    // r41：局域网权限的说明弹窗与被拒弹窗（全局检查用；ConnectionPage 另有自己的实例）
    lanGuard.Dialogs()
    }
}
@Composable
private fun SceneBody(scene: Scene, nav: NavModel, holder: SaveableStateHolder) {
    when (scene) {
        Scene.Home -> HomeLayer(nav, holder)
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
private fun HomeLayer(nav: NavModel, holder: SaveableStateHolder) {
    // 底栏在 AppNav 根部占位（含系统导航条），页面只需留 10dp 舒适边距。
    CompositionLocalProvider(LocalExtraBottom provides 10.dp) {
        Box(Modifier.fillMaxSize().background(DemoPaper)) {
            TabPager(nav, holder)
        }
    }
}

/** Tab 切换方向滑入：按底栏视觉顺序（生成→相册→LoRA→设置）算方向，
 *  向右新页从右进、旧页向左出，向左相反；同位置（生成 ↔ 流）走轻 fade。 */
private fun tabContentTransform(initial: AppTab, target: AppTab): ContentTransform {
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
private fun TabPager(nav: NavModel, holder: SaveableStateHolder) {
    // 与 CustomScreen 同一个 Activity 级实例：预览卡点击时取最近成品开大图
    val customVm: CustomModel = viewModel()
    // r1.0（Comfy）：生成页内的工作流下拉菜单需要完整列表与切换/导入/编辑回调
    val appCtx = androidx.compose.ui.platform.LocalContext.current.applicationContext as KreaApp
    val allWorkflows by appCtx.container.workflowStore.workflows.collectAsState()
    AnimatedContent(
        targetState = nav.tab,
        transitionSpec = {
            tabContentTransform(initialState, targetState)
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
                            chromeVisible = true,
                            // 工作流库不在底栏，生成页顶部「流」键从这里进入（路由保留）。
                            onOpenFlows = { nav.tab = AppTab.WORKFLOWS },
                            // 设置/相册已在底栏，参数保留兼容生成页签名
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
    Box(Modifier.fillMaxSize().background(DemoPaper)) {
        Column(Modifier.fillMaxSize()) {
            ScreenHeader(stringResource(R.string.tab_generate), ink = DemoInk)
            Column(
                Modifier.weight(1f).padding(horizontal = 16.dp),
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
