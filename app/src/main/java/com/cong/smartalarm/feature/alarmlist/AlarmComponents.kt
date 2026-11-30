package com.cong.smartalarm.feature.alarmlist

import com.cong.smartalarm.core.designsystem.component.CalmSwitch
import com.cong.smartalarm.core.designsystem.component.CalmSlider
import com.cong.smartalarm.feature.alarmedit.VolumeControl
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith

import com.cong.smartalarm.core.designsystem.component.CalmCard

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.cong.smartalarm.core.designsystem.component.OnYellowSwitchColors
import com.cong.smartalarm.core.designsystem.component.SoftSurface
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerBorder
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.component.StickerSwitchColors
import com.cong.smartalarm.core.designsystem.component.sticker
import com.cong.smartalarm.core.designsystem.theme.Sticker
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.R
import com.cong.smartalarm.feature.alarmlist.AlarmData
import com.cong.smartalarm.core.designsystem.theme.Calm

/** Thẻ báo thức sticker: vàng + bóng cứng khi bật, tím tối phẳng khi tắt. */
@Composable
fun AlarmCard(
    alarmData: AlarmData,
    onToggle: (Boolean) -> Unit,
    onCardClick: () -> Unit,
    onDelete: () -> Unit
) {
    val on = alarmData.isEnabled
    val bg by animateColorAsState(if (on) Sticker.Yellow else Sticker.CardOff, label = "cardBg")
    val fg = if (on) Sticker.InkText else Sticker.Muted
    SoftSurface(
        onClick = onCardClick,
        shape = RoundedCornerShape(26.dp),
        elevation = if (on) 14.dp else 0.dp,
        tint = SolidColor(bg),
        contentAlignment = Alignment.TopStart,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 16.dp, top = 14.dp, bottom = 16.dp)) {
            Row(Modifier.height(32.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(alarmData.days, style = StickerBody, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                if (!alarmData.label.isNullOrBlank()) {
                    Text(
                        alarmData.label,
                        style = StickerBody,
                        color = fg.copy(alpha = 0.6f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp).weight(1f, fill = false)
                    )
                }
                Spacer(Modifier.weight(1f))
                // Vùng chạm 48dp, chữ × nhỏ như thiết kế
                Box(
                    Modifier
                        .offset(x = 8.dp)
                        .requiredSize(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, onClick = onDelete)
                        .semantics { contentDescription = "Xóa báo thức" },
                    contentAlignment = Alignment.Center
                ) {
                    Text("×", style = StickerBody, color = fg.copy(alpha = 0.6f), fontSize = 22.sp)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(64.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    alarmData.time,
                    style = StickerDisplay,
                    color = fg,
                    fontSize = 60.sp,
                    lineHeight = 60.sp,
                    modifier = Modifier.wrapContentHeight(unbounded = true)
                )
                CalmSwitch(
                    checked = on,
                    onCheckedChange = onToggle,
                    colors = if (on) OnYellowSwitchColors else StickerSwitchColors()
                )
            }
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                DayOrder.forEach { code ->
                    val picked = code in alarmData.dayCodes
                    Box(
                        Modifier
                            .size(28.dp)
                            .background(
                                when {
                                    !picked -> Color.Transparent
                                    on -> Sticker.InkText
                                    else -> Sticker.Track
                                },
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (code == "CN") "CN" else code.drop(1),
                            style = StickerBody,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                picked && on -> Sticker.Yellow
                                picked -> Sticker.Lavender
                                on -> Sticker.YellowDim
                                else -> Sticker.Faint
                            }
                        )
                    }
                }
            }
        }
    }
}

/** Ô "Mặt trời mọc sau …" đầu danh sách: trời tím ngả hồng, mặt trời có mặt ló lên ở đáy. */
@Composable
fun NextAlarmHero(state: NextAlarmState, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier
            .fillMaxWidth()
            .height(190.dp)
            .sticker(shape, Color.Transparent)
            .clip(shape)
            .background(Brush.verticalGradient(0f to Color(0xFF2B2360), 0.75f to Color(0xFF6A4470), 1f to Color(0xFFA36774)))
            .border(StickerBorder, Sticker.Ink, shape)
    ) {
        // Đổi giữa "đang tải" / "chưa có báo thức" / giờ đổ chuông: mờ chéo, không nhảy chữ
        AnimatedContent(
            targetState = state,
            contentKey = { it::class },
            transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
            label = "nextAlarm"
        ) { current ->
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp)) {
                when (current) {
                    is NextAlarmState.In -> {
                        Text("Mặt trời mọc sau", style = StickerBody, color = Sticker.Lavender, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(current.text, style = StickerDisplay, fontSize = 44.sp, lineHeight = 46.sp)
                    }
                    NextAlarmState.None ->
                        Text("Chưa có báo thức nào bật", style = StickerDisplay, fontSize = 32.sp, lineHeight = 34.sp)
                    NextAlarmState.Loading -> Unit
                }
            }
        }
        // Quầng sáng + mặt trời, nửa dưới bị cắt bởi mép thẻ
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 50.dp)
                .size(132.dp)
                .background(Sticker.Yellow.copy(alpha = 0.18f), CircleShape)
        )
        PeekingSun(
            Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 44.dp)
                .size(112.dp)
                .rotate(-8f)
        )
    }
}

/** Mặt trời vàng viền mực, mắt tròn có đốm sáng, miệng cười, má đào (khung 112 của thiết kế). */
@Composable
private fun PeekingSun(modifier: Modifier) {
    Canvas(modifier) {
        val k = size.width / 112f
        val ink = Sticker.InkText
        drawCircle(Sticker.Yellow)
        drawCircle(Sticker.Ink, style = Stroke(2.5f * k), radius = size.width / 2 - 1.25f * k)
        // Vệt bóng
        rotate(-30f, pivot = Offset(31f * k, 18f * k)) {
            drawRoundRect(Sticker.YellowShine, Offset(22f * k, 14f * k), Size(18f * k, 8f * k), CornerRadius(4f * k))
        }
        // Mắt
        listOf(28f, 112f - 28f - 16f).forEach { x ->
            drawOval(ink, Offset(x * k, 30f * k), Size(16f * k, 20f * k))
            drawCircle(Sticker.Cream, 3f * k, Offset((x + 6f) * k, 36f * k))
        }
        // Miệng cười
        drawArc(ink, 0f, 180f, useCenter = false, topLeft = Offset(46f * k, 41f * k), size = Size(19f * k, 18f * k), style = Stroke(3f * k, cap = StrokeCap.Round))
        // Má
        drawRoundRect(Sticker.Peach, Offset(12f * k, 50f * k), Size(16f * k, 10f * k), CornerRadius(5f * k))
        drawRoundRect(Sticker.Peach, Offset((112f - 12f - 16f) * k, 50f * k), Size(16f * k, 10f * k), CornerRadius(5f * k))
    }
}

@Composable
fun AlarmSoundSection(
    currentSoundTitle: String,
    currentVolume: Float,
    onVolumeChange: (Float) -> Unit,
    onSoundClick: () -> Unit
) {
    CalmCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = Calm.Border
        ),
        colors = CardDefaults.cardColors(containerColor = Calm.Surface)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Âm thanh báo thức",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Dòng tên bài hát
            Surface(
                onClick = onSoundClick,
                shape = RoundedCornerShape(12.dp),
                color = Calm.Raised,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = currentSoundTitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Âm lượng: cùng kiểu 16 vạch như màn chi tiết báo thức
            VolumeControl(currentVolume, onVolumeChange)
        }
    }
}