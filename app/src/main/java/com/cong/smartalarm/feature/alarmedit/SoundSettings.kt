package com.cong.smartalarm.feature.alarmedit

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.theme.Sticker
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cong.smartalarm.core.designsystem.component.CalmSlider
import com.cong.smartalarm.core.designsystem.theme.Calm


/** Thẻ "Âm thanh báo thức": chọn nhạc chuông + 16 vạch âm lượng (chạm hoặc kéo ngang). */
@Composable
internal fun SoundSettingsSection(
    currentSoundTitle: String,
    currentVolume: Float,
    onVolumeChange: (Float) -> Unit,
    onSoundClick: () -> Unit
) {
    SettingsSection {
        SettingsSectionHeader(title = "Âm thanh báo thức")
        Spacer(modifier = Modifier.height(10.dp))

        SettingsRow(onClick = onSoundClick) {
            Box(
                Modifier.size(30.dp).background(Sticker.Lilac, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("♪", style = StickerBody, color = Sticker.InkText, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = currentSoundTitle,
                style = StickerBody,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text("›", style = StickerBody, color = Sticker.Muted, fontSize = 22.sp)
        }

        VolumeControl(currentVolume, onVolumeChange, Modifier.padding(top = 16.dp))
    }
}

/** Dòng "Âm lượng  x%" + 16 vạch; dùng chung cho màn chi tiết báo thức và Báo thức nhanh. */
@Composable
fun VolumeControl(volume: Float, onVolumeChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Âm lượng", style = StickerBody, color = Sticker.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("${(volume * 100).roundToInt()}%", style = StickerBody, color = Sticker.Yellow, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        VolumeBars(volume, onVolumeChange, Modifier.padding(top = 8.dp))
    }
}

private const val VolumeBarCount = 16

/** Vạch thứ i cao 12 + 2i dp; các vạch tới mức âm lượng hiện tại tô vàng. */
@Composable
private fun VolumeBars(volume: Float, onVolumeChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    val current by rememberUpdatedState(onVolumeChange)
    val lit = (volume * (VolumeBarCount - 1)).roundToInt()
    fun pick(x: Float, width: Int) {
        val i = (x / width * VolumeBarCount).toInt().coerceIn(0, VolumeBarCount - 1)
        current(i / (VolumeBarCount - 1f))
    }
    Row(
        modifier
            .fillMaxWidth()
            .height(44.dp)
            .semantics {
                contentDescription = "Âm lượng"
                progressBarRangeInfo = ProgressBarRangeInfo(volume, 0f..1f)
            }
            .pointerInput(Unit) { detectTapGestures { pick(it.x, size.width) } }
            .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> pick(change.position.x, size.width) } },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        repeat(VolumeBarCount) { i ->
            // Vạch sáng / tắt chuyển màu nhanh khi kéo, không nháy
            val color by animateColorAsState(if (i <= lit) Sticker.Yellow else Sticker.Track, tween(120), label = "volumeBar")
            Box(
                Modifier
                    .weight(1f)
                    .height((12 + i * 2).dp)
                    .background(color, CircleShape)
            )
        }
    }
}

@Composable
fun VolumeSliderRow(volume: Float, onVolumeChange: (Float) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            Icons.AutoMirrored.Filled.VolumeUp,
            contentDescription = "Âm lượng",
            tint = MaterialTheme.colorScheme.onSurface
        )
        CalmSlider(
            value = volume,
            onValueChange = onVolumeChange,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun SoundSelectionRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { /* Mở danh sách nhạc */ }
            .padding(top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.MusicNote,
            contentDescription = null,
            modifier = Modifier.padding(end = 16.dp),
            tint = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "TOKUSOU SENTAI DEKAR...",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface
        )
        Icon(
            Icons.AutoMirrored.Filled.NavigateNext,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface
        )
    }
}
