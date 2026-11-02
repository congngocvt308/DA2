package com.cong.smartalarm.feature.alarmedit.smile

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerBorder
import com.cong.smartalarm.core.designsystem.component.StickerButton
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.component.StickerIconButton
import com.cong.smartalarm.core.designsystem.theme.Sticker
import com.cong.smartalarm.feature.smile.FaceGuide
import com.cong.smartalarm.feature.smile.HoldBar
import java.io.File
import java.io.FileOutputStream

/** Chỉnh vị trí/zoom hình nền trên khung xem trước màn thử thách nụ cười. */
@Composable
fun BackgroundEditorDialog(
    imageUri: Uri,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    BackgroundEditorContent(imageUri, onDismiss, onConfirm)
}

@Composable
private fun BackgroundEditorContent(
    imageUri: Uri,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val context = LocalContext.current

    // Load bitmap gốc để xử lý zoom/pan không bị cắt
    val originalBitmap = remember(imageUri) {
        try {
            val inputStream = context.contentResolver.openInputStream(imageUri)
            BitmapFactory.decodeStream(inputStream)
        } catch (e: Exception) { null }
    }

    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .onGloballyPositioned { containerSize = it.size }
        ) {
            // 1. ẢNH NỀN TỰ DO (Dùng Canvas vẽ trực tiếp Bitmap)
            if (originalBitmap != null) {
                androidx.compose.foundation.Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scale *= zoom
                                offset += pan
                            }
                        }
                ) {
                    drawIntoCanvas { canvas ->
                        val matrix = Matrix()
                        val canvasWidth = size.width
                        val canvasHeight = size.height
                        val bitmapWidth = originalBitmap.width.toFloat()
                        val bitmapHeight = originalBitmap.height.toFloat()

                        // Khởi tạo Fit màn hình (Fill Center)
                        val baseScale = maxOf(canvasWidth / bitmapWidth, canvasHeight / bitmapHeight)

                        matrix.postTranslate(-bitmapWidth / 2f, -bitmapHeight / 2f)
                        matrix.postScale(baseScale * scale, baseScale * scale)
                        matrix.postTranslate(canvasWidth / 2f + offset.x, canvasHeight / 2f + offset.y)

                        canvas.nativeCanvas.drawBitmap(originalBitmap, matrix, null)
                    }
                }
            }

            // Màn thử thách phủ lớp tối lên ảnh nền riêng -> xem trước đúng như lúc reo
            Box(Modifier.fillMaxSize().background(Sticker.Deep.copy(alpha = 0.55f)))

            // 2. OVERLAY TĨNH: dựng lại bố cục màn nhiệm vụ cười (không bắt chạm để vẫn kéo / zoom được ảnh)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 64.dp, bottom = 100.dp)
            ) {
                Text("Cười lên nào!", style = StickerDisplay, fontSize = 28.sp, lineHeight = 30.sp)
                Text(
                    "Kéo, chụm hai ngón để chỉnh ảnh nền.",
                    style = StickerBody,
                    color = Sticker.Lavender,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .wrapContentSize()
                        .aspectRatio(3f / 4f, matchHeightConstraintsFirst = true)
                        .border(StickerBorder, Sticker.Ink, RoundedCornerShape(32.dp))
                        .background(Sticker.Deep.copy(alpha = 0.35f), RoundedCornerShape(32.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    FaceGuide(Modifier.size(width = 160.dp, height = 210.dp))
                    Text(
                        "camera trước",
                        style = StickerBody,
                        color = Sticker.Dim,
                        fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp)
                    )
                }
                HoldBar(progress = 0.6f, seconds = 3, modifier = Modifier.padding(top = 12.dp))
            }

            // 3. NÚT BACK (Góc Top Left)
            StickerIconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(top = 8.dp, start = 20.dp)
                    .semantics { contentDescription = "Quay lại" }
            ) {
                Text("←", style = StickerBody, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }

            // 4. NÚT LƯU (Dưới cùng)
            StickerButton(
                text = "Lưu vị trí",
                onClick = {
                    if (originalBitmap != null && containerSize != IntSize.Zero) {
                        val resultPath = saveTransformedBitmap(context, originalBitmap, scale, offset, containerSize)
                        if (resultPath != null) onConfirm(resultPath)
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
            )
        }
    }
}

private fun saveTransformedBitmap(
    context: android.content.Context,
    original: Bitmap,
    userScale: Float,
    userOffset: Offset,
    screenSize: IntSize
): String? {
    try {
        val output = Bitmap.createBitmap(screenSize.width, screenSize.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(output)
        val matrix = Matrix()

        val baseScale = maxOf(screenSize.width.toFloat() / original.width, screenSize.height.toFloat() / original.height)

        matrix.postTranslate(-original.width / 2f, -original.height / 2f)
        matrix.postScale(baseScale * userScale, baseScale * userScale)
        matrix.postTranslate(screenSize.width / 2f + userOffset.x, screenSize.height / 2f + userOffset.y)

        val paint = android.graphics.Paint().apply {
            isFilterBitmap = true
        }
        canvas.drawBitmap(original, matrix, paint)

        val file = File(context.filesDir, "bg_custom_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use {
            output.compress(Bitmap.CompressFormat.JPEG, 90, it)
        }
        return file.absolutePath
    } catch (e: Exception) {
        e.printStackTrace()
        return null
    }
}
