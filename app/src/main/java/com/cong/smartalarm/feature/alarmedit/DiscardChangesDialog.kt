package com.cong.smartalarm.feature.alarmedit

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerSheet
import com.cong.smartalarm.core.designsystem.component.StickerSheetActions
import com.cong.smartalarm.core.designsystem.theme.Sticker

/** Bottom sheet hỏi lại trước khi bỏ các thay đổi chưa lưu. */
@Composable
fun DiscardChangesDialog(
    onDismissRequest: () -> Unit,
    onConfirmDiscard: () -> Unit
) {
    StickerSheet(onDismissRequest = onDismissRequest, title = "Hủy thay đổi?") {
        Text(
            "Bạn có chắc muốn thoát không? Mọi thay đổi chưa lưu sẽ bị mất.",
            style = StickerBody,
            color = Sticker.Lavender,
            fontSize = 15.sp,
            lineHeight = 23.sp,
            modifier = Modifier.padding(top = 6.dp)
        )
        StickerSheetActions(
            secondary = "Quay lại",
            onSecondary = onDismissRequest,
            primary = "Thoát",
            onPrimary = onConfirmDiscard,
            primaryColor = Sticker.Coral
        )
    }
}
