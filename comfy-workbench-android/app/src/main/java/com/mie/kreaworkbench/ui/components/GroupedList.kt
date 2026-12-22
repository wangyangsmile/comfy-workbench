package com.mie.kreaworkbench.ui.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.mie.kreaworkbench.ui.motion.pressScale
import com.mie.kreaworkbench.ui.theme.DemoHairline
import com.mie.kreaworkbench.ui.theme.DemoInk
import com.mie.kreaworkbench.ui.theme.DemoInk2

/** 分组列表：一组一张实心白卡（圆角 16），行间发丝线。 */
@Composable
fun CardGroup(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        if (!title.isNullOrBlank()) {
            GroupTitle(title)
        }
        KitCard(padding = 0.dp) { content() }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GroupTitle(text: String) {
    Text(
        text,
        color = DemoInk2,
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp, top = 4.dp),
    )
}

/** 分组列表行：白卡内透明行底，墨字/次要副文，行间发丝线。 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GroupedItem(
    index: Int,
    count: Int,
    onClick: (() -> Unit)? = null,
    headline: @Composable () -> Unit,
    supporting: (@Composable () -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val src = remember { MutableInteractionSource() }
    if (index > 0 && index < count) {
        HorizontalDivider(
            thickness = 1.dp,
            color = DemoHairline,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
    ListItem(
        headlineContent = headline,
        supportingContent = supporting,
        leadingContent = leading,
        trailingContent = trailing,
        colors = ListItemDefaults.colors(
            containerColor = Color.Transparent,
            headlineColor = DemoInk,
            supportingColor = DemoInk2,
            leadingIconColor = DemoInk,
            trailingIconColor = DemoInk2,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressScale(src) else Modifier)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = src,
                        indication = LocalIndication.current,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
    )
}
