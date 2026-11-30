package com.cong.smartalarm.feature.alarmedit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerBorder
import com.cong.smartalarm.core.designsystem.component.StickerCard
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.theme.Sticker


/** Thẻ sticker bo 26 cho từng nhóm cài đặt. */
@Composable
internal fun SettingsSection(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    StickerCard(modifier = modifier, content = content)
}

/** Hàng bấm được bên trong thẻ cài đặt (nền mực, cao 54). */
@Composable
internal fun SettingsRow(
    onClick: () -> Unit,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Sticker.Deep)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

/** Tiêu đề Baloo của từng thẻ cài đặt. */
@Composable
fun SettingsSectionHeader(
    title: String
) {
    Text(text = title, style = StickerDisplay, fontSize = 20.sp, lineHeight = 24.sp)
}

/** Ô nhập tên báo thức: viền mực, chấm vàng phía trước. */
@Composable
internal fun AlarmLabelField(
    label: String,
    onLabelChange: (String) -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .background(Sticker.Card, shape)
            .border(StickerBorder, Sticker.Ink, shape)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(14.dp).background(Sticker.Yellow, CircleShape))
        // Bấm "Xong" trên bàn phím: bỏ focus để ẩn bàn phím và con trỏ
        val focusManager = LocalFocusManager.current
        BasicTextField(
            value = label,
            onValueChange = onLabelChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            textStyle = StickerBody.copy(fontSize = 16.sp, fontWeight = FontWeight.Medium),
            cursorBrush = SolidColor(Sticker.Yellow),
            modifier = Modifier.weight(1f),
            decorationBox = { field ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (label.isEmpty()) {
                        Text("Tên báo thức", style = StickerBody, color = Sticker.Dim, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    }
                    field()
                }
            }
        )
    }
}
