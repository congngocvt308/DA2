package com.cong.smartalarm.feature.topic

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cong.smartalarm.core.designsystem.component.CalmAlertDialog
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerBorder
import com.cong.smartalarm.core.designsystem.component.StickerButton
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.component.StickerIconButton
import com.cong.smartalarm.core.designsystem.component.sticker
import com.cong.smartalarm.core.designsystem.theme.Sticker

@Composable
fun TopicDetailScreen(
    viewModel: TopicDetailViewModel = viewModel(factory = TopicDetailViewModel.Factory),
    onBackClick: () -> Unit,
) {
    val allQuestions by viewModel.questions.collectAsStateWithLifecycle()
    val currentTopicName by viewModel.topicName.collectAsStateWithLifecycle()
    val filteredQuestionsList by viewModel.filteredQuestions.collectAsStateWithLifecycle()
    val currentSearchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }
    var isSearching by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showEditTopicDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    val isStreaming by viewModel.isStreamingActive.collectAsStateWithLifecycle()
    val notificationMessage by viewModel.streamNotificationMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(notificationMessage) {
        notificationMessage?.let { msg ->
            // Đóng ngay Snackbar cũ (có thể đang Indefinite) trước khi hiện thông báo mới
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = msg,
                // AI còn đang đổ chữ thì giữ nguyên, xong / lỗi thì tự ẩn
                duration = if (isStreaming) SnackbarDuration.Indefinite else SnackbarDuration.Short
            )
            viewModel.clearStreamNotification()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 130.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                DetailHeader(
                    isSearching = isSearching,
                    searchQuery = currentSearchQuery,
                    onBack = onBackClick,
                    onSearchToggle = {
                        isSearching = !isSearching
                        if (!isSearching) viewModel.searchQuery.value = ""
                    },
                    onQueryChange = { viewModel.searchQuery.value = it },
                    onMenu = { showMenu = true }
                )
            }
            item(key = "title") {
                TopicTitle(currentTopicName, allQuestions.size, Modifier.padding(top = 4.dp, bottom = 10.dp))
            }
            if (filteredQuestionsList.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = if (currentSearchQuery.isNotBlank()) "Không tìm thấy câu hỏi nào phù hợp với '$currentSearchQuery'."
                        else "Chủ đề này chưa có câu hỏi nào.",
                        style = StickerBody,
                        color = Sticker.Muted,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 48.dp)
                    )
                }
            }
            items(filteredQuestionsList, key = { it.id }) { question ->
                QuestionCard(
                    question = question,
                    onDelete = { viewModel.deleteQuestion(question.id) },
                    onClick = {
                        viewModel.startEditing(question)
                        showAddDialog = true
                    }
                )
            }
        }

        if (isStreaming) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().statusBarsPadding(),
                color = Sticker.Yellow,
                trackColor = Sticker.Track
            )
        }

        AnimatedVisibility(
            visible = !isSearching,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            // Nền mờ dần lên để danh sách cuộn bên dưới không đè chữ trên nút
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(0f to Sticker.SkyBottom.copy(alpha = 0f), 0.45f to Sticker.SkyBottom))
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 30.dp, bottom = 22.dp)
            ) {
                StickerButton(
                    text = "Thêm câu hỏi",
                    onClick = {
                        viewModel.resetDraft()
                        showAddDialog = true
                    }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 100.dp)
        )

        if (showMenu) {
            TopicMenu(
                onDismiss = { showMenu = false },
                onEdit = {
                    showMenu = false
                    showEditTopicDialog = true
                },
                onDelete = {
                    showMenu = false
                    showDeleteConfirmDialog = true
                }
            )
        }

        if (showEditTopicDialog) {
            QuickTopicDialog(
                initialName = currentTopicName,
                onDismissRequest = { showEditTopicDialog = false },
                onSave = { newName ->
                    viewModel.renameTopic(newName)
                    showEditTopicDialog = false
                }
            )
        }

        if (showDeleteConfirmDialog) {
            CalmAlertDialog(
                onDismissRequest = { showDeleteConfirmDialog = false },
                title = { Text("Xóa chủ đề?") },
                text = { Text("Bạn có chắc muốn xóa chủ đề '$currentTopicName' và tất cả câu hỏi bên trong không?") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.deleteCurrentTopic(onDeleted = onBackClick)
                            showDeleteConfirmDialog = false
                        }
                    ) {
                        Text("Xóa", color = Sticker.Coral, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirmDialog = false }) {
                        Text("Hủy", color = Sticker.Yellow)
                    }
                }
            )
        }

        if (showAddDialog) {
            AddQuestionDialog(
                viewModel = viewModel,
                onDismiss = { showAddDialog = false },
                onSaveSuccess = { showAddDialog = false }
            )
        }
    }
}

/** Hàng nút trên cùng: ← bên trái, tìm kiếm + ⋮ bên phải; ô tìm hiện ra bên dưới khi bật. */
@Composable
private fun DetailHeader(
    isSearching: Boolean,
    searchQuery: String,
    onBack: () -> Unit,
    onSearchToggle: () -> Unit,
    onQueryChange: (String) -> Unit,
    onMenu: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(isSearching) {
        if (isSearching) focusRequester.requestFocus()
    }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StickerIconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = "Quay lại" }) {
                Text("←", style = StickerBody, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.weight(1f))
            StickerIconButton(onClick = onSearchToggle) {
                Icon(
                    imageVector = if (isSearching) Icons.Filled.Close else Icons.Filled.Search,
                    contentDescription = if (isSearching) "Đóng tìm kiếm" else "Tìm câu hỏi",
                    tint = Sticker.Cream
                )
            }
            StickerIconButton(onClick = onMenu, modifier = Modifier.semantics { contentDescription = "Tùy chọn chủ đề" }) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(3) { Box(Modifier.size(4.dp).background(Sticker.Cream, CircleShape)) }
                }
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
                            Text("Tìm câu hỏi", style = StickerBody, color = Sticker.Dim, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        }
                        field()
                    }
                }
            )
        }
    }
}

/** Ô chữ cái tím nghiêng + tên chủ đề Baloo lớn + viên "Tất cả: n". */
@Composable
private fun TopicTitle(name: String, count: Int, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(
            Modifier
                .rotate(-6f)
                .size(66.dp)
                .sticker(RoundedCornerShape(20.dp), Sticker.Lilac, shadow = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                name.firstOrNull()?.uppercase() ?: "?",
                style = StickerDisplay,
                color = Sticker.InkText,
                fontSize = 36.sp,
                lineHeight = 36.sp
            )
        }
        Column(Modifier.weight(1f)) {
            Text(name, style = StickerDisplay, fontSize = 40.sp, lineHeight = 42.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                "Tất cả: $count",
                style = StickerBody,
                color = Sticker.Muted,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .padding(top = 6.dp)
                    .background(Sticker.Deep, CircleShape)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }
}

/** Menu ⋮ của chủ đề: thẻ sticker góc phải trên, lớp tối phủ cả màn. */
@Composable
private fun TopicMenu(onDismiss: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Popup(
        popupPositionProvider = FullScreenPosition,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Sticker.Scrim)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
        ) {
            Column(
                Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 72.dp, end = 20.dp)
                    .width(240.dp)
                    .sticker(RoundedCornerShape(24.dp), Sticker.Card)
                    // Chặn chạm xuyên xuống lớp tối
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(8.dp)
            ) {
                Text(
                    "CHỦ ĐỀ",
                    style = StickerBody,
                    color = Sticker.Muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 6.dp)
                )
                MenuRow("Chỉnh sửa", Sticker.Cream, FontWeight.SemiBold, onEdit)
                Box(
                    Modifier
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Sticker.Ink.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
                )
                MenuRow("Xóa chủ đề", Sticker.Coral, FontWeight.Bold, onDelete)
            }
        }
    }
}

@Composable
private fun MenuRow(text: String, color: Color, weight: FontWeight, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(text, style = StickerBody, color = color, fontSize = 15.sp, fontWeight = weight)
    }
}

/** Đặt popup ở góc trên trái cửa sổ để lớp tối phủ hết màn. */
private object FullScreenPosition : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset = IntOffset.Zero
}
