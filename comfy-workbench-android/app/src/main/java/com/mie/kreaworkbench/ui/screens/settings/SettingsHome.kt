package com.mie.kreaworkbench.ui.screens.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.mie.kreaworkbench.BuildConfig
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.ui.components.AppTab
import com.mie.kreaworkbench.ui.components.CacheManagementSheet
import com.mie.kreaworkbench.ui.components.CardGroup
import com.mie.kreaworkbench.ui.components.GroupedItem
import com.mie.kreaworkbench.ui.components.ScreenHeader
import com.mie.kreaworkbench.ui.components.formatBytes
import com.mie.kreaworkbench.ui.locale.AppLocale
import com.mie.kreaworkbench.ui.motion.LocalExtraBottom
import com.mie.kreaworkbench.ui.nav.NavModel
import com.mie.kreaworkbench.ui.nav.Overlay
import com.mie.kreaworkbench.ui.theme.kitAccent
import com.mie.kreaworkbench.ui.theme.kitInk
import com.mie.kreaworkbench.ui.theme.kitDanger
import com.mie.kreaworkbench.ui.theme.kitInk2
import com.mie.kreaworkbench.ui.theme.kitPaper
import com.mie.kreaworkbench.util.BatteryKeep

/**
 * 设置 tab 主页：分组白卡入口列表，条目进二级页——
 * ComfyUI 服务器、后台运行、语言、存储与缓存、反馈与建议、关于；
 * 每个入口副标题只写一行当前状态。
 * v2.4.0：单一实心浅色（暖纸底 + 白卡），风格/深色选择已下线，语言行只显示当前语言。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsHome(onAbout: () -> Unit, vm: AppSettingsModel = viewModel(), nav: NavModel = viewModel()) {
    val context = LocalContext.current
    var showCache by remember { mutableStateOf(false) }
    val s by vm.settings.collectAsState()

    // 首页入口的「后台运行」副标题状态：从系统设置页返回后刷新
    var ignoring by remember { mutableStateOf(BatteryKeep.isIgnoring(context)) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                ignoring = BatteryKeep.isIgnoring(context)
                vm.refreshUsage()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    // 各入口的一行状态
    val notSet = stringResource(R.string.status_not_set)
    val serverStatus = hostPort(s.serverUrl).ifBlank { notSet }
    val tags = AppLocale.languageTagOrNull(context)
        ?: AppCompatDelegate.getApplicationLocales().toLanguageTags()
    val langLabel = when {
        tags.startsWith("zh") -> "中文"
        tags.startsWith("en") -> "English"
        else -> stringResource(R.string.follow_system)
    }
    val cacheStatus = if (vm.usageLoaded.value) stringResource(R.string.status_cache, formatBytes(vm.usage.value)) else ""

    Column(Modifier.fillMaxSize().background(kitPaper())) {
        ScreenHeader(
            stringResource(R.string.title_settings),
            ink = kitInk(),
            onBack = { nav.tab = AppTab.T2I },
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            CardGroup {
                GroupedItem(
                    index = 0,
                    count = 6,
                    onClick = { nav.push(Overlay.SettingsConnection) },
                    headline = { Text(stringResource(R.string.group_connection)) },
                    supporting = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ServerStatusDot(vm)
                            Spacer(Modifier.size(6.dp))
                            StatusText(serverStatus)
                        }
                    },
                    trailing = { Chevron() },
                )
                GroupedItem(
                    index = 1,
                    count = 6,
                    onClick = { nav.push(Overlay.SettingsBackground) },
                    headline = { Text(stringResource(R.string.settings_battery)) },
                    supporting = {
                        Text(
                            stringResource(if (ignoring) R.string.battery_status_on else R.string.battery_status_off),
                            color = kitInk2(),
                        )
                    },
                    trailing = { Chevron() },
                )
                GroupedItem(
                    index = 2,
                    count = 6,
                    onClick = { nav.push(Overlay.SettingsAppearance) },
                    headline = { Text(stringResource(R.string.group_look)) },
                    supporting = { StatusText(langLabel) },
                    trailing = { Chevron() },
                )
                GroupedItem(
                    index = 3,
                    count = 6,
                    onClick = { showCache = true },
                    headline = { Text(stringResource(R.string.group_storage)) },
                    supporting = if (cacheStatus.isNotEmpty()) {
                        { StatusText(cacheStatus) }
                    } else {
                        null
                    },
                    trailing = { Chevron() },
                )
                GroupedItem(
                    index = 4,
                    count = 6,
                    onClick = { nav.push(Overlay.SettingsFeedback) },
                    headline = { Text(stringResource(R.string.settings_feedback)) },
                    supporting = { StatusText(stringResource(R.string.settings_feedback_sub)) },
                    trailing = { Chevron() },
                )
                GroupedItem(
                    index = 5,
                    count = 6,
                    onClick = onAbout,
                    headline = { Text(stringResource(R.string.title_about)) },
                    supporting = { StatusText("v${BuildConfig.VERSION_NAME}") },
                    trailing = { Chevron() },
                )
            }
            // 服务器未设置时，行下小字快速开始入口；配好后消失。
            if (s.serverUrl.isBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.settings_quick_start_hint),
                    fontSize = 13.sp,
                    color = kitAccent(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = nav::openOnboarding)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
            Spacer(Modifier.height(24.dp + LocalExtraBottom.current))
        }
    }

    if (showCache) {
        CacheManagementSheet(onDismiss = { showCache = false })
    }
}

@Composable
private fun StatusText(text: String) {
    Text(text, color = kitInk2(), maxLines = 1)
}

/** 服务器行的连接状态点。只读会话内的 connOk/busy，不发任何网络请求；冷启动一律灰。 */
@Composable
private fun ServerStatusDot(vm: AppSettingsModel) {
    val dot = connDotState(vm.connOk.value, vm.busy.value)
    val color = when (dot) {
        ConnDot.OK -> kitAccent()
        ConnDot.FAILED -> kitDanger()
        ConnDot.UNKNOWN -> kitInk2()
    }
    val desc = stringResource(
        when (dot) {
            ConnDot.OK -> R.string.status_connected
            ConnDot.FAILED -> R.string.status_failed
            ConnDot.UNKNOWN -> R.string.status_unknown
        },
    )
    Box(
        Modifier
            .size(8.dp)
            .background(color, CircleShape)
            .semantics { contentDescription = desc },
    )
}

@Composable
private fun Chevron() {
    Icon(Lucide.ChevronRight, contentDescription = null, tint = kitInk2())
}
