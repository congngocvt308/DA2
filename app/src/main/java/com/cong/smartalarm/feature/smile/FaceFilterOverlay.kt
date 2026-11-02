package com.cong.smartalarm.feature.smile

import android.graphics.PointF
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.cong.smartalarm.R
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

// Kích thước / vị trí lấy từ thiết kế "Face Icons" (bộ 3b Cún con), tính theo khoảng cách 2 mắt trên màn hình
private const val EYE_WIDTH = 0.77f
private const val MOUTH_WIDTH = 1.55f
private const val EAR_WIDTH = 0.73f
private const val NOSE_WIDTH = 0.56f
private const val BLUSH_WIDTH = 0.60f
private const val EAR_SPREAD = 1.12f        // Tai lệch ra 2 bên so với điểm giữa 2 mắt
private const val EAR_LIFT = -0.61f         // Tai cao hơn đường nối 2 mắt
private const val SMILE_DROP = 0.08f        // Ảnh miệng cười có lưỡi thè xuống nên hạ tâm ảnh một chút
private const val LIP_ABOVE_MOUTH_BOTTOM = 0.15f
private const val FACE_WIDTH_PER_EYE_GAP = 2.2f

// Tai vẫy ±6° quanh điểm (70%, 5%) của ảnh tai, chu kỳ 1.8 s, tai phải trễ 0.4 s; mũi phập phồng 1 → 1.1 trong 1.2 s
private const val EAR_SWING_DEG = 6f
private const val EAR_PERIOD_MS = 1800
private const val RIGHT_EAR_DELAY = 0.4f / 1.8f
private val EAR_PIVOT = Offset(0.7f, 0.05f)
private const val NOSE_PERIOD_MS = 1200
private const val NOSE_PULSE = 0.1f

/** Lớp phủ Canvas vẽ filter "Cún con" (tai, má hồng, mũi, mắt, miệng) lên đúng vị trí landmark khuôn mặt trên khung camera. */
@Composable
fun FaceFilterOverlay(
    uiState: FaceMissionUiState,
    previewWidth: Float,
    previewHeight: Float,
    modifier: Modifier = Modifier
) {
    val imgEyeOpen = ImageBitmap.imageResource(id = R.drawable.filter_dog_eye_open)
    val imgEyeClosed = ImageBitmap.imageResource(id = R.drawable.filter_dog_eye_closed)
    val imgMouthSmile = ImageBitmap.imageResource(id = R.drawable.filter_dog_mouth_smile)
    val imgMouthFrown = ImageBitmap.imageResource(id = R.drawable.filter_dog_mouth_frown)
    val imgEar = ImageBitmap.imageResource(id = R.drawable.filter_dog_ear)
    val imgNose = ImageBitmap.imageResource(id = R.drawable.filter_dog_nose)
    val imgBlush = ImageBitmap.imageResource(id = R.drawable.filter_dog_blush)

    val motion = rememberInfiniteTransition(label = "dogFilter")
    val earPhase = motion.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(EAR_PERIOD_MS, easing = LinearEasing)),
        label = "ear"
    )
    val nosePhase = motion.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(NOSE_PERIOD_MS, easing = LinearEasing)),
        label = "nose"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        if (previewWidth <= 0 || previewHeight <= 0 || uiState.cameraWidth <= 0 || uiState.cameraHeight <= 0) return@Canvas

        // PreviewView FILL_CENTER phóng đều 2 chiều rồi cắt phần thừa; camera trước lật gương theo trục X
        val scale = max(previewWidth / uiState.cameraWidth, previewHeight / uiState.cameraHeight)
        val cropX = (previewWidth - uiState.cameraWidth * scale) / 2f
        val cropY = (previewHeight - uiState.cameraHeight * scale) / 2f
        fun PointF.toView() = Offset(previewWidth - (x * scale + cropX), y * scale + cropY)

        val leftEye = uiState.leftEyePoint?.toView()
        val rightEye = uiState.rightEyePoint?.toView()
        val extras = uiState.extraPoints

        // Trục khuôn mặt lấy từ chính 2 mắt trên màn hình, nên góc nghiêng luôn khớp với hình đã lật gương
        val eyesOnScreen = if (leftEye != null && rightEye != null) {
            if (leftEye.x <= rightEye.x) leftEye to rightEye else rightEye to leftEye
        } else null
        val eyeGap = eyesOnScreen?.let { (a, b) -> (b - a).getDistance() }
            ?: (uiState.faceWidthPx * scale / FACE_WIDTH_PER_EYE_GAP)
        val angle = eyesOnScreen?.let { (a, b) -> Math.toDegrees(atan2(b.y - a.y, b.x - a.x).toDouble()).toFloat() }
            ?: uiState.headRotationZ
        val rad = Math.toRadians(angle.toDouble())
        val across = Offset(cos(rad).toFloat(), sin(rad).toFloat())  // Ngang mặt, từ trái sang phải màn hình
        val down = Offset(-across.y, across.x)                        // Dọc mặt, hướng xuống cằm

        // ----------------------------------------------------
        // 1. TAI (vẽ trước để nằm dưới các phần khác)
        // ----------------------------------------------------
        eyesOnScreen?.let { (a, b) ->
            val mid = (a + b) / 2f
            val lift = down * (EAR_LIFT * eyeGap)
            drawSticker(
                imgEar, mid - across * (EAR_SPREAD * eyeGap) + lift, EAR_WIDTH * eyeGap, angle,
                swing = earSwing(earPhase.value), swingPivot = EAR_PIVOT
            )
            drawSticker(
                imgEar, mid + across * (EAR_SPREAD * eyeGap) + lift, EAR_WIDTH * eyeGap, angle,
                mirrored = true, swing = earSwing(earPhase.value - RIGHT_EAR_DELAY), swingPivot = EAR_PIVOT
            )
        }

        // ----------------------------------------------------
        // 2. MÁ HỒNG + MŨI
        // ----------------------------------------------------
        listOfNotNull(extras.leftCheek, extras.rightCheek).forEach { cheek ->
            drawSticker(imgBlush, cheek.toView(), BLUSH_WIDTH * eyeGap, angle)
        }
        extras.noseBase?.let { nose ->
            val pulse = 1f + NOSE_PULSE / 2f * (1f - cos(2f * PI.toFloat() * nosePhase.value))
            drawSticker(imgNose, nose.toView(), NOSE_WIDTH * eyeGap, angle, pulse = pulse)
        }

        // ----------------------------------------------------
        // 3. MIỆNG: neo ở đường môi (giữa 2 khóe miệng), thiếu khóe miệng thì suy từ điểm môi dưới
        // ----------------------------------------------------
        val mouthLeft = extras.mouthLeft
        val mouthRight = extras.mouthRight
        val lipLine = if (mouthLeft != null && mouthRight != null) {
            (mouthLeft.toView() + mouthRight.toView()) / 2f
        } else {
            uiState.mouthPoint?.toView()?.let { it - down * (LIP_ABOVE_MOUTH_BOTTOM * eyeGap) }
        }
        lipLine?.let { lip ->
            if (uiState.isSmileValid) {
                drawSticker(imgMouthSmile, lip + down * (SMILE_DROP * eyeGap), MOUTH_WIDTH * eyeGap, angle)
            } else {
                drawSticker(imgMouthFrown, lip, MOUTH_WIDTH * eyeGap, angle)
            }
        }

        // ----------------------------------------------------
        // 4. MẮT (vẽ sau cùng để luôn nổi trên tai / má); mắt bên phải màn hình dùng ảnh lật
        // ----------------------------------------------------
        val screenRightEye = eyesOnScreen?.second
        leftEye?.let { pt ->
            val image = if (uiState.isLeftEyeOpen) imgEyeOpen else imgEyeClosed
            drawSticker(image, pt, EYE_WIDTH * eyeGap, angle, mirrored = pt == screenRightEye)
        }
        rightEye?.let { pt ->
            val image = if (uiState.isRightEyeOpen) imgEyeOpen else imgEyeClosed
            drawSticker(image, pt, EYE_WIDTH * eyeGap, angle, mirrored = pt == screenRightEye)
        }
    }
}

private fun earSwing(phase: Float): Float = -EAR_SWING_DEG * cos(2f * PI.toFloat() * phase)

/** Vẽ một ảnh filter có tâm tại [center], rộng [width] (cao theo tỉ lệ ảnh), xoay theo mặt rồi lật / vẫy / phập phồng. */
private fun DrawScope.drawSticker(
    image: ImageBitmap,
    center: Offset,
    width: Float,
    angle: Float,
    mirrored: Boolean = false,
    swing: Float = 0f,
    swingPivot: Offset = Offset(0.5f, 0.5f),
    pulse: Float = 1f
) {
    val height = width * image.height / image.width
    val topLeft = Offset(center.x - width / 2f, center.y - height / 2f)
    withTransform({
        rotate(degrees = angle, pivot = center)
        if (mirrored) scale(scaleX = -1f, scaleY = 1f, pivot = center)
        if (swing != 0f) rotate(degrees = swing, pivot = topLeft + Offset(width * swingPivot.x, height * swingPivot.y))
        if (pulse != 1f) scale(scaleX = pulse, scaleY = pulse, pivot = center)
    }) {
        drawImage(
            image = image,
            dstOffset = IntOffset(topLeft.x.roundToInt(), topLeft.y.roundToInt()),
            dstSize = IntSize(width.roundToInt(), height.roundToInt()),
            filterQuality = FilterQuality.Medium
        )
    }
}
