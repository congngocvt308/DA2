package com.cong.smartalarm.feature.alarmlist

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
import androidx.navigation.NavHostController
import com.cong.smartalarm.core.designsystem.component.SelectionMark
import com.cong.smartalarm.core.designsystem.component.SoftSurface
import com.cong.smartalarm.core.designsystem.component.animateSelectionColor
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.component.StickerFabItem
import com.cong.smartalarm.core.designsystem.component.StickerFabMenu
import com.cong.smartalarm.core.designsystem.component.StickerIconButton
import com.cong.smartalarm.core.designsystem.component.sticker
import com.cong.smartalarm.core.designsystem.theme.Sticker
import com.cong.smartalarm.core.media.RingtoneUtils
import com.cong.smartalarm.core.media.SoundPlayer
import com.cong.smartalarm.feature.alarmedit.AlarmSettingsViewModel
import com.cong.smartalarm.feature.alarmedit.SoundSelectionDialog
import com.cong.smartalarm.navigation.BottomNavReserved
import com.cong.smartalarm.navigation.Screen

@Composable
fun AlarmScreen(
    viewModel: AlarmViewModel = viewModel(factory = AlarmViewModel.Factory),
    settingsViewModel: AlarmSettingsViewModel = viewModel(factory = AlarmSettingsViewModel.Factory),
    onNavigateToSettings: (Int) -> Unit,
    navController: NavHostController
) {
    val context = LocalContext.current
    val settingsUiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
    val alarmList by viewModel.alarms.collectAsStateWithLifecycle()
    val currentSortType by viewModel.sortType.collectAsStateWithLifecycle()
    val nextAlarm by viewModel.nextAlarm.collectAsStateWithLifecycle()
    var isFabMenuOpen by remember { mutableStateOf(false) }
    var isMoreMenuOpen by remember { mutableStateOf(false) }
    var showQuickDialog by remember { mutableStateOf(false) }
    var showSoundDialog by remember { mutableStateOf(false) }
    val previewPlayer = remember { SoundPlayer(context) }
    DisposableEffect(Unit) {
        onDispose { previewPlayer.stop() }
    }
    BackHandler(enabled = isFabMenuOpen) { isFabMenuOpen = false }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 180.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                AlarmTopBar(onMenuClick = { isMoreMenuOpen = true })
            }
            item(key = "hero") {
                NextAlarmHero(nextAlarm, Modifier.padding(bottom = 6.dp))
            }
            items(items = alarmList, key = { it.id }) { alarm ->
                AlarmCard(
                    alarmData = alarm,
                    onToggle = { newState -> viewModel.toggleAlarm(alarm.id, newState) },
                    onCardClick = { onNavigateToSettings(alarm.id) },
                    onDelete = { viewModel.deleteAlarm(alarm.id) }
                )
            }
        }

        StickerFabMenu(
            isOpen = isFabMenuOpen,
            onToggle = { isFabMenuOpen = !isFabMenuOpen },
            items = listOf(
                StickerFabItem("Báo thức nhanh", Sticker.Yellow, -3f) {
                    isFabMenuOpen = false
                    showQuickDialog = true
                },
                StickerFabItem("Báo thức", Sticker.Peach, 2f) {
                    isFabMenuOpen = false
                    onNavigateToSettings(-1)
                }
            ),
            contentPadding = PaddingValues(end = 22.dp, bottom = BottomNavReserved + 18.dp),
            modifier = Modifier.navigationBarsPadding()
        )

        if (isMoreMenuOpen) {
            AlarmMoreMenu(
                currentSortType = currentSortType,
                onDismiss = { isMoreMenuOpen = false },
                onSort = {
                    viewModel.setSortType(it)
                    isMoreMenuOpen = false
                },
                onOpenContribution = {
                    isMoreMenuOpen = false
                    navController.navigate(Screen.CONTRIBUTION)
                },
                onDeleteInactive = {
                    viewModel.deleteInactiveAlarms()
                    isMoreMenuOpen = false
                }
            )
        }

        if (showQuickDialog) {
            QuickAlarmDialog(
                currentSoundTitle = RingtoneUtils.getRingtoneTitle(context, settingsUiState.ringtoneUri),
                volume = settingsUiState.volume,
                onVolumeChange = { newVol ->
                    settingsViewModel.updateVolume(newVol)
                    previewPlayer.playOrUpdateVolume(settingsUiState.ringtoneUri, newVol)
                },
                onSoundClick = { showSoundDialog = true },
                onDismissRequest = {
                    showQuickDialog = false
                    previewPlayer.stop()
                },
                onSave = { minutes ->
                    // Mượn SettingsViewModel: đặt giờ = bây giờ + minutes rồi lưu như báo thức thường
                    settingsViewModel.setupQuickAlarm(minutes)
                    settingsViewModel.saveAlarm()
                    showQuickDialog = false
                    previewPlayer.stop()
                }
            )
        }

        if (showSoundDialog) {
            SoundSelectionDialog(
                currentUri = settingsUiState.ringtoneUri,
                currentVolume = settingsUiState.volume,
                onDismiss = { showSoundDialog = false },
                onConfirm = { newUri ->
                    settingsViewModel.updateRingtone(newUri)
                    showSoundDialog = false
                }
            )
        }
    }
}

@Composable
private fun AlarmTopBar(onMenuClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Báo thức", style = StickerDisplay, fontSize = 34.sp, lineHeight = 34.sp)
        StickerIconButton(
            onClick = onMenuClick,
            modifier = Modifier.semantics { contentDescription = "Tùy chọn" }
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) { Box(Modifier.size(4.dp).background(Sticker.Cream, CircleShape)) }
            }
        }
    }
}

/** Menu ⋮: thẻ sticker góc phải trên, lớp tối phủ cả màn (kể cả thanh điều hướng). */
@Composable
private fun AlarmMoreMenu(
    currentSortType: SortType,
    onDismiss: () -> Unit,
    onSort: (SortType) -> Unit,
    onOpenContribution: () -> Unit,
    onDeleteInactive: () -> Unit
) {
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
                    .width(284.dp)
                    .sticker(RoundedCornerShape(24.dp), Sticker.Card)
                    // Chặn chạm xuyên xuống lớp tối
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(8.dp)
            ) {
                Text(
                    "SẮP XẾP",
                    style = StickerBody,
                    color = Sticker.Muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 6.dp)
                )
                listOf(SortType.DEFAULT to "Mặc định", SortType.ACTIVE_FIRST to "Đang hoạt động trước").forEach { (type, label) ->
                    val selected = currentSortType == type
                    val rowBg by animateSelectionColor(selected, Sticker.Yellow, Sticker.Card)
                    val color by animateSelectionColor(selected, Sticker.InkText, Sticker.Cream)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(rowBg)
                            .selectable(selected = selected, role = Role.RadioButton) { onSort(type) }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = StickerBody, color = color, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        SelectionMark(selected) { Text("✓", style = StickerBody, color = color, fontWeight = FontWeight.ExtraBold) }
                    }
                }
                Box(
                    Modifier
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Sticker.Ink.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
                )
                MenuRow("Đóng góp dữ liệu", Sticker.Cream, FontWeight.SemiBold, onOpenContribution)
                MenuRow("Xóa báo thức không hoạt động", Sticker.Coral, FontWeight.Bold, onDeleteInactive)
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
