package com.cong.smartalarm.feature.contribution

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.work.WorkInfo
import com.cong.smartalarm.core.designsystem.component.CalmAlertDialog
import com.cong.smartalarm.core.designsystem.component.CalmSwitch
import com.cong.smartalarm.core.designsystem.component.StickerSwitchColors
import com.cong.smartalarm.core.designsystem.theme.Contribute
import com.cong.smartalarm.core.di.appContainer
import com.cong.smartalarm.data.repository.ContributionRepository
import com.cong.smartalarm.data.upload.ContributionUploadWorker
import com.cong.smartalarm.data.upload.UploadNotifications
import com.cong.smartalarm.domain.ClipKind
import com.cong.smartalarm.domain.ClipsPerCell
import com.cong.smartalarm.domain.LightLevel
import kotlinx.coroutines.launch

/** Tổng số clip cần có: 3 nhóm × 3 mức sáng × [ClipsPerCell]. */
private val TotalClips = ClipKind.entries.size * LightLevel.entries.size * ClipsPerCell

/**
 * Đóng góp dữ liệu (thiết kế "Dong gop du lieu v3"): màn đồng ý lần đầu, sau đó là danh sách theo mức sáng
 * (mức của phòng lúc này mở rộng), nút gửi và màn cảm ơn.
 */
@Composable
fun ContributionScreen(
    onBack: () -> Unit,
    onCapture: (ClipKind, LightLevel) -> Unit,
    onHome: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember { context.appContainer.contributionRepository }
    val participantId by repository.participantId.collectAsStateWithLifecycle()
    val acceptedVersion by repository.acceptedConsentVersion.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        // Clip bị bỏ dở (tắt app giữa chừng) không còn trong bảng: dọn file của chúng
        repository.cleanOrphans()
        repository.resetLegacySentFlags()
    }

    val consented = participantId != null && acceptedVersion == ContributionRepository.CONSENT_VERSION
    // Bấm "Đồng ý" (hoặc rút lại đồng ý): màn đồng ý và danh sách mờ chéo sang nhau
    Crossfade(
        targetState = consented,
        animationSpec = tween(300),
        modifier = Modifier.fillMaxSize().background(Contribute.Background),
        label = "consent"
    ) { showChecklist ->
    Column(Modifier.fillMaxSize()) {
        if (showChecklist) {
            ChecklistContent(repository, onBack, onCapture, onHome)
            return@Column
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 26.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = Contribute.Text)
            }
            Text(
                "Đóng góp dữ liệu",
                style = ContributeText,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.01).em
            )
        }

        ConsentContent(changed = participantId != null, onAgree = repository::giveConsent, onDecline = onBack)
    }
    }
}

/**
 * Màn đồng ý dạng chiếu chỉ ([ConsentEdict]). [changed] = người dùng đã đồng ý bản cũ, nay nội dung đổi
 * nên phải đọc lại.
 */
@Composable
private fun ConsentContent(changed: Boolean, onAgree: () -> Unit, onDecline: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 8.dp)
        ) {
            Text(
                "Đại ca cho em mượn cái mặt vài giây",
                style = ContributeText,
                fontSize = 25.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.02).em
            )
            Text(
                "Để báo thức biết ai thật, ai ảnh dỏm.",
                style = ContributeText,
                color = Contribute.TabText,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
            if (changed) {
                Text(
                    "Nội dung đã thay đổi, đại ca đọc lại giúp em nhé.",
                    style = ContributeText,
                    color = Contribute.Warn,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            ConsentEdict(Modifier.padding(top = 10.dp))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Contribute.Hairline))
        Column(
            Modifier
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            PrimaryButton("Duyệt, quay thôi", onAgree, height = 54.dp, weight = FontWeight.ExtraBold)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(role = Role.Button, onClick = onDecline),
                contentAlignment = Alignment.Center
            ) {
                Text("Để đại ca nghĩ đã", style = ContributeText, color = Contribute.TabText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Nút chính vàng, bo tròn hẳn. */
@Composable
internal fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 56.dp,
    weight: FontWeight = FontWeight.Bold
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(Contribute.Accent)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = ContributeText, color = Contribute.OnAccent, fontSize = 16.sp, fontWeight = weight)
    }
}

/** Tên ngắn của nhóm trong ô 3 cột (thiết kế v3). */
private val ClipKind.shortTitle: String
    get() = if (this == ClipKind.Screen) "Điện thoại" else title

/** Đo lại "phòng bạn lúc này" mỗi 10 giây: lấy đúng số đo tại mốc đó. */
private const val RoomRefreshMillis = 10_000L

/** Độ sáng phòng lúc này. [out] = tối hơn 1 lux (vẫn xếp vào "Rất tối" nhưng chưa thu được). */
private class RoomReading(val level: LightLevel, val out: Boolean, val measuring: Boolean, val refresh: () -> Unit)

/**
 * Mức sáng của phòng lúc này. Có cảm biến: số đo đầu tiên, rồi cứ 10 giây lấy số đo tại mốc đó;
 * bấm "Đo lại" thì đo ngay (chờ 0,8 giây cho cảm biến kịp báo). Không có cảm biến: đoán theo giờ.
 */
@Composable
private fun rememberRoomReading(hasSensor: Boolean): RoomReading {
    val lux = rememberLux(windowMillis = 0)
    var level by remember { mutableStateOf(levelForHour()) }
    var out by remember { mutableStateOf(false) }
    var measuring by remember { mutableStateOf(false) }
    // Đổi khoá -> vòng đo khởi động lại: đo ngay rồi đếm lại 10 giây
    var round by remember { mutableIntStateOf(0) }
    fun apply(value: Float) {
        out = value < 1f
        level = LightLevel.forLux(value) ?: LightLevel.L3
    }
    if (hasSensor) {
        LaunchedEffect(round) {
            if (round > 0) {
                measuring = true
                delay(800)
                lux.value?.let(::apply)
                measuring = false
            } else {
                apply(snapshotFlow { lux.value }.filterNotNull().first())
            }
            while (true) {
                delay(RoomRefreshMillis)
                lux.value?.let(::apply)
            }
        }
    }
    return RoomReading(level, out && hasSensor, measuring, refresh = { if (hasSensor && !measuring) round++ })
}

private fun levelForHour(): LightLevel = when (java.time.LocalTime.now().hour) {
    in 6..16 -> LightLevel.L1
    in 17..21 -> LightLevel.L2
    else -> LightLevel.L3
}

@Composable
private fun ChecklistContent(
    repository: ContributionRepository,
    onBack: () -> Unit,
    onCapture: (ClipKind, LightLevel) -> Unit,
    onHome: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val clips by repository.clips.collectAsStateWithLifecycle(initialValue = emptyList())
    var confirm by remember { mutableStateOf<Confirm?>(null) }
    // Số clip vừa gửi; khác null thì đang ở màn cảm ơn
    var sentCount by rememberSaveable { mutableStateOf<Int?>(null) }
    val reading = rememberRoomReading(repository.hasLightSensor)
    val room = reading.level

    val counts = remember(clips) { clips.groupingBy { it.kind to it.lightLevel }.eachCount() }
    fun countOf(kind: ClipKind, level: LightLevel) = (counts[kind.id to level.id] ?: 0).coerceAtMost(ClipsPerCell)
    val remaining = ClipKind.entries.sumOf { k -> LightLevel.entries.count { countOf(k, it) < ClipsPerCell } }
    val collected = ClipKind.entries.sumOf { k -> LightLevel.entries.sumOf { countOf(k, it) } }
    val unsent = clips.count { !it.uploaded }
    val unsentBytes = clips.filter { !it.uploaded }.sumOf { it.sizeBytes }

    // Việc gửi / huỷ chạy nền: lấy việc đang chạy, nếu không có thì việc đang chờ
    val work by repository.syncWork.collectAsStateWithLifecycle(initialValue = emptyList())
    val allowMobile by repository.allowMobileData.collectAsStateWithLifecycle()
    val active = work.firstOrNull { it.state == WorkInfo.State.RUNNING } ?: work.firstOrNull { !it.state.isFinished }
    val activeUpload = active?.takeIf { ContributionRepository.TAG_UPLOAD in it.tags }
    // Việc gửi người dùng đang xem: xong thì mở màn cảm ơn, lỗi thì báo dưới nút
    var watchedId by rememberSaveable { mutableStateOf<String?>(null) }
    var sendError by remember { mutableStateOf<String?>(null) }
    var askMobile by remember { mutableStateOf(false) }
    LaunchedEffect(activeUpload?.id) {
        activeUpload?.let { watchedId = it.id.toString() }
    }
    LaunchedEffect(work, watchedId) {
        val info = work.firstOrNull { it.id.toString() == watchedId } ?: return@LaunchedEffect
        when (info.state) {
            WorkInfo.State.SUCCEEDED -> {
                watchedId = null
                val n = info.outputData.getInt(ContributionUploadWorker.KeyClips, 0)
                if (n > 0) sentCount = n
            }
            WorkInfo.State.FAILED -> {
                watchedId = null
                sendError = info.outputData.getString(ContributionUploadWorker.KeyError) ?: "Gửi chưa xong, thử lại sau"
            }
            WorkInfo.State.CANCELLED -> watchedId = null
            else -> Unit
        }
    }
    fun setMobile(allow: Boolean) {
        repository.setAllowMobileData(allow)
        // Đang chờ mạng / đang gửi: xếp lại theo điều kiện mạng mới
        if (activeUpload != null) repository.startUpload(restart = true)
    }

    // Gửi xong: danh sách mờ chéo sang màn cảm ơn (và ngược lại khi bấm "Thu tiếp")
    Crossfade(targetState = sentCount, animationSpec = tween(300), label = "thanks") { sent ->
    if (sent != null) {
        ThanksContent(
            sent = sent,
            collected = collected,
            remaining = remaining,
            onMore = { sentCount = null },
            onHome = onHome
        )
    } else Column(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "header") {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = Contribute.Text)
                        }
                        Text(
                            "Đóng góp dữ liệu",
                            style = ContributeText,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f).offset(x = (-8).dp)
                        )
                        Text("$collected/$TotalClips clip", style = ContributeText, color = Contribute.Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "$remaining",
                            style = ContributeText,
                            color = Contribute.Accent,
                            fontSize = 34.sp,
                            lineHeight = 34.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            if (remaining == 0) "Đủ rồi, cảm ơn bạn" else "mục còn thiếu",
                            style = ContributeText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    // 9 vạch = 9 mục (mức sáng × nhóm): xanh khi đủ, màu mức sáng khi có 1 clip
                    Row(
                        Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        LightLevel.entries.forEach { level ->
                            ClipKind.entries.forEach { kind ->
                                val n = countOf(kind, level)
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .background(
                                            when {
                                                n >= ClipsPerCell -> Contribute.Ok
                                                n > 0 -> level.color.copy(alpha = 0.6f)
                                                else -> Contribute.Empty
                                            },
                                            RoundedCornerShape(3.dp)
                                        )
                                )
                            }
                        }
                    }
                }
            }

            items(LightLevel.entries, key = { it.id }) { level ->
                LevelSection(
                    level = level,
                    isRoom = level == room,
                    room = room,
                    reading = reading,
                    countOf = { countOf(it, level) },
                    onCapture = { onCapture(it, level) }
                )
            }

            item(key = "actions") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = { confirm = Confirm.DeleteClips }, enabled = clips.isNotEmpty()) {
                        Text(
                            "Xoá clip đã thu",
                            style = ContributeText,
                            color = if (clips.isNotEmpty()) Contribute.Muted else Contribute.Zero,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextButton(onClick = { confirm = Confirm.Withdraw }) {
                        Text("Rút lại đồng ý", style = ContributeText, color = Contribute.Danger, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Thanh gửi cố định ở đáy, ngăn với danh sách bằng một đường mảnh
        Box(Modifier.fillMaxWidth().height(1.dp).background(Contribute.Hairline))
        SendBar(
            unsent = unsent,
            active = active,
            allowMobile = allowMobile,
            error = sendError,
            onSend = {
                sendError = null
                repository.startUpload()
            },
            onCancel = { confirm = Confirm.CancelUpload },
            onToggleMobile = { allow -> if (allow) askMobile = true else setMobile(false) }
        )
    }
    }

    if (askMobile) {
        CalmAlertDialog(
            onDismissRequest = { askMobile = false },
            title = { Text("Gửi bằng 4G?") },
            text = {
                Text(
                    if (unsentBytes > 0) "Còn ${UploadNotifications.megabytes(unsentBytes)} MB chưa gửi. Gửi bằng 4G sẽ dùng dung lượng gói cước của bạn."
                    else "Clip gửi bằng 4G sẽ dùng dung lượng gói cước của bạn."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    askMobile = false
                    setMobile(true)
                }) { Text("Cho phép") }
            },
            dismissButton = { TextButton(onClick = { askMobile = false }) { Text("Chỉ Wi-Fi") } }
        )
    }

    confirm?.let { action ->
        CalmAlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(action.title) },
            text = { Text(action.body) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirm = null
                        when (action) {
                            Confirm.DeleteClips -> scope.launch { repository.clearClips() }
                            Confirm.Withdraw -> scope.launch { repository.withdraw() }
                            Confirm.CancelUpload -> repository.cancelUpload()
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Contribute.Danger)
                ) { Text(action.confirm) }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text(action.dismiss) } }
        )
    }
}

private enum class Confirm(val title: String, val body: String, val confirm: String, val dismiss: String = "Huỷ") {
    DeleteClips("Xoá clip đã thu?", "Xoá mọi clip trong máy và các clip đã gửi lên máy chủ. Bạn có thể thu lại từ đầu.", "Xoá"),
    Withdraw("Rút lại đồng ý?", "Xoá mọi clip trong máy và trên máy chủ, ngừng thu dữ liệu.", "Rút lại"),
    CancelUpload(
        "Huỷ gửi?",
        "Dừng gửi và xoá các clip đã lên máy chủ. Clip vẫn còn trong máy, bạn có thể gửi lại sau.",
        "Huỷ gửi",
        dismiss = "Tiếp tục gửi"
    )
}

/**
 * Đáy màn danh sách: công tắc 4G + nút Gửi; khi đang gửi thì thay bằng tiến độ và nút Hủy.
 * Việc gửi chạy nền nên vẫn tiếp tục khi người dùng rời màn này.
 */
@Composable
private fun SendBar(
    unsent: Int,
    active: WorkInfo?,
    allowMobile: Boolean,
    error: String?,
    onSend: () -> Unit,
    onCancel: () -> Unit,
    onToggleMobile: (Boolean) -> Unit
) {
    val deleting = active != null && ContributionRepository.TAG_DELETE in active.tags
    val mode = when {
        deleting -> SendMode.Deleting
        active != null -> SendMode.Uploading
        else -> SendMode.Idle
    }
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 20.dp)
            .animateContentSize(tween(250))
    ) {
        AnimatedVisibility(
            visible = error != null && active == null,
            enter = expandVertically(tween(200)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(150)) + fadeOut(tween(150))
        ) {
            Text(
                error.orEmpty(),
                style = ContributeText,
                color = Contribute.Warn,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
            )
        }
        if (mode != SendMode.Deleting) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(value = allowMobile, role = Role.Switch, onValueChange = onToggleMobile),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Cho phép gửi bằng 4G",
                    style = ContributeText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                CalmSwitch(checked = allowMobile, onCheckedChange = null, colors = ContributeSwitchColors)
            }
            Spacer(Modifier.height(10.dp))
        }
        // Nút Gửi ↔ tiến độ ↔ đang huỷ: mờ chéo, chiều cao co giãn theo
        AnimatedContent(
            targetState = mode,
            transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(150)) },
            label = "sendBar"
        ) { shown ->
            when (shown) {
                SendMode.Deleting -> Text(
                    "Đang huỷ và xoá phần đã gửi trên máy chủ…",
                    style = ContributeText,
                    color = Contribute.Muted,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                )
                SendMode.Uploading -> Column {
                    // Việc vừa xong thì active thành null trước khi khối này mờ đi: giữ khung trống
                    if (active != null && !deleting) UploadProgress(active, allowMobile, onCancel)
                }
                SendMode.Idle -> {
                    val enabled = unsent > 0
                    val bg by animateColorAsState(if (enabled) Contribute.Accent else Contribute.Raised, tween(200), label = "sendBg")
                    val fg by animateColorAsState(if (enabled) Contribute.OnAccent else Contribute.Muted, tween(200), label = "sendFg")
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .background(bg, RoundedCornerShape(26.dp))
                            .clickable(enabled = enabled, role = Role.Button, onClick = onSend),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (enabled) "Gửi $unsent clip đã thu" else "Chưa có clip mới để gửi",
                            style = ContributeText,
                            color = fg,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private enum class SendMode { Idle, Uploading, Deleting }

private val ContributeSwitchColors = StickerSwitchColors(
    onTrack = Contribute.Accent,
    onKnob = Contribute.OnAccent,
    offTrack = Contribute.Raised,
    offKnob = Contribute.Muted
)

/** Đang gửi: phần trăm + thanh tiến độ + nút Hủy; đang chờ mạng thì nói rõ chờ Wi-Fi hay chờ mạng. */
@Composable
private fun UploadProgress(info: WorkInfo, allowMobile: Boolean, onCancel: () -> Unit) {
    val running = info.state == WorkInfo.State.RUNNING
    val sent = info.progress.getLong(ContributionUploadWorker.KeySent, 0)
    val total = info.progress.getLong(ContributionUploadWorker.KeyTotal, 0)
    val fraction = if (total > 0) (sent.toFloat() / total).coerceIn(0f, 1f) else 0f
    // Tiến độ báo về mỗi 0,5 giây: thanh chạy mượt giữa hai lần báo thay vì nhảy bậc
    val shownFraction by animateFloatAsState(fraction, tween(450), label = "uploadFraction")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            when {
                running -> "Đang gửi ${(fraction * 100).toInt()}%"
                info.runAttemptCount > 0 -> "Mất mạng, sẽ gửi tiếp"
                allowMobile -> "Đang chờ mạng"
                else -> "Đang chờ Wi-Fi"
            },
            style = ContributeText,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier
                .height(40.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.5.dp, Contribute.Danger.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                .clickable(role = Role.Button, onClick = onCancel)
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Hủy", style = ContributeText, color = Contribute.Danger, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
    Box(
        Modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .height(6.dp)
            .background(Contribute.Empty, RoundedCornerShape(3.dp))
    ) {
        Box(
            Modifier
                .fillMaxWidth(shownFraction)
                .fillMaxHeight()
                .background(Contribute.Accent, RoundedCornerShape(3.dp))
        )
    }
}

private val SectionEasing = tween<IntSize>(550, easing = FastOutSlowInEasing)

/**
 * Một mức sáng. Mức của phòng lúc này mở rộng: nhãn "PHÒNG BẠN LÚC NÀY", tên lớn, cột sóng và 3 ô lớn;
 * các mức khác thu gọn thành một dòng với 3 ô nhỏ. Mọi ô đều bấm được để thu.
 */
@Composable
private fun LevelSection(
    level: LightLevel,
    isRoom: Boolean,
    room: LightLevel,
    reading: RoomReading,
    countOf: (ClipKind) -> Int,
    onCapture: (ClipKind) -> Unit
) {
    val sum = ClipKind.entries.sumOf(countOf)
    val total = ClipKind.entries.size * ClipsPerCell
    val shape = RoundedCornerShape(if (isRoom) 24.dp else 18.dp)
    val bg by animateColorAsState(if (isRoom) level.color.copy(alpha = 0.14f) else Contribute.Surface, tween(550), label = "rowBg")
    Column(
        Modifier
            .fillMaxWidth()
            .animateContentSize(SectionEasing)
            .background(bg, shape)
            .then(if (isRoom) Modifier.border(1.5.dp, level.color.copy(alpha = 0.55f), shape) else Modifier)
            .padding(start = 14.dp, end = 14.dp, top = if (isRoom) 18.dp else 12.dp, bottom = if (isRoom) 14.dp else 12.dp)
    ) {
        Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                if (isRoom) {
                    Text(
                        "PHÒNG BẠN LÚC NÀY",
                        style = ContributeText,
                        color = level.color,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.06.em,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!isRoom) {
                        Box(Modifier.size(8.dp).background(level.color, CircleShape))
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(
                        level.title,
                        style = ContributeText,
                        fontSize = if (isRoom) 26.sp else 15.sp,
                        lineHeight = if (isRoom) 30.sp else 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                // Quá tối (< 1 lux): không thêm dòng chữ (làm khung nhảy); ô mờ đi và cột sóng tắt là đủ báo
            }
            if (isRoom) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    RefreshPill(reading)
                    SignalBars(room, reading.out)
                }
            } else {
                Text(
                    "$sum/$total",
                    style = ContributeText,
                    color = if (sum >= total) Contribute.Ok else Contribute.Muted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = if (isRoom) 16.dp else 10.dp),
            horizontalArrangement = Arrangement.spacedBy(if (isRoom) 8.dp else 6.dp)
        ) {
            ClipKind.entries.forEach { kind ->
                val n = countOf(kind)
                // Phòng quá tối: ô mờ và không nhận chạm, vì màn thu không quay được ở mức này
                if (isRoom) BigCell(kind, level, n, Modifier.weight(1f).alpha(if (reading.out) 0.4f else 1f), enabled = !reading.out) { onCapture(kind) }
                else MiniCell(kind, level, n, Modifier.weight(1f)) { onCapture(kind) }
            }
        }
    }
}

/** Nút "↻ Đo lại": mũi tên quay một vòng khi bấm, chữ đổi thành "Đang đo" trong lúc chờ số đo. */
@Composable
private fun RefreshPill(reading: RoomReading) {
    var turns by remember { mutableIntStateOf(0) }
    val rotation by animateFloatAsState(turns * 360f, tween(800, easing = FastOutSlowInEasing), label = "refresh")
    Row(
        Modifier
            .height(32.dp)
            .clip(CircleShape)
            .background(Contribute.Text.copy(alpha = 0.08f))
            .clickable(role = Role.Button, onClickLabel = "Đo lại ánh sáng") {
                if (!reading.measuring) {
                    turns++
                    reading.refresh()
                }
            }
            .padding(start = 8.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            Icons.Rounded.Refresh,
            contentDescription = null,
            tint = Contribute.Text,
            modifier = Modifier.size(18.dp).graphicsLayer { rotationZ = rotation }
        )
        Text(
            if (reading.measuring) "Đang đo" else "Đo lại",
            style = ContributeText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/** Cột sóng 3 vạch: phòng càng sáng càng nhiều vạch sáng (Sáng 3, Tối vừa 2, Rất tối 1); quá tối thì tắt hết. */
@Composable
private fun SignalBars(room: LightLevel, out: Boolean) {
    val lit = if (out) 0 else LightLevel.entries.size - room.ordinal
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
        listOf(12, 20, 28).forEachIndexed { i, h ->
            Box(
                Modifier
                    .size(width = 8.dp, height = h.dp)
                    .background(if (i < lit) room.color else Contribute.Empty, RoundedCornerShape(3.dp))
            )
        }
    }
}

private fun countColor(n: Int, level: LightLevel) = when {
    n >= ClipsPerCell -> Contribute.Ok
    n > 0 -> level.color
    else -> Contribute.Text
}

@Composable
private fun BigCell(kind: ClipKind, level: LightLevel, n: Int, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val done = n >= ClipsPerCell
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (done) Contribute.Ok.copy(alpha = 0.14f) else Contribute.Background.copy(alpha = 0.7f))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(kind.shortTitle, style = ContributeText, color = Contribute.TabText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text("$n/$ClipsPerCell", style = ContributeText, color = countColor(n, level), fontSize = 22.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(ClipsPerCell) { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(5.dp)
                        .background(
                            when {
                                i >= n -> Contribute.Empty
                                done -> Contribute.Ok
                                else -> level.color
                            },
                            RoundedCornerShape(3.dp)
                        )
                )
            }
        }
    }
}

@Composable
private fun MiniCell(kind: ClipKind, level: LightLevel, n: Int, modifier: Modifier, onClick: () -> Unit) {
    val done = n >= ClipsPerCell
    Row(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (done) Contribute.Ok.copy(alpha = 0.12f) else Contribute.Raised)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            kind.shortTitle,
            style = ContributeText,
            color = Contribute.Muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(4.dp))
        Text("$n/$ClipsPerCell", style = ContributeText, color = countColor(n, level), fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

/** Màn cảm ơn sau khi gửi: đủ hết thì chỉ còn nút về màn chính, còn thiếu thì mời thu tiếp. */
@Composable
private fun ThanksContent(sent: Int, collected: Int, remaining: Int, onMore: () -> Unit, onHome: () -> Unit) {
    val allDone = remaining == 0
    Column(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)
        ) {
            Box(
                Modifier.size(72.dp).background(Contribute.Accent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = Contribute.OnAccent, modifier = Modifier.size(40.dp))
            }
            Text(
                if (allDone) "Đại ca đỉnh quá!" else "Cảm ơn đại ca!",
                style = ContributeText,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                if (allDone) "Đủ $collected clip, không thiếu một cái. Từ nay báo thức nhìn mặt là nhận ra đại ca, kể cả lúc tóc rối, mắt nhắm mắt mở."
                else "Đã nhận $sent clip. Báo thức giờ đã quen mặt đại ca hơn chút, sắp hết đường giả danh rồi.",
                style = ContributeText,
                color = Contribute.TabText,
                fontSize = 15.sp,
                lineHeight = 24.sp
            )
            if (!allDone) {
                Text(
                    "Còn $remaining mục nữa, rảnh thì quay tiếp giúp em nhé.",
                    style = ContributeText,
                    color = Contribute.Muted,
                    fontSize = 14.sp,
                    lineHeight = 22.sp
                )
            }
        }
        Column(
            Modifier.padding(start = 24.dp, end = 24.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!allDone) PrimaryButton("Thu tiếp", onMore)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(role = Role.Button, onClick = onHome),
                contentAlignment = Alignment.Center
            ) {
                Text("Về màn hình chính", style = ContributeText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
