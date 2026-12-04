package com.cong.smartalarm.feature.smile

import android.graphics.Bitmap
import android.graphics.PointF
import android.graphics.Rect
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.cong.smartalarm.feature.contribution.FaceFrame
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Mức sáng phòng, xếp theo độ sáng vùng mặt (xem FaceMissionConfig.LUMA_*). */
enum class MucSang(val nhan: String) { SANG("Phòng sáng"), TOI("Phòng tối"), RAT_TOI("Rất tối"), CHUA_RO("Chưa thấy mặt") }

/** Độ sáng đọc được ở một khung: [mat] = vùng mặt (null nếu không thấy mặt), [khung] = cả khung. */
data class DoSang(val khung: Float, val mat: Float?, val muc: MucSang)

fun xepMucSang(mat: Float?): MucSang = when {
    mat == null || mat.isNaN() -> MucSang.CHUA_RO
    mat >= FaceMissionConfig.LUMA_SANG -> MucSang.SANG
    mat >= FaceMissionConfig.LUMA_RAT_TOI -> MucSang.TOI
    else -> MucSang.RAT_TOI
}

/** Kết luận chống giả mạo hiện tại. */
enum class FasState { DANG_KIEM_TRA, THAT, GIA }

/**
 * Trạng thái chống giả mạo gửi kèm mỗi khung. [tuoiMs] = thời gian từ lần chấm gần nhất
 * (Long.MAX_VALUE nếu chưa chấm lần nào), dùng cho khoá kép.
 */
data class FasStatus(val state: FasState, val tuoiMs: Long, val soLanCham: Int)

/**
 * Pipeline hai luồng.
 *
 * LUỒNG A (luồng phân tích của CameraX, mỗi khung, không bao giờ chờ mô hình):
 *   ML Kit (mặt, mắt, nụ cười, trackingId) → tư thế đạt? → nếu luồng B rảnh và đến lượt chấm thì
 *   chuyển khung sang Bitmap rồi giao cho B → đọc trạng thái FAS mới nhất → đẩy về giao diện.
 *
 * LUỒNG B (một luồng nền, tối đa một việc; đang bận thì bỏ yêu cầu mới):
 *   cắt ô vuông vùng mặt trên ảnh gốc → xoay riêng ô đó → 128×128 → RIC-MobileFaceNet → p_thật
 *   → cửa sổ [FaceMissionConfig.LIVENESS_WINDOW] lần chấm gần nhất.
 *
 * Trạng thái: < LIVENESS_MIN_FRAMES lần chấm = ĐANG KIỂM TRA; trung bình ≥ τ = THẬT; còn lại = GIẢ.
 * Chưa THẬT thì chấm ngay khi B rảnh; đã THẬT thì chấm lại mỗi [FaceMissionConfig.FAS_DUY_TRI_MS].
 * Cửa sổ chỉ bị xoá khi mất mặt quá [FaceMissionConfig.MAT_MAT_XOA_MS] hoặc ML Kit đổi trackingId,
 * không xoá khi chỉ mất tư thế (chớp mắt).
 */
class FaceMissionAnalyzer(
    /** Bộ chống giả mạo; null = tắt (hoặc không nạp được mô hình), thử thách chạy như cũ. */
    private val liveness: LivenessChecker? = null,
    /** Độ sáng vùng mặt: mỗi khung khi TIMING_LOG, còn lại chỉ khi mức sáng đổi. */
    private val onDoSang: ((DoSang) -> Unit)? = null,
    /** Khung mặt từng frame cho clip đóng góp dữ liệu (null = không thu). */
    private val onFrame: ((FaceFrame) -> Unit)? = null,
    private val onFaceTracked: (
        /** Có mặt, mắt mở và đang cười (chưa xét chống giả mạo). */
        poseOk: Boolean,
        leftEyeProb: Float,
        rightEyeProb: Float,
        smileProb: Float,
        leftEyePos: PointF?,
        rightEyePos: PointF?,
        mouthPos: PointF?,
        faceWidthPx: Float,
        headRotationZ: Float,
        imageWidth: Int,
        imageHeight: Int,
        extraPoints: FaceExtraPoints,
        /** null = không xét (chống giả mạo tắt / không nạp được mô hình). */
        fas: FasStatus?
    ) -> Unit
) : ImageAnalysis.Analyzer {

    private val options = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
        .enableTracking()
        .build()

    private val detector = FaceDetection.getClient(options)
    private val main = Handler(Looper.getMainLooper())

    // ---- Luồng B và dữ liệu dùng chung (khoá bằng [lock]) ----
    private val fasExecutor: ExecutorService? = liveness?.let { Executors.newSingleThreadExecutor() }
    private val fasBusy = AtomicBoolean(false)
    private val lock = Any()
    private val window = ArrayDeque<Float>()
    private var generation = 0            // tăng khi xoá cửa sổ; kết quả của thế hệ cũ bị bỏ
    private var lastScoreNs = 0L
    private var ketQuaMoi: KetQuaCham? = null   // lần chấm vừa xong, chưa ghi log

    private class KetQuaCham(val p: Float, val bitmapNs: Long, val prepNs: Long, val inferNs: Long, val luma: Float)

    // ---- Chỉ luồng A dùng ----
    private var lastSubmitNs = 0L
    private var lastFaceSeenNs = 0L
    private var lastTrackingId: Int? = null
    private var mucDaGui: MucSang? = null
    private var matMuot = Float.NaN     // độ sáng vùng mặt, trung bình trượt mũ để nhãn không nhấp nháy

    // ---- Đo độ trễ đầu cuối (chỉ khi FaceMissionConfig.TIMING_LOG) ----
    private var frameIdx = 0L
    private var firstFrameNs = 0L

    @ExperimentalGetImage
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        val tStart = System.nanoTime()
        var mlkitNs = 0L
        var hasFace = false
        var poseOk = false
        var box: Rect? = null
        var fas: FasStatus? = null

        val rotation = imageProxy.imageInfo.rotationDegrees
        // Camera trước xoay 90/270 độ: kích thước khung ảnh đẩy sang UI phải hoán đổi ngang/dọc
        val isRotated = rotation == 90 || rotation == 270
        val finalWidth = if (isRotated) imageProxy.height else imageProxy.width
        val finalHeight = if (isRotated) imageProxy.width else imageProxy.height

        try {
            val tDet = System.nanoTime()
            val faces = try {
                Tasks.await(detector.process(InputImage.fromMediaImage(mediaImage, rotation)))
            } catch (e: Exception) {
                null
            }
            mlkitNs = System.nanoTime() - tDet
            val face = faces?.firstOrNull()
            hasFace = face != null
            box = face?.boundingBox
            onFrame?.let { cb -> main.post { cb(FaceFrame(faces?.size ?: 0, face?.boundingBox, finalWidth, finalHeight)) } }

            val now = System.nanoTime()
            if (face == null) {
                if (lastFaceSeenNs != 0L && now - lastFaceSeenNs > FaceMissionConfig.MAT_MAT_XOA_MS * 1_000_000L) {
                    xoaCuaSo()
                    lastFaceSeenNs = 0L
                }
                fas = trangThai(now)
                post(false, 0f, 0f, 0f, null, null, null, 0f, 0f, finalWidth, finalHeight, FaceExtraPoints(), fas)
                return
            }
            lastFaceSeenNs = now
            // trackingId đổi = ML Kit coi là một khuôn mặt khác: chấm lại từ đầu (chỉ xoá cửa sổ, không đụng điểm)
            face.trackingId?.let { id ->
                if (lastTrackingId != null && id != lastTrackingId) xoaCuaSo()
                lastTrackingId = id
            }

            val leftEye = face.leftEyeOpenProbability ?: 0f
            val rightEye = face.rightEyeOpenProbability ?: 0f
            val avgEar = (leftEye + rightEye) / 2f
            val smileProb = face.smilingProbability ?: 0f
            val extraPoints = FaceExtraPoints(
                noseBase = face.getLandmark(FaceLandmark.NOSE_BASE)?.position,
                leftCheek = face.getLandmark(FaceLandmark.LEFT_CHEEK)?.position,
                rightCheek = face.getLandmark(FaceLandmark.RIGHT_CHEEK)?.position,
                mouthLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position,
                mouthRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position
            )

            poseOk = avgEar >= FaceMissionConfig.THRESHOLD_EAR &&
                    smileProb >= FaceMissionConfig.THRESHOLD_SMILE

            // Chỉ chấm khi đã cười + mở mắt: tiết kiệm pin và đó là lúc duy nhất cần chặn.
            if (poseOk) guiCham(imageProxy, rotation, face.boundingBox, now)
            fas = trangThai(now)

            post(
                poseOk, leftEye, rightEye, smileProb,
                face.getLandmark(FaceLandmark.LEFT_EYE)?.position,
                face.getLandmark(FaceLandmark.RIGHT_EYE)?.position,
                face.getLandmark(FaceLandmark.MOUTH_BOTTOM)?.position,
                face.boundingBox.width().toFloat(), face.headEulerAngleZ,
                finalWidth, finalHeight, extraPoints, fas
            )
        } finally {
            val totalNs = System.nanoTime() - tStart
            // Đo độ sáng sau khi đã chốt tong_ms, nên không tính vào độ trễ
            val lumaMat = box?.let { boxLuma(imageProxy, rotation, it) }
            matMuot = when {
                lumaMat == null || lumaMat.isNaN() -> Float.NaN
                matMuot.isNaN() -> lumaMat
                else -> 0.8f * matMuot + 0.2f * lumaMat
            }
            val mat = if (matMuot.isNaN()) null else matMuot
            if (FaceMissionConfig.TIMING_LOG) {
                val lumaKhung = frameLuma(imageProxy)
                logTiming(tStart, finalWidth, finalHeight, hasFace, poseOk, mlkitNs, totalNs,
                    fas, lumaKhung, lumaMat, xepMucSang(lumaMat))
                onDoSang?.let { cb -> val d = DoSang(lumaKhung, mat, xepMucSang(mat)); main.post { cb(d) } }
            } else if (onDoSang != null) {
                val muc = xepMucSang(mat)
                if (muc != mucDaGui) {
                    mucDaGui = muc
                    val d = DoSang(Float.NaN, mat, muc)
                    main.post { onDoSang.invoke(d) }
                }
            }
            imageProxy.close()
        }
    }

    /** Giao khung hiện tại cho luồng B nếu B rảnh và đến lượt chấm. Chạy trên luồng A. */
    private fun guiCham(imageProxy: ImageProxy, rotation: Int, faceBox: Rect, now: Long) {
        val checker = liveness ?: return
        val executor = fasExecutor ?: return
        val (gen, daThat) = synchronized(lock) { generation to (thaiLocked() == FasState.THAT) }
        // Chưa THẬT: chấm liên tục để có kết luận sớm. Đã THẬT: chấm lại định kỳ.
        val khoang = if (daThat) FaceMissionConfig.FAS_DUY_TRI_MS * 1_000_000L else 0L
        if (now - lastSubmitNs < khoang) return
        if (!fasBusy.compareAndSet(false, true)) return

        // CameraX đóng imageProxy ngay sau khung này, nên phải chép ra Bitmap trên luồng A.
        val tb = System.nanoTime()
        val raw: Bitmap = try {
            imageProxy.toBitmap()
        } catch (e: Exception) {
            Log.w(TAG, "Không chuyển được khung sang Bitmap", e)
            fasBusy.set(false)
            return
        }
        val bitmapNs = System.nanoTime() - tb
        lastSubmitNs = now
        val b = Rect(faceBox)
        try {
            executor.execute { chamTrenLuongB(checker, raw, rotation, b, gen, bitmapNs) }
        } catch (e: java.util.concurrent.RejectedExecutionException) {
            // Đã rời màn thử thách (close() đã dừng luồng B)
            raw.recycle()
            fasBusy.set(false)
        }
    }

    /** Chạy trên luồng B. */
    private fun chamTrenLuongB(checker: LivenessChecker, raw: Bitmap, rotation: Int, b: Rect, gen: Int, bitmapNs: Long) {
        try {
            val p = checker.scoreRaw(raw, rotation, b)
            // Đọc thời gian ngay sau scoreRaw, khi checker vẫn chỉ có luồng B gọi
            val kq = KetQuaCham(p, bitmapNs, checker.lastPrepNs, checker.lastInferNs, checker.lastFaceLuma)
            synchronized(lock) {
                if (gen == generation) {
                    window.addLast(p)
                    while (window.size > FaceMissionConfig.LIVENESS_WINDOW) window.removeFirst()
                    lastScoreNs = System.nanoTime()
                    ketQuaMoi = kq
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Lỗi chấm chống giả mạo, bỏ qua lần này", e)
        } finally {
            raw.recycle()
            fasBusy.set(false)
        }
    }

    /** Gọi khi rời màn thử thách: dừng luồng B và giải phóng ML Kit. */
    fun close() {
        fasExecutor?.shutdownNow()
        detector.close()
    }

    private fun xoaCuaSo() {
        synchronized(lock) {
            window.clear()
            generation++
            lastScoreNs = 0L
            ketQuaMoi = null
        }
        lastTrackingId = null
    }

    /** Gọi khi đã giữ [lock]. */
    private fun thaiLocked(): FasState = when {
        window.size < FaceMissionConfig.LIVENESS_MIN_FRAMES -> FasState.DANG_KIEM_TRA
        window.average() >= LivenessChecker.THRESHOLD -> FasState.THAT
        else -> FasState.GIA
    }

    private fun trangThai(now: Long): FasStatus? {
        if (liveness == null) return null
        return synchronized(lock) {
            val tuoi = if (lastScoreNs == 0L) Long.MAX_VALUE else ((now - lastScoreNs) / 1_000_000L).coerceAtLeast(0L)
            FasStatus(thaiLocked(), tuoi, window.size)
        }
    }

    /**
     * Độ sáng trung bình (mặt phẳng Y) trong khung mặt [box] của ML Kit. [box] ở toạ độ ảnh đã xoay đứng,
     * còn mặt phẳng Y ở hướng cảm biến, nên đổi ngược theo [rotation]. Lấy mẫu mỗi 4 điểm ảnh.
     */
    private fun boxLuma(imageProxy: ImageProxy, rotation: Int, box: Rect): Float {
        return try {
            val w = imageProxy.width
            val h = imageProxy.height
            val plane = imageProxy.planes[0]
            val buf = plane.buffer
            val rs = plane.rowStride
            val ps = plane.pixelStride
            val uprightW = if (rotation == 90 || rotation == 270) h else w
            val uprightH = if (rotation == 90 || rotation == 270) w else h
            val l = box.left.coerceIn(0, uprightW - 1)
            val r = box.right.coerceIn(l + 1, uprightW)
            val t = box.top.coerceIn(0, uprightH - 1)
            val b = box.bottom.coerceIn(t + 1, uprightH)
            var sum = 0L
            var n = 0
            var yu = t
            while (yu < b) {
                var xu = l
                while (xu < r) {
                    val (x, y) = when (rotation) {
                        90 -> yu to (h - 1 - xu)
                        180 -> (w - 1 - xu) to (h - 1 - yu)
                        270 -> (w - 1 - yu) to xu
                        else -> xu to yu
                    }
                    sum += buf.get(y * rs + x * ps).toInt() and 0xFF
                    n++
                    xu += 4
                }
                yu += 4
            }
            if (n == 0) Float.NaN else sum.toFloat() / n
        } catch (e: Exception) {
            Float.NaN
        }
    }

    /**
     * Một dòng CSV mỗi khung của luồng A, tag FAS_DO. Cột:
     * i, t_ms (từ khung đầu), rong, cao, co_mat, tu_the_ok, chay_fas (= khung này nhận một lần chấm mới của B),
     * mlkit_ms, bitmap_ms (toBitmap của lần chấm đó, trên luồng A), cat_ms (cắt + xoay ô + chuẩn hoá, luồng B),
     * mo_hinh_ms (luồng B), tong_ms (thời gian luồng A xử lý khung này),
     * p_live, tb_cua_so, n_cua_so, ket_luan (1 = THẬT, 0 = GIẢ, - = đang kiểm tra / không xét),
     * luma_khung (0–255), luma_mat (ảnh 128×128 vào mô hình), luma_hop_mat (khung mặt ML Kit), muc_sang.
     */
    private fun logTiming(
        tStart: Long, w: Int, h: Int, hasFace: Boolean, poseOk: Boolean, mlkitNs: Long, totalNs: Long,
        fas: FasStatus?, lumaKhung: Float, lumaHopMat: Float?, muc: MucSang
    ) {
        if (frameIdx == 0L) {
            firstFrameNs = tStart
            Log.i(TIMING_TAG, "HEADER,i,t_ms,rong,cao,co_mat,tu_the_ok,chay_fas,mlkit_ms,bitmap_ms,cat_ms," +
                    "mo_hinh_ms,tong_ms,p_live,tb_cua_so,n_cua_so,ket_luan,luma_khung,luma_mat,luma_hop_mat,muc_sang," +
                    "tau=${LivenessChecker.THRESHOLD},luong=${LivenessChecker.NUM_THREADS}")
        }
        val (kq, mean, n) = synchronized(lock) {
            val k = ketQuaMoi
            ketQuaMoi = null
            Triple(k, if (window.isNotEmpty()) window.average() else Double.NaN, window.size)
        }
        val ms = { ns: Long -> "%.3f".format(java.util.Locale.US, ns / 1e6) }
        val f = { x: Double -> "%.5f".format(java.util.Locale.US, x) }
        val live = when (fas?.state) { FasState.THAT -> "1"; FasState.GIA -> "0"; else -> "-" }
        Log.i(
            TIMING_TAG,
            listOf(
                frameIdx, ms(tStart - firstFrameNs), w, h,
                if (hasFace) 1 else 0, if (poseOk) 1 else 0, if (kq != null) 1 else 0,
                ms(mlkitNs), ms(kq?.bitmapNs ?: 0L), ms(kq?.prepNs ?: 0L), ms(kq?.inferNs ?: 0L), ms(totalNs),
                kq?.let { f(it.p.toDouble()) } ?: "", if (mean.isNaN()) "" else f(mean), n, live,
                "%.1f".format(java.util.Locale.US, lumaKhung),
                kq?.let { "%.1f".format(java.util.Locale.US, it.luma) } ?: "",
                lumaHopMat?.takeUnless { it.isNaN() }?.let { "%.1f".format(java.util.Locale.US, it) } ?: "",
                muc.name
            ).joinToString(",")
        )
        frameIdx++
    }

    /** Độ sáng trung bình của khung (mặt phẳng Y), lấy mẫu mỗi 8 điểm ảnh theo hai chiều. */
    private fun frameLuma(imageProxy: ImageProxy): Float {
        return try {
            val plane = imageProxy.planes[0]
            val buf = plane.buffer
            val rs = plane.rowStride
            val ps = plane.pixelStride
            var sum = 0L
            var n = 0
            var y = 0
            while (y < imageProxy.height) {
                var x = 0
                while (x < imageProxy.width) {
                    sum += buf.get(y * rs + x * ps).toInt() and 0xFF
                    n++
                    x += 8
                }
                y += 8
            }
            if (n == 0) Float.NaN else sum.toFloat() / n
        } catch (e: Exception) {
            Float.NaN
        }
    }

    private fun post(
        poseOk: Boolean, l: Float, r: Float, s: Float,
        le: PointF?, re: PointF?, mo: PointF?,
        fw: Float, rz: Float, w: Int, h: Int, extra: FaceExtraPoints, fas: FasStatus?
    ) {
        main.post { onFaceTracked(poseOk, l, r, s, le, re, mo, fw, rz, w, h, extra, fas) }
    }

    private companion object {
        const val TAG = "FaceMissionAnalyzer"
        const val TIMING_TAG = "FAS_DO"
    }
}
