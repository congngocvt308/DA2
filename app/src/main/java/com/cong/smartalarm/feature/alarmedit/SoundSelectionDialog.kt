package com.cong.smartalarm.feature.alarmedit

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.core.designsystem.component.SelectionMark
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.animateSelectionColor
import com.cong.smartalarm.core.designsystem.component.StickerBorder
import com.cong.smartalarm.core.designsystem.component.StickerFlatButton
import com.cong.smartalarm.core.designsystem.component.StickerSheet
import com.cong.smartalarm.core.designsystem.component.StickerSmallButton
import com.cong.smartalarm.core.designsystem.theme.Sticker
import com.cong.smartalarm.core.media.RingtoneUtils
import com.cong.smartalarm.core.media.SoundPlayer

/** Bottom sheet chọn nhạc chuông: file trong máy hoặc nhạc hệ thống, chạm để nghe thử. */
@Composable
fun SoundSelectionDialog(
    currentUri: String,
    currentVolume: Float,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val context = LocalContext.current
    // Lấy danh sách nhạc 1 lần khi mở Dialog
    val ringtones = remember { RingtoneUtils.getRingtoneList(context) }
    val player = remember { SoundPlayer(context) }

    var selectedUri by remember { mutableStateOf(currentUri) }

    val selectedTitle = remember(selectedUri) {
        ringtones.firstOrNull { it.uri == selectedUri }?.title
            ?: RingtoneUtils.getRingtoneTitle(context, selectedUri)
    }

    DisposableEffect(Unit) {
        onDispose { player.stop() }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(), // Chỉ mở tài liệu
        onResult = { uri ->
            uri?.let {

                // 🚨 LOGIC QUAN TRỌNG NHẤT: XIN QUYỀN LÂU DÀI
                try {
                    val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                    context.contentResolver.takePersistableUriPermission(it, takeFlags)
                } catch (e: Exception) {
                    e.printStackTrace() // Một số máy cũ có thể không cần hoặc lỗi
                }
                selectedUri = it.toString()
                player.playOrUpdateVolume(it.toString(), currentVolume)
            }
        }
    )

    StickerSheet(onDismissRequest = onDismiss, title = "Chọn nhạc chuông") {
        StickerFlatButton(
            text = "Chọn từ bộ nhớ máy",
            // Chỉ lọc lấy file âm thanh (mp3, wav...)
            onClick = { filePickerLauncher.launch(arrayOf("audio/*")) },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            height = 52.dp
        )
        Row(
            modifier = Modifier
                .padding(top = 10.dp)
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .background(Sticker.Lilac, RoundedCornerShape(18.dp))
                .border(StickerBorder, Sticker.Ink, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("♪", style = StickerBody, color = Sticker.InkText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "Đang chọn: $selectedTitle",
                style = StickerBody,
                color = Sticker.InkText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Giới hạn chiều cao để không bị tràn màn hình nếu danh sách quá dài
        LazyColumn(modifier = Modifier.padding(top = 8.dp).heightIn(max = 340.dp)) {
            items(ringtones) { item ->
                val selected = item.uri == selectedUri
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .selectable(selected = selected, role = Role.RadioButton) {
                            selectedUri = item.uri
                            // Nghe thử
                            player.playOrUpdateVolume(item.uri, currentVolume)
                        }
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val ring by animateSelectionColor(selected, Sticker.Yellow, Sticker.Faint)
                    Box(
                        Modifier.size(24.dp).border(StickerBorder, ring, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        SelectionMark(selected) { Box(Modifier.size(11.dp).background(Sticker.Yellow, CircleShape)) }
                    }
                    Text(item.title, style = StickerBody, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StickerFlatButton("Hủy", onDismiss, Modifier.weight(1f))
            StickerSmallButton(
                "Xong",
                onClick = {
                    onConfirm(selectedUri)
                    onDismiss()
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}
