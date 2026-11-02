package com.cong.smartalarm.feature.museum
import androidx.compose.runtime.CompositionLocalProvider

import com.cong.smartalarm.core.designsystem.component.CalmCard
import com.cong.smartalarm.core.designsystem.component.CalmAlertDialog
import com.cong.smartalarm.core.designsystem.theme.Calm
import com.cong.smartalarm.core.designsystem.theme.Sticker
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.component.sticker
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

import android.os.Build
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import coil.compose.AsyncImage
import com.cong.smartalarm.core.database.entity.PictureEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ImageDetailDialog(
    picture: PictureEntity,
    onDismiss: () -> Unit,
    onDeletePhoto: (PictureEntity) -> Unit,
    onUpdateDescription: (PictureEntity, String) -> Unit // 🚀 Callback để lưu mô tả mới
) {
    ImageDetailDialogContent(picture, onDismiss, onDeletePhoto, onUpdateDescription)
}

@Composable
private fun ImageDetailDialogContent(
    picture: PictureEntity,
    onDismiss: () -> Unit,
    onDeletePhoto: (PictureEntity) -> Unit,
    onUpdateDescription: (PictureEntity, String) -> Unit
) {
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

    var isEditingText by remember { mutableStateOf(false) }
    var descriptionText by remember(picture.description) {
        mutableStateOf(picture.description?.ifBlank { "Nụ cười kỷ niệm" } ?: "Nụ cười kỷ niệm")
    }

    val formattedSaveTime = remember(picture.createdAt) {
        val date = Date(picture.createdAt)
        SimpleDateFormat("HH:mm:ss - dd/MM/yyyy", Locale.getDefault()).format(date)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        (LocalView.current.parent as? DialogWindowProvider)?.window?.let { window ->
            window.setDimAmount(0.3f)
            window.setBackgroundDrawableResource(android.R.color.transparent)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                window.attributes = window.attributes.apply {
                    blurBehindRadius = 60
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(PhotoScrim)
                .systemBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 30.dp)
        ) {
            // Nút đóng tròn góc phải
            Box(
                Modifier
                    .align(Alignment.End)
                    .size(48.dp)
                    .sticker(CircleShape, Sticker.Card, shadow = 3.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .semantics { contentDescription = "Đóng" },
                contentAlignment = Alignment.Center
            ) {
                Text("×", style = StickerBody, fontSize = 24.sp)
            }

            // 1. Ảnh lớn
            AsyncImage(
                model = picture.imageUri,
                contentDescription = picture.description ?: "Chi tiết ảnh",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .padding(top = 14.dp)
                    .fillMaxWidth()
                    .weight(1f)
                    .sticker(RoundedCornerShape(28.dp), Sticker.Lavender)
                    .clip(RoundedCornerShape(28.dp))
            )

            // 2. Tên ký ức (bấm bút để sửa) + thời gian lưu
            Column(
                modifier = Modifier
                    .padding(top = 18.dp)
                    .fillMaxWidth()
                    .sticker(RoundedCornerShape(22.dp), Sticker.Card)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isEditingText) {
                    BasicTextField(
                        value = descriptionText,
                        onValueChange = { descriptionText = it },
                        textStyle = StickerDisplay.copy(fontSize = 28.sp, lineHeight = 32.sp, textAlign = TextAlign.Center),
                        cursorBrush = SolidColor(Sticker.Yellow),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                isEditingText = false
                                if (descriptionText.isNotBlank() && descriptionText != picture.description) {
                                    onUpdateDescription(picture, descriptionText)
                                    Toast.makeText(context, "Đã cập nhật mô tả!", Toast.LENGTH_SHORT).show()
                                }
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = descriptionText,
                            style = StickerDisplay,
                            fontSize = 32.sp,
                            lineHeight = 34.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Box(
                            Modifier
                                .size(30.dp)
                                .sticker(RoundedCornerShape(10.dp), Sticker.Yellow, shadow = 0.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(role = Role.Button) { isEditingText = true }
                                .semantics { contentDescription = "Sửa tên" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Edit, null, tint = Sticker.InkText, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Text(
                    text = "Thời gian lưu: $formattedSaveTime",
                    style = StickerBody,
                    color = Sticker.Lavender,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }

            // 3. Thanh công cụ
            Row(
                modifier = Modifier
                    .padding(top = 20.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ActionButton(Icons.Default.Share, "Chia sẻ", Sticker.Lilac) {
                    Toast.makeText(context, "Tính năng chia sẻ đang phát triển!", Toast.LENGTH_SHORT).show()
                }
                ActionButton(Icons.Default.Download, "Tải về", Sticker.Mint) {
                    Toast.makeText(context, "Tính năng tải về đang phát triển!", Toast.LENGTH_SHORT).show()
                }
                ActionButton(Icons.Default.Delete, "Xóa", Sticker.Coral) {
                    showDeleteConfirm = true
                }
            }
        }
    }

    // Dialog xác nhận xóa
    if (showDeleteConfirm) {
        CalmAlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Xác nhận xóa", fontWeight = FontWeight.Bold) },
            text = { Text("Bạn có chắc chắn muốn xóa nụ cười này khỏi Bảo Tàng?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeletePhoto(picture)
                        Toast.makeText(context, "Đã xóa ảnh thành công!", Toast.LENGTH_SHORT).show()
                        onDismiss()
                    }
                ) {
                    Text("Xóa", color = Calm.Destructive, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Hủy")
                }
            }
        )
    }
}

/** Nút tròn 62dp tô màu, viền mực, nhãn bên dưới. */
@Composable
private fun ActionButton(
    icon: ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .sticker(CircleShape, color, shadow = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = Sticker.InkText, modifier = Modifier.size(26.dp))
        }
        Text(text = label, style = StickerBody, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

/** Lớp phủ tím đêm phía sau ảnh. */
private val PhotoScrim = Color(0xE6080614)
