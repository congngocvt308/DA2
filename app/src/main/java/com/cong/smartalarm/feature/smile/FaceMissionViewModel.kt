package com.cong.smartalarm.feature.smile

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.cong.smartalarm.feature.smile.FaceMissionUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import android.graphics.PointF
import android.media.AudioManager
import android.os.Bundle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cong.smartalarm.SmartAlarmApp
import com.cong.smartalarm.data.repository.AlarmRepository
import com.cong.smartalarm.data.repository.PictureRepository
import com.cong.smartalarm.feature.smile.FaceMissionConfig
import com.cong.smartalarm.core.database.entity.PictureEntity
import com.cong.smartalarm.core.media.SoundPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch


class FaceMissionViewModel(
    context: Context,
    private val alarmId: Int = -1,
    private val alarmRepository: AlarmRepository,
    private val pictureRepository: PictureRepository,
    initialBgUri: String? = null,
    /** Màn thử trong cài đặt: dùng số giây đang chọn thay cho số đã lưu (null = theo cơ sở dữ liệu). */
    private val giayCuoiThu: Int? = null
) : ViewModel(), TextToSpeech.OnInitListener {

    private val _uiState = MutableStateFlow(FaceMissionUiState(backgroundImageUri = initialBgUri))
    val uiState: StateFlow<FaceMissionUiState> = _uiState.asStateFlow()

    private var tts: TextToSpeech = TextToSpeech(context, this)
    private var lastTtsTime = 0L

    // Điểm tính theo đơn vị "khung ở 20 khung/giây" (targetScore = số giây × 20), nhưng cộng/trừ theo
    // thời gian thật giữa hai khung: N giây là đúng N giây kể cả khi camera chậm lại trong tối.
    private var currentScore = 0f
    private var lastFrameNs = 0L
    private var lastPoseOkNs = 0L
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val soundPlayer = SoundPlayer(context)
    private var targetScore = FaceMissionConfig.TARGET_SCORE

    init {
        loadAlarmConfig()
    }

    private fun loadAlarmConfig() {
        giayCuoiThu?.coerceIn(1, 5)?.let { giay ->
            targetScore = giay * 20f
            _uiState.update { it.copy(requiredHoldDurationSec = giay) }
        }
        viewModelScope.launch {
            if (alarmId != -1) {
                val config = alarmRepository.getFaceMissionConfigByAlarmId(alarmId)
                config?.let { c ->
                    // 1–5 giây; báo thức cũ lưu hơn 5 giây (bản trước cho chọn tới 9) chạy như 5 giây
                    val giay = (giayCuoiThu ?: c.requiredHoldDurationSec).coerceIn(1, 5)
                    targetScore = giay * 20f
                    _uiState.update { it.copy(
                        isConfigLoaded = true,
                        backgroundImageUri = c.backgroundImageUri,
                        requiredHoldDurationSec = giay,
                        eyeOpenSoundUri = c.eyeOpenSoundUri,
                        smileSoundUri = c.smileSoundUri,
                        comboSoundUri = c.comboSoundUri,
                        holdPoseSoundUri = c.holdPoseSoundUri
                    ) }
                } ?: run {
                    // Nếu không tìm thấy config trong DB, vẫn đánh dấu là đã load xong (dùng mặc định)
                    _uiState.update { it.copy(isConfigLoaded = true) }
                }
            } else {
                // Trường hợp test không có alarmId
                _uiState.update { it.copy(isConfigLoaded = true) }
            }
        }
    }

    fun savePictureToDb(imageUri: String, description: String, alarmHistoryId: Int? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val picture = PictureEntity(
                userId = 1,
                alarmHistoryId = alarmHistoryId,
                imageUri = imageUri,
                description = description,
                createdAt = System.currentTimeMillis()
            )
            pictureRepository.insertPicture(picture)
        }
    }

    /**
     * Một khung từ luồng A.
     *
     * - Đang kiểm tra (chưa đủ lần chấm): vẫn cộng điểm như bình thường, để thanh tiến độ không đứng.
     * - GIẢ: điểm về 0.
     * - Mất tư thế dưới [FaceMissionConfig.AN_HAN_TU_THE_MS] (chớp mắt): giữ nguyên điểm; lâu hơn thì trừ.
     * - Khoá kép: chỉ thành công khi đủ điểm VÀ THẬT VÀ lần chấm gần nhất còn mới
     *   ([FaceMissionConfig.FAS_CON_MOI_MS]). Đủ điểm mà chưa xác nhận thì giữ ở sát 100%.
     */
    fun updateFaceTracking(
        poseOk: Boolean,
        leftEyeProb: Float,
        rightEyeProb: Float,
        smileProb: Float,
        leftEye: PointF?,
        rightEye: PointF?,
        mouth: PointF?,
        faceWidthPx: Float,
        headRotationZ: Float,
        cWidth: Int,
        cHeight: Int,
        extraPoints: FaceExtraPoints = FaceExtraPoints(),
        /** null = không xét chống giả mạo (tắt hoặc không nạp được mô hình). */
        fas: FasStatus? = null
    ) {
        if (_uiState.value.isSuccess) return

        val leftEyeValid = leftEyeProb >= FaceMissionConfig.THRESHOLD_EAR
        val rightEyeValid = rightEyeProb >= FaceMissionConfig.THRESHOLD_EAR
        val smileValid = smileProb >= FaceMissionConfig.THRESHOLD_SMILE
        val isBothEyesOpen = leftEyeValid && rightEyeValid

        // Số "khung 20 fps" tương ứng thời gian từ khung trước (50 ms = 1); chặn 250 ms để một lần
        // khựng (mất mặt, chuyển màn) không cộng/trừ dồn. Khung đầu tiên tính như 1 khung.
        val now = System.nanoTime()
        val donVi = if (lastFrameNs == 0L) 1f
            else ((now - lastFrameNs) / 1e6f).coerceIn(0f, 250f) / 50f
        lastFrameNs = now

        if (poseOk) lastPoseOkNs = now
        val anHan = !poseOk && lastPoseOkNs != 0L &&
                now - lastPoseOkNs < FaceMissionConfig.AN_HAN_TU_THE_MS * 1_000_000L
        val gia = fas?.state == FasState.GIA
        val daXacNhan = fas == null ||
                (fas.state == FasState.THAT && fas.tuoiMs <= FaceMissionConfig.FAS_CON_MOI_MS)

        when {
            gia -> currentScore = 0f
            poseOk -> currentScore += FaceMissionConfig.SCORE_INCREMENT * donVi
            anHan -> Unit
            else -> currentScore = (currentScore - FaceMissionConfig.SCORE_DECREMENT * donVi).coerceAtLeast(0f)
        }
        var choXacNhan = false
        if (currentScore >= targetScore) {
            currentScore = targetScore
            if (daXacNhan) {
                _uiState.update { it.copy(progress = 1f, isWarning = false, isSuccess = true) }
                return
            }
            choXacNhan = true
        }

        val (isWarning, msg) = when {
            anHan -> false to "Giữ nguyên nhé! 🎯"
            !isBothEyesOpen && !smileValid -> true to "Mở mắt và cười lên nào! ☀️"
            !isBothEyesOpen -> true to "Mở mắt ra nào! 👀"
            !smileValid -> true to "Mỉm cười để bắt đầu đếm giờ 😄"
            gia -> true to "Chưa nhận ra khuôn mặt thật, nhìn thẳng vào camera và bật đèn nhé 🔍"
            choXacNhan -> false to "Đang xác nhận khuôn mặt, giữ nguyên nhé 🔍"
            else -> false to "Giữ nguyên nhé! 🎯"
        }
        // Giữ dưới 100% khi đang chờ xác nhận, để không hiện "Đã xác nhận!" quá sớm
        val progress = if (choXacNhan) 0.99f else currentScore / targetScore

        _uiState.update {
            it.copy(
                progress = progress,
                fasGia = gia,
                isWarning = isWarning,
                warningMessage = msg,
                leftEyePoint = leftEye, rightEyePoint = rightEye, mouthPoint = mouth,
                extraPoints = extraPoints,
                isLeftEyeOpen = leftEyeValid,   // Độc lập mắt trái
                isRightEyeOpen = rightEyeValid, // Độc lập mắt phải
                isSmileValid = smileValid,
                faceWidthPx = if (faceWidthPx > 0f) faceWidthPx else it.faceWidthPx,
                headRotationZ = headRotationZ,
                cameraWidth = cWidth, cameraHeight = cHeight
            )
        }
        val currentTime = System.currentTimeMillis()
        if (!anHan && currentTime - lastTtsTime > 2500L) {
            lastTtsTime = currentTime

            val config = _uiState.value
            val customSoundUri = when {
                !isBothEyesOpen && !smileValid -> config.comboSoundUri
                !isBothEyesOpen -> config.eyeOpenSoundUri
                !smileValid -> config.smileSoundUri
                gia || choXacNhan -> null   // đọc thông báo bằng TTS, không phát âm "giữ tư thế"
                else -> config.holdPoseSoundUri
            }

            if (!customSoundUri.isNullOrEmpty()) {
                soundPlayer.playOrUpdateVolume(customSoundUri, 1.0f)
            } else {
                // 🎯 Đẩy âm lượng kênh ALARM hoặc MUSIC của điện thoại lên mức MAX (100%)
                val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
                audioManager.setStreamVolume(
                    AudioManager.STREAM_ALARM,
                    maxVolume,
                    0 // Không hiện UI thanh âm lượng hệ thống
                )

                // 🎯 Tạo Bundle cấu hình phát max volume cho TTS
                val params = Bundle().apply {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f) // 1.0f = 100% volume
                    putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_ALARM) // Phát qua kênh Báo thức
                }

                tts.speak(
                    msg,
                    TextToSpeech.QUEUE_FLUSH,
                    params,
                    "FaceMissionTTS_${System.currentTimeMillis()}"
                )
            }
        }
    }

    override fun onInit(status: Int) { if (status == TextToSpeech.SUCCESS) tts.language = Locale("vi", "VN") }
    override fun onCleared() { tts.stop(); tts.shutdown(); super.onCleared() }

    companion object {
        // TextToSpeech cần Context -> dùng Application để không giữ Activity
        fun factory(alarmId: Int, initialBgUri: String? = null, giayCuoiThu: Int? = null): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SmartAlarmApp
                FaceMissionViewModel(
                    context = app,
                    alarmId = alarmId,
                    alarmRepository = app.container.alarmRepository,
                    pictureRepository = app.container.pictureRepository,
                    initialBgUri = initialBgUri,
                    giayCuoiThu = giayCuoiThu
                )
            }
        }
    }
}
