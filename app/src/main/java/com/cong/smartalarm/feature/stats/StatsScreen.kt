package com.cong.smartalarm.feature.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.theme.Sticker
import com.cong.smartalarm.feature.museum.MemoryMuseumScreen // 🔥 Import màn hình Bảo tàng ký ức

/** Màn hình Thống kê: chỉ số tỉnh táo, bảo tàng nụ cười, SRS và hiệu suất 7 ngày. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(onNavigateToMuseum: () -> Unit) {
    val viewModel: StatsViewModel = viewModel(factory = StatsViewModel.Factory)

    val score by viewModel.wakeUpScore.collectAsStateWithLifecycle()
    val weeklyStats by viewModel.weeklyAccuracy.collectAsStateWithLifecycle(initialValue = emptyList())
    val srsStats by viewModel.srsDistribution.collectAsStateWithLifecycle(initialValue = emptyList())
    val selectedStatus by viewModel.selectedStatus.collectAsStateWithLifecycle()
    val questions by viewModel.filteredQuestions.collectAsStateWithLifecycle()
    val userStats by viewModel.userStats.collectAsStateWithLifecycle()

    // 🔥 STATE ĐỂ CHUYỂN SANG MÀN HÌNH BẢO TÀNG KÝ ỨC
    var showMemoryMuseum by remember { mutableStateOf(false) }

    // Nếu người dùng click vào Bảo tàng ký ức -> Hiển thị MemoryMuseumScreen
    if (showMemoryMuseum) {
        MemoryMuseumScreen(
            onBackClick = { showMemoryMuseum = false }
        )
        return // Dừng vẽ StatsScreen để hiển thị đè màn hình Bảo tàng ký ức
    }

    if (selectedStatus != null) {
        ModalBottomSheet(
            onDismissRequest = { viewModel.selectSrsStatus(null) },
            containerColor = Sticker.Card,
            contentColor = Sticker.Cream
        ) {
            Column(modifier = Modifier.padding(16.dp).fillMaxHeight(0.6f)) {
                Text(
                    text = "Danh sách câu hỏi: $selectedStatus",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                LazyColumn {
                    items(questions, key = { it.questionId }) { question ->
                        ListItem(
                            headlineContent = { Text(question.prompt) },
                            supportingContent = { Text("ID: ${question.questionId}", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }

    // Cập nhật điểm tỉnh táo khi mở màn hình
    LaunchedEffect(Unit) {
        viewModel.calculateWakeUpPerformance()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // Đáy chừa chỗ cho thanh điều hướng nổi
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                "Thống kê",
                style = StickerDisplay,
                fontSize = 34.sp,
                lineHeight = 34.sp,
                modifier = Modifier.height(56.dp).wrapContentHeight(Alignment.CenterVertically)
            )
        }

        item {
            val stats = userStats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile("Chuỗi ngày", "${stats?.currentStreak ?: 0}", Sticker.Peach, tilt = -1.5f, modifier = Modifier.weight(1f))
                StatTile("Tổng điểm", "${stats?.totalPoints ?: 0}", Sticker.Yellow, tilt = 1.5f, modifier = Modifier.weight(1f))
            }
        }

        item {
            WakeScoreCard(
                score = score.toInt(),
                message = if (score > 80) "Rất kỷ luật!" else "Cần cố gắng dậy sớm hơn"
            )
        }

        item { MemoryMuseumCard(onClick = onNavigateToMuseum) }

        item {
            SectionTitle("Trạng thái trí nhớ (SRS)")
            SrsDistributionSection(srsStats) { status ->
                viewModel.selectSrsStatus(status)
            }
        }

        item {
            SectionTitle("Hiệu suất 7 ngày gần nhất")
            LearningPerformanceChart(weeklyStats)
        }
    }
}

/** Tiêu đề nhóm Baloo 24, cách thẻ trên 30dp. */
@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = StickerDisplay,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        modifier = Modifier.padding(top = 14.dp, bottom = 10.dp)
    )
}
