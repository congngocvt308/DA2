package com.cong.smartalarm.core.designsystem.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.core.designsystem.theme.Sticker
import com.cong.smartalarm.core.designsystem.theme.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Một lựa chọn của menu nút +: viên màu nghiêng [rotation] độ. */
data class StickerFabItem(val text: String, val color: Color, val rotation: Float, val onClick: () -> Unit)

/**
 * Lớp tối của menu đang mở trên màn tab. Thanh điều hướng (vẽ ở MainScreen, nằm trên màn) đọc biến này
 * để tối theo, và bấm vào nó thì đóng menu.
 */
object TabBarScrim {
    var onDismiss by mutableStateOf<(() -> Unit)?>(null)
}

/** Nảy quá đà nhẹ, như thiết kế cubic-bezier(.3,1.5,.5,1). */
private val PopEasing = CubicBezierEasing(0.3f, 1.5f, 0.5f, 1f)

/**
 * Nút + vàng của màn tab và menu viên màu xếp chồng phía trên (thiết kế "Chủ đề · menu thêm").
 * Đặt trong Box phủ cả màn: tự vẽ lớp tối khi mở. Nút xoay -4° khi đóng, 45° (thành ×) khi mở.
 */
@Composable
fun StickerFabMenu(
    isOpen: Boolean,
    onToggle: () -> Unit,
    items: List<StickerFabItem>,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val currentToggle by rememberUpdatedState(onToggle)
    DisposableEffect(isOpen) {
        if (isOpen) TabBarScrim.onDismiss = { currentToggle() }
        onDispose { if (isOpen) TabBarScrim.onDismiss = null }
    }

    val fabRotation by animateFloatAsState(
        targetValue = if (isOpen) 45f else -4f,
        animationSpec = tween(if (reducedMotion) 0 else 300, easing = CubicBezierEasing(0.3f, 1.6f, 0.5f, 1f)),
        label = "fabRotation"
    )

    Box(modifier.fillMaxSize()) {
        if (isOpen) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Sticker.Scrim)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onToggle)
            )
        }
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(contentPadding),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (isOpen) {
                items.forEachIndexed { index, item ->
                    // Viên dưới cùng bật ra trước, mỗi viên trễ 70ms
                    FabPill(item, delayMillis = (items.lastIndex - index) * 70, animate = !reducedMotion)
                }
            }
            SoftSurfaceButton(
                onClick = onToggle,
                shape = RoundedCornerShape(24.dp),
                tint = SolidColor(Sticker.Yellow),
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(66.dp)
                    .graphicsLayer { rotationZ = fabRotation }
                    .semantics { contentDescription = if (isOpen) "Đóng" else "Tạo mới" }
            ) {
                Text("+", style = StickerDisplay, color = Sticker.InkText, fontSize = 40.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FabPill(item: StickerFabItem, delayMillis: Int, animate: Boolean) {
    val progress = remember { Animatable(if (animate) 0f else 1f) }
    val alpha = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (!animate) return@LaunchedEffect
        delay(delayMillis.toLong())
        launch { alpha.animateTo(1f, tween(160)) }
        progress.animateTo(1f, tween(460, easing = PopEasing))
    }
    val density = LocalDensity.current
    Box(
        Modifier
            .graphicsLayer {
                // Bay từ góc nút + (lệch 40,50dp, nhỏ 0.3, xoay 18°) về vị trí, nghiêng theo item
                val p = progress.value
                val k = 1f - p
                translationX = with(density) { 40.dp.toPx() } * k
                translationY = with(density) { 50.dp.toPx() } * k
                val s = 0.3f + 0.7f * p
                scaleX = s
                scaleY = s
                rotationZ = 18f * k + item.rotation * p
                this.alpha = alpha.value
            }
            .sticker(RoundedCornerShape(22.dp), item.color, shadow = 4.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(role = Role.Button, onClick = item.onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        Text(item.text, style = StickerDisplay, color = Sticker.InkText, fontSize = 18.sp, lineHeight = 22.sp, maxLines = 1)
    }
}
