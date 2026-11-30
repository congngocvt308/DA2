package com.cong.smartalarm.navigation

import android.graphics.ColorMatrixColorFilter
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.MotionDurationScale
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cong.smartalarm.core.designsystem.theme.Sticker
import kotlin.math.abs

/*
 * Viên vàng "giọt chất lỏng" của thanh tab, theo thiết kế "Alarm Redesign" (AlarmAppB · goTab):
 * - Viên vàng (680 ms): mép trước vươn về tab đích, dẹt lại; vượt quá đích 7dp rồi bật về, nảy theo chiều dọc.
 * - Hai giọt tròn 22dp và 14dp bay từ tâm tab cũ sang tâm tab mới (600 ms, trễ 70 và 150 ms).
 * - Bộ lọc "goo" (làm mờ rồi cắt ngưỡng độ trong suốt) để viên và giọt dính vào nhau như chất lỏng.
 *   Bộ lọc cần Android 12 (RenderEffect); máy cũ hơn vẫn có viên vàng co giãn nhưng bỏ hai giọt
 *   (không dính thì chúng chỉ là chấm rời).
 */

private const val BlobMillis = 680
private const val DropMillis = 600
private const val TotalMillis = 150 + DropMillis

/** Một khung hình chỉ được đẩy đồng hồ đi tối đa chừng này (≈ 2 khung 60 Hz). */
private const val MaxStepMillis = 34f
private val BlobEase = CubicBezierEasing(0.45f, 0f, 0.25f, 1f)
private val DropEase = CubicBezierEasing(0.55f, 0f, 0.2f, 1f)

/** Mốc thời gian của viên vàng và giá trị tại mỗi mốc (vị trí trái tính theo quãng đường, xem drawBlob). */
private val BlobOffsets = floatArrayOf(0f, 0.42f, 0.72f, 0.88f, 1f)

/** Giọt: bán kính, độ trễ, độ phình ngang giữa đường. */
private class Drop(val radius: Dp, val delayMillis: Int, val stretch: Float)
private val Drops = listOf(Drop(11.dp, 70, 1.25f), Drop(7.dp, 150, 1.5f))

/**
 * Vẽ viên chỉ báo phủ cả thanh tab. [inset] là đệm trong của thanh: các tab nằm trong phần đã trừ đệm, còn
 * lớp vẽ trùm ra cả đệm để viên vàng khi nảy cao hơn không bị cắt.
 */
@Composable
internal fun GooeyTabIndicator(
    selectedIndex: Int,
    tabCount: Int,
    gap: Dp,
    inset: Dp,
    modifier: Modifier = Modifier
) {
    var from by remember { mutableIntStateOf(selectedIndex) }
    var to by remember { mutableIntStateOf(selectedIndex) }
    // Đồng hồ 0 → TotalMillis (ms); viên vàng và từng giọt tự tính tiến độ của mình từ đây.
    // Tự đếm theo khung hình thay vì Animatable: lúc bấm tab, màn tab mới dựng mất 100–300 ms trong một khung,
    // Animatable sẽ nhảy cóc qua cả đoạn kéo dài / vượt đích. Ở đây mỗi khung chỉ tiến tối đa MaxStepMillis,
    // khung chậm thì hiệu ứng chậm theo chứ không mất đoạn nào.
    var clock by remember { mutableFloatStateOf(TotalMillis.toFloat()) }
    LaunchedEffect(selectedIndex) {
        if (selectedIndex == to) return@LaunchedEffect
        from = to
        to = selectedIndex
        clock = 0f
        // Tôn trọng "Tỷ lệ thời lượng hoạt ảnh" của máy như mọi hiệu ứng Compose khác (0 = tắt hiệu ứng)
        val scale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
        if (scale <= 0f) {
            clock = TotalMillis.toFloat()
            return@LaunchedEffect
        }
        var last = withFrameNanos { it }
        while (clock < TotalMillis) {
            withFrameNanos { now ->
                val dt = ((now - last) / 1_000_000f).coerceAtMost(MaxStepMillis)
                last = now
                clock = (clock + dt / scale).coerceAtMost(TotalMillis.toFloat())
            }
        }
    }

    val density = LocalDensity.current
    val goo = remember(density) {
        if (Build.VERSION.SDK_INT >= 31) gooEffect(with(density) { 6.dp.toPx() }) else null
    }

    Canvas(modifier.graphicsLayer { if (goo != null) renderEffect = goo }) {
        val pad = inset.toPx()
        val g = gap.toPx()
        val innerH = size.height - 2 * pad
        val w = (size.width - 2 * pad - g * (tabCount - 1)) / tabCount
        val fl = from * (w + g)
        val tl = to * (w + g)
        val t = clock
        val moving = from != to && t < TotalMillis

        // --- Viên vàng ---
        var left = tl
        var width = w
        var scaleY = 1f
        if (moving && t < BlobMillis) {
            val d = abs(tl - fl)
            val dir = if (tl > fl) 1f else -1f
            val p = BlobEase.transform(t / BlobMillis)
            val overshoot = 7.dp.toPx()
            val settle = 2.dp.toPx()
            left = keyframe(p, floatArrayOf(fl, if (dir > 0) fl + d * 0.25f else fl - d * 0.8f, tl + dir * overshoot, tl - dir * settle, tl))
            width = keyframe(p, floatArrayOf(w, w + d * 0.55f, w * 0.94f, w, w))
            scaleY = keyframe(p, floatArrayOf(1f, 0.76f, 1.1f, 0.96f, 1f))
        }
        val h = innerH * scaleY
        val radius = 20.dp.toPx()
        drawRoundRect(
            color = Sticker.Yellow,
            topLeft = Offset(pad + left, pad + (innerH - h) / 2),
            size = Size(width, h),
            cornerRadius = CornerRadius(radius, radius * scaleY)
        )

        // --- Hai giọt bay theo (chỉ khi có bộ lọc goo) ---
        if (moving && goo != null) {
            val c0 = pad + fl + w / 2
            val c1 = pad + tl + w / 2
            val cy = pad + innerH / 2
            Drops.forEach { drop ->
                val local = ((t - drop.delayMillis) / DropMillis).coerceAtLeast(0f)
                if (local >= 1f) return@forEach
                val p = DropEase.transform(local)
                val r = drop.radius.toPx()
                val cx = c0 + (c1 - c0) * p
                val sx = if (p < 0.5f) lerp(1f, drop.stretch, p / 0.5f) else lerp(drop.stretch, 0.6f, (p - 0.5f) / 0.5f)
                val sy = if (p < 0.5f) lerp(1f, 0.8f, p / 0.5f) else lerp(0.8f, 0.6f, (p - 0.5f) / 0.5f)
                drawOval(
                    color = Sticker.Yellow,
                    topLeft = Offset(cx - r * sx, cy - r * sy),
                    size = Size(2 * r * sx, 2 * r * sy)
                )
            }
        }
    }
}

/** Nội suy tuyến tính giữa các giá trị tại [BlobOffsets] (giống keyframe của Web Animations). */
private fun keyframe(p: Float, values: FloatArray): Float {
    for (i in 1 until BlobOffsets.size) {
        if (p <= BlobOffsets[i]) {
            val f = (p - BlobOffsets[i - 1]) / (BlobOffsets[i] - BlobOffsets[i - 1])
            return lerp(values[i - 1], values[i], f)
        }
    }
    return values.last()
}

private fun lerp(a: Float, b: Float, f: Float) = a + (b - a) * f

/**
 * Bộ lọc goo như SVG của thiết kế: feGaussianBlur stdDeviation 6 rồi alpha × 22 − 10.
 * RenderEffect nhận bán kính (Skia đổi sang sigma = 0,577·r + 0,5) nên đổi ngược từ sigma 6.
 */
@RequiresApi(31)
private fun gooEffect(sigmaPx: Float): RenderEffect {
    val radius = ((sigmaPx - 0.5f) / 0.57735f).coerceAtLeast(1f)
    val blur = android.graphics.RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.DECAL)
    val threshold = ColorMatrixColorFilter(
        floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 22f, -10f * 255f
        )
    )
    return android.graphics.RenderEffect.createColorFilterEffect(threshold, blur).asComposeRenderEffect()
}
