package com.cong.smartalarm.feature.alarmedit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.core.database.entity.AlarmFaceMissionConfigEntity
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerBorder
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.component.sticker
import com.cong.smartalarm.core.designsystem.theme.Sticker

private val TileSize = 96.dp
private val TileShape = RoundedCornerShape(24.dp)

/** Ô nhiệm vụ hiện tại (thêm / sửa / xoá) + 2 ô khoá cho nhiệm vụ sau này. */
@Composable
fun AlarmTaskSection(
    questionCount: Int,
    faceMissionConfig: AlarmFaceMissionConfigEntity?,
    selectedQRCodeIds: List<Int>,
    onAddClick: () -> Unit,
    onClearClick: () -> Unit,
    onEditClick: () -> Unit
) {
    val hasQuiz = questionCount > 0
    val hasSmile = faceMissionConfig != null
    val hasQR = selectedQRCodeIds.isNotEmpty()

    // Đệm trên/phải để nút × lệch ra ngoài ô không bị cắt
    LazyRow(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        contentPadding = PaddingValues(top = 12.dp, end = 10.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            if (hasSmile || hasQuiz || hasQR) {
                Box {
                    Column(
                        modifier = Modifier
                            .size(TileSize)
                            .sticker(TileShape, Sticker.Peach, shadow = 3.dp)
                            .clip(TileShape)
                            .clickable(role = Role.Button, onClick = onEditClick),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                    ) {
                        when {
                            hasSmile -> SmileBadge()
                            hasQuiz -> Box(
                                Modifier.size(36.dp).background(Sticker.Lilac, CircleShape).border(2.dp, Sticker.Ink, CircleShape),
                                contentAlignment = Alignment.Center
                            ) { Text("?", style = StickerDisplay, color = Sticker.InkText, fontSize = 22.sp, lineHeight = 22.sp) }
                            else -> Icon(Icons.Default.QrCodeScanner, null, tint = Sticker.InkText, modifier = Modifier.size(32.dp))
                        }
                        Text(
                            text = when {
                                hasSmile -> "${faceMissionConfig?.requiredHoldDurationSec?.coerceIn(1, 5)} giây"
                                hasQuiz -> "$questionCount câu"
                                else -> "${selectedQRCodeIds.size} mã"
                            },
                            style = StickerBody,
                            color = Sticker.InkText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 10.dp, y = (-10).dp)
                            .size(28.dp)
                            .background(Sticker.Coral, CircleShape)
                            .border(StickerBorder, Sticker.Ink, CircleShape)
                            .clickable(role = Role.Button, onClick = onClearClick)
                            .semantics { contentDescription = "Xóa nhiệm vụ" },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("×", style = StickerBody, color = Sticker.InkText, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            } else {
                Box(
                    Modifier
                        .size(TileSize)
                        .dashedBorder(Sticker.Yellow, 24.dp)
                        .clip(TileShape)
                        .clickable(role = Role.Button, onClick = onAddClick)
                        .semantics { contentDescription = "Thêm nhiệm vụ" },
                    contentAlignment = Alignment.Center
                ) {
                    Text("+", style = StickerDisplay, color = Sticker.Yellow, fontSize = 36.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        items(2) {
            Box(
                Modifier
                    .size(TileSize)
                    .dashedBorder(Sticker.Slot, 24.dp)
                    .semantics { contentDescription = "Sắp có" },
                contentAlignment = Alignment.Center
            ) {
                LockGlyph()
            }
        }
    }
}

/** Viền nét đứt 2.5dp quanh ô (ô trống / ô khoá). */
private fun Modifier.dashedBorder(color: Color, radius: Dp): Modifier = drawBehind {
    val w = StickerBorder.toPx()
    drawRoundRect(
        color,
        topLeft = Offset(w / 2, w / 2),
        size = Size(size.width - w, size.height - w),
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx())))
    )
}

/** Mặt trời cười nhỏ trên ô "Cười". */
@Composable
private fun SmileBadge() {
    Canvas(Modifier.size(36.dp)) {
        val k = size.width / 36f
        drawCircle(Sticker.Yellow)
        drawCircle(Sticker.Ink, radius = size.width / 2 - k, style = Stroke(2f * k))
        drawCircle(Sticker.InkText, 2.5f * k, Offset(10.5f * k, 12.5f * k))
        drawCircle(Sticker.InkText, 2.5f * k, Offset(25.5f * k, 12.5f * k))
        drawArc(
            Sticker.InkText, 0f, 180f, useCenter = false,
            topLeft = Offset(12f * k, 14f * k), size = Size(12f * k, 10f * k),
            style = Stroke(2f * k, cap = StrokeCap.Round)
        )
    }
}

/** Ổ khoá vẽ tay: quai + thân. */
@Composable
private fun LockGlyph() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(width = 14.dp, height = 11.dp)
                .drawBehind {
                    val w = 3.dp.toPx()
                    drawArc(
                        Sticker.Faint, 180f, 180f, useCenter = false,
                        topLeft = Offset(w / 2, w / 2), size = Size(size.width - w, size.height * 2 - w),
                        style = Stroke(w)
                    )
                }
        )
        Box(Modifier.size(width = 22.dp, height = 16.dp).background(Sticker.Faint, RoundedCornerShape(5.dp)))
    }
}
