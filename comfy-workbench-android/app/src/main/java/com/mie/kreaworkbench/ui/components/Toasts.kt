package com.mie.kreaworkbench.ui.components

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.dokar.sonner.Toaster
import com.dokar.sonner.ToasterState
import com.dokar.sonner.rememberToasterState
import com.mie.kreaworkbench.ui.theme.DemoHairline
import com.mie.kreaworkbench.ui.theme.DemoInk

val LocalToaster = staticCompositionLocalOf<ToasterState?> { null }

@Composable
fun AppToaster(content: @Composable () -> Unit) {
    val toaster = rememberToasterState()
    CompositionLocalProvider(LocalToaster provides toaster) {
        content()
        // 全 App 统一 Toast：实心白底 + 墨字 + 发丝描边，圆角 12，无玻璃。
        // 进出场动画保留 sonner 默认，不传参数。
        Toaster(
            state = toaster,
            darkTheme = false,
            richColors = false,
            alignment = Alignment.TopCenter,
            contentColor = { DemoInk },
            background = { SolidColor(Color.White) },
            border = { BorderStroke(1.dp, DemoHairline) },
            shape = { RoundedCornerShape(12.dp) },
        )
    }
}

fun notify(toaster: ToasterState?, context: Context, message: String) {
    if (message.isBlank()) return
    if (toaster != null) {
        toaster.show(message)
    } else {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
}
