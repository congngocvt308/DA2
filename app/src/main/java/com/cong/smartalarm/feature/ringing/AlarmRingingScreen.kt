package com.cong.smartalarm.feature.ringing

import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerButton
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.theme.Nunito
import com.cong.smartalarm.core.designsystem.theme.Sticker
import com.cong.smartalarm.core.designsystem.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Trời đổ chuông: tím đêm ở trên, hồng đào ở chân trời (thiết kế "Alarm Redesign", màn Đổ chuông). */
private val RingSkyTop = Color(0xFF1E1840)
private val RingSkyBottom = Color(0xFFFFB38A)
private val RingSky = Brush.verticalGradient(
    0f to RingSkyTop,
    0.45f to Color(0xFF4E356A),
    0.8f to Color(0xFFC9727A),
    1f to RingSkyBottom
)

private val Weekdays = listOf("Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ Nhật")

/**
 * Màn chuông reo kiểu sticker: viên chuỗi ngày, giờ lớn, mặt trời cười, nút làm nhiệm vụ + báo lại.
 * @param missionLabel việc phải làm để tắt (vd. "Cười 3 giây"); null = không có nhiệm vụ, nút là "Tắt báo thức".
 * @param streakDays chuỗi ngày dậy đúng giờ; 0 thì viên trên cùng hiện tên báo thức.
 */
@Composable
fun AlarmRingingScreen(
    alarmLabel: String,
    missionLabel: String? = null,
    streakDays: Int = 0,
    snoozeMinutes: Int = 5,
    isSnoozeEnabled: Boolean = true,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000)
        }
    }

    // Đỉnh màn tối -> chữ thanh trạng thái sáng; đáy màu đào -> nút điều hướng tối
    WakeSystemBars(top = RingSkyTop, bottom = RingSkyBottom, lightStatus = false, lightNav = true)
    val reducedMotion = rememberReducedMotion()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RingSky)
            .systemBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (streakDays > 0) "Chuỗi $streakDays ngày · đừng để đứt nhé" else alarmLabel.ifBlank { "Báo thức" },
            style = StickerBody,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .background(Sticker.Deep.copy(alpha = 0.6f), CircleShape)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        )
        Text(
            text = now.format(DateTimeFormatter.ofPattern("HH:mm")),
            style = StickerDisplay.copy(fontFeatureSettings = "tnum"),
            fontSize = 112.sp,
            lineHeight = 112.sp,
            modifier = Modifier.padding(top = 24.dp)
        )
        Text(
            text = "${Weekdays[now.dayOfWeek.value - 1]}, ${now.dayOfMonth} tháng ${now.monthValue}",
            style = StickerBody,
            color = Color(0xFFE8E0FF),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            LaughingSun(reducedMotion)
        }

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StickerButton(
                text = if (missionLabel != null) "Làm nhiệm vụ" else "Tắt báo thức",
                onClick = onDismiss,
                height = 64.dp,
                cornerRadius = 24.dp
            )
            if (isSnoozeEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Sticker.Deep.copy(alpha = 0.55f))
                        .clickable(role = Role.Button, onClick = onSnooze),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Báo lại sau $snoozeMinutes phút", style = StickerBody, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Kiểu chữ của màn hoàn thành (vẫn theo thiết kế cũ). */
internal val WakeText = TextStyle(fontFamily = Nunito)

/**
 * Mặt trời vàng viền mực đang cười (mắt cong, miệng há, má hồng) với hai vòng sáng.
 * Vẽ theo thiết kế: mặt 170 + viền 3, vòng sáng loang 18 và 40; lắc nhẹ như chuông reo trừ khi giảm chuyển động.
 */
@Composable
private fun LaughingSun(reducedMotion: Boolean) {
    val tilt = if (reducedMotion) 0f else {
        rememberInfiniteTransition(label = "sun").animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(tween(600, easing = EaseInOut), RepeatMode.Reverse),
            label = "tilt"
        ).value
    }
    Canvas(
        Modifier
            .size(256.dp)
            .graphicsLayer { rotationZ = tilt }
    ) {
        val k = size.width / 256f
        val c = Offset(size.width / 2, size.height / 2)
        drawCircle(Sticker.Yellow.copy(alpha = 0.1f), radius = (88f + 40f) * k, center = c)
        drawCircle(Sticker.Yellow.copy(alpha = 0.22f), radius = (88f + 18f) * k, center = c)
        drawCircle(Sticker.Yellow, radius = 88f * k, center = c)
        drawCircle(Sticker.Ink, radius = 86.5f * k, center = c, style = Stroke(3f * k))

        // Gốc toạ độ của phần trong viền (khung 170 của thiết kế)
        val o = Offset(c.x - 85f * k, c.y - 85f * k)
        fun at(x: Float, y: Float) = Offset(o.x + x * k, o.y + y * k)

        // Mắt nhắm cười: hai vòm úp
        listOf(46f, 170f - 46f - 29f).forEach { x ->
            drawArc(
                Sticker.InkText, 180f, 180f, useCenter = false,
                topLeft = at(x + 1.75f, 58f + 1.75f),
                size = Size(25.5f * k, 21.5f * k),
                style = Stroke(3.5f * k, cap = StrokeCap.Round)
            )
        }
        // Miệng há, đáy bo tròn
        val topLeft = at(66f, 84f)
        val bottomRight = at(104f, 114f)
        drawPath(
            Path().apply {
                addRoundRect(
                    RoundRect(
                        left = topLeft.x, top = topLeft.y, right = bottomRight.x, bottom = bottomRight.y,
                        bottomLeftCornerRadius = CornerRadius(19f * k),
                        bottomRightCornerRadius = CornerRadius(19f * k)
                    )
                )
            },
            Sticker.InkText
        )
        // Má hồng
        listOf(28f, 170f - 28f - 18f).forEach { x ->
            drawRoundRect(Sticker.Peach, topLeft = at(x, 76f), size = Size(18f * k, 10f * k), cornerRadius = CornerRadius(5f * k))
        }
    }
}

@Preview(showBackground = true, device = "id:pixel_7")
@Composable
private fun AlarmRingingScreenPreview() {
    AlarmRingingScreen(alarmLabel = "Dậy đi học", missionLabel = "Cười 3 giây", streakDays = 1, onSnooze = {}, onDismiss = {})
}
