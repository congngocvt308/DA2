package com.cong.smartalarm.feature.ringing

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.core.designsystem.theme.Nunito
import com.cong.smartalarm.core.designsystem.theme.Wake

// Mặt trời của màn hoàn thành vẽ theo khung 180 x 180 của thiết kế; mọi số đo bên dưới là dp trong khung đó.
private const val SunBox = 180f

/** Vẽ trong hệ toạ độ dp của khung 180 x 180 (nét vẽ cũng tính bằng dp). */
private inline fun DrawScope.inSunBox(block: DrawScope.() -> Unit) {
    val k = size.width / SunBox
    scale(k, k, pivot = Offset.Zero) { block() }
}

private val PopIn = CubicBezierEasing(0.3f, 1.5f, 0.5f, 1f)

/** Mặt trời đã thức trên màn hoàn thành: bật ra, nhún nhẹ, mắt chớp. */
@Composable
fun HappySun(reducedMotion: Boolean, modifier: Modifier = Modifier) {
    val pop = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, tween(500, easing = PopIn)) }

    val transition = rememberInfiniteTransition(label = "HappySun")
    val bob: State<Float> = if (reducedMotion) remember { mutableFloatStateOf(0f) } else {
        transition.animateFloat(
            0f, -10f,
            infiniteRepeatable(tween(1300, easing = EaseInOut), RepeatMode.Reverse),
            label = "Bob"
        )
    }
    // Mắt mở suốt, chỉ khép rồi mở lại trong 8% cuối của 4 giây
    val blink: State<Float> = if (reducedMotion) remember { mutableFloatStateOf(1f) } else {
        transition.animateFloat(
            initialValue = 1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                keyframes {
                    durationMillis = 4000
                    1f at 3680
                    0.1f at 3840
                    1f at 4000
                }
            ),
            label = "Blink"
        )
    }

    Canvas(
        modifier
            .size(SunBox.dp)
            .graphicsLayer {
                val p = pop.value
                scaleX = 0.6f + 0.4f * p
                scaleY = 0.6f + 0.4f * p
                alpha = p.coerceIn(0f, 1f)
                translationY = bob.value * density
            }
    ) {
        inSunBox {
            val c = Offset(90f, 90f)
            drawCircle(Wake.SunGlow.copy(alpha = 0.45f), radius = 108f, center = c)
            drawCircle(Wake.Sun, radius = 90f, center = c)
            for (x in floatArrayOf(56f, 110f)) {
                withTransform({ scale(1f, blink.value, pivot = Offset(x + 7f, 79f)) }) {
                    drawOval(Wake.Ink, topLeft = Offset(x, 70f), size = Size(14f, 18f))
                }
            }
            for (x in floatArrayOf(34f, 124f)) {
                drawOval(Wake.Cheek.copy(alpha = 0.7f), topLeft = Offset(x, 96f), size = Size(22f, 12f))
            }
            // Miệng cười: nửa vòng cung ngửa lên
            drawArc(
                Wake.Ink, 0f, 180f, useCenter = false,
                topLeft = Offset(90f - 15.5f, 92f - 15.5f), size = Size(31f, 31f),
                style = Stroke(5f, cap = StrokeCap.Round)
            )
        }
    }
}
