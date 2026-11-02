package com.cong.smartalarm.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerCard
import com.cong.smartalarm.core.designsystem.theme.Sticker

/** Biểu đồ cột tỉ lệ trả lời đúng 7 ngày gần nhất, vạch đứt mục tiêu 80%, hàng ngày có "Nay" tô vàng. */
@Composable
fun LearningPerformanceChart(stats: List<DayAccuracy>) {
    val goal = 0.8f
    val barMax = 104.dp      // chiều cao ứng với 100%
    val labelRoom = 16.dp    // chỗ cho nhãn % phía trên cột cao nhất
    val plotHeight = barMax + labelRoom

    val answered = stats.sumOf { it.answered }
    val correct = stats.sumOf { it.correct }
    val daysWithData = stats.count { it.accuracy != null }
    val daysOnGoal = stats.count { (it.accuracy ?: 0f) >= goal }

    StickerCard(padding = 0.dp) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Text(
                text = if (answered > 0) "${correct * 100 / answered}% đúng · $answered câu" else "— chưa có câu trả lời",
                style = StickerBody,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Đạt mục tiêu 80%: $daysOnGoal/$daysWithData ngày có luyện tập",
                style = StickerBody,
                color = Sticker.Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 2.dp)
            )

            Box(
                Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth()
                    .height(plotHeight)
                    // Vạch đứt mục tiêu cùng thang với cột
                    .drawBehind {
                        val gy = size.height - barMax.toPx() * goal
                        val dash = 6.dp.toPx()
                        drawLine(
                            Sticker.Mint,
                            Offset(0f, gy),
                            Offset(size.width, gy),
                            strokeWidth = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash * 0.7f))
                        )
                    }
            ) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    stats.forEach { day -> DayBar(day, goal, barMax, Modifier.weight(1f)) }
                }
            }

            // Nhãn ngày: hôm nay là viên vàng
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                stats.forEach { day ->
                    Column(
                        Modifier
                            .weight(1f)
                            .background(if (day.isToday) Sticker.Yellow else Sticker.Card, RoundedCornerShape(12.dp))
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val color = if (day.isToday) Sticker.InkText else Sticker.Muted
                        val weight = if (day.isToday) FontWeight.ExtraBold else FontWeight.SemiBold
                        Text(day.label, style = StickerBody, color = color, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = weight)
                        Text("${day.dayOfMonth}", style = StickerBody, color = color, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = weight)
                    }
                }
            }

            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .width(16.dp)
                        .height(2.dp)
                        .drawBehind {
                            drawLine(
                                Sticker.Mint, Offset(0f, size.height / 2), Offset(size.width, size.height / 2),
                                strokeWidth = size.height,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
                            )
                        }
                )
                Spacer(Modifier.width(8.dp))
                Text("Mục tiêu 80% đúng", style = StickerBody, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            if (answered == 0) {
                Text(
                    text = "Trả lời câu hỏi khi tắt báo thức để thấy tiến bộ của bạn ở đây.",
                    style = StickerBody,
                    color = Sticker.Muted,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

/** Một cột viên thuốc: chưa luyện tập = chân tím thấp; đạt mục tiêu = bạc hà; còn lại = oải hương. */
@Composable
private fun DayBar(day: DayAccuracy, goal: Float, barMax: Dp, modifier: Modifier) {
    val acc = day.accuracy
    val reached = acc != null && acc >= goal
    Column(
        modifier = modifier
            .fillMaxHeight()
            .semantics(mergeDescendants = true) {
                contentDescription = if (acc == null) "${day.label}: chưa luyện tập"
                else "${day.label}: đúng ${(acc * 100).toInt()}%, ${day.answered} câu"
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        if (acc != null) {
            Text(
                text = "${(acc * 100).toInt()}%",
                style = StickerBody,
                color = if (reached) Sticker.Mint else Sticker.Cream,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
        }
        val barHeight = if (acc == null) 14.dp else (barMax * acc).coerceAtLeast(14.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .height(barHeight)
                .background(
                    when {
                        acc == null -> Sticker.Track
                        reached -> Sticker.Mint
                        acc == 0f -> Sticker.Faint
                        else -> Sticker.Lilac
                    },
                    CircleShape
                )
        )
    }
}
