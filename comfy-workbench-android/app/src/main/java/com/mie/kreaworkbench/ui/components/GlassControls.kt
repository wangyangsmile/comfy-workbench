@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.mie.kreaworkbench.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.mie.kreaworkbench.ui.theme.DemoAccent
import com.mie.kreaworkbench.ui.theme.DemoCard
import com.mie.kreaworkbench.ui.theme.DemoDanger
import com.mie.kreaworkbench.ui.theme.DemoHairline
import com.mie.kreaworkbench.ui.theme.DemoInk
import com.mie.kreaworkbench.ui.theme.DemoInk2
import com.mie.kreaworkbench.ui.theme.DemoSunk

/**
 * 旧玻璃控件兼容层（v2.4.0 实心化）：名字/签名保留，内部全部实心 demo 令牌——
 * 白卡、沉底、墨绿选中、墨字、发丝描边；无半透明、无模糊、无蓝色。
 * LocalGlassChrome/LocalGlassFields 恒 false（provide 处也只给 false），
 * 页面里据此走的玻璃分支成死代码待删。
 */
val LocalGlassChrome = staticCompositionLocalOf { false }
val LocalGlassFields = staticCompositionLocalOf { false }

/** 恒返回当前 Material 配色（即 demo 配色），不再做玻璃改色。 */
@Composable
fun glassColorScheme(): ColorScheme = MaterialTheme.colorScheme

@Composable
fun glassTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = DemoInk,
    unfocusedTextColor = DemoInk,
    disabledTextColor = DemoInk2,
    focusedContainerColor = DemoCard,
    unfocusedContainerColor = DemoCard,
    disabledContainerColor = DemoSunk,
    cursorColor = DemoAccent,
    errorCursorColor = DemoDanger,
    focusedBorderColor = DemoAccent,
    unfocusedBorderColor = DemoHairline,
    disabledBorderColor = DemoHairline,
    errorBorderColor = DemoDanger,
    focusedPlaceholderColor = DemoInk2,
    unfocusedPlaceholderColor = DemoInk2,
    disabledPlaceholderColor = DemoInk2,
    focusedLabelColor = DemoInk2,
    unfocusedLabelColor = DemoInk2,
    disabledLabelColor = DemoInk2,
    focusedLeadingIconColor = DemoInk2,
    unfocusedLeadingIconColor = DemoInk2,
    focusedTrailingIconColor = DemoInk2,
    unfocusedTrailingIconColor = DemoInk2,
    focusedSupportingTextColor = DemoInk2,
    unfocusedSupportingTextColor = DemoInk2,
)

@Composable
fun GlassTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    minLines: Int = 1,
    maxLines: Int = if (minLines > 1) minLines else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        label = label,
        placeholder = placeholder,
        minLines = minLines,
        maxLines = maxLines,
        keyboardOptions = if (keyboardType == KeyboardType.Text) keyboardOptions else KeyboardOptions(keyboardType = keyboardType),
        colors = glassTextFieldColors(),
        shape = RoundedCornerShape(12.dp),
    )
}

/** 实心白卡：圆角 16 + 发丝描边。[glassFields] 参数保留兼容，一律忽略。 */
@Composable
@Suppress("UNUSED_PARAMETER")
fun GlassCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    glassFields: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    CompositionLocalProvider(
        LocalContentColor provides DemoInk,
        LocalGlassChrome provides false,
        LocalGlassFields provides false,
        LocalOverPhoto provides false,
    ) {
        Column(
            modifier
                .fillMaxWidth()
                .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>())
                .clip(shape)
                .background(DemoCard)
                .border(1.dp, DemoHairline, shape)
                .padding(padding),
            content = content,
        )
    }
}

@Composable
fun glassSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = Color.White,
    checkedTrackColor = DemoAccent,
    checkedBorderColor = Color.Transparent,
    uncheckedThumbColor = Color.White,
    uncheckedTrackColor = DemoSunk,
    uncheckedBorderColor = DemoHairline,
    disabledCheckedThumbColor = Color.White,
    disabledCheckedTrackColor = DemoHairline,
    disabledUncheckedThumbColor = Color.White,
    disabledUncheckedTrackColor = DemoSunk,
    disabledUncheckedBorderColor = DemoHairline,
)

@Composable
fun glassSliderColors() = SliderDefaults.colors(
    thumbColor = DemoAccent,
    activeTrackColor = DemoAccent,
    inactiveTrackColor = DemoSunk,
    disabledThumbColor = DemoInk2,
    disabledActiveTrackColor = DemoHairline,
    disabledInactiveTrackColor = DemoSunk,
)

@Composable
fun glassCheckboxColors() = CheckboxDefaults.colors(
    checkedColor = DemoAccent,
    checkmarkColor = Color.White,
    uncheckedColor = DemoInk2,
    disabledCheckedColor = DemoHairline,
    disabledUncheckedColor = DemoHairline,
)

@Composable
fun glassToggleButtonColors() = ToggleButtonDefaults.toggleButtonColors(
    containerColor = DemoSunk,
    contentColor = DemoInk,
    checkedContainerColor = DemoAccent,
    checkedContentColor = Color.White,
)

@Composable
fun glassChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = DemoSunk,
    labelColor = DemoInk2,
    iconColor = DemoInk2,
    selectedContainerColor = DemoAccent,
    selectedLabelColor = Color.White,
    selectedLeadingIconColor = Color.White,
    disabledContainerColor = DemoSunk,
    disabledLabelColor = DemoInk2,
)
