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
import com.mie.kreaworkbench.ui.theme.LocalIsDark
import com.mie.kreaworkbench.ui.theme.cardBorder
import com.mie.kreaworkbench.ui.theme.isClassic

/** 玻璃弹层里为 true。模型和采样页不包这层，控件保持原来的配色。 */
val LocalGlassChrome = staticCompositionLocalOf { false }

/**
 * 玻璃底上的「实心胶囊类」控件（下拉、勾选）是否也换成玻璃。
 */
val LocalGlassFields = staticCompositionLocalOf { false }

/** 浅色玻璃底上的填充（ink 4%），深色玻璃底上的填充（白 8%）。 */
@Composable
private fun glassFill(): Color = if (LocalIsDark.current) Color.White.copy(alpha = 0.08f) else Color(0x0D111114)

@Composable
private fun glassFillDisabled(): Color = if (LocalIsDark.current) Color.White.copy(alpha = 0.04f) else Color(0x08111114)

@Composable
private fun glassStroke(): Color = if (LocalIsDark.current) Color.White.copy(alpha = 0.70f) else Color(0x24111114)

@Composable
fun glassColorScheme(): ColorScheme {
    if (isClassic()) return MaterialTheme.colorScheme
    val scheme = MaterialTheme.colorScheme
    val dark = LocalIsDark.current
    fun f(alpha: Float) = if (dark) Color.White.copy(alpha = alpha) else Color(0x11111114).copy(alpha = alpha)
    return scheme.copy(
        primary = ImmersiveInk,
        onPrimary = if (dark) Color.Black else Color.White,
        onSurface = ImmersiveInk,
        onSurfaceVariant = ImmersiveInkMuted,
        surface = f(0.08f),
        surfaceBright = f(0.12f),
        surfaceContainerLowest = f(0.04f),
        surfaceContainerLow = f(0.06f),
        surfaceContainer = f(0.10f),
        surfaceContainerHigh = f(0.14f),
        surfaceContainerHighest = f(0.18f),
        surfaceVariant = f(0.10f),
        outline = ImmersiveHairline,
        outlineVariant = ImmersiveHairline,
        error = GlassDanger,
        primaryContainer = f(0.22f),
        onPrimaryContainer = ImmersiveInk,
        secondaryContainer = f(0.20f),
        onSecondaryContainer = ImmersiveInk,
    )
}

@Composable
fun glassTextFieldColors() =
    if (isClassic()) {
        OutlinedTextFieldDefaults.colors()
    } else {
        val dark = LocalIsDark.current
        OutlinedTextFieldDefaults.colors(
            focusedTextColor = ImmersiveInk,
            unfocusedTextColor = ImmersiveInk,
            disabledTextColor = ImmersiveInkMuted,
            focusedContainerColor = glassFill(),
            unfocusedContainerColor = glassFill(),
            disabledContainerColor = glassFillDisabled(),
            cursorColor = if (dark) Color.White else ImmersiveInk,
            errorCursorColor = GlassDanger,
            focusedBorderColor = glassStroke(),
            unfocusedBorderColor = ImmersiveHairline,
            disabledBorderColor = if (dark) Color.White.copy(alpha = 0.12f) else Color(0x14111114),
            errorBorderColor = GlassDanger,
            focusedPlaceholderColor = ImmersiveInkMuted,
            unfocusedPlaceholderColor = ImmersiveInkMuted,
            disabledPlaceholderColor = ImmersiveInkMuted,
            focusedLabelColor = ImmersiveInk,
            unfocusedLabelColor = ImmersiveInkMuted,
            disabledLabelColor = ImmersiveInkMuted,
            focusedLeadingIconColor = ImmersiveInk,
            unfocusedLeadingIconColor = ImmersiveInkMuted,
            focusedTrailingIconColor = ImmersiveInk,
            unfocusedTrailingIconColor = ImmersiveInkMuted,
        )
    }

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

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    glassFields: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    val fields = glassFields || LocalGlassFields.current
    val classic = isClassic()
    CompositionLocalProvider(
        LocalContentColor provides if (classic) MaterialTheme.colorScheme.onSurface else ImmersiveInk,
        LocalGlassChrome provides !classic,
        LocalGlassFields provides (fields && !classic),
        LocalOverPhoto provides false,
    ) {
        Column(
            modifier
                .fillMaxWidth()
                .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>())
                .clip(shape)
                .then(
                    if (classic) {
                        Modifier.background(MaterialTheme.colorScheme.surfaceBright)
                    } else {
                        Modifier.background(if (LocalIsDark.current) Color(0x33000000) else Color.White.copy(alpha = 0.92f))
                    },
                )
                .border(1.dp, if (classic) cardBorder() else ImmersiveHairline, shape)
                .padding(padding),
            content = content,
        )
    }
}

@Composable
fun glassSwitchColors() = if (isClassic()) SwitchDefaults.colors() else if (LocalIsDark.current) {
        SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = Color.White.copy(alpha = 0.45f),
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = Color.White.copy(alpha = 0.16f),
            uncheckedBorderColor = ImmersiveHairline,
            disabledCheckedThumbColor = Color.White.copy(alpha = 0.40f),
            disabledCheckedTrackColor = Color.White.copy(alpha = 0.16f),
            disabledUncheckedThumbColor = Color.White.copy(alpha = 0.35f),
            disabledUncheckedTrackColor = Color.White.copy(alpha = 0.08f),
            disabledUncheckedBorderColor = Color.White.copy(alpha = 0.12f),
        )
    } else {
        SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = Color(0xFF111114),
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = Color(0x26111114),
            uncheckedBorderColor = ImmersiveHairline,
            disabledCheckedThumbColor = Color.White.copy(alpha = 0.60f),
            disabledCheckedTrackColor = Color(0x66111114),
            disabledUncheckedThumbColor = Color.White,
            disabledUncheckedTrackColor = Color(0x14111114),
            disabledUncheckedBorderColor = Color(0x14111114),
        )
    }

@Composable
fun glassSliderColors() = if (isClassic()) SliderDefaults.colors() else if (LocalIsDark.current) {
        SliderDefaults.colors(
            thumbColor = Color.White,
            activeTrackColor = Color.White.copy(alpha = 0.85f),
            inactiveTrackColor = Color.White.copy(alpha = 0.22f),
            disabledThumbColor = Color.White.copy(alpha = 0.40f),
            disabledActiveTrackColor = Color.White.copy(alpha = 0.30f),
            disabledInactiveTrackColor = Color.White.copy(alpha = 0.12f),
        )
    } else {
        SliderDefaults.colors(
            thumbColor = Color(0xFF111114),
            activeTrackColor = Color(0xFF111114),
            inactiveTrackColor = Color(0x26111114),
            disabledThumbColor = Color(0x66111114),
            disabledActiveTrackColor = Color(0x66111114),
            disabledInactiveTrackColor = Color(0x14111114),
        )
    }

/** 玻璃底上的勾选框：选中实心 ink/白、勾反色，未选是描边。 */
@Composable
fun glassCheckboxColors() = if (isClassic()) CheckboxDefaults.colors() else if (LocalIsDark.current) {
        CheckboxDefaults.colors(
            checkedColor = Color.White,
            checkmarkColor = Color.Black,
            uncheckedColor = ImmersiveInkMuted,
            disabledCheckedColor = Color.White.copy(alpha = 0.40f),
            disabledUncheckedColor = Color.White.copy(alpha = 0.28f),
        )
    } else {
        CheckboxDefaults.colors(
            checkedColor = Color(0xFF111114),
            checkmarkColor = Color.White,
            uncheckedColor = ImmersiveInkMuted,
            disabledCheckedColor = Color(0x66111114),
            disabledUncheckedColor = Color(0x66111114),
        )
    }

@Composable
fun glassToggleButtonColors() = if (isClassic()) ToggleButtonDefaults.toggleButtonColors() else if (LocalIsDark.current) {
        ToggleButtonDefaults.toggleButtonColors(
            containerColor = Color.White.copy(alpha = 0.12f),
            contentColor = ImmersiveInk,
            checkedContainerColor = Color.White,
            checkedContentColor = Color(0xFF1A1D23),
        )
    } else {
        ToggleButtonDefaults.toggleButtonColors(
            containerColor = Color(0x0F111114),
            contentColor = ImmersiveInk,
            checkedContainerColor = Color(0xFF111114),
            checkedContentColor = Color.White,
        )
    }

@Composable
fun glassChipColors() = if (isClassic()) FilterChipDefaults.filterChipColors() else if (LocalIsDark.current) {
        FilterChipDefaults.filterChipColors(
            containerColor = Color.White.copy(alpha = 0.08f),
            labelColor = ImmersiveInk,
            iconColor = ImmersiveInk,
            selectedContainerColor = Color.White.copy(alpha = 0.28f),
            selectedLabelColor = Color.White,
            selectedLeadingIconColor = Color.White,
            disabledContainerColor = glassFillDisabled(),
            disabledLabelColor = ImmersiveInkMuted,
        )
    } else {
        FilterChipDefaults.filterChipColors(
            containerColor = Color(0x0F111114),
            labelColor = ImmersiveInk,
            iconColor = ImmersiveInk,
            selectedContainerColor = Color(0xFF111114),
            selectedLabelColor = Color.White,
            selectedLeadingIconColor = Color.White,
            disabledContainerColor = glassFillDisabled(),
            disabledLabelColor = ImmersiveInkMuted,
        )
    }
