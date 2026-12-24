package org.forumidea.free.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** 按压回弹：手指按下时轻微缩小，松手弹回，给可点击卡片 / 行增加触感动效。 */
fun Modifier.pressScale(scale: Float = 0.96f): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val s by animateFloatAsState(
        targetValue = if (pressed) scale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "pressScale",
    )
    this
        .graphicsLayer {
            scaleX = s
            scaleY = s
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                try {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    do {
                        awaitPointerEvent()
                    } while (currentEvent.changes.any { it.pressed })
                } finally {
                    pressed = false
                }
            }
        }
}

/** 列表 / 区块入场：淡入 + 上浮 + 轻微放大，按 index 做错峰延迟。 */
@Composable
fun Reveal(
    index: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var shown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (shown) return@LaunchedEffect
        val d = index.coerceIn(0, 8) * 32L
        if (d > 0) delay(d)
        shown = true
    }
    val p by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(340, easing = FastOutSlowInEasing),
        label = "reveal",
    )
    Box(
        modifier = modifier.graphicsLayer {
            alpha = p
            translationY = (1f - p) * 22.dp.toPx()
            val sc = 0.97f + 0.03f * p
            scaleX = sc
            scaleY = sc
        },
    ) { content() }
}
