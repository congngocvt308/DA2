package com.cong.smartalarm.feature.quiz

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cong.smartalarm.core.designsystem.component.SoftSurface
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerBorder
import com.cong.smartalarm.core.designsystem.component.StickerButton
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.component.sticker
import com.cong.smartalarm.core.designsystem.theme.Sticker
import com.cong.smartalarm.core.designsystem.theme.rememberReducedMotion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val OptionKeys = listOf("A", "B", "C", "D", "E", "F")
/** Đường cong nảy của thiết kế: cubic-bezier(.3,1.5,.5,1). */
private val Pop = CubicBezierEasing(0.3f, 1.5f, 0.5f, 1f)

/**
 * Câu hỏi khi tắt báo thức (thiết kế "Alarm Redesign", màn Câu hỏi): chạm một đáp án là trả lời ngay.
 * Đúng: ô nảy + pháo giấy, mặt trời nhảy; sai: ô lắc, đáp án đúng nhấp nháy. Thẻ kết quả trượt lên
 * với nút sang câu; đủ số câu đúng thì tắt báo thức luôn.
 */
@Composable
fun QuizScreen(
    alarmId: Int = -1,
    onBack: () -> Unit,
    onQuizCompleted: () -> Unit,
    viewModel: QuizViewModel = viewModel(factory = QuizViewModel.Factory)
) {
    LaunchedEffect(alarmId) {
        viewModel.setAlarmId(alarmId)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Đủ số câu đúng (hoặc báo thức không có câu hỏi): tắt luôn, màn hoàn thành của chuông lo phần chúc mừng
    LaunchedEffect(uiState.isFinished) {
        if (uiState.isFinished) onQuizCompleted()
    }
    BackHandler(onBack = onBack)

    if (uiState.isLoading) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = Sticker.Yellow)
                Spacer(modifier = Modifier.height(16.dp))
                Text("Đang chọn câu hỏi phù hợp...", style = StickerBody)
            }
        }
        return
    }

    val reducedMotion = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    // Trượt cả cụm câu hỏi: ra trái khi sang câu, vào từ phải khi câu mới hiện
    val slideX = remember { Animatable(0f) }
    val slideAlpha = remember { Animatable(1f) }
    val knobPop = remember { Animatable(1f) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var burstAt by remember { mutableStateOf<Offset?>(null) }
    var burstKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(uiState.attempts, uiState.lastAnswerCorrect) {
        if (uiState.lastAnswerCorrect == true && !reducedMotion) {
            knobPop.snapTo(0f)
            knobPop.animateTo(1f, tween(560, easing = Pop))
        }
    }

    fun goNext() {
        if (reducedMotion) {
            viewModel.nextQuestion()
            return
        }
        scope.launch {
            val px = with(density) { 60.dp.toPx() }
            coroutineScope {
                launch { slideX.animateTo(-px, tween(200)) }
                launch { slideAlpha.animateTo(0f, tween(200)) }
            }
            viewModel.nextQuestion()
            slideX.snapTo(px)
            coroutineScope {
                launch { slideX.animateTo(0f, tween(420, easing = CubicBezierEasing(0.2f, 1.2f, 0.4f, 1f))) }
                launch { slideAlpha.animateTo(1f, tween(420)) }
            }
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { rootOrigin = it.boundsInRoot().topLeft }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp)
        ) {
            QuizProgress(
                score = uiState.correctlyAnsweredCount,
                target = uiState.targetCorrectAnswers,
                knobPop = { knobPop.value }
            )

            if (uiState.isFinished) return@Column

            val question = uiState.questionPool.getOrNull(uiState.poolIndex) ?: return@Column
            TimerLine(uiState.timerProgress, uiState.isTimeOut)

            Column(
                Modifier
                    .weight(1f)
                    .graphicsLayer {
                        translationX = slideX.value
                        alpha = slideAlpha.value
                    }
            ) {
                QuestionCard(
                    text = question.questionText,
                    mood = when (uiState.lastAnswerCorrect) {
                        true -> Mood.Happy
                        false -> Mood.Sad
                        null -> Mood.Neutral
                    },
                    answerKey = uiState.attempts,
                    reducedMotion = reducedMotion,
                    modifier = Modifier.padding(top = 18.dp)
                )

                Column(
                    modifier = Modifier.padding(top = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    question.answers.forEachIndexed { i, answer ->
                        QuizOption(
                            answer = answer,
                            key = OptionKeys.getOrElse(i) { "${i + 1}" },
                            uiState = uiState,
                            reducedMotion = reducedMotion,
                            onPick = { viewModel.onOptionSelected(answer.id) },
                            onCorrectBounds = { bounds ->
                                if (!reducedMotion) {
                                    burstAt = Offset(bounds.left + bounds.width * 0.85f, bounds.center.y) - rootOrigin
                                    burstKey++
                                }
                            }
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                if (!uiState.isAnswered) {
                    Text(
                        "Chạm vào một đáp án",
                        style = StickerBody,
                        color = Sticker.Muted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp)
                    )
                }
                val correct = uiState.lastAnswerCorrect == true
                AnimatedVisibility(
                    visible = uiState.isAnswered,
                    enter = if (reducedMotion) fadeIn() else slideInVertically(
                        spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)
                    ) { it * 14 / 10 } + fadeIn(tween(200))
                ) {
                    val reachedTarget = uiState.correctlyAnsweredCount >= uiState.targetCorrectAnswers
                    FeedbackCard(
                        correct = correct,
                        correctText = question.answers.firstOrNull { it.isCorrect }?.text.orEmpty(),
                        nextLabel = when {
                            !correct -> "Đổi câu"
                            reachedTarget -> "Hoàn thành"
                            else -> "Câu tiếp"
                        },
                        onNext = ::goNext
                    )
                }
            }
        }

        burstAt?.let { at -> key(burstKey) { ConfettiBurst(at) } }
    }
}

/** Điểm "x/y" + thanh vàng có mặt trời nhỏ chạy theo mép, vạch chia giữa các câu. */
@Composable
private fun QuizProgress(score: Int, target: Int, knobPop: () -> Float) {
    val fraction by animateFloatAsState(
        targetValue = if (target <= 0) 0f else (score.toFloat() / target).coerceIn(0f, 1f),
        animationSpec = tween(600, easing = CubicBezierEasing(0.3f, 1.3f, 0.5f, 1f)),
        label = "quizFill"
    )
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                "$score",
                style = StickerDisplay,
                fontSize = 24.sp,
                lineHeight = 24.sp,
                modifier = Modifier.alignByBaseline()
            )
            Text(
                "/$target",
                style = StickerDisplay,
                color = Sticker.Dim,
                fontSize = 16.sp,
                lineHeight = 16.sp,
                modifier = Modifier.alignByBaseline()
            )
        }
        BoxWithConstraints(
            Modifier
                .padding(top = 6.dp)
                .fillMaxWidth()
                .height(40.dp)
                .semantics { contentDescription = "Đã đúng $score trên $target câu" }
        ) {
            val knob = 40.dp
            val travel = maxWidth - knob
            Box(
                Modifier
                    .padding(top = 7.dp)
                    .fillMaxWidth()
                    .height(26.dp)
                    .clip(CircleShape)
                    .background(Sticker.Deep)
                    .drawBehind {
                        val w = knob.toPx() / 2 + travel.toPx() * fraction
                        drawRect(Sticker.Yellow, size = Size(w, size.height))
                    }
                    .border(StickerBorder, Sticker.Ink, CircleShape)
            )
            for (i in 1 until target) {
                Box(
                    Modifier
                        .offset(x = knob / 2 + travel * (i.toFloat() / target) - 1.5.dp, y = 13.dp)
                        .size(width = 3.dp, height = 14.dp)
                        .background(Sticker.Dim.copy(alpha = 0.55f), RoundedCornerShape(3.dp))
                )
            }
            SunFace(
                happy = true,
                modifier = Modifier
                    .offset(x = travel * fraction)
                    .size(knob)
                    .graphicsLayer {
                        val p = knobPop()
                        // 0 → 1: thu nhỏ xoay −30° → phóng 1.25 xoay 8° → về 1
                        val s = if (p < 0.5f) 0.4f + p / 0.5f * 0.85f else 1.25f - (p - 0.5f) / 0.5f * 0.25f
                        scaleX = s
                        scaleY = s
                        rotationZ = if (p < 0.5f) -30f + p / 0.5f * 38f else 8f - (p - 0.5f) / 0.5f * 8f
                    }
                    .sticker(CircleShape, Sticker.Yellow, shadow = 2.dp)
            )
        }
    }
}

/** Thời gian còn lại của câu: vạch mảnh dưới thanh điểm, đỏ khi gần hết; hết giờ thì báo một dòng. */
@Composable
private fun TimerLine(progress: Float, timeOut: Boolean) {
    Box(
        Modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .height(4.dp)
            .clip(CircleShape)
            .background(Sticker.Track)
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .background(if (progress < 0.3f) Sticker.Coral else Sticker.Lilac)
        )
    }
    if (timeOut) {
        Text(
            "Hết giờ! Làm lại từ đầu.",
            style = StickerBody,
            color = Sticker.Coral,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

private enum class Mood { Neutral, Happy, Sad }

/** Thẻ câu hỏi màu kem nghiêng −1°, mặt trời nhỏ ngồi góc dưới phải đổi nét mặt theo kết quả. */
@Composable
private fun QuestionCard(
    text: String,
    mood: Mood,
    answerKey: Int,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val jump = remember { Animatable(0f) }
    val wobble = remember { Animatable(0f) }
    LaunchedEffect(answerKey) {
        if (reducedMotion || mood == Mood.Neutral) return@LaunchedEffect
        if (mood == Mood.Happy) {
            jump.animateTo(1f, tween(260, easing = Pop))
            jump.animateTo(0f, tween(260, easing = Pop))
        } else {
            wobble.animateTo(0f, keyframes {
                durationMillis = 500
                -10f at 100
                8f at 225
                -5f at 375
            })
        }
    }
    Box(modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { rotationZ = -1f }
                .sticker(RoundedCornerShape(30.dp), Sticker.Cream)
                .padding(start = 20.dp, end = 44.dp, top = 22.dp, bottom = 30.dp)
        ) {
            val long = text.length > 60
            Text(
                text = text,
                style = StickerDisplay,
                color = Sticker.InkText,
                fontSize = if (long) 24.sp else 30.sp,
                lineHeight = if (long) 27.sp else 34.sp
            )
        }
        SunFace(
            happy = mood == Mood.Happy,
            sad = mood == Mood.Sad,
            cheeks = true,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 8.dp, y = 30.dp)
                .size(64.dp)
                .graphicsLayer {
                    translationY = -22.dp.toPx() * jump.value
                    rotationZ = -12f * jump.value + wobble.value
                }
                .sticker(CircleShape, Sticker.Yellow, shadow = 3.dp)
        )
    }
}

/**
 * Ô đáp án: chữ cái trong vòng tròn + nội dung Baloo + dấu ✓/✕ sau khi trả lời.
 * Ô đúng tô bạc hà, ô sai đã chọn tô san hô, các ô còn lại mờ đi.
 */
@Composable
private fun QuizOption(
    answer: AnswerData,
    key: String,
    uiState: QuizUiStateData,
    reducedMotion: Boolean,
    onPick: () -> Unit,
    onCorrectBounds: (Rect) -> Unit
) {
    val answered = uiState.isAnswered
    val picked = answered && uiState.selectedAnswerId == answer.id
    val isRight = answered && answer.isCorrect
    val isWrong = picked && !answer.isCorrect
    val faded = answered && !isRight && !isWrong

    val bg by animateColorAsState(
        when {
            isRight -> Sticker.Mint
            isWrong -> Sticker.Coral
            else -> Sticker.Card
        },
        tween(250),
        label = "optionBg"
    )
    val fg = if (isRight || isWrong) Sticker.InkText else Sticker.Cream
    val fade by animateFloatAsState(if (faded) 0.4f else 1f, tween(250), label = "optionAlpha")

    val scale = remember { Animatable(1f) }
    val tilt = remember { Animatable(0f) }
    val shake = remember { Animatable(0f) }
    var bounds by remember { mutableStateOf(Rect.Zero) }
    val currentBounds by rememberUpdatedState(bounds)

    LaunchedEffect(answered) {
        if (!answered || reducedMotion) return@LaunchedEffect
        when {
            picked && answer.isCorrect -> {
                onCorrectBounds(currentBounds)
                launch {
                    tilt.animateTo(-1.5f, tween(240, easing = Pop))
                    tilt.animateTo(0f, tween(240, easing = Pop))
                }
                scale.animateTo(1.06f, tween(240, easing = Pop))
                scale.animateTo(1f, tween(240, easing = Pop))
            }
            isWrong -> shake.animateTo(0f, keyframes {
                durationMillis = 440
                -10f at 60
                9f at 130
                -7f at 200
                5f at 280
                -2f at 360
            })
            isRight -> {
                // Câu sai: đáp án đúng nhấp nháy nhẹ sau khi ô sai lắc xong
                delay(320)
                scale.animateTo(1.04f, tween(210, easing = Pop))
                scale.animateTo(1f, tween(210, easing = Pop))
            }
        }
    }

    SoftSurface(
        onClick = onPick,
        enabled = !answered,
        role = Role.Button,
        shape = RoundedCornerShape(22.dp),
        tint = SolidColor(bg),
        elevation = if (faded) 0.dp else 10.dp,
        contentAlignment = Alignment.CenterStart,
        indication = null,
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .onGloballyPositioned { bounds = it.boundsInRoot() }
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                rotationZ = tilt.value
                translationX = shake.value.dp.toPx()
                alpha = fade
            }
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                Modifier.size(32.dp).background(Sticker.Deep, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    key,
                    style = StickerBody,
                    color = when {
                        isRight -> Sticker.Mint
                        isWrong -> Sticker.Coral
                        else -> Sticker.Muted
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            Text(
                answer.text,
                style = StickerDisplay,
                color = fg,
                fontSize = 20.sp,
                lineHeight = 22.sp,
                maxLines = 2,
                modifier = Modifier.weight(1f)
            )
            when {
                isRight -> Text("✓", style = StickerDisplay, color = fg, fontSize = 22.sp, modifier = Modifier.semantics { contentDescription = "Đáp án đúng" })
                isWrong -> Text("✕", style = StickerDisplay, color = fg, fontSize = 22.sp, modifier = Modifier.semantics { contentDescription = "Đáp án sai" })
            }
        }
    }
}

/** Thẻ kết quả trượt lên sau khi trả lời: bạc hà khi đúng, san hô khi sai, nút sang câu màu mực. */
@Composable
private fun FeedbackCard(correct: Boolean, correctText: String, nextLabel: String, onNext: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .sticker(RoundedCornerShape(26.dp), if (correct) Sticker.Mint else Sticker.Coral)
            .padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                if (correct) "Chính xác!" else "Chưa đúng rồi",
                style = StickerDisplay,
                color = Sticker.InkText,
                fontSize = 24.sp,
                lineHeight = 26.sp
            )
            Text(
                if (correct) "Não đã khởi động xong" else "Đáp án là $correctText · thử câu khác nhé",
                style = StickerBody,
                color = Sticker.InkText,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Box(
            Modifier
                .height(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Sticker.Deep)
                .clickable(role = Role.Button, onClick = onNext)
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(nextLabel, style = StickerBody, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
    }
}

/**
 * Mặt trời (vẽ theo khung 64 rồi co giãn): mắt cười cong + miệng mở khi [happy], mắt chấm + miệng mếu khi [sad],
 * mắt chấm + miệng thẳng khi trung tính. Nền và viền do modifier của nơi dùng vẽ.
 */
@Composable
private fun SunFace(
    modifier: Modifier,
    happy: Boolean = false,
    sad: Boolean = false,
    cheeks: Boolean = false
) {
    Canvas(modifier) {
        val k = size.width / 64f
        val ink = Sticker.InkText
        if (happy) {
            happyEye(ink, Offset(14.4f * k, 18f * k), 13f * k, 3f * k)
            happyEye(ink, Offset((64f - 14.4f - 13f) * k, 18f * k), 13f * k, 3f * k)
            drawArc(ink, 0f, 180f, useCenter = true, topLeft = Offset(23f * k, 23.4f * k), size = Size(18f * k, 20f * k))
        } else {
            drawRoundRect(ink, Offset(16f * k, 20f * k), Size(8f * k, 10f * k), CornerRadius(4f * k))
            drawRoundRect(ink, Offset((64f - 16f - 8f) * k, 20f * k), Size(8f * k, 10f * k), CornerRadius(4f * k))
            if (sad) {
                drawArc(
                    ink, 180f, 180f, useCenter = false,
                    topLeft = Offset(23.5f * k, 39.5f * k), size = Size(17f * k, 14f * k),
                    style = Stroke(3f * k, cap = StrokeCap.Round)
                )
            } else {
                drawRoundRect(ink, Offset(26f * k, 38f * k), Size(12f * k, 3f * k), CornerRadius(1.5f * k))
            }
        }
        if (cheeks) {
            drawRoundRect(Sticker.Peach, Offset(6f * k, 34f * k), Size(10f * k, 6f * k), CornerRadius(3f * k))
            drawRoundRect(Sticker.Peach, Offset((64f - 6f - 10f) * k, 34f * k), Size(10f * k, 6f * k), CornerRadius(3f * k))
        }
    }
}

/** Mắt cười: cung tròn úp. */
private fun DrawScope.happyEye(color: Color, topLeft: Offset, width: Float, stroke: Float) {
    drawArc(
        color, 180f, 180f, useCenter = false,
        topLeft = Offset(topLeft.x + stroke / 2, topLeft.y + stroke / 2),
        size = Size(width - stroke, width - stroke),
        style = Stroke(stroke, cap = StrokeCap.Round)
    )
}

private class Confetto(val angle: Float, val distance: Float, val size: Float, val square: Boolean, val color: Color, val spin: Float, val duration: Int)

private val ConfettiColors = listOf(Sticker.Yellow, Sticker.Peach, Sticker.Lilac, Sticker.Mint, Sticker.Cream)

/** Pháo giấy: 18 hạt tròn / vuông viền mực bắn ra từ [origin] rồi mờ dần (~0.8 giây). */
@Composable
private fun ConfettiBurst(origin: Offset) {
    val pieces = remember {
        List(18) { i ->
            Confetto(
                angle = Random.nextFloat() * 2f * PI.toFloat(),
                distance = 60f + Random.nextFloat() * 100f,
                size = 7f + Random.nextFloat() * 7f,
                square = i % 3 == 0,
                color = ConfettiColors[i % ConfettiColors.size],
                spin = Random.nextFloat() * 360f,
                duration = 700 + Random.nextInt(350)
            )
        }
    }
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1050f, tween(1050)) }
    Canvas(Modifier.fillMaxSize()) {
        pieces.forEach { c ->
            val p = (t.value / c.duration).coerceIn(0f, 1f)
            if (p >= 1f) return@forEach
            // cubic-bezier(.1,.8,.3,1): bay nhanh rồi chậm dần
            val e = 1f - (1f - p) * (1f - p) * (1f - p)
            val d = c.distance.dp.toPx() * e
            val center = origin + Offset(cos(c.angle) * d, sin(c.angle) * d)
            val s = c.size.dp.toPx() * (0.3f + 0.7f * e)
            val a = 1f - p
            rotate(c.spin * e, pivot = center) {
                val tl = center - Offset(s / 2, s / 2)
                val border = 2.dp.toPx()
                if (c.square) {
                    drawRoundRect(c.color.copy(alpha = a), tl, Size(s, s), CornerRadius(3.dp.toPx()))
                    drawRoundRect(Sticker.Ink.copy(alpha = a), tl, Size(s, s), CornerRadius(3.dp.toPx()), style = Stroke(border))
                } else {
                    drawCircle(c.color.copy(alpha = a), s / 2, center)
                    drawCircle(Sticker.Ink.copy(alpha = a), s / 2, center, style = Stroke(border))
                }
            }
        }
    }
}
