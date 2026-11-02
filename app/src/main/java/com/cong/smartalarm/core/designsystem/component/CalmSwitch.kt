package com.cong.smartalarm.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.cong.smartalarm.core.designsystem.theme.Calm
import com.cong.smartalarm.core.designsystem.theme.Sticker

/** Màu công tắc sticker: rãnh + nút khi bật / tắt. */
data class StickerSwitchColors(
    val onTrack: Color = Sticker.Yellow,
    val onKnob: Color = Sticker.InkText,
    val offTrack: Color = Sticker.Track,
    val offKnob: Color = Sticker.Dim
)

/** Trên thẻ vàng (báo thức đang bật) rãnh đảo thành mực, nút vàng. */
val OnYellowSwitchColors = StickerSwitchColors(onTrack = Sticker.InkText, onKnob = Sticker.Yellow)

/**
 * Công tắc sticker 60×34 viền mực. [onCheckedChange] = null khi cả hàng chứa nó đã là vùng chạm.
 * Vùng chạm riêng được nới ra 48dp theo hướng dẫn trợ năng.
 */
@Composable
fun CalmSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: StickerSwitchColors = StickerSwitchColors()
) {
    val track by animateColorAsState(if (checked) colors.onTrack else colors.offTrack, label = "track")
    val knob by animateColorAsState(if (checked) colors.onKnob else colors.offKnob, label = "knob")
    val x by animateDpAsState(if (checked) 26.dp else 0.dp, label = "knobX")
    val toggle = if (onCheckedChange != null) {
        Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
    } else Modifier
    Box(
        modifier
            .then(toggle)
            .padding(vertical = 7.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .size(width = 60.dp, height = 34.dp)
            .background(track, CircleShape)
            .border(StickerBorder, Calm.Border, CircleShape)
            .padding(start = 3.dp + StickerBorder, top = 3.dp + StickerBorder)
    ) {
        Box(
            Modifier
                .offset(x = x)
                .size(23.dp)
                .background(knob, CircleShape)
        )
    }
}
