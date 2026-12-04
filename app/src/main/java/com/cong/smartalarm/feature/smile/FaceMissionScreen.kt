package com.cong.smartalarm.feature.smile

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.border
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerBorder
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.component.sticker
import com.cong.smartalarm.core.designsystem.theme.Calm
import com.cong.smartalarm.core.designsystem.theme.Sticker
import java.util.concurrent.Executors
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map

/** Màn hình nhiệm vụ khuôn mặt: mở to mắt và mỉm cười trước camera để tắt báo thức. */
@OptIn(ExperimentalGetImage::class)
@Composable
fun FaceMissionScreen(
    viewModel: FaceMissionViewModel,
    onLuongAComplete: () -> Unit,
    /** Chỉ màn thử trong cài đặt truyền vào: hết giờ lượt đo thì đóng (không tính là thành công). */
    onHetGioDo: (() -> Unit)? = null
) {
    FaceMissionContent(viewModel, onLuongAComplete, onHetGioDo)
}

@Composable
private fun FaceMissionContent(
    viewModel: FaceMissionViewModel,
    onLuongAComplete: () -> Unit,
    onHetGioDo: (() -> Unit)?
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var previewWidth by remember { mutableStateOf(0f) }
    var previewHeight by remember { mutableStateOf(0f) }
    var imageCapture: ImageCapture? by remember { mutableStateOf(null) }

    val warningOverlayColor by animateColorAsState(
        targetValue = if (uiState.isWarning) Calm.Destructive.copy(alpha = 0.2f) else Color.Transparent, label = ""
    )

    var previewView: PreviewView? by remember { mutableStateOf(null) }
    // Độ sáng vùng mặt: dùng để tăng sáng khi phòng tối; nhãn chỉ hiện ở chế độ đo (TIMING_LOG)
    var doSang: DoSang? by remember { mutableStateOf(null) }
    var analyzerRef: FaceMissionAnalyzer? by remember { mutableStateOf(null) }
    var cameraRef: ProcessCameraProvider? by remember { mutableStateOf(null) }
    var useCasesRef: Array<androidx.camera.core.UseCase> by remember { mutableStateOf(emptyArray()) }
    // Rời màn: tháo camera khỏi vòng đời Activity. Trước đây camera vẫn gắn với Activity nên tiếp tục chạy
    // (và gọi bộ phân tích) sau khi màn thử trong cài đặt đã đóng.
    DisposableEffect(Unit) {
        onDispose {
            try { cameraRef?.unbind(*useCasesRef) } catch (e: Exception) { }
            analyzerRef?.close()
        }
    }

    // Phòng tối: mặt tối liên tục 1 giây mới bật (tránh bật nhầm lúc camera đang chỉnh phơi sáng hoặc
    // mặt bị ngược sáng thoáng qua). Đã bật thì giữ đến hết thử thách, vì nếu tắt lại khi mặt sáng lên
    // (do chính màn hình chiếu vào) thì sẽ bật/tắt liên tục.
    var tangSang by remember { mutableStateOf(false) }
    LaunchedEffect(doSang?.muc) {
        val muc = doSang?.muc
        if (FaceMissionConfig.TANG_SANG_KHI_TOI && (muc == MucSang.TOI || muc == MucSang.RAT_TOI)) {
            delay(1000)   // bị huỷ nếu mức sáng đổi trong 1 giây này
            tangSang = true
        }
    }
    DisposableEffect(tangSang) {
        val window = context.findActivity()?.window
        val cu = window?.attributes?.screenBrightness
        if (tangSang && window != null) {
            window.attributes = window.attributes.apply { screenBrightness = 1f }
        }
        onDispose {
            if (tangSang && window != null && cu != null) {
                window.attributes = window.attributes.apply { screenBrightness = cu }
            }
        }
    }

    // ---- Chế độ đo ở màn thử: đếm lượt (lưu qua các lần mở) và đếm ngược ----
    val cheDoDo = FaceMissionConfig.TIMING_LOG && onHetGioDo != null
    val boNhoDo = remember { context.getSharedPreferences("do_rq4", Context.MODE_PRIVATE) }
    var luotDo by remember { mutableStateOf(0) }
    var conLaiGiay by remember { mutableStateOf(FaceMissionConfig.DO_GIAY_TOI_DA) }
    LaunchedEffect(cheDoDo) {
        if (!cheDoDo) return@LaunchedEffect
        luotDo = boNhoDo.getInt("so_luot", 0) + 1
        boNhoDo.edit().putInt("so_luot", luotDo).apply()
        while (conLaiGiay > 0) {
            delay(1000)
            conLaiGiay--
        }
        if (!viewModel.uiState.value.isSuccess) onHetGioDo?.invoke()
    }

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) {
            onLuongAComplete()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {

        // Ảnh nền riêng người dùng chọn cho thử thách; không có thì để trời sticker của app
        if (!uiState.backgroundImageUri.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(uiState.backgroundImageUri)
                    .crossfade(400)
                    .build(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(Modifier.fillMaxSize().background(Sticker.Deep.copy(alpha = 0.55f)))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 28.dp)
        ) {
            Text(
                "Cười lên nào!",
                style = StickerDisplay,
                fontSize = 28.sp,
                lineHeight = 30.sp,
                modifier = Modifier.padding(top = 2.dp)
            )
            Text(
                text = uiState.warningMessage.ifEmpty { "Mở mắt, cười thật tươi và giữ tư thế để xác nhận thức dậy." },
                style = StickerBody,
                color = Sticker.Lavender,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )

            // --- KHUNG CAMERA: sticker bo 32, nhãn "Đã thấy nụ cười" dán lệch ra ngoài mép trên ---
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                contentAlignment = Alignment.Center
            ) {
            // Khung 3:4 giống ảnh camera trước -> không bị phóng to cắt hai bên, mặt nằm giữa.
            // Phòng tối: viền trắng dày quanh khung để màn hình chiếu sáng mặt.
            Box(
                Modifier
                    .aspectRatio(3f / 4f, matchHeightConstraintsFirst = true)
                    .then(
                        if (tangSang) Modifier.background(Color.White, RoundedCornerShape(44.dp)).padding(12.dp)
                        else Modifier
                    )
            ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .sticker(CameraShape, Sticker.Card)
                    .padding(StickerBorder)
                    .clip(CameraShape)
                    .onGloballyPositioned { coordinates ->
                        previewWidth = coordinates.size.width.toFloat()
                        previewHeight = coordinates.size.height.toFloat()
                    },
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            previewView = this
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            cameraProviderFuture.addListener({
                                val cameraProvider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also { it.setSurfaceProvider(surfaceProvider) }
                                val captureUseCase = ImageCapture.Builder().build()

                                val imageAnalysis = ImageAnalysis.Builder()
                                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                    .build()

                                val analyzer = FaceMissionAnalyzer(
                                        liveness = if (FaceMissionConfig.LIVENESS_ENABLED) LivenessChecker.get(ctx) else null,
                                        onDoSang = { d -> doSang = d }
                                    ) { poseOk, leftEyeProb, rightEyeProb, smileProb, leftEye, rightEye, mouth, faceWidth, rotationZ, w, h, extraPoints, fas ->
                                        viewModel.updateFaceTracking(
                                            poseOk = poseOk,
                                            leftEyeProb = leftEyeProb,
                                            rightEyeProb = rightEyeProb,
                                            smileProb = smileProb,
                                            leftEye = leftEye,
                                            rightEye = rightEye,
                                            mouth = mouth,
                                            faceWidthPx = faceWidth,
                                            headRotationZ = rotationZ, // 👈 Bổ sung truyền góc xoay vào ViewModel
                                            cWidth = w,
                                            cHeight = h,
                                            extraPoints = extraPoints,
                                            fas = fas
                                        )
                                    }
                                analyzerRef = analyzer
                                imageAnalysis.setAnalyzer(Executors.newSingleThreadExecutor(), analyzer)

                                try {
                                    cameraProvider.unbindAll()
                                    cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_FRONT_CAMERA,
                                        preview,
                                        imageAnalysis,
                                        captureUseCase
                                    )
                                    imageCapture = captureUseCase
                                    cameraRef = cameraProvider
                                    useCasesRef = arrayOf(preview, imageAnalysis, captureUseCase)
                                } catch (e: Exception) { e.printStackTrace() }
                            }, ContextCompat.getMainExecutor(ctx))
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                Box(modifier = Modifier.fillMaxSize().background(warningOverlayColor))

                // Chưa thấy mặt: khung oval vàng nét đứt chỉ chỗ đặt mặt
                if (uiState.leftEyePoint == null) {
                    FaceGuide(Modifier.size(width = 160.dp, height = 210.dp))
                }

                FaceFilterOverlay(
                    uiState = uiState,
                    previewWidth = previewWidth,
                    previewHeight = previewHeight
                )

                // Nút chụp ảnh ở góc dưới, chừa góc trên cho nhãn nụ cười và nhãn đang thu
                IconButton(
                    onClick = {
                        val capture = imageCapture
                        val shown = previewView?.bitmap
                        when {
                            capture != null -> takePhotoToInternalStorage(context, capture) { imageUri, description ->
                                viewModel.savePictureToDb(imageUri, description)
                            }
                            shown != null -> savePreviewToInternalStorage(context, shown) { imageUri, description ->
                                viewModel.savePictureToDb(imageUri, description)
                            }
                            else -> Toast.makeText(context, "Camera chưa sẵn sàng!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = 14.dp, end = 14.dp)
                        .size(48.dp)
                        .background(color = Sticker.Deep.copy(alpha = 0.7f), shape = CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Chụp ảnh",
                        tint = Sticker.Yellow,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

                // Nhãn dán lệch mép trên: mô hình chưa nhận ra mặt thật thì đổi sang nhãn san hô.
                // Dùng "chưa xác nhận" chứ không "không phải", vì người thật cũng có lúc bị từ chối nhầm.
                val (nhan, mauNhan) = when {
                    uiState.fasGia -> "Chưa xác nhận mặt thật" to Sticker.Coral
                    uiState.progress >= 1f -> "Đã xác nhận!" to Sticker.Mint
                    uiState.isSmileValid -> "Đã thấy nụ cười" to Sticker.Mint
                    else -> null to Sticker.Mint
                }
                // Chế độ đo: số lượt và thời gian còn lại, mép trên bên trái. Giữ lâu để đặt lại về 0.
                if (cheDoDo) {
                    Column(
                        Modifier
                            .align(Alignment.TopStart)
                            .offset(x = 14.dp, y = (-14).dp)
                            .rotate(-5f)
                            .sticker(RoundedCornerShape(14.dp), Sticker.Yellow, shadow = 0.dp)
                            .pointerInput(Unit) {
                                detectTapGestures(onLongPress = {
                                    boNhoDo.edit().putInt("so_luot", 0).apply()
                                    luotDo = 0
                                })
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            if (luotDo == 0) "Đã đặt lại · lượt sau là #1" else "Lượt đo #$luotDo · còn ${conLaiGiay}s",
                            style = StickerBody, color = Sticker.InkText, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "giữ lâu để đặt lại",
                            style = StickerBody, color = Sticker.InkText.copy(alpha = 0.7f), fontSize = 10.sp
                        )
                    }
                }

                if (nhan != null) {
                    Text(
                        nhan,
                        style = StickerBody,
                        color = Sticker.InkText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = (-18).dp, y = (-14).dp)
                            .rotate(6f)
                            .sticker(RoundedCornerShape(14.dp), mauNhan, shadow = 0.dp)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
            }

            // --- 3. TIẾN ĐỘ: đếm ngược giây giữ nụ cười ---
            HoldBar(
                progress = uiState.progress,
                seconds = uiState.requiredHoldDurationSec,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}

private val CameraShape = RoundedCornerShape(32.dp)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** Khung oval nét đứt vàng giữa khung camera. */
@Composable
internal fun FaceGuide(modifier: Modifier) {
    Canvas(modifier) {
        val stroke = 4.dp.toPx()
        drawOval(
            Sticker.Yellow,
            topLeft = Offset(stroke / 2, stroke / 2),
            size = Size(size.width - stroke, size.height - stroke),
            style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
        )
    }
}

/**
 * Thẻ "Giữ nụ cười": đếm ngược số giây còn lại và thanh trượt có mặt trời lăn theo [progress] (0..1).
 * Xong thì cả thẻ chuyển sang bạc hà.
 */
@Composable
internal fun HoldBar(progress: Float, seconds: Int, modifier: Modifier = Modifier) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(120), label = "hold")
    val done = progress >= 1f
    val color = if (done) Sticker.Mint else Sticker.Yellow
    val total = seconds.coerceAtLeast(1)
    val remain = (total * (1f - p)).coerceAtLeast(0f)
    Column(
        modifier
            .fillMaxWidth()
            .sticker(RoundedCornerShape(26.dp), Sticker.Card)
            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (done) "Tuyệt! Bạn đã dậy" else "Giữ nụ cười",
                style = StickerBody,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                if (done) "✓" else "%.1fs".format(remain).replace('.', ','),
                style = StickerDisplay,
                color = color,
                fontSize = 22.sp,
                lineHeight = 22.sp
            )
        }
        BoxWithConstraints(
            Modifier
                .padding(top = 8.dp)
                .fillMaxWidth()
                .height(34.dp)
        ) {
            val knob = 34.dp
            // Tâm mặt trời chạy từ knob/2 tới (rộng - knob/2), giống thanh tô màu
            val travel = maxWidth - knob
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxWidth()
                    .height(20.dp)
                    .clip(CircleShape)
                    .background(Sticker.Deep)
                    .border(StickerBorder, Sticker.Ink, CircleShape)
            ) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .width(knob / 2 + travel * p)
                        .background(color)
                )
            }
            for (i in 1 until total) {
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = knob / 2 + travel * (i / total.toFloat()) - 1.5.dp)
                        .size(width = 3.dp, height = 10.dp)
                        .background(Sticker.InkText.copy(alpha = 0.35f), RoundedCornerShape(3.dp))
                )
            }
            HoldSun(
                Modifier
                    .offset(x = travel * p)
                    .size(knob)
                    .graphicsLayer { rotationZ = 360f * p }
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, start = 10.dp, end = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val marks = if (total <= 6) (0..total).toList() else listOf(0, total)
            marks.forEach {
                Text("${it}s", style = StickerBody, color = Sticker.Dim, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Mặt trời cười nhắm mắt trên thanh giữ nụ cười (khung 44 của thiết kế). */
@Composable
private fun HoldSun(modifier: Modifier) {
    Canvas(modifier.sticker(CircleShape, Sticker.Yellow, shadow = 2.dp)) {
        val k = size.width / 44f
        val ink = Sticker.InkText
        val eye = Stroke(3f * k, cap = StrokeCap.Round)
        drawArc(ink, 180f, 180f, false, Offset(10f * k, 13f * k), Size(10f * k, 9f * k), style = eye)
        drawArc(ink, 180f, 180f, false, Offset(24f * k, 13f * k), Size(10f * k, 9f * k), style = eye)
        drawArc(ink, 0f, 180f, true, Offset(16f * k, 17f * k), Size(12f * k, 14f * k))
    }
}
