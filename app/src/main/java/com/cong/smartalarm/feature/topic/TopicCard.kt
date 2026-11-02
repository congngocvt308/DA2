package com.cong.smartalarm.feature.topic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.core.database.model.TopicData
import com.cong.smartalarm.core.designsystem.component.SoftSurface
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.theme.Sticker

/** Thẻ chủ đề sticker tím oải hương: ô chữ cái đầu nghiêng, tên Baloo, số câu hỏi. */
@Composable
fun TopicCard(
    topic: TopicData,
    onClick: () -> Unit
) {
    SoftSurface(
        onClick = onClick,
        role = Role.Button,
        shape = RoundedCornerShape(26.dp),
        tint = SolidColor(Sticker.Lilac),
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .rotate(-6f)
                    .background(Sticker.InkText, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = topic.name.trim().take(1).uppercase().ifEmpty { "?" },
                    style = StickerDisplay,
                    color = Sticker.Lilac,
                    fontSize = 32.sp
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = topic.name,
                    style = StickerDisplay,
                    color = Sticker.InkText,
                    fontSize = 22.sp,
                    lineHeight = 24.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${topic.questionCount} câu hỏi",
                    style = StickerBody,
                    color = Sticker.InkText.copy(alpha = 0.7f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "›",
                style = StickerBody,
                color = Sticker.InkText,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(end = 6.dp)
            )
        }
    }
}
