package com.cong.smartalarm.feature.museum

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.component.StickerBackButton
import com.cong.smartalarm.core.designsystem.component.StickerIconButton
import com.cong.smartalarm.core.designsystem.component.sticker
import com.cong.smartalarm.core.designsystem.theme.Calm
import com.cong.smartalarm.core.designsystem.theme.Sticker
import com.cong.smartalarm.core.designsystem.theme.rememberReducedMotion
import com.cong.smartalarm.feature.museum.component.FeaturedPolaroidCard
import com.cong.smartalarm.feature.museum.component.SmallPolaroid
import kotlinx.coroutines.delay

/** Trời tím ngả hồng đào của Bảo tàng nụ cười. */
private val MuseumSky = Brush.verticalGradient(
    0f to Color(0xFF2B2360),
    0.45f to Color(0xFF5E3E72),
    0.8f to Color(0xFFC9727A),
    1f to Color(0xFFF2A285)
)

/** Góc nghiêng lần lượt của các polaroid nhỏ. */
private val PolaroidTilts = listOf(-3f, 2f, -1.5f, 2.5f, -2f, 1f)

@Composable
fun MemoryMuseumScreen(
    onBackClick: () -> Unit,
    viewModel: MemoryMuseumViewModel = viewModel(factory = MemoryMuseumViewModel.Factory)
) {
    MemoryMuseumContent(onBackClick, viewModel)
}

@Composable
private fun MemoryMuseumContent(
    onBackClick: () -> Unit,
    viewModel: MemoryMuseumViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val gridState = rememberLazyStaggeredGridState()

    var showGuidanceOverlay by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isLoading, uiState.pictures.isNotEmpty()) {
        if (!uiState.isLoading && uiState.pictures.isNotEmpty()) {
            showGuidanceOverlay = true
            delay(3000L)
            showGuidanceOverlay = false
        }
    }

    LaunchedEffect(gridState.isScrollInProgress) {
        if (gridState.isScrollInProgress) {
            showGuidanceOverlay = false
        }
    }

    val reducedMotion = rememberReducedMotion()

    Box(modifier = Modifier
        .fillMaxSize()
        .background(MuseumSky)
        // Chạm bất kỳ đâu trên màn hình là ẩn hướng dẫn ngay
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(pass = PointerEventPass.Initial)
                if (showGuidanceOverlay) {
                    showGuidanceOverlay = false
                }
            }
        }
    ) {
        if (uiState.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = Sticker.Yellow
            )
        } else {
            // Tải xong: lưới ảnh hiện dần thay cho vòng xoay
            val appear = remember { Animatable(0f) }
            LaunchedEffect(Unit) { appear.animateTo(1f, tween(220)) }
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(3),
                state = gridState,
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = appear.value },
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalItemSpacing = 14.dp,
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 40.dp)
            ) {
                item(key = "top", span = StaggeredGridItemSpan.FullLine) {
                    // Khung chính (Scaffold) đã chừa thanh trạng thái: hàng 56 như thanh tiêu đề màn Chủ đề
                    Column {
                        Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.CenterStart) {
                            StickerBackButton(onClick = onBackClick)
                        }
                        MuseumTitle(Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp, bottom = 8.dp))
                    }
                }

                if (uiState.pictures.isEmpty()) {
                    item(key = "empty", span = StaggeredGridItemSpan.FullLine) { EmptyMuseumCard() }
                }

                // Ảnh nổi bật (ảnh mới nhất)
                uiState.featuredPicture?.let { featuredPic ->
                    item(key = "featured", span = StaggeredGridItemSpan.FullLine) {
                        Box(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 16.dp), contentAlignment = Alignment.Center) {
                            Box(contentAlignment = Alignment.Center) {
                                FeaturedPolaroidCard(
                                    picture = featuredPic,
                                    onCardClick = {
                                        showGuidanceOverlay = false
                                        viewModel.onPictureClick(featuredPic)
                                    }
                                )

                                AnimatedVisibility(
                                    visible = showGuidanceOverlay,
                                    modifier = Modifier.matchParentSize(),
                                    enter = fadeIn(tween(300)) + scaleIn(tween(300), initialScale = 0.92f),
                                    exit = fadeOut(tween(400))
                                ) {
                                    TapGuideOverlay(reducedMotion = reducedMotion)
                                }
                            }
                        }
                    }
                }

                itemsIndexed(uiState.otherPictures, key = { _, it -> it.pictureId }, contentType = { _, _ -> "photo" }) { i, picture ->
                    SmallPolaroid(
                        picture = picture,
                        rotation = PolaroidTilts[i % PolaroidTilts.size],
                        onClick = { viewModel.onPictureClick(picture) }
                    )
                }
            }
        }

        uiState.selectedPictureForDetail?.let { selectedPic ->
            ImageDetailDialog(
                picture = selectedPic,
                onDismiss = { viewModel.onDismissDetailDialog() },
                onDeletePhoto = { viewModel.onDeletePicture(it) },
                onUpdateDescription = { pic, newText ->
                    viewModel.onUpdateDescription(pic, newText)
                }
            )
        }
    }
}

/** Nhãn tiêu đề sticker nghiêng: "Bảo tàng nụ cười", chấm đào và ô vuông bạc hà trang trí. */
@Composable
private fun MuseumTitle(modifier: Modifier = Modifier) {
    Box(modifier.rotate(-3f)) {
        Text(
            buildAnnotatedString {
                append("Bảo tàng ")
                withStyle(SpanStyle(color = Sticker.Yellow)) { append("nụ cười") }
            },
            style = StickerDisplay,
            fontSize = 32.sp,
            lineHeight = 35.sp,
            maxLines = 1,
            modifier = Modifier
                .sticker(RoundedCornerShape(20.dp), Sticker.Deep)
                .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 10.dp)
        )
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 10.dp, y = (-10).dp)
                .size(22.dp)
                .sticker(CircleShape, Sticker.Peach, shadow = 0.dp)
        )
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .offset(x = 18.dp, y = 8.dp)
                .rotate(20f)
                .size(14.dp)
                .sticker(RoundedCornerShape(4.dp), Sticker.Mint, shadow = 0.dp)
        )
    }
}

@Composable
private fun EmptyMuseumCard() {
    Column(
        modifier = Modifier
            .padding(top = 28.dp)
            .fillMaxWidth()
            .sticker(RoundedCornerShape(26.dp), Sticker.Card)
            .padding(vertical = 28.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Bảo tàng đang trống", style = StickerDisplay, fontSize = 24.sp, lineHeight = 28.sp, textAlign = TextAlign.Center)
        Text(
            text = "Chụp ảnh khi làm thử thách nụ cười để lưu lại khoảnh khắc thức dậy.",
            style = StickerBody,
            color = Sticker.Lavender,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

/**
 * Hướng dẫn "chạm vào ảnh" kiểu coach mark: gợn sóng lan ra từ điểm chạm, nút tay trắng nổi
 * nhấn nhẹ theo nhịp, và thẻ chú thích đen có mũi nhọn chỉ lên điểm chạm.
 * Giảm chuyển động: giữ một vòng gợn tĩnh, tay không nhấn.
 */
@Composable
private fun TapGuideOverlay(reducedMotion: Boolean) {
    val transition = rememberInfiniteTransition(label = "TapGuide")
    val cycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1800, easing = LinearEasing)),
        label = "TapCycle"
    )
    val t = if (reducedMotion) 0.45f else cycle
    // Nhấn trong 0..18% đầu nhịp rồi nhả, phần còn lại đứng yên cho dịu mắt
    val press = if (reducedMotion) 0f else when {
        t < 0.09f -> t / 0.09f
        t < 0.18f -> 1f - (t - 0.09f) / 0.09f
        else -> 0f
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .drawBehind {
                        val center = Offset(size.width / 2, size.height / 2)
                        val minR = 26.dp.toPx()
                        val maxR = size.minDimension / 2
                        // Hai vòng gợn lệch nửa nhịp
                        listOf(t, (t + 0.5f) % 1f).forEach { p ->
                            val r = minR + (maxR - minR) * p
                            val a = (1f - p) * 0.55f
                            drawCircle(Color.White.copy(alpha = a * 0.45f), r, center)
                            drawCircle(Color.White.copy(alpha = a), r, center, style = Stroke(2.dp.toPx()))
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Calm.Surface,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            scaleX = 1f - 0.1f * press
                            scaleY = 1f - 0.1f * press
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.TouchApp,
                            contentDescription = null,
                            tint = Calm.Primary,
                            modifier = Modifier
                                .size(30.dp)
                                .graphicsLayer { translationY = 2.dp.toPx() * press }
                        )
                    }
                }
            }

            // Mũi nhọn chỉ lên nút tay
            Canvas(Modifier.size(width = 16.dp, height = 8.dp)) {
                val path = Path().apply {
                    moveTo(size.width / 2, 0f)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(path, Calm.Primary)
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Calm.Primary,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Chạm để mở kỷ niệm",
                        color = Calm.OnPrimary,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = "Xem ảnh lớn & đặt tên cho nụ cười",
                        color = Calm.OnPrimary.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

