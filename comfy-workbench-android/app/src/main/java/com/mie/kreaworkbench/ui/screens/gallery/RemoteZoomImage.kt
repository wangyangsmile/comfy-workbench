package com.mie.kreaworkbench.ui.screens.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlin.math.max

/**
 * 大图页的单张图：双指缩放 / 放大后拖动 / 双击复位，单手横向滑动留给外层 pager。
 *
 * 与本地查看器的 [com.mie.kreaworkbench.ui.screens.viewer.ZoomImage] 的区别是数据源是网络 URL、
 * 且不做 hero 共享元素（缩略图 → 大图用淡入），所以不需要先解码文件头算比例。
 */
@Composable
fun RemoteZoomImage(
    url: String,
    active: Boolean,
    onToggleChrome: () -> Unit,
    onZoomed: (Boolean) -> Unit,
) {
    val ctx = LocalContext.current
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val boxW = with(LocalDensity.current) { maxWidth.toPx() }.coerceAtLeast(1f)
        val boxH = with(LocalDensity.current) { maxHeight.toPx() }.coerceAtLeast(1f)
        var scale by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        val maxScale = 5f

        fun clamp(o: Offset, s: Float): Offset {
            val mx = max(0f, boxW * (s - 1f) / 2f)
            val my = max(0f, boxH * (s - 1f) / 2f)
            return Offset(o.x.coerceIn(-mx, mx), o.y.coerceIn(-my, my))
        }

        // 翻到别的图时复位：上一张的放大状态不能带到下一张。
        LaunchedEffect(active, url) {
            if (active) {
                scale = 1f
                offset = Offset.Zero
                onZoomed(false)
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onToggleChrome() },
                        onDoubleTap = {
                            if (scale > 1.01f) {
                                scale = 1f
                                offset = Offset.Zero
                                onZoomed(false)
                            } else {
                                scale = 2.5f
                                onZoomed(true)
                            }
                        },
                    )
                }
                // 只有「多指」或「已经放大」才接管手势；否则不消费，让 pager 正常翻页。
                .pointerInput(maxScale) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        do {
                            val event = awaitPointerEvent()
                            val pointers = event.changes.count { it.pressed }
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            if (pointers > 1 || scale > 1.01f) {
                                val next = (scale * zoom).coerceIn(1f, maxScale)
                                scale = next
                                offset = clamp(offset + pan, next)
                                onZoomed(next > 1.01f)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = ImageRequest.Builder(ctx).data(url).crossfade(160).build(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
            )
        }
    }
}
