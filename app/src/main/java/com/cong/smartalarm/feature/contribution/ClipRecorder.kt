package com.cong.smartalarm.feature.contribution

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import android.util.Size
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.content.ContextCompat
import com.cong.smartalarm.core.database.entity.ContributionClipEntity
import com.cong.smartalarm.data.repository.ContributionRepository
import com.cong.smartalarm.domain.ClipKind
import com.cong.smartalarm.domain.LightLevel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.File
import java.time.Instant

/**
 * Khung mặt ML Kit của một frame phân tích, toạ độ trong ảnh đã xoay thẳng (chưa lật gương).
 * [rotationDegrees] = góc đã xoay buffer camera để thành ảnh thẳng (để đổi ngược khi lấy nét theo mặt).
 */
class FaceFrame(val faces: Int, val box: Rect?, val imageWidth: Int, val imageHeight: Int, val rotationDegrees: Int = 0)

/** Tóm tắt một clip vừa quay, để quyết định giữ hay bỏ. */
class ClipStats(val durationMs: Long, val faceRatio: Float, val luxAmbient: Float?, val level: LightLevel?)

/** Clip dài nhất: thử thách nụ cười kéo dài thì chỉ giữ 20 giây đầu, tránh file hàng trăm MB. */
private const val MaxClipMillis = 20_000L

/**
 * Phân tích ảnh cùng tỉ lệ 16:9 với video HD -> khung mặt chuẩn hoá (0..1) áp thẳng lên video khi cắt offline.
 * Ảnh nhỏ 640×360 để ML Kit theo kịp nhiều frame hơn (ảnh 720p chỉ được khoảng 5 frame/giây).
 */
fun contributionAnalysisBuilder(): ImageAnalysis.Builder = ImageAnalysis.Builder()
    .setResolutionSelector(
        ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)
            .setResolutionStrategy(
                ResolutionStrategy(Size(640, 360), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)
            )
            .build()
    )
    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)

/**
 * Ánh sáng phòng từ các số đo của một clip: phân vị 90. Cảm biến nằm cạnh camera trước, bị tay, ảnh in
 * hay điện thoại khác che là tụt về gần 0 dù phòng vẫn sáng, nên không lấy trung vị.
 */
fun ambientLux(samples: List<Float>): Float? =
    samples.sorted().let { if (it.isEmpty()) null else it[((it.size - 1) * 0.9f).toInt()] }

/**
 * Quay một clip đóng góp: video HD không âm thanh + frames.csv (khung mặt ML Kit từng frame, để cắt mặt
 * offline đúng như app cắt lúc chạy: cạnh 1,2 lần khung, thu về 128×128) + meta.json (nhãn).
 *
 * Gắn [videoCapture] vào camera cùng Preview + ImageAnalysis, gọi [start] sau khi bind,
 * đẩy [onFrame] từ analyzer và [onLux] từ cảm biến, rồi [stop] (giữ / bỏ) hoặc [cancel].
 */
class ClipRecorder(private val context: Context, private val repository: ContributionRepository) {

    val videoCapture: VideoCapture<Recorder> = VideoCapture.withOutput(
        Recorder.Builder()
            .setQualitySelector(QualitySelector.from(Quality.HD, FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)))
            .build()
    )

    private val lock = Any()
    private var recording: Recording? = null
    private var finalized: CompletableDeferred<Boolean>? = null
    private var dir: File? = null
    private var kind: ClipKind = ClipKind.Real
    private var presetLevel: LightLevel? = null
    private var startNanos = 0L
    private var endNanos = 0L
    private val frames = StringBuilder()
    private var frameCount = 0
    private var oneFaceCount = 0
    private val luxSamples = ArrayList<Float>()
    /** Lần lấy nét / đo sáng cuối trước khi quay (FocusController.snapshot); null với clip thu qua báo thức. */
    private var focus: JSONObject? = null

    /**
     * Bắt đầu quay. [presetLevel] = mức sáng của ô người dùng chọn (màn tự quay); null = suy ra từ lux đo được.
     * [currentLux] là giá trị cảm biến gần nhất (cảm biến chỉ báo khi lux đổi).
     */
    @SuppressLint("MissingPermission") // không ghi âm: không gọi withAudioEnabled()
    fun start(kind: ClipKind, presetLevel: LightLevel?, currentLux: Float?, focus: JSONObject? = null) {
        synchronized(lock) {
            if (recording != null) return
            this.kind = kind
            this.presetLevel = presetLevel
            this.focus = focus
            startNanos = 0L
            endNanos = 0L
            frames.setLength(0)
            frames.append("t_ms,faces,left,top,right,bottom,image_w,image_h\n")
            frameCount = 0
            oneFaceCount = 0
            luxSamples.clear()
            currentLux?.let { luxSamples += it }
            val clipDir = repository.newClipDir(kind.id, presetLevel?.id)
            dir = clipDir
            val done = CompletableDeferred<Boolean>()
            finalized = done
            val output = FileOutputOptions.Builder(File(clipDir, "video.mp4"))
                .setDurationLimitMillis(MaxClipMillis)
                .build()
            recording = videoCapture.output
                .prepareRecording(context, output)
                .start(ContextCompat.getMainExecutor(context)) { event ->
                    when (event) {
                        is VideoRecordEvent.Start -> synchronized(lock) { startNanos = SystemClock.elapsedRealtimeNanos() }
                        is VideoRecordEvent.Finalize -> {
                            synchronized(lock) { if (endNanos == 0L) endNanos = SystemClock.elapsedRealtimeNanos() }
                            done.complete(
                                !event.hasError() ||
                                    event.error == VideoRecordEvent.Finalize.ERROR_DURATION_LIMIT_REACHED ||
                                    event.error == VideoRecordEvent.Finalize.ERROR_SOURCE_INACTIVE
                            )
                        }
                    }
                }
        }
    }

    /** Gọi từ luồng analyzer cho mỗi frame. */
    fun onFrame(frame: FaceFrame) {
        synchronized(lock) {
            // Chưa bắt đầu, hoặc đã chạm giới hạn 20 giây: frame này không có trong video
            if (recording == null || startNanos == 0L || endNanos != 0L) return
            val tMs = (SystemClock.elapsedRealtimeNanos() - startNanos) / 1_000_000
            frameCount++
            if (frame.faces == 1) oneFaceCount++
            val b = frame.box
            if (b == null || frame.imageWidth == 0 || frame.imageHeight == 0) {
                frames.append("$tMs,${frame.faces},,,,,${frame.imageWidth},${frame.imageHeight}\n")
            } else {
                val w = frame.imageWidth.toFloat()
                val h = frame.imageHeight.toFloat()
                frames.append("$tMs,${frame.faces},${n(b.left / w)},${n(b.top / h)},${n(b.right / w)},${n(b.bottom / h)},${frame.imageWidth},${frame.imageHeight}\n")
            }
        }
    }

    fun onLux(lux: Float) {
        synchronized(lock) { if (recording != null && endNanos == 0L) luxSamples += lux }
    }

    private fun stats(): ClipStats = synchronized(lock) {
        val end = if (endNanos != 0L) endNanos else SystemClock.elapsedRealtimeNanos()
        val ambient = ambientLux(luxSamples)
        ClipStats(
            durationMs = if (startNanos == 0L) 0L else (end - startNanos) / 1_000_000,
            faceRatio = if (frameCount == 0) 0f else oneFaceCount.toFloat() / frameCount,
            luxAmbient = ambient,
            level = presetLevel ?: ambient?.let { LightLevel.forLux(it) }
        )
    }

    /**
     * Dừng quay, đợi file video ghi xong rồi giữ clip nếu [keep] đồng ý với thống kê.
     * Trả về clip đã lưu, hoặc null nếu bỏ (thư mục bị xoá).
     */
    suspend fun stop(keep: (ClipStats) -> Boolean): ContributionClipEntity? {
        val (rec, done, clipDir) = synchronized(lock) {
            if (endNanos == 0L) endNanos = SystemClock.elapsedRealtimeNanos()
            Triple(recording, finalized, dir)
        }
        if (rec == null || done == null || clipDir == null) return null
        rec.stop()
        val ok = withTimeoutOrNull(5_000) { done.await() } ?: false
        val stats = stats()
        val frameCsv = synchronized(lock) {
            recording = null
            frames.toString()
        }
        val level = stats.level
        if (!ok || level == null || !keep(stats)) {
            discardWhenClosed(done, clipDir)
            return null
        }
        return withContext(Dispatchers.IO) {
            File(clipDir, "frames.csv").writeText(frameCsv)
            File(clipDir, "meta.json").writeText(meta(stats, level).toString(2))
            val clip = ContributionClipEntity(
                kind = kind.id,
                lightLevel = level.id,
                source = if (presetLevel == null) "alarm" else "capture",
                luxAmbient = stats.luxAmbient,
                dirName = clipDir.name,
                sizeBytes = clipDir.walk().filter { it.isFile }.sumOf { it.length() },
                createdAt = System.currentTimeMillis()
            )
            clip.copy(clipId = repository.add(clip).toInt())
        }
    }

    /** Bỏ clip đang quay (rời màn hình giữa chừng). */
    fun cancel() {
        val (rec, done, clipDir) = synchronized(lock) {
            val state = Triple(recording, finalized, dir)
            recording = null
            state
        }
        if (rec == null || done == null || clipDir == null) return
        rec.stop()
        discardWhenClosed(done, clipDir)
    }

    /** Recorder còn đang đóng file video: xoá thư mục khi ghi xong, xoá sớm thì file bị tạo lại. */
    private fun discardWhenClosed(done: CompletableDeferred<Boolean>, clipDir: File) {
        done.invokeOnCompletion { clipDir.deleteRecursively() }
    }

    private fun meta(stats: ClipStats, level: LightLevel): JSONObject = JSONObject().apply {
        val samples = synchronized(lock) { luxSamples.toList() }
        put("schema", 2) // 2: thêm "focus"
        put("participant_id", repository.participantId.value)
        put("kind", kind.id)
        put("source", if (presetLevel == null) "alarm" else "capture")
        put("light_level", level.id)
        // measured: suy từ cảm biến; chosen: theo ô người dùng chọn ở màn tự quay
        put("light_level_source", if (presetLevel == null) "measured" else "chosen")
        put("lux_ambient_p90", stats.luxAmbient ?: JSONObject.NULL)
        put("lux_median", samples.sorted().let { if (it.isEmpty()) JSONObject.NULL else it[it.size / 2] })
        put("lux_min", samples.minOrNull() ?: JSONObject.NULL)
        put("lux_max", samples.maxOrNull() ?: JSONObject.NULL)
        put("lux_samples", samples.size)
        // Màn hình sáng cũng rọi lên mặt: ghi lại độ sáng màn hệ thống (0–255)
        put("screen_brightness", runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrNull() ?: JSONObject.NULL)
        // Lấy nét + đo sáng: tự động theo mặt hay người dùng chạm (khoá trong lúc quay)
        put("focus", synchronized(lock) { focus } ?: JSONObject.NULL)
        put("duration_ms", stats.durationMs)
        put("one_face_ratio", stats.faceRatio.toDouble())
        put("frames_csv", "toạ độ khung mặt chuẩn hoá 0..1 trên ảnh phân tích 16:9 đã xoay thẳng, chưa lật gương")
        put("device_manufacturer", Build.MANUFACTURER)
        put("device_model", Build.MODEL)
        put("android_sdk", Build.VERSION.SDK_INT)
        put("app_version", runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: JSONObject.NULL)
        put("consent_version", repository.consentVersion())
        put("created_at", Instant.now().toString())
    }

    private fun n(v: Float) = "%.4f".format(java.util.Locale.US, v)
}
