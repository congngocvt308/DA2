package com.cong.smartalarm.feature.topic

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.component.sticker
import com.cong.smartalarm.core.designsystem.theme.Sticker
import com.cong.smartalarm.feature.quiz.QuestionData

/** Thẻ câu hỏi sticker: câu hỏi Baloo, đáp án đúng là chip bạc hà, đáp án khác là chip tối. Chạm để sửa. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuestionCard(
    question: QuestionData,
    onDelete: () -> Unit,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .sticker(shape, Sticker.Card)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 44.dp, top = 16.dp, bottom = 16.dp)) {
            if (question.questionText.contains("$")) {
                MathText(latexText = question.questionText, fontSize = 20, textColor = Sticker.Cream, isBold = true, maxLines = 3)
            } else {
                Text(
                    question.questionText,
                    style = StickerDisplay,
                    fontSize = 26.sp,
                    lineHeight = 30.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FlowRow(
                Modifier.padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val correct = question.answers.filter { it.isCorrect }
                if (correct.isEmpty()) AnswerChip("Chưa có đáp án đúng", correct = false)
                correct.forEach { AnswerChip("✓ " + it.text, correct = true) }
                question.answers.filter { !it.isCorrect && it.text.isNotBlank() }.forEach { AnswerChip(it.text, correct = false) }
            }
        }
        // Nút xoá: vùng chạm 48dp ở góc phải trên
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 2.dp, y = 2.dp)
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onDelete)
                .semantics { contentDescription = "Xóa câu hỏi" },
            contentAlignment = Alignment.Center
        ) {
            Text("×", style = StickerBody, color = Sticker.Muted, fontSize = 22.sp)
        }
    }
}

/** Chip đáp án: bạc hà viền mực (đúng) hoặc nền mực chữ tím nhạt (còn lại). */
@Composable
private fun AnswerChip(text: String, correct: Boolean) {
    val fg = if (correct) Sticker.InkText else Sticker.Muted
    Box(
        Modifier
            .background(if (correct) Sticker.Mint else Sticker.Deep, CircleShape)
            .border(2.dp, if (correct) Sticker.Ink else Sticker.Deep, CircleShape)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        if (text.contains("$")) {
            MathText(latexText = text, fontSize = 13, textColor = fg, isBold = correct, maxLines = 1)
        } else {
            Text(
                text,
                style = StickerBody,
                color = fg,
                fontSize = 13.sp,
                fontWeight = if (correct) FontWeight.ExtraBold else FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
