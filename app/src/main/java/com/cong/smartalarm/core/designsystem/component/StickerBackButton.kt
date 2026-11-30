package com.cong.smartalarm.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cong.smartalarm.core.designsystem.theme.Sticker

/**
 * Nút quay lại sticker (44dp, bo 16) với mũi tên vẽ tay đặt đúng tâm.
 * Không dùng ký tự "←": glyph của Be Vietnam Pro lệch trái và lệch xuống trong ô chữ nên nhìn không cân.
 */
@Composable
fun StickerBackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    StickerIconButton(onClick = onClick, modifier = modifier.semantics { contentDescription = "Quay lại" }) {
        Canvas(Modifier.size(18.dp)) {
            val stroke = 2.4.dp.toPx()
            val midY = size.height / 2
            val head = size.width * 0.42f
            // Thân mũi tên + hai nét đầu nhọn, đầu tròn cho hợp nét chữ Baloo / Be Vietnam Pro
            drawLine(Sticker.Cream, Offset(stroke / 2, midY), Offset(size.width - stroke / 2, midY), stroke, StrokeCap.Round)
            drawLine(Sticker.Cream, Offset(stroke / 2, midY), Offset(stroke / 2 + head, midY - head), stroke, StrokeCap.Round)
            drawLine(Sticker.Cream, Offset(stroke / 2, midY), Offset(stroke / 2 + head, midY + head), stroke, StrokeCap.Round)
        }
    }
}
