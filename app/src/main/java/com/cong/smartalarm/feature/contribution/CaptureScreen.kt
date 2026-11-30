package com.cong.smartalarm.feature.contribution

import android.Manifest
import android.content.pm.PackageManager
import android.view.MotionEvent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.cong.smartalarm.R
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cong.smartalarm.core.database.entity.ContributionClipEntity
import com.cong.smartalarm.core.designsystem.theme.Contribute
import com.cong.smartalarm.core.di.appContainer
import com.cong.smartalarm.domain.ClipKind
import com.cong.smartalarm.domain.ClipsPerCell
import com.cong.smartalarm.domain.LightLevel
import com.cong.smartalarm.domain.LightStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/** Độ dài một clip tự quay. */
private const val ClipSeconds = 6
/** Phải đúng khung (và đúng mức sáng) liên tục chừng này trước khi tự đếm ngược. */
private const val SteadyMillis = 2_000L

private enum class Phase { Waiting, Countdown, Recording, Saved, Rejected }

/**
 * Tự quay một ô dữ liệu (thiết kế "Dong gop du lieu v2", màn 02): không có nút quay. Khi thấy đúng một
 * khuôn mặt trong khung và phòng đúng mức sáng suốt 2 giây, app đếm ngược 3-2-1, quay 6 giây, lưu,
 * rồi chờ clip kế tiếp. Đủ [ClipsPerCell] clip thì tự quay về danh sách.
 */
@Composable
fun CaptureScreen(kind: ClipKind, level: LightLevel, onDone: () -> Unit) {
    val context = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val askCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it }
    LaunchedEffect(Unit) { if (!granted) askCamera.launch(Manifest.permission.CAMERA) }

    // Màn hình không tự tắt khi đang canh ảnh / điện thoại trước camera
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Contribute.Background)
    ) {
        if (granted) {
            CaptureContent(kind, level, onDone)
        } else {
            CaptureTopBar(kind, level, count = null, onClose = onDone)
            Text(
                "Cần quyền camera để quay clip.",
                style = ContributeText,
                color = Contribute.Muted,
                fontSize = 15.sp,
                modifier = Modifier.padding(26.dp)
            )
        }
    }
}

@Composable
private fun CaptureTopBar(kind: ClipKind, level: LightLevel, count: Int?, onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 26.dp, top = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onClose) {
            Icon(Icons.Default.Close, contentDescription = "Đóng", tint = Contribute.Text)
        }
        Text(
            "${kind.title} · ${level.title}",
            style = ContributeText,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        if (count != null) {
            Text("$count/$ClipsPerCell", style = ContributeText, color = Contribute.Muted, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ColumnScope.CaptureContent(kind: ClipKind, level: LightLevel, onDone: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val repository = remember { context.appContainer.contributionRepository }
    val recorder = remember { ClipRecorder(context, repository) }
    DisposableEffect(recorder) { onDispose { recorder.cancel() } }
    val focus = remember { FocusController() }
    // Điểm chạm để vẽ vòng lấy nét (px trong khung camera); đổi khoá mỗi lần chạm để vòng chạy lại
    var tapPoint by remember { mutableStateOf<Offset?>(null) }
    var tapKey by remember { mutableIntStateOf(0) }

    val clips by repository.clips.collectAsStateWithLifecycle(initialValue = emptyList())
    val count = clips.count { it.kind == kind.id && it.lightLevel == level.id }
    val currentCount by rememberUpdatedState(count)

    // Số đo mới nhất, cập nhật liên tục: thanh và điều kiện quay cùng dùng một số
    val lux by rememberLux(windowMillis = 0) { recorder.onLux(it) }
    var faces by remember { mutableIntStateOf(0) }
    var cameraReady by remember { mutableStateOf(false) }
    var cameraFailed by remember { mutableStateOf(false) }

    val measuredLux = lux
    val lightStatus = if (repository.hasLightSensor) measuredLux?.let { level.statusFor(it) } else null
    // Máy không có cảm biến: không chặn được theo ánh sáng, người dùng tự canh theo giờ trong ngày
    val lightOk = !repository.hasLightSensor || lightStatus == LightStatus.Ok

    var phase by remember { mutableStateOf(Phase.Waiting) }
    var secondsLeft by remember { mutableIntStateOf(0) }
    var lastSaved by remember { mutableStateOf<ContributionClipEntity?>(null) }
    // Ảnh mẫu của loại đang thu: mở màn thì hiện to giữa khung rồi tự thu về góc;
    // chạm để xem lại. Đang hiện to thì không đếm ngược
    val exampleRes = kind.exampleRes
    var example by remember { mutableStateOf(if (exampleRes != null) ExampleView.Intro else ExampleView.Small) }
    LaunchedEffect(Unit) {
        delay(2_200)
        if (example == ExampleView.Intro) example = ExampleView.Small
    }
    // Ô đã đủ 2 clip: vẫn mở được để xem, nhưng không quay thêm
    val full = count >= ClipsPerCell
    val ready = cameraReady && faces == 1 && lightOk && !full && example == ExampleView.Small

    // Đúng khung + đúng sáng liên tục 2 giây -> đếm ngược; lệch giữa chừng thì effect bị huỷ, đếm lại từ đầu
    LaunchedEffect(phase, ready) {
        if (phase == Phase.Waiting && ready) {
            delay(SteadyMillis)
            phase = Phase.Countdown
        }
    }
    LaunchedEffect(phase) {
        // Đang quay: khoá nét và độ sáng để cả clip đồng đều
        focus.locked = phase == Phase.Recording
        when (phase) {
            Phase.Countdown -> {
                for (n in 3 downTo 1) { secondsLeft = n; delay(1_000) }
                recorder.start(kind, presetLevel = level, currentLux = measuredLux, focus = focus.snapshot())
                phase = Phase.Recording
            }
            Phase.Recording -> {
                for (n in ClipSeconds downTo 1) { secondsLeft = n; delay(1_000) }
                // Ảnh in / màn hình hay bị mất mặt vài frame: chấp nhận khi thấy mặt ở 60% số frame
                val saved = recorder.stop { it.faceRatio >= 0.6f }
                if (saved != null) lastSaved = saved
                phase = if (saved != null) Phase.Saved else Phase.Rejected
            }
            Phase.Saved, Phase.Rejected -> {
                delay(1_500)
                if (currentCount >= ClipsPerCell) onDone() else phase = Phase.Waiting
            }
            Phase.Waiting -> Unit
        }
    }

    CaptureTopBar(kind, level, count, onClose = onDone)

    Box(
        modifier = Modifier
            .padding(horizontal = 26.dp)
            .fillMaxWidth()
            .weight(1f)
            .clip(RoundedCornerShape(32.dp))
            .background(Color.Black)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PreviewView(ctx).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    // Chạm để lấy nét + đo sáng tại điểm chạm (như camera thường)
                    setOnTouchListener { view, event ->
                        if (event.action == MotionEvent.ACTION_UP) {
                            val point = meteringPointFactory.createPoint(event.x, event.y)
                            if (focus.tap(point, event.x / width, event.y / height)) {
                                tapPoint = Offset(event.x, event.y)
                                tapKey++
                            }
                            view.performClick()
                        }
                        true
                    }
                    val providerFuture = ProcessCameraProvider.getInstance(ctx)
                    providerFuture.addListener({
                        val provider = providerFuture.get()
                        val preview = Preview.Builder().build().also { it.setSurfaceProvider(surfaceProvider) }
                        val analysis = contributionAnalysisBuilder().build().also {
                            it.setAnalyzer(Executors.newSingleThreadExecutor(), FaceBoxAnalyzer { frame ->
                                faces = frame.faces
                                recorder.onFrame(frame)
                                focus.onFace(frame)
                            })
                        }
                        try {
                            provider.unbindAll()
                            val camera = provider.bindToLifecycle(
                                lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, preview, analysis, recorder.videoCapture
                            )
                            focus.attach(camera, analysis)
                            cameraReady = true
                        } catch (e: Exception) {
                            cameraFailed = true
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                }
            }
        )

        // Phủ tối quanh khung oval; viền xanh khi đã sẵn sàng, còn lại màu của mức sáng
        val ring by animateColorAsState(
            when {
                ready || full || phase != Phase.Waiting -> Contribute.Ok
                lightStatus == LightStatus.OutOfRange -> Contribute.Warn
                else -> level.color
            },
            tween(250),
            label = "ovalRing"
        )
        Canvas(Modifier.fillMaxSize()) {
            val ovalW = 200.dp.toPx()
            val ovalH = 260.dp.toPx()
            val oval = Rect(Offset(size.width / 2 - ovalW / 2, size.height * 0.46f - ovalH / 2), Size(ovalW, ovalH))
            val dim = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(Offset.Zero, size))
                addOval(oval)
            }
            drawPath(dim, Contribute.Dim)
            drawOval(ring, topLeft = oval.topLeft, size = oval.size, style = Stroke(4.dp.toPx()))
        }

        tapPoint?.let { FocusRing(it, tapKey) }

        OverlayVisibility(
            visible = full && phase == Phase.Waiting,
            modifier = Modifier.align(BiasAlignment(0f, -0.08f)),
            enter = fadeIn(tween(250)) + scaleIn(tween(250), initialScale = 0.85f),
            exit = fadeOut(tween(150))
        ) {
            Text(
                "Đủ 2 clip",
                style = ContributeText,
                fontSize = 30.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        // Nhãn "Đã lưu" trượt xuống từ trên rồi mờ đi
        OverlayVisibility(
            visible = phase == Phase.Saved,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 40.dp),
            enter = slideInVertically(tween(250)) { -it } + fadeIn(tween(250)),
            exit = fadeOut(tween(200))
        ) {
            Text(
                "Đã lưu clip $count/$ClipsPerCell",
                style = ContributeText,
                color = Contribute.OnAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .background(Contribute.Ok, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }
        // Đếm ngược 3-2-1: mỗi số bật to ra rồi mờ, số sau hiện thay
        OverlayVisibility(
            visible = phase == Phase.Countdown,
            modifier = Modifier.align(BiasAlignment(0f, -0.08f)),
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150))
        ) {
            AnimatedContent(
                targetState = secondsLeft,
                transitionSpec = {
                    (scaleIn(tween(250), initialScale = 1.6f) + fadeIn(tween(200))) togetherWith
                        (scaleOut(tween(200), targetScale = 0.6f) + fadeOut(tween(150)))
                },
                label = "countdown"
            ) { n ->
                Text(
                    "$n",
                    style = ContributeText,
                    fontSize = 80.sp,
                    lineHeight = 80.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        StatusPill(
            text = when {
                cameraFailed -> "Máy này không quay được"
                phase == Phase.Recording -> "Đang quay · ${secondsLeft}s"
                phase == Phase.Saved -> "Đã lưu"
                phase == Phase.Rejected -> "Không thấy rõ, thử lại"
                phase == Phase.Countdown -> "Giữ yên"
                full -> "Mục này đã xong"
                faces == 0 -> "Chưa thấy mặt trong khung"
                faces > 1 -> "Chỉ để một mặt trong khung"
                lightStatus == LightStatus.OutOfRange -> "Chưa đủ sáng để thu"
                !lightOk -> "Chờ đúng ánh sáng"
                else -> "Giữ yên, sắp quay"
            },
            recording = phase == Phase.Recording,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 18.dp)
        )

        if (exampleRes != null) {
            ExampleOverlay(
                res = exampleRes,
                big = example != ExampleView.Small,
                // Đang quay thì không mở to (che mất khung đang canh)
                enabled = phase != Phase.Recording,
                onToggle = {
                    example = if (example == ExampleView.Small) ExampleView.Big else ExampleView.Small
                    if (phase == Phase.Countdown) phase = Phase.Waiting
                },
                onClose = { example = ExampleView.Small }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 26.dp, end = 26.dp, top = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            kind.instruction,
            style = ContributeText,
            fontSize = 15.sp,
            lineHeight = 23.sp,
            textAlign = TextAlign.Center
        )
        LightCard(level, measuredLux, lightStatus, hasSensor = repository.hasLightSensor)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 26.dp, end = 26.dp, top = 8.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val undo = lastSaved
        if (undo != null && (phase == Phase.Waiting || phase == Phase.Saved)) {
            TextButton(onClick = {
                scope.launch {
                    repository.delete(undo)
                    lastSaved = null
                    phase = Phase.Waiting
                }
            }) { Text("Quay lại clip vừa rồi", style = ContributeText, color = Contribute.Muted, fontSize = 14.sp) }
        }
    }
}

private enum class ExampleView { Intro, Big, Small }

private val ClipKind.exampleRes: Int?
    get() = when (this) {
        ClipKind.Real -> R.drawable.contribution_example_real
        ClipKind.Print -> R.drawable.contribution_example_print
        ClipKind.Screen -> R.drawable.contribution_example_screen
    }

/** Nền tối phủ khung camera khi ảnh mẫu đang to. */
private val ExampleDim = Color(0xC7030511)
private val ExampleEasing = FastOutSlowInEasing

/**
 * Ảnh mẫu trong khung camera (thiết kế v3, màn 02). To: 176×220 giữa khung, phủ tối, nhãn "Làm như ảnh này";
 * chạm nền tối hoặc ảnh để thu. Nhỏ: 64×80 ở góc dưới trái (trên dòng trạng thái), nhãn "Mẫu"; chạm để mở to.
 */
@Composable
private fun BoxScope.ExampleOverlay(res: Int, big: Boolean, enabled: Boolean, onToggle: () -> Unit, onClose: () -> Unit) {
    BoxWithConstraints(Modifier.matchParentSize()) {
        val move = tween<Dp>(550, easing = ExampleEasing)
        val width by animateDpAsState(if (big) 176.dp else 64.dp, move, label = "exampleW")
        val height by animateDpAsState(if (big) 220.dp else 80.dp, move, label = "exampleH")
        val x by animateDpAsState(if (big) (maxWidth - 176.dp) / 2 else 14.dp, move, label = "exampleX")
        // Nhỏ: nằm trên dòng trạng thái ở đáy khung (đáy 18 + cao ~36) để không che chữ
        val y by animateDpAsState(if (big) maxHeight * 0.45f - 110.dp else maxHeight - 146.dp, move, label = "exampleY")
        val radius by animateDpAsState(if (big) 20.dp else 12.dp, move, label = "exampleR")
        val dim by animateFloatAsState(if (big) 1f else 0f, tween(450), label = "exampleDim")
        val labelShift by animateDpAsState(if (big) 0.dp else 8.dp, move, label = "exampleLabel")
        val tag by animateFloatAsState(if (big) 0f else 1f, tween(300), label = "exampleTag")

        if (dim > 0f) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = dim }
                    .background(ExampleDim)
                    .then(if (big) Modifier.clickable(interactionSource = null, indication = null, onClick = onClose) else Modifier)
            )
            Text(
                "Làm như ảnh này",
                style = ContributeText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = maxHeight * 0.45f - 150.dp + labelShift)
                    .graphicsLayer { alpha = dim }
            )
        }
        val shape = RoundedCornerShape(radius)
        Box(
            Modifier
                .offset(x = x, y = y)
                .size(width, height)
                .shadow(12.dp, shape)
                .clip(shape)
                .border(2.dp, Color.White, shape)
                .clickable(enabled = enabled, role = Role.Button, onClickLabel = if (big) "Thu nhỏ ảnh mẫu" else "Xem ảnh mẫu", onClick = onToggle)
        ) {
            Image(
                painterResource(res),
                contentDescription = "Ảnh mẫu",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Text(
                "Mẫu",
                style = ContributeText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .graphicsLayer { alpha = tag }
                    .background(ExampleDim.copy(alpha = 0.7f))
                    .padding(vertical = 3.dp)
            )
        }
    }
}

/** Thẻ "Mức cần đạt": biểu tượng mức sáng, nhãn trạng thái và thanh Sáng → Tối có vạch "Bây giờ". */
@Composable
private fun LightCard(level: LightLevel, lux: Float?, status: LightStatus?, hasSensor: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Contribute.Surface, RoundedCornerShape(22.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LevelIcon(level, 32.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Mức cần đạt", style = ContributeText, color = Contribute.Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text(level.title, style = ContributeText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            if (status != null) {
                // Bề rộng cố định + màu đổi mượt: nhãn đổi chữ không làm co giãn hàng
                val color by animateColorAsState(if (status == LightStatus.Ok) Contribute.Ok else Contribute.Warn, tween(200), label = "lightStatus")
                Text(
                    when (status) {
                        LightStatus.Ok -> "✓ Đúng mức"
                        LightStatus.TooBright -> "Quá sáng"
                        LightStatus.TooDark -> "Quá tối"
                        LightStatus.OutOfRange -> "Ngoài phạm vi"
                    },
                    style = ContributeText,
                    color = color,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier
                        .width(104.dp)
                        .background(color.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                        .padding(vertical = 5.dp)
                )
            }
        }

        if (hasSensor) {
            val out = status == LightStatus.OutOfRange
            LightMeter(level, lux, out)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Sáng", style = ContributeText, color = Contribute.Zero, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text(if (out) "Ngoài phạm vi" else "Tối", style = ContributeText, color = Contribute.Zero, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            // Không thêm dòng gợi ý khi lệch mức: thẻ giữ nguyên chiều cao, chỉ vạch "Bây giờ" trên thanh di chuyển
        } else {
            Text(
                "Máy không đo được ánh sáng. Hãy quay lúc ${level.whenToRecord.lowercase()}.",
                style = ContributeText,
                color = Contribute.Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/**
 * Thanh Sáng → Tối chia ba đoạn: đoạn của mức cần đạt sáng lên, vạch trắng "Bây giờ" theo lux đo được.
 * Tối hơn 1 lux ([out]): ba đoạn co vào 88% bên trái, phần cuối là vùng sọc "ngoài phạm vi" chứa vạch.
 */
@Composable
private fun LightMeter(level: LightLevel, lux: Float?, out: Boolean) {
    val scale = if (out) 0.88f else 1f
    val target = if (out) 0.94f else lux?.let { LightLevel.meterPosition(it) }?.coerceIn(0.04f, 0.96f)
    val position by animateFloatAsState(target ?: 0.5f, tween(150), label = "now")
    var widthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .onSizeChanged { widthPx = it.width }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val track = Brush.horizontalGradient(listOf(Contribute.Day, Contribute.Dusk, Contribute.Night))
            val scaleWidth = size.width * scale
            drawRoundRect(
                track,
                topLeft = Offset(0f, 30.dp.toPx()),
                size = Size(if (out) size.width * 0.87f else size.width, 10.dp.toPx()),
                cornerRadius = CornerRadius(5.dp.toPx()),
                alpha = 0.3f
            )
            if (out) {
                // Vùng sọc chéo "ngoài phạm vi" ở 12% cuối thanh
                val zoneLeft = size.width * 0.88f
                val top = 30.dp.toPx()
                val h = 10.dp.toPx()
                clipPath(Path().apply {
                    addRoundRect(RoundRect(zoneLeft, top, size.width, top + h, CornerRadius(5.dp.toPx())))
                }) {
                    drawRect(Contribute.StripeDark, Offset(zoneLeft, top), Size(size.width - zoneLeft, h))
                    val step = 8.dp.toPx()
                    var x = zoneLeft - h
                    while (x < size.width) {
                        drawLine(Contribute.StripeLight, Offset(x, top + h), Offset(x + h, top), strokeWidth = 4.dp.toPx())
                        x += step
                    }
                }
            }
            val segment = scaleWidth / 3
            val left = segment * level.ordinal
            // Quầng sáng mờ quanh đoạn cần đạt
            drawRoundRect(
                level.color.copy(alpha = 0.25f),
                topLeft = Offset(left - 4.dp.toPx(), 20.dp.toPx()),
                size = Size(segment + 8.dp.toPx(), 30.dp.toPx()),
                cornerRadius = CornerRadius(15.dp.toPx())
            )
            drawRoundRect(
                level.color,
                topLeft = Offset(left, 24.dp.toPx()),
                size = Size(segment, 22.dp.toPx()),
                cornerRadius = CornerRadius(11.dp.toPx())
            )
        }
        if (target != null && widthPx > 0) {
            val half = with(density) { 26.dp.roundToPx() }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.offset { IntOffset((widthPx * position).roundToInt() - half, 0) }
            ) {
                Text(
                    "Bây giờ",
                    style = ContributeText,
                    color = Contribute.OnAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .width(52.dp)
                        .background(Color.White, RoundedCornerShape(7.dp))
                        .padding(vertical = 2.dp)
                )
                Box(
                    Modifier
                        .size(width = 4.dp, height = 28.dp)
                        .background(Color.White, RoundedCornerShape(2.dp))
                )
            }
        }
    }
}

/**
 * Lớp chữ nổi trên khung camera hiện / ẩn có hiệu ứng. Tách ra hàm riêng vì khung camera nằm trong một Column:
 * gọi AnimatedVisibility trực tiếp ở đó sẽ bị hiểu thành bản ColumnScope.
 */
@Composable
private fun OverlayVisibility(
    visible: Boolean,
    modifier: Modifier,
    enter: EnterTransition,
    exit: ExitTransition,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(visible = visible, modifier = modifier, enter = enter, exit = exit) { content() }
}

/** Vòng lấy nét tại điểm chạm: co từ 1,4 lần về kích thước thật, giữ một lúc rồi mờ đi. [key] đổi = chạy lại. */
@Composable
private fun FocusRing(center: Offset, key: Int) {
    val scale = remember { androidx.compose.animation.core.Animatable(1.4f) }
    val alpha = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(key) {
        scale.snapTo(1.4f)
        alpha.snapTo(1f)
        scale.animateTo(1f, tween(220))
        delay(700)
        alpha.animateTo(0f, tween(300))
    }
    val sizePx = with(LocalDensity.current) { FocusRingSize.toPx() }
    Canvas(
        Modifier
            .offset { IntOffset((center.x - sizePx / 2).roundToInt(), (center.y - sizePx / 2).roundToInt()) }
            .size(FocusRingSize)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value
            }
    ) {
        drawCircle(Contribute.Accent, radius = size.minDimension / 2 - 2.dp.toPx(), style = Stroke(2.dp.toPx()))
    }
}

private val FocusRingSize = 64.dp

@Composable
private fun StatusPill(text: String, recording: Boolean, modifier: Modifier = Modifier) {
    // Chữ đổi thì viên co giãn mượt theo độ dài; chấm đỏ "đang quay" mờ vào / ra
    Row(
        modifier = modifier
            .background(Contribute.Background, CircleShape)
            .animateContentSize(tween(200))
            .padding(horizontal = 20.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(visible = recording, enter = fadeIn(tween(150)) + expandHorizontally(tween(150)), exit = fadeOut(tween(150)) + shrinkHorizontally(tween(150))) {
            Box(
                Modifier
                    .padding(end = 8.dp)
                    .size(8.dp)
                    .background(Contribute.Danger, CircleShape)
            )
        }
        Text(text, style = ContributeText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}
