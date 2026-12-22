package com.mie.kreaworkbench.ui.theme

import android.app.Activity
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.TextStyle
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

/**
 * 单一浅色实心主题（v2.4.0）：暖纸底 #F6F3EC、白卡、墨绿主色 #1F4D3A、
 * 暖陶 #C4622D、正文 #23201B、次要 #7A7468、描边 #E7E0D2、危险 #B33A2B。
 * 无蓝色、无透明玻璃、不分深浅（忽略存储的风格/深色/动态取色/AMOLED 设置）。
 * 令牌唯一来源见 Kit.kt 的 Demo*。
 */

// ---- 旧常量兼容别名（待删）：全部映射 demo 令牌，不再有蓝/深色/玻璃色 ----
@Deprecated("旧色板已废弃，用 Kit.kt 的 demo 令牌")
val Blue: Color = DemoAccent
@Deprecated("旧色板已废弃，用 Kit.kt 的 demo 令牌")
val BlueDark: Color = DemoAccent
@Deprecated("旧色板已废弃，用 Kit.kt 的 demo 令牌")
val Air: Color = DemoPaper
@Deprecated("旧色板已废弃，用 Kit.kt 的 demo 令牌")
val AirIce: Color = DemoAccentWash
@Deprecated("旧色板已废弃，用 Kit.kt 的 demo 令牌")
val AirSilver: Color = DemoSunk
@Deprecated("旧色板已废弃，用 Kit.kt 的 demo 令牌")
val AirMint: Color = DemoAccentWash
@Deprecated("旧色板已废弃，用 Kit.kt 的 demo 令牌")
val Tile: Color = DemoSunk
@Deprecated("旧色板已废弃，用 Kit.kt 的 demo 令牌")
val Ink: Color = DemoInk
@Deprecated("旧色板已废弃，用 Kit.kt 的 demo 令牌")
val Titanium: Color = DemoInk2
@Deprecated("旧色板已废弃，用 Kit.kt 的 demo 令牌")
val Titanium2: Color = DemoInk2
@Deprecated("旧色板已废弃，用 Kit.kt 的 demo 令牌")
val Jade: Color = DemoAccent
@Deprecated("旧色板已废弃，用 Kit.kt 的 demo 令牌")
val Ember: Color = DemoDanger
@Deprecated("旧色板已废弃，用 Kit.kt 的 demo 令牌")
val LightBg: Color = DemoPaper
/** 旧深底引用映射暖黑实心（保白字对比），非主题背景。 */
@Deprecated("旧色板已废弃，用 Kit.kt 的 demo 令牌")
val DarkBg: Color = DemoInk
@Deprecated("旧色板已废弃，用 Kit.kt 的 demo 令牌")
val DarkCard: Color = DemoCard

/** 全屏看图画布保持黑底，照片不被主题染色（功能性，非界面风格）。 */
val PhotoBackdrop = Color(0xFF000000)
val PhotoOnBackdrop = Color(0xFFFFFFFF)
/** 看图页功能性遮罩（压照片保控件可读），非玻璃卡片。 */
val PhotoScrim = Color(0xCC000000)

/** 强制浅色，恒 false。保留兼容旧引用。 */
val LocalIsDark = staticCompositionLocalOf { false }

/** 单一风格，恒 GLASS（历史名字，渲染为实心暖纸）。 */
val LocalThemeKind = staticCompositionLocalOf { ThemeKind.GLASS }

/**
 * 「实心素皮」判定：v2.4.0 起全 App 都是实心分支，恒 true。
 * 页面里 `if (isClassic()) 实心 else 玻璃` 因此恒走实心，玻璃分支成死代码待删。
 */
@Composable
@ReadOnlyComposable
fun isClassic(): Boolean = true

/** demo 圆角：小控件 10 / 按钮 12 / 卡片 16 / 抽屉顶角 20。 */
val KreaShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

/** demo 字号档 22/17/15/13/11，恒系统默认字体。 */
val KreaTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
    ),
)

/** 唯一 Material 配色：浅色 demo。容器色只用墨绿/暖陶浅底，无蓝。 */
private val DemoColors = lightColorScheme(
    primary = DemoAccent,
    onPrimary = Color.White,
    primaryContainer = DemoAccentWash,
    onPrimaryContainer = DemoAccent,
    secondary = DemoWarm,
    onSecondary = Color.White,
    secondaryContainer = DemoWarmWash,
    onSecondaryContainer = DemoWarm,
    tertiary = DemoWarm,
    onTertiary = Color.White,
    tertiaryContainer = DemoWarmWash,
    onTertiaryContainer = DemoWarm,
    background = DemoPaper,
    onBackground = DemoInk,
    surface = DemoCard,
    onSurface = DemoInk,
    surfaceVariant = DemoSunk,
    onSurfaceVariant = DemoInk2,
    surfaceDim = DemoSunk,
    surfaceBright = DemoCard,
    surfaceContainerLowest = DemoCard,
    surfaceContainerLow = DemoCard,
    surfaceContainer = DemoPaper,
    surfaceContainerHigh = DemoSunk,
    surfaceContainerHighest = DemoSunk,
    outline = DemoInk2,
    outlineVariant = DemoHairline,
    inverseSurface = DemoInk,
    inverseOnSurface = Color.White,
    inversePrimary = DemoAccentWash,
    // 功能性模态遮罩（弹窗背后压暗），非半透明卡片。
    scrim = Color(0x66000000),
    error = DemoDanger,
    onError = Color.White,
    errorContainer = DemoWarmWash,
    onErrorContainer = DemoDanger,
    surfaceTint = DemoAccent,
)

@Composable
fun pageBackground(): Color = DemoPaper

@Composable
fun cardBorder(): Color = DemoHairline

/**
 * 主题入口。参数（mode/dynamicColor/amoled）保留兼容 MainActivity 调用，
 * 一律忽略：恒浅色实心 demo 配色。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
@Suppress("UNUSED_PARAMETER")
fun KreaTheme(
    mode: String,
    dynamicColor: Boolean = false,
    amoled: Boolean = false,
    content: @Composable () -> Unit,
) {
    SystemBarAppearance(dark = false)
    CompositionLocalProvider(
        LocalIsDark provides false,
        LocalThemeKind provides ThemeKind.GLASS,
        LocalOverscrollFactory provides null,
    ) {
        MaterialExpressiveTheme(
            colorScheme = DemoColors,
            typography = KreaTypography,
            shapes = KreaShapes,
            motionScheme = MotionScheme.expressive(),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = DemoPaper,
                contentColor = DemoInk,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
            ) {
                content()
            }
        }
    }
}

@Composable
fun SystemBarAppearance(dark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    val window = (view.context as? Activity)?.window ?: return
    DisposableEffect(dark) {
        val c = WindowCompat.getInsetsController(window, view)
        val oldS = c.isAppearanceLightStatusBars
        val oldN = c.isAppearanceLightNavigationBars
        c.isAppearanceLightStatusBars = !dark
        c.isAppearanceLightNavigationBars = !dark
        onDispose {
            c.isAppearanceLightStatusBars = oldS
            c.isAppearanceLightNavigationBars = oldN
        }
    }
}

/** 强制浅色，恒 false。保留兼容旧引用。 */
@Suppress("UNUSED_PARAMETER")
fun themeIsDark(mode: String, systemDark: Boolean): Boolean = false

@Composable
fun warningContainer(): Color = DemoWarmWash

@Composable
fun onWarningContainer(): Color = DemoWarm
