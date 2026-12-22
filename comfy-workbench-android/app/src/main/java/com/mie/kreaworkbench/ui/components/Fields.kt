package com.mie.kreaworkbench.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.Lucide
import com.mie.kreaworkbench.R
import com.mie.kreaworkbench.ui.theme.DemoAccent
import com.mie.kreaworkbench.ui.theme.DemoCard
import com.mie.kreaworkbench.ui.theme.DemoHairline
import com.mie.kreaworkbench.ui.theme.DemoInk
import com.mie.kreaworkbench.ui.theme.DemoInk2
import com.mie.kreaworkbench.ui.theme.DemoSunk

/** 下拉字段（实心白底 + 发丝描边，圆角 12），点开走实心选择抽屉。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuField(
    label: String,
    value: String,
    options: List<String>,
    modifier: Modifier = Modifier,
    onPick: (Int) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, color = DemoInk2) },
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = DemoInk),
            trailingIcon = { Icon(Lucide.ChevronDown, null, tint = DemoInk2) },
            colors = glassTextFieldColors(),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Box(Modifier.matchParentSize().clickable { open = true })
    }
    if (open) {
        ChoiceSheet(label, options, options.indexOf(value), onDismiss = { open = false }) { index ->
            open = false
            onPick(index)
        }
    }
}

/** 紧凑下拉框（40dp / 圆角 10 / 沉底 + 发丝描边，13sp）。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompactMenuField(
    value: String,
    options: List<String>,
    modifier: Modifier = Modifier,
    // 只给字段当前显示的值文字上色（模型缺失整段标红用）；默认 null = 墨字。
    // 不能放到参数表末尾——现有调用点是尾随 lambda 写法。
    valueColor: Color? = null,
    onPick: (Int) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(shape)
            .background(DemoSunk)
            .border(1.dp, DemoHairline, shape)
            .clickable(enabled = options.isNotEmpty()) { open = true }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            value,
            style = MaterialTheme.typography.labelMedium,
            color = valueColor ?: DemoInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            Lucide.ChevronDown,
            null,
            tint = DemoInk2,
            modifier = Modifier.size(18.dp),
        )
    }
    if (open) {
        ChoiceSheet(stringResource(R.string.action_choose), options, options.indexOf(value), onDismiss = { open = false }) { index ->
            open = false
            onPick(index)
        }
    }
}

/** 选择抽屉：统一实心白底抽屉（顶角 20），选中墨绿勾。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChoiceSheet(
    title: String,
    options: List<String>,
    selected: Int,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit,
) {
    GlassBottomSheet(onDismissRequest = onDismiss) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = DemoInk,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            options.forEachIndexed { index, item ->
                ListItem(
                    headlineContent = {
                        Text(item, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    },
                    trailingContent = if (index == selected) {
                        { Icon(Lucide.Check, null, tint = DemoAccent) }
                    } else {
                        null
                    },
                    colors = ListItemDefaults.colors(
                        containerColor = Color.Transparent,
                        headlineColor = DemoInk,
                        trailingIconColor = DemoAccent,
                    ),
                    modifier = Modifier.clickable { onPick(index) },
                )
            }
        }
    }
}

/** 与 CompactMenuField 同款的单行输入框（40dp / 圆角 10 / 沉底，聚焦墨绿描边）。 */
@Composable
fun CompactTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    enabled: Boolean = true,
    placeholder: String? = null,
) {
    val shape = RoundedCornerShape(10.dp)
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        textStyle = MaterialTheme.typography.labelMedium.copy(
            color = if (enabled) DemoInk else DemoInk2,
        ),
        cursorBrush = SolidColor(DemoAccent),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier.height(40.dp).onFocusChanged { focused = it.isFocused },
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(if (enabled) DemoSunk else DemoCard)
                    .border(1.dp, if (focused && enabled) DemoAccent else DemoHairline, shape)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty() && !placeholder.isNullOrEmpty()) {
                    Text(
                        placeholder,
                        style = MaterialTheme.typography.labelMedium,
                        color = DemoInk2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                inner()
            }
        },
    )
}

/** 小输入框（40dp / 圆角 10 / 白底发丝描边，11sp）。 */
@Composable
fun MiniField(
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(10.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.labelSmall.copy(color = DemoInk),
        cursorBrush = SolidColor(DemoAccent),
        modifier = modifier.height(40.dp),
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(DemoCard)
                    .border(1.dp, DemoHairline, shape)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(placeholder, style = MaterialTheme.typography.labelSmall, color = DemoInk2, maxLines = 1)
                }
                inner()
            }
        },
    )
}

@Composable
fun ModelLine(path: String) {
    val file = path.substringAfterLast('\\').substringAfterLast('/')
    val folder = path.removeSuffix(file).trim('\\', '/')
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            file,
            fontWeight = FontWeight.Bold,
            color = DemoInk,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (folder.isNotBlank()) {
            Text(
                folder,
                color = DemoInk2,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val gb = bytes / 1024.0 / 1024.0 / 1024.0
    if (gb >= 1) return String.format("%.2f GB", gb)
    val mb = bytes / 1024.0 / 1024.0
    return String.format("%.1f MB", mb)
}
