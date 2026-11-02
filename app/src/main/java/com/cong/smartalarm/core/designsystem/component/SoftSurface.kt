package com.cong.smartalarm.core.designsystem.component

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Indication
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cong.smartalarm.core.designsystem.theme.Calm
import com.cong.smartalarm.core.designsystem.theme.SoftPressMillis

/**
 * Bề mặt "sticker" (thiết kế "Alarm Redesign"): nền phẳng, viền mực [StickerBorder] và bóng cứng
 * lệch xuống phải, không nhoè. Khi nhấn, bề mặt trượt về phía bóng (bóng thu lại) trong [SoftPressMillis],
 * như ấn một miếng dán xuống giấy.
 *
 * Hiệu năng: Outline được tạo một lần mỗi khi kích thước đổi (drawWithCache); trạng thái nhấn
 * chỉ được đọc ở pha vẽ / layer nên không gây recompose.
 */

/** Không phủ màu: giữ màu thẻ mặc định. */
val NoTint: Brush = SolidColor(Color.Transparent)

/** Độ dày viền mực của mọi sticker. */
val StickerBorder = 2.5.dp

/** Độ lệch bóng cứng theo "độ nổi" cũ của soft UI: thẻ lớn 5dp, nút 4dp, chi tiết nhỏ 3dp. */
internal fun stickerOffset(elevation: Dp): Dp = when {
    elevation <= 0.dp -> 0.dp
    elevation <= 6.dp -> 3.dp
    elevation <= 10.dp -> 4.dp
    else -> 5.dp
}

/** Bóng cứng màu mực vẽ phía sau bề mặt. [depth] = 1 khi nổi, 0 khi đã ấn hết. */
internal fun Modifier.softShadows(shape: Shape, elevation: Dp, depth: () -> Float = { 1f }): Modifier {
    val offset = stickerOffset(elevation)
    if (offset <= 0.dp) return this
    return this.drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val d = offset.toPx()
        onDrawBehind {
            val k = depth()
            if (k > 0f) translate(d * k, d * k) { drawOutline(outline, Calm.ShadowDark) }
        }
    }
}

/** Nền + màu phủ + viền mực của sticker. */
private fun Modifier.softFace(shape: Shape, tint: Brush): Modifier = drawWithCache {
    val stroke = StickerBorder.toPx()
    val outline = shape.createOutline(size, layoutDirection, this)
    // Viền vẽ lùi vào nửa nét để không bị cắt
    val inner = if (size.minDimension > stroke * 2) {
        shape.createOutline(Size(size.width - stroke, size.height - stroke), layoutDirection, this)
    } else null
    onDrawBehind {
        drawOutline(outline, Calm.Surface)
        drawOutline(outline, tint)
        if (inner != null) translate(stroke / 2, stroke / 2) { drawOutline(inner, Calm.Border, style = Stroke(stroke)) }
    }
}

/**
 * Bề mặt sticker.
 * @param cornerRadius bo góc; mặc định dạng viên thuốc. Bị bỏ qua nếu truyền [shape].
 * @param tint màu nền thay cho thẻ mặc định (vd. nút màu chính).
 * @param onClick khác null thì bề mặt bấm được và ấn xuống khi nhấn.
 */
@Composable
fun SoftSurface(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    cornerRadius: Dp = Dp.Unspecified,
    elevation: Dp = 14.dp,
    tint: Brush = NoTint,
    contentAlignment: Alignment = Alignment.Center,
    propagateMinConstraints: Boolean = false,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    role: Role? = null,
    interactionSource: MutableInteractionSource? = null,
    indication: Indication? = LocalIndication.current,
    content: @Composable BoxScope.() -> Unit
) {
    val surfaceShape = shape ?: if (cornerRadius == Dp.Unspecified) RoundedCornerShape(50) else RoundedCornerShape(cornerRadius)
    val interaction = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press = animateFloatAsState(
        targetValue = if (pressed && onClick != null && enabled) 1f else 0f,
        animationSpec = tween(SoftPressMillis),
        label = "softPress"
    )

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interaction,
            indication = indication,
            enabled = enabled,
            role = role,
            onClick = onClick
        )
    } else Modifier

    val travel = stickerOffset(elevation)
    Box(
        modifier = modifier
            .graphicsLayer {
                val t = travel.toPx() * press.value
                translationX = t
                translationY = t
            }
            .softShadows(surfaceShape, elevation) { 1f - press.value }
            .clip(surfaceShape)
            .softFace(surfaceShape, tint)
            .then(clickModifier),
        contentAlignment = contentAlignment,
        propagateMinConstraints = propagateMinConstraints,
        content = content
    )
}

/** Nút sticker: ấn xuống về phía bóng khi nhấn, không nảy. */
@Composable
fun SoftSurfaceButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    enabled: Boolean = true,
    tint: Brush = NoTint,
    elevation: Dp = 10.dp,
    interactionSource: MutableInteractionSource? = null,
    propagateMinConstraints: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    SoftSurface(
        shape = shape,
        tint = tint,
        elevation = elevation,
        onClick = onClick,
        enabled = enabled,
        role = Role.Button,
        interactionSource = interactionSource,
        indication = null,
        propagateMinConstraints = propagateMinConstraints,
        modifier = modifier.graphicsLayer { alpha = if (enabled) 1f else 0.5f },
        content = content
    )
}
