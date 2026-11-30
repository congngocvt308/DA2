package com.cong.smartalarm.core.designsystem.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Chuyển động chung khi chọn / bỏ chọn (ô ngày, chip, radio, ô tích…), để cả app cùng một nhịp:
 * màu đổi trong [SelectionColorMillis] ms, khi vừa được chọn thì nảy nhẹ, dấu tích / chấm nở ra.
 */
const val SelectionColorMillis = 200

/** Màu nền / chữ / viền đổi mượt theo trạng thái chọn. */
@Composable
fun animateSelectionColor(selected: Boolean, on: Color, off: Color, label: String = "selection"): State<Color> =
    animateColorAsState(if (selected) on else off, tween(SelectionColorMillis), label = label)

/** Vừa được chọn: co lại một chút rồi nảy về kích thước cũ. Lần vẽ đầu tiên không nảy. */
fun Modifier.popOnSelect(selected: Boolean): Modifier = composed {
    val scale = remember { Animatable(1f) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(selected) {
        if (first[0]) {
            first[0] = false
            return@LaunchedEffect
        }
        if (selected) {
            scale.animateTo(0.88f, tween(70))
            scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
        }
    }
    graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** Dấu tích / chấm radio: nở ra khi chọn, thu lại khi bỏ chọn. */
@Composable
fun SelectionMark(visible: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = scaleIn(spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium), initialScale = 0.3f) + fadeIn(tween(120)),
        exit = scaleOut(tween(120), targetScale = 0.3f) + fadeOut(tween(120))
    ) {
        content()
    }
}
