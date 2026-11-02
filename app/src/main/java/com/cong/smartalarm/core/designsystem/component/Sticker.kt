package com.cong.smartalarm.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.core.designsystem.theme.Baloo2
import com.cong.smartalarm.core.designsystem.theme.BeVietnamPro
import com.cong.smartalarm.core.designsystem.theme.Sticker

/** Chữ số lớn / tiêu đề của phong cách sticker (Baloo 2 ExtraBold, đặt cỡ khi dùng). */
val StickerDisplay = TextStyle(
    fontFamily = Baloo2,
    fontWeight = FontWeight.ExtraBold,
    color = Sticker.Cream,
    // Baloo có phần trên / dưới chữ rất cao: cắt bớt ở dòng đầu và dòng cuối để số lớn ôm sát như thiết kế
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)
)

/** Chữ nội dung (Be Vietnam Pro). */
val StickerBody = TextStyle(fontFamily = BeVietnamPro, color = Sticker.Cream)

/**
 * Trang trí sticker không bấm được: bóng cứng lệch [shadow], nền [color], viền mực.
 * Dùng cho mảnh tự vẽ; bề mặt bấm được thì dùng [SoftSurface].
 */
fun Modifier.sticker(shape: Shape, color: Color, shadow: Dp = 5.dp, border: Boolean = true): Modifier =
    this
        .then(if (shadow > 0.dp) Modifier.softShadowsFixed(shape, shadow) else Modifier)
        .background(color, shape)
        .then(if (border) Modifier.border(StickerBorder, Sticker.Ink, shape) else Modifier)

private fun Modifier.softShadowsFixed(shape: Shape, shadow: Dp): Modifier = softShadows(
    shape,
    // stickerOffset đổi "độ nổi" thành độ lệch; chọn mức cho đúng độ lệch mong muốn
    when {
        shadow <= 3.dp -> 6.dp
        shadow <= 4.dp -> 10.dp
        else -> 14.dp
    }
)

/** Nút vuông bo 16 (⋮, ×, kính lúp) ở góc thanh tiêu đề. */
@Composable
fun StickerIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    SoftSurface(
        modifier = modifier.size(44.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = 6.dp,
        tint = SolidColor(Sticker.Button),
        onClick = onClick,
        role = Role.Button,
        content = content
    )
}

/** Nút lớn chữ Baloo (Lưu, Trả lời, Làm nhiệm vụ…). */
@Composable
fun StickerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Sticker.Yellow,
    contentColor: Color = Sticker.InkText,
    height: Dp = 60.dp,
    cornerRadius: Dp = 22.dp,
    fontSize: Int = 22,
    enabled: Boolean = true
) {
    SoftSurfaceButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(cornerRadius),
        tint = SolidColor(color),
        elevation = 10.dp,
        modifier = modifier.fillMaxWidth().height(height)
    ) {
        Text(text, style = StickerDisplay, color = contentColor, fontSize = fontSize.sp, textAlign = TextAlign.Center)
    }
}

/** Nút phẳng không viền (Hủy, Quay lại) trên nền mực. */
@Composable
fun StickerFlatButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Sticker.Deep,
    contentColor: Color = Sticker.Cream,
    height: Dp = 54.dp
) {
    Box(
        modifier
            .height(height)
            .clip(RoundedCornerShape(18.dp))
            .background(color)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = StickerBody, color = contentColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

/** Nút tô màu nhỏ trong sheet (Xong, Thoát): bóng 3dp. */
@Composable
fun StickerSmallButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Sticker.Yellow,
    height: Dp = 54.dp
) {
    SoftSurfaceButton(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        tint = SolidColor(color),
        elevation = 6.dp,
        modifier = modifier.height(height)
    ) {
        Text(text, style = StickerBody, color = Sticker.InkText, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** Thẻ nhóm bo 26 bóng 5 (Hàng ngày, Âm thanh, Báo lại…). */
@Composable
fun StickerCard(
    modifier: Modifier = Modifier,
    color: Color = Sticker.Card,
    cornerRadius: Dp = 26.dp,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .fillMaxWidth()
            .sticker(RoundedCornerShape(cornerRadius), color)
            .padding(padding),
        content = content
    )
}

/**
 * Bottom sheet sticker: nền tím than, bo 32 phía trên, tay nắm nhỏ.
 * [title] in Baloo 30 (kèm nút × tròn khi [showClose]); nội dung tự xếp bên dưới.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StickerSheet(
    onDismissRequest: () -> Unit,
    title: String,
    showClose: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Sticker.Card,
        contentColor = Sticker.Cream,
        scrimColor = Sticker.Scrim,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 16.dp)
                    .size(width = 44.dp, height = 5.dp)
                    .background(Sticker.Slot, RoundedCornerShape(4.dp))
            )
        }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Text(title, style = StickerDisplay, fontSize = 30.sp, lineHeight = 33.sp, modifier = Modifier.weight(1f))
                if (showClose) {
                    Box(
                        Modifier
                            .padding(start = 12.dp)
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Sticker.Deep)
                            .clickable(role = Role.Button, onClick = onDismissRequest)
                            .semantics { contentDescription = "Đóng" },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("×", style = StickerBody, fontSize = 22.sp)
                    }
                }
            }
            content()
        }
    }
}

/** Hai nút cạnh nhau ở đáy sheet: nút phụ phẳng + nút chính tô màu. */
@Composable
fun StickerSheetActions(
    secondary: String,
    onSecondary: () -> Unit,
    primary: String,
    onPrimary: () -> Unit,
    primaryColor: Color = Sticker.Yellow,
    modifier: Modifier = Modifier
) {
    Row(modifier.fillMaxWidth().padding(top = 22.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StickerFlatButton(secondary, onSecondary, Modifier.weight(1f), height = 56.dp)
        StickerSmallButton(primary, onPrimary, Modifier.weight(1f), color = primaryColor, height = 56.dp)
    }
}

/** Khoảng trống chuẩn giữa các thẻ. */
@Composable
fun StickerGap(height: Dp = 18.dp) = Spacer(Modifier.height(height).width(1.dp))
