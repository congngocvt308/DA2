package com.cong.smartalarm.feature.alarmedit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import com.cong.smartalarm.core.designsystem.component.animateSelectionColor
import com.cong.smartalarm.core.designsystem.component.popOnSelect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.core.designsystem.component.CalmSwitch
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.theme.Sticker
import com.cong.smartalarm.feature.alarmlist.DayOrder


/** Công tắc "Hàng ngày" + 7 chip tròn chọn ngày lặp lại. */
@Composable
fun DaySelectorSection(
    daysOfWeek: Set<String>,
    onRepeatDailyChange: (Boolean) -> Unit,
    onDayToggle: (String) -> Unit
) {
    val isDaily = daysOfWeek.size == 7

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Switch) { onRepeatDailyChange(!isDaily) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SettingsSectionHeader("Hàng ngày")
            CalmSwitch(checked = isDaily, onCheckedChange = null)
        }

        // 7 chip chia đều bề ngang để "CN" không bị bóp trên máy hẹp
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            DayOrder.forEach { day ->
                CustomDayChip(
                    text = day,
                    isSelected = daysOfWeek.contains(day),
                    onClick = { onDayToggle(day) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun CustomDayChip(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateSelectionColor(isSelected, Sticker.Yellow, Sticker.Deep)
    val fg by animateSelectionColor(isSelected, Sticker.InkText, Sticker.Dim)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1f)
            .popOnSelect(isSelected)
            .clip(CircleShape)
            .background(bg)
            .border(2.dp, Sticker.Ink, CircleShape)
            .selectable(selected = isSelected, role = Role.Checkbox, onClick = onClick)
    ) {
        Text(
            text = text,
            style = StickerBody,
            color = fg,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false
        )
    }
}
