package com.cong.smartalarm.feature.topic

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerBorder
import com.cong.smartalarm.core.designsystem.component.StickerButton
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.theme.Sticker

/** Bottom sheet thêm / sửa câu hỏi: câu hỏi, các câu trả lời (chạm vòng tròn để chọn đáp án đúng). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddQuestionDialog(
    viewModel: TopicDetailViewModel,
    onDismiss: () -> Unit,
    onSaveSuccess: () -> Unit
) {
    val questionText by viewModel.draftQuestionText.collectAsStateWithLifecycle()
    val answers by viewModel.draftAnswers.collectAsStateWithLifecycle()
    val save = {
        viewModel.saveQuestion()
        onSaveSuccess()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Sticker.Card,
        contentColor = Sticker.Cream,
        scrimColor = Sticker.Scrim,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 16.dp)
                    .size(width = 44.dp, height = 5.dp)
                    .background(Sticker.Slot, RoundedCornerShape(4.dp))
            )
        }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                CircleAction(Sticker.Deep, "Đóng", onDismiss) {
                    Text("×", style = StickerBody, fontSize = 22.sp)
                }
                Text(
                    "Câu hỏi",
                    style = StickerDisplay,
                    fontSize = 20.sp,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                CircleAction(Sticker.Yellow, "Lưu", save, bordered = true) { CheckGlyph() }
            }

            if (questionText.contains("$")) {
                // Câu hỏi có công thức: hiện bản dựng KaTeX thay cho ô nhập
                Box(
                    Modifier
                        .padding(top = 16.dp)
                        .fillMaxWidth()
                        .background(Sticker.Deep, RoundedCornerShape(18.dp))
                        .border(StickerBorder, Sticker.Slot, RoundedCornerShape(18.dp))
                        .padding(14.dp)
                ) {
                    MathText(latexText = questionText, textColor = Sticker.Cream, fontSize = 17, isBold = true)
                }
            } else {
                StickerInput(
                    value = questionText,
                    onValueChange = viewModel::onQuestionTextChange,
                    placeholder = "Nhập câu hỏi",
                    borderColor = Sticker.Slot,
                    height = 58.dp,
                    fontSize = 18,
                    bold = true,
                    modifier = Modifier.padding(top = 16.dp).fillMaxWidth()
                )
            }

            Text(
                "Câu trả lời · chạm vòng tròn để chọn đáp án đúng",
                style = StickerBody,
                color = Sticker.Muted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 18.dp)
            )

            LazyColumn(
                modifier = Modifier.padding(top = 10.dp).heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(answers) { index, answer ->
                    AnswerInputRow(
                        text = answer.text,
                        isCorrect = answer.isCorrect,
                        onTextChange = { viewModel.onAnswerTextChange(index, it) },
                        onSelectCorrect = { viewModel.onSelectCorrectAnswer(index) },
                        onDelete = { viewModel.onRemoveAnswerLine(index) }
                    )
                }
            }

            if (answers.size < 5) {
                Row(
                    Modifier
                        .padding(top = 6.dp)
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button) { viewModel.onAddAnswerLine() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("+", style = StickerDisplay, color = Sticker.Yellow, fontSize = 26.sp)
                    Text("Thêm câu trả lời", style = StickerBody, color = Sticker.Yellow, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }

            StickerButton(
                text = "Thêm câu hỏi",
                onClick = save,
                height = 58.dp,
                cornerRadius = 20.dp,
                fontSize = 21,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

/** Nút tròn 44dp ở hai đầu thanh tiêu đề của sheet. */
@Composable
private fun CircleAction(
    color: Color,
    label: String,
    onClick: () -> Unit,
    bordered: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(color)
            .then(if (bordered) Modifier.border(StickerBorder, Sticker.Ink, CircleShape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
        content = content
    )
}

/** Dấu ✓ vẽ tay màu mực. */
@Composable
private fun CheckGlyph() {
    Box(
        Modifier.size(18.dp).drawBehind {
            val w = 3.5.dp.toPx()
            val a = Offset(size.width * 0.12f, size.height * 0.52f)
            val b = Offset(size.width * 0.42f, size.height * 0.8f)
            val c = Offset(size.width * 0.9f, size.height * 0.18f)
            drawLine(Sticker.InkText, a, b, w, StrokeCap.Round)
            drawLine(Sticker.InkText, b, c, w, StrokeCap.Round)
        }
    )
}

/** Ô nhập nền mực, viền 2.5dp theo [borderColor]. */
@Composable
private fun StickerInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    borderColor: Color,
    height: Dp,
    fontSize: Int,
    bold: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(if (height > 54.dp) 18.dp else 16.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = StickerBody.copy(fontSize = fontSize.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold),
        cursorBrush = SolidColor(Sticker.Yellow),
        maxLines = 3,
        modifier = modifier
            .heightIn(min = height)
            .background(Sticker.Deep, shape)
            .border(StickerBorder, borderColor, shape),
        decorationBox = { field ->
            Box(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) {
                    Text(placeholder, style = StickerBody, color = Sticker.Dim, fontSize = fontSize.sp, fontWeight = FontWeight.SemiBold)
                }
                field()
            }
        }
    )
}

@Composable
private fun AnswerInputRow(
    text: String,
    isCorrect: Boolean,
    onTextChange: (String) -> Unit,
    onSelectCorrect: () -> Unit,
    onDelete: () -> Unit
) {
    // Đáp án đúng: vòng + viền vàng (kèm chữ gợi ý trong ô trống, không chỉ dựa vào màu)
    val ring = if (isCorrect) Sticker.Yellow else Sticker.Faint
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .selectable(selected = isCorrect, role = Role.RadioButton, onClick = onSelectCorrect),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(30.dp).border(StickerBorder, ring, CircleShape), contentAlignment = Alignment.Center) {
                if (isCorrect) Box(Modifier.size(14.dp).background(Sticker.Yellow, CircleShape))
            }
        }

        if (text.contains("$")) {
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .background(Sticker.Deep, RoundedCornerShape(16.dp))
                    .border(StickerBorder, ring, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                MathText(latexText = text, textColor = Sticker.Cream, fontSize = 14)
            }
        } else {
            StickerInput(
                value = text,
                onValueChange = onTextChange,
                placeholder = if (isCorrect) "Câu trả lời đúng" else "Đáp án",
                borderColor = ring,
                height = 52.dp,
                fontSize = 16,
                bold = false,
                modifier = Modifier.weight(1f)
            )
        }

        // Thùng rác vẽ tay
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onDelete)
                .semantics { contentDescription = "Xóa câu trả lời" },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(width = 16.dp, height = 3.dp).background(Sticker.Dim, RoundedCornerShape(2.dp)))
                Box(
                    Modifier
                        .padding(top = 2.dp)
                        .size(width = 12.dp, height = 13.dp)
                        .background(Sticker.Dim, RoundedCornerShape(bottomStart = 3.dp, bottomEnd = 3.dp))
                )
            }
        }
    }
}
