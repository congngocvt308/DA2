package com.cong.smartalarm.feature.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.core.designsystem.component.SoftSurface
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.component.sticker
import com.cong.smartalarm.core.designsystem.theme.Sticker

/** Ô số lớn nghiêng nhẹ (Chuỗi ngày đào / Tổng điểm vàng), chữ mực. */
@Composable
fun StatTile(
    label: String,
    value: String,
    color: Color,
    tilt: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier
            .rotate(tilt)
            .sticker(RoundedCornerShape(26.dp), color)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Text(label, style = StickerBody, color = Sticker.InkText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(
            value,
            style = StickerDisplay,
            color = Sticker.InkText,
            fontSize = 60.sp,
            lineHeight = 60.sp,
            maxLines = 1,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

/** Thẻ "Chỉ số tỉnh táo": trăng khuyết bạc hà + điểm /100 + lời nhắn. */
@Composable
fun WakeScoreCard(score: Int, message: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .sticker(RoundedCornerShape(26.dp), Sticker.Card)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MintCrescent(Modifier.size(56.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text("Chỉ số tỉnh táo", style = StickerBody, color = Sticker.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(
                buildAnnotatedString {
                    append("$score")
                    withStyle(SpanStyle(fontSize = 20.sp, color = Sticker.Muted)) { append("/100") }
                },
                style = StickerDisplay,
                fontSize = 40.sp,
                lineHeight = 42.sp
            )
            Text(message, style = StickerBody, color = Sticker.Mint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** Trăng khuyết: hình tròn trừ đi chính nó lệch sang trái-xuống, cả hình nghiêng -20°. */
@Composable
private fun MintCrescent(modifier: Modifier) {
    Canvas(modifier.rotate(-20f)) {
        val r = size.minDimension / 2
        val c = Offset(size.width / 2, size.height / 2)
        val k = size.width / 56f
        val moon = Path().apply { addOval(Rect(c, r)) }
        val bite = Path().apply { addOval(Rect(Offset(c.x - 14f * k, c.y + 6f * k), r)) }
        drawPath(Path.combine(PathOperation.Difference, moon, bite), Sticker.Mint)
    }
}

/** Thẻ "Bảo tàng nụ cười": ảnh polaroid nghiêng + tiêu đề, bấm để mở bảo tàng. */
@Composable
fun MemoryMuseumCard(onClick: () -> Unit) {
    SoftSurface(
        onClick = onClick,
        role = Role.Button,
        shape = RoundedCornerShape(26.dp),
        tint = SolidColor(Sticker.Card),
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(start = 14.dp, end = 18.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Polaroid()
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Bảo tàng nụ cười", style = StickerDisplay, fontSize = 20.sp, lineHeight = 22.sp)
                Text(
                    "Xem lại những khoảnh khắc thức dậy của bạn",
                    style = StickerBody,
                    color = Sticker.Muted,
                    fontSize = 13.sp
                )
            }
            Text("›", style = StickerBody, color = Sticker.Muted, fontSize = 24.sp)
        }
    }
}

/** Khung polaroid kem nghiêng -7°, ảnh là sọc chéo tím nhạt. */
@Composable
private fun Polaroid() {
    Box(
        Modifier
            .rotate(-7f)
            .size(width = 62.dp, height = 70.dp)
            .background(Sticker.Cream, RoundedCornerShape(4.dp))
            .padding(start = 5.dp, end = 5.dp, top = 5.dp, bottom = 14.dp)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(Color(0xFFE3DCF6))
                    val stripe = 5.dp.toPx()
                    clipRect {
                        var x = -size.height
                        while (x < size.width) {
                            val p = Path().apply {
                                moveTo(x, size.height)
                                lineTo(x + stripe, size.height)
                                lineTo(x + stripe + size.height, 0f)
                                lineTo(x + size.height, 0f)
                                close()
                            }
                            drawPath(p, Color(0xFFCFC6EA))
                            x += stripe * 2
                        }
                    }
                }
        )
    }
}
