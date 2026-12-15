package com.mie.kreaworkbench.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/** 旧经典主题遗留主色（界面上不再使用蓝色，仅保留常量避免引用处编译失败）。 */
val Blue = Color(0xFF2F6BFF)
val BlueDark = Color(0xFF4F7CFF)

// ---- DESIGN.md（Apple 灵感 Liquid Glass）色彩：air 底 + 白卡 + ink 字 ----
val Air = Color(0xFFF3F4F6)
val AirIce = Color(0xFFE4ECF4)
val AirSilver = Color(0xFFF1EEEA)
val AirMint = Color(0xFFE3F0EA)
val Tile = Color(0xFFF4F4F6)
val Ink = Color(0xFF111114)
val Titanium = Color(0xFF63636A)
val Titanium2 = Color(0xFF9C9CA3)
/** 只用于正向数值（≤2% 面积），不做大面积主色。 */
val Jade = Color(0xFF1A9E6F)
/** 只用于破坏性操作。 */
val Ember = Color(0xFFD9480F)

val LightBg = Air
val DarkBg = Color(0xFF0E0F12)
val DarkCard = Color(0xFF18191D)

/** Fullscreen photo canvas stays black so the image is not tinted by the app theme. */
val PhotoBackdrop = Color(0xFF000000)
val PhotoOnBackdrop = Color(0xFFFFFFFF)
val PhotoScrim = Color(0xCC000000)

val LocalIsDark = staticCompositionLocalOf { false }

/** r46 界面风格。默认 GLASS：没有 provider 的地方（预览、测试、漏包的子树）自动是毛玻璃。 */
val LocalThemeKind = staticCompositionLocalOf { ThemeKind.GLASS }

@Composable
@ReadOnlyComposable
fun isClassic(): Boolean = LocalThemeKind.current == ThemeKind.CLASSIC

val KreaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

val KreaTypography = Typography()

// 浅色：air 底、白卡、ink 字；primary = ink（主操作是墨色胶囊），危险色用 ember。
private val LightColors = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    primaryContainer = AirIce,
    onPrimaryContainer = Ink,
    secondary = Titanium,
    onSecondary = Color.White,
    secondaryContainer = AirSilver,
    onSecondaryContainer = Ink,
    tertiary = Titanium,
    onTertiary = Color.White,
    tertiaryContainer = AirMint,
    onTertiaryContainer = Ink,
    background = Air,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Tile,
    onSurfaceVariant = Titanium,
    surfaceDim = Color(0xFFE7E8EC),
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFAFB),
    surfaceContainer = Air,
    surfaceContainerHigh = Color(0xFFEDEEF1),
    surfaceContainerHighest = Color(0xFFE6E7EB),
    outline = Titanium2,
    outlineVariant = Color(0xFFD9DADF),
    inverseSurface = Ink,
    inverseOnSurface = Color.White,
    inversePrimary = Color.White,
    scrim = Color(0x99000000),
    error = Ember,
    onError = Color.White,
    errorContainer = Color(0xFFFFE4D6),
    onErrorContainer = Color(0xFF6B2500),
    surfaceTint = Ink,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFECEDEF),
    onPrimary = Ink,
    primaryContainer = Color(0xFF2A2B31),
    onPrimaryContainer = Color(0xFFECEDEF),
    secondary = Color(0xFFB9BAC1),
    onSecondary = Ink,
    secondaryContainer = Color(0xFF2B2C33),
    onSecondaryContainer = Color(0xFFECEDEF),
    tertiary = Color(0xFFB9BAC1),
    onTertiary = Ink,
    tertiaryContainer = Color(0xFF2B2C33),
    onTertiaryContainer = Color(0xFFECEDEF),
    background = DarkBg,
    onBackground = Color(0xFFECEDEF),
    surface = DarkCard,
    onSurface = Color(0xFFECEDEF),
    surfaceVariant = Color(0xFF26272D),
    onSurfaceVariant = Color(0xFFA4A5AC),
    surfaceDim = Color(0xFF0A0A0C),
    surfaceBright = Color(0xFF34363D),
    surfaceContainerLowest = Color(0xFF0A0A0C),
    surfaceContainerLow = Color(0xFF121317),
    surfaceContainer = DarkCard,
    surfaceContainerHigh = Color(0xFF202126),
    surfaceContainerHighest = Color(0xFF282A30),
    outline = Color(0xFF4A4B52),
    outlineVariant = Color(0xFF2E2F35),
    inverseSurface = Color(0xFFECEDEF),
    inverseOnSurface = DarkCard,
    inversePrimary = Ink,
    scrim = Color(0xCC000000),
    error = Color(0xFFFF7A50),
    onError = Color(0xFF2A0F06),
    errorContainer = Color(0xFF4A1A0A),
    onErrorContainer = Color(0xFFFFD9CC),
    surfaceTint = Color(0xFFECEDEF),
)

@Composable
fun pageBackground(): Color {
    val scheme = MaterialTheme.colorScheme
    return if (LocalIsDark.current) scheme.background else scheme.surfaceContainer
}

@Composable
fun cardBorder(): Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KreaTheme(
    mode: String,
    dynamicColor: Boolean = false,
    amoled: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = themeIsDark(mode, isSystemInDarkTheme())
    val ctx = LocalContext.current
    val base = when {
        // GLASS（air/ink 固定品牌色）不吃动态取色；只有经典主题保留原行为
        dynamicColor && isClassic() && Build.VERSION.SDK_INT >= 31 -> {
            if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        dark -> DarkColors
        else -> LightColors
    }
    val scheme = if (dark && amoled) {
        base.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceDim = Color.Black,
        )
    } else {
        base
    }
    SystemBarAppearance(dark)
    CompositionLocalProvider(
        LocalIsDark provides dark,
        LocalOverscrollFactory provides null,
    ) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            typography = KreaTypography,
            shapes = KreaShapes,
            motionScheme = MotionScheme.expressive(),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = if (dark) scheme.background else scheme.surfaceContainer,
                contentColor = scheme.onBackground,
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

fun themeIsDark(mode: String, systemDark: Boolean): Boolean = when (mode) {
    "light" -> false
    "dark" -> true
    else -> systemDark
}

@Composable
fun warningContainer(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFF3A2A10) else Color(0xFFFFF4E0)

@Composable
fun onWarningContainer(): Color =
    if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Color(0xFFFFE0A3) else Color(0xFF6D4A00)
