package com.cong.smartalarm.feature.topic

import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import com.cong.smartalarm.core.designsystem.component.SoftSurface

import com.cong.smartalarm.core.designsystem.component.SoftSurfaceButton
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerBorder
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.component.StickerIconButton
import com.cong.smartalarm.core.designsystem.component.StickerFabItem
import com.cong.smartalarm.core.designsystem.component.StickerFabMenu
import com.cong.smartalarm.core.designsystem.theme.Sticker
import com.cong.smartalarm.navigation.BottomNavReserved
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cong.smartalarm.feature.topic.model.AiMatrixConfig
import kotlinx.coroutines.launch

import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.ui.viewinterop.AndroidView

@Composable
fun TopicScreen(
    viewModel: TopicViewModel = viewModel(factory = TopicViewModel.Factory),
    onNavigateToDetail: (Int) -> Unit
) {
    var isSearching by remember { mutableStateOf(false) }
    var isFabMenuOpen by remember { mutableStateOf(false) }
    var showAddTopicDialog by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val matrixConfig by viewModel.matrixConfig.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    val topicList by viewModel.filteredTopics.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedDocuments by viewModel.selectedDocuments.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    BackHandler(enabled = isSearching || isFabMenuOpen) {
        if (isFabMenuOpen) isFabMenuOpen = false
        else if (isSearching) {
            isSearching = false
            viewModel.searchQuery.value = ""
            focusManager.clearFocus()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopicHeader(
                isSearching = isSearching,
                searchQuery = searchQuery,
                onSearchToggle = {
                    isSearching = !isSearching
                    if (!isSearching) {
                        viewModel.onSearchQueryChange("")
                        focusManager.clearFocus()
                    }
                },
                onQueryChange = { viewModel.onSearchQueryChange(it) }
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 18.dp, bottom = 180.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (topicList.isEmpty()) {
                    item {
                        Text(
                            text = "Không tìm thấy chủ đề nào phù hợp.",
                            color = Sticker.Muted,
                            modifier = Modifier.fillMaxWidth().padding(top = 64.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                itemsIndexed(items = topicList, key = { _, topic -> topic.id }) { _, topic ->
                    TopicCard(topic = topic, onClick = { onNavigateToDetail(topic.id) })
                }
            }
        }

        AnimatedVisibility(
            visible = !isSearching,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut()
        ) {
            StickerFabMenu(
                isOpen = isFabMenuOpen,
                onToggle = { isFabMenuOpen = !isFabMenuOpen },
                items = listOf(
                    StickerFabItem("Chủ đề có sẵn", Sticker.Yellow, -3f) { isFabMenuOpen = false },
                    StickerFabItem("Thêm chủ đề mới", Sticker.Peach, 2f) {
                        isFabMenuOpen = false
                        showAddTopicDialog = true
                    },
                    StickerFabItem("Tạo bằng AI", Sticker.Mint, -2f) {
                        isFabMenuOpen = false
                        showAiDialog = true
                    }
                ),
                // Ngay trên thanh điều hướng (68dp, cách đáy 18dp)
                contentPadding = PaddingValues(end = 22.dp, bottom = BottomNavReserved + 18.dp),
                modifier = Modifier.navigationBarsPadding()
            )
        }

        if (showAddTopicDialog) {
            QuickTopicDialog(
                initialName = "",
                onDismissRequest = { showAddTopicDialog = false },
                onSave = { topicName ->
                    viewModel.addNewTopic(topicName)
                    showAddTopicDialog = false
                }
            )
        }

        if (showAiDialog) {
            AiCreateQuestionBottomSheet(
                isLoading = isLoading,
                matrixConfig = matrixConfig,
                selectedDocuments = selectedDocuments, // Đẩy danh sách hàng chờ xuống Sheet
                onDismiss = {
                    showAiDialog = false
                    viewModel.clearState()
                },
                onAddDocument = { uri, name, isPdf ->
                    viewModel.addDocumentToQueue(uri, name, isPdf)
                },
                onRemoveDocument = { id ->
                    viewModel.removeDocumentFromQueue(id)
                },
                onUpdatePageConfig = { id, config ->
                    viewModel.updateDocumentPageConfig(id, config)
                },
                onProcessAndCompress = {
                    viewModel.processAndCompressQueue() // Gọi chạy tiến trình nén hàng loạt kiểm thử
                },
                onTopicNameChange = { newName -> viewModel.updateTopicName(newName) },
                onPresetSelect = { isTryHard -> viewModel.applyPreset(isTryHard) },
                onMatrixSliderChange = { ez, mid, hard -> viewModel.updateMatrixSliders(ez, mid, hard) },
                onStartGenerationSuccess = {
                    viewModel.finalizeAndGenerateQuestions(
                        onSuccess = { actualTopicId, extractedText, easy, mid, hard ->
                            showAiDialog = false
                            TopicStreamBuffer.pendingRequest = TopicStreamBuffer.StreamRequest(
                                actualTopicId, extractedText, easy, mid, hard
                            )
                            onNavigateToDetail(actualTopicId)
                            // topicDetailViewModel.startQuestionsStreaming(extractedText, easy, mid, hard)
                        }
                    )
                }
            )
        }
    }
}

/** Tiêu đề "Chủ đề" Baloo + nút kính lúp vuông; bấm kính lúp mở ô tìm sticker bên dưới. */
@Composable
private fun TopicHeader(
    isSearching: Boolean,
    searchQuery: String,
    onSearchToggle: () -> Unit,
    onQueryChange: (String) -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(isSearching) {
        if (isSearching) focusRequester.requestFocus()
    }
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Chủ đề", style = StickerDisplay, fontSize = 34.sp, lineHeight = 34.sp)
            StickerIconButton(onClick = onSearchToggle) {
                Icon(
                    imageVector = if (isSearching) Icons.Filled.Close else Icons.Filled.Search,
                    contentDescription = if (isSearching) "Đóng tìm kiếm" else "Tìm chủ đề",
                    tint = Sticker.Cream
                )
            }
        }
        AnimatedVisibility(visible = isSearching) {
            BasicTextField(
                value = searchQuery,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = StickerBody.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                cursorBrush = SolidColor(Sticker.Yellow),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                modifier = Modifier
                    .padding(top = 14.dp)
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(Sticker.Card, RoundedCornerShape(18.dp))
                    .border(StickerBorder, Sticker.Ink, RoundedCornerShape(18.dp))
                    .focusRequester(focusRequester),
                decorationBox = { field ->
                    Box(Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text("Tìm chủ đề", style = StickerBody, color = Sticker.Dim, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        }
                        field()
                    }
                }
            )
        }
    }
}
