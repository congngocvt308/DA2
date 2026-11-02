package com.cong.smartalarm.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.core.database.model.SrsStat
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerBorder
import com.cong.smartalarm.core.designsystem.component.StickerCard
import com.cong.smartalarm.core.designsystem.theme.Sticker

/** Thẻ phân phối SRS: thanh xếp chồng Đã thuộc / Đang học / Mới (ngăn bằng nét mực), bấm để xem danh sách. */
@Composable
fun SrsDistributionSection(
    srsStats: List<SrsStat>,
    onStatusClick: (String) -> Unit
) {
    val totalQuestions = srsStats.sumOf { it.count }
    val mastered = srsStats.find { it.status == "Mastered" }?.count ?: 0
    val learning = srsStats.find { it.status == "Learning" }?.count ?: 0
    val new = srsStats.find { it.status == "New" }?.count ?: 0
    // Chưa có câu nào: ba đoạn bằng nhau
    val share = { n: Int -> if (totalQuestions == 0) 1f else (n.toFloat() / totalQuestions).coerceAtLeast(0.01f) }

    StickerCard(padding = 0.dp) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Phân phối kiến thức", style = StickerBody, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("$totalQuestions câu hỏi", style = StickerBody, color = Sticker.Yellow, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier
                    .padding(vertical = 14.dp)
                    .fillMaxWidth()
                    .height(22.dp)
                    .clip(CircleShape)
                    .border(StickerBorder, Sticker.Ink, CircleShape)
            ) {
                SrsSegment(share(mastered), Sticker.Mint, "Đã thuộc: $mastered câu", divider = true) { onStatusClick("Mastered") }
                SrsSegment(share(learning), Sticker.Lilac, "Đang học: $learning câu", divider = true) { onStatusClick("Learning") }
                SrsSegment(share(new), Sticker.Track, "Mới: $new câu", divider = false) { onStatusClick("New") }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                // Chú thích cũng bấm được, vùng chạm >= 48dp
                LegendItem(Sticker.Mint, "Đã thuộc ($mastered)") { onStatusClick("Mastered") }
                LegendItem(Sticker.Lilac, "Đang học ($learning)") { onStatusClick("Learning") }
                LegendItem(Sticker.Faint, "Mới ($new)") { onStatusClick("New") }
            }
        }
    }
}

@Composable
private fun RowScope.SrsSegment(
    weight: Float,
    color: Color,
    description: String,
    divider: Boolean,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .weight(weight)
            .fillMaxHeight()
            .background(color)
            .semantics { contentDescription = description; role = Role.Button }
            .clickable(onClick = onClick)
    )
    if (divider) Box(Modifier.width(StickerBorder).fillMaxHeight().background(Sticker.Ink))
}

@Composable
private fun LegendItem(color: Color, label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(label, style = StickerBody, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}
