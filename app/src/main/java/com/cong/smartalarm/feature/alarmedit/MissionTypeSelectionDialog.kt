package com.cong.smartalarm.feature.alarmedit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.component.StickerSheet
import com.cong.smartalarm.core.designsystem.component.sticker
import com.cong.smartalarm.core.designsystem.theme.Sticker


private enum class MissionGlyph { Quiz, Smile, Qr }

/** Bottom sheet chọn loại nhiệm vụ: trắc nghiệm, nụ cười hoặc quét mã. */
@Composable
fun MissionTypeSelectionDialog(
    onDismiss: () -> Unit,
    onQuizSelected: () -> Unit,
    onSmileChallengeSelected: () -> Unit,
    onQRCodeSelected: () -> Unit
) {
    StickerSheet(onDismissRequest = onDismiss, title = "Chọn loại nhiệm vụ", showClose = true) {
        Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MissionTypeItem(
                title = "Giải trắc nghiệm",
                description = "Giải các câu hỏi để tỉnh táo.",
                glyph = MissionGlyph.Quiz,
                tile = Sticker.Cream,
                onClick = onQuizSelected
            )
            MissionTypeItem(
                title = "Thử thách nụ cười",
                description = "Mở mắt, cười thật tươi và giữ tư thế để xác nhận thức dậy.",
                glyph = MissionGlyph.Smile,
                tile = Sticker.Peach,
                onClick = onSmileChallengeSelected
            )
            MissionTypeItem(
                title = "Quét mã QR/ Barcode",
                description = "Rời khỏi giường và quét mã để tắt chuông.",
                glyph = MissionGlyph.Qr,
                tile = Sticker.Mint,
                onClick = onQRCodeSelected
            )
        }
    }
}

@Composable
private fun MissionTypeItem(
    title: String,
    description: String,
    glyph: MissionGlyph,
    tile: Color,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sticker(shape, Sticker.CardOff, shadow = 4.dp)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Ô màu nghiêng -6° chứa hình vẽ tay của nhiệm vụ
        Canvas(
            Modifier
                .rotate(-6f)
                .size(54.dp)
                .sticker(RoundedCornerShape(18.dp), tile, shadow = 0.dp)
        ) {
            val k = size.width / 54f
            when (glyph) {
                MissionGlyph.Quiz -> drawQuizGlyph(k)
                MissionGlyph.Smile -> drawSmileGlyph(k)
                MissionGlyph.Qr -> drawQrGlyph(k)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = StickerDisplay, fontSize = 19.sp, lineHeight = 22.sp)
            Text(
                description,
                style = StickerBody,
                color = Sticker.Lavender,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Text("›", style = StickerBody, color = Sticker.Muted, fontSize = 22.sp)
    }
}

/** Bóng đèn mặt trời: mặt cười trên đế hai vạch, tia lấp lánh đào. */
private fun DrawScope.drawQuizGlyph(k: Float) {
    val ink = Sticker.InkText
    val c = Offset(27f * k, 22f * k)
    drawCircle(Sticker.Yellow, 13f * k, c)
    drawCircle(Sticker.Ink, 13f * k, c, style = Stroke(2f * k))
    drawRoundRect(ink, Offset(22f * k, 16f * k), Size(4f * k, 5f * k), CornerRadius(2f * k))
    drawRoundRect(ink, Offset(28f * k, 16f * k), Size(4f * k, 5f * k), CornerRadius(2f * k))
    drawArc(ink, 0f, 180f, false, Offset(23.5f * k, 21f * k), Size(7f * k, 5f * k), style = Stroke(2f * k, cap = StrokeCap.Round))
    drawRoundRect(ink, Offset(21f * k, 37f * k), Size(12f * k, 4f * k), CornerRadius(2f * k))
    drawRoundRect(ink, Offset(23f * k, 42f * k), Size(8f * k, 3f * k), CornerRadius(1.5f * k))
    rotate(45f, Offset(41f * k, 11f * k)) {
        drawRect(Sticker.Peach, Offset(38f * k, 8f * k), Size(6f * k, 6f * k))
        drawRect(Sticker.Ink, Offset(38f * k, 8f * k), Size(6f * k, 6f * k), style = Stroke(1.5f * k))
    }
}

/** Mặt trời cười nhắm mắt. */
private fun DrawScope.drawSmileGlyph(k: Float) {
    val ink = Sticker.InkText
    val c = Offset(27f * k, 27f * k)
    drawCircle(Sticker.Yellow, 16f * k, c)
    drawCircle(Sticker.Ink, 15f * k, c, style = Stroke(2f * k))
    val eye = Stroke(2f * k, cap = StrokeCap.Round)
    drawArc(ink, 180f, 180f, false, Offset(17f * k, 20f * k), Size(7f * k, 6f * k), style = eye)
    drawArc(ink, 180f, 180f, false, Offset(30f * k, 20f * k), Size(7f * k, 6f * k), style = eye)
    drawArc(ink, 0f, 180f, true, Offset(22f * k, 24f * k), Size(10f * k, 10f * k))
}

/** Mã QR tối giản: ba ô viền + một ô hai chấm chéo. */
private fun DrawScope.drawQrGlyph(k: Float) {
    val ink = Sticker.InkText
    val stroke = Stroke(3f * k)
    val cell = 12f * k
    val gap = 4f * k
    val x0 = (size.width - cell * 2 - gap) / 2
    val y0 = (size.height - cell * 2 - gap) / 2
    listOf(Offset(x0, y0), Offset(x0 + cell + gap, y0), Offset(x0, y0 + cell + gap)).forEach {
        drawRoundRect(ink, it + Offset(1.5f * k, 1.5f * k), Size(cell - 3f * k, cell - 3f * k), CornerRadius(3f * k), style = stroke)
    }
    val q = Offset(x0 + cell + gap, y0 + cell + gap)
    drawRoundRect(ink, q, Size(5f * k, 5f * k), CornerRadius(2f * k))
    drawRoundRect(ink, q + Offset(7f * k, 7f * k), Size(5f * k, 5f * k), CornerRadius(2f * k))
}
