package com.cong.smartalarm.feature.smile

import android.graphics.Bitmap
import android.graphics.Matrix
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

/**
 * Luồng mỗi khung hình (chạy tuần tự trên luồng phân tích của CameraX):
 *   ML Kit (mặt, mắt, nụ cười) → nếu đã mở mắt + cười: cắt mặt → H5 TFLite → p_thật
 *   → trung bình [FaceMissionConfig.LIVENESS_WINDOW] khung gần nhất so với τ → isLive.
 * Kết quả được đẩy về luồng chính qua [onFaceTracked], giữ nguyên hợp đồng cũ.
 */
class FaceMissionAnalyzer(
    /** Bộ chống giả mạo; null = tắt (hoặc không nạp được mô hình), thử thách chạy như cũ. */
    private val liveness: LivenessChecker? = null,
    /** Khung mặt từng frame cho clip đóng góp dữ liệu (null = không thu). */
    private val onFrame: ((FaceFrame) -> Unit)? = null,
    private val onFaceTracked: (
        isQualified: Boolean,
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
        /** null = chưa xét (chưa cười/mở mắt hoặc chống giả mạo tắt); true/false = kết luận mặt thật. */
        isLive: Boolean?
    ) -> Unit
) : ImageAnalysis.Analyzer {

    private val options = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
        .build()

    private val detector = FaceDetection.getClient(options)
    private val main = Handler(Looper.getMainLooper())
    private val recentScores = ArrayDeque<Float>()

    // ---- Đo độ trễ đầu cuối (chỉ khi FaceMissionConfig.TIMING_LOG) ----
    private var frameIdx = 0L
    private var firstFrameNs = 0L
    private var hasFace = false
    private var poseOkFrame = false
    private var ranFas = false
    private var bitmapNs = 0L
    private var lastScore = Float.NaN
    private var lastLive: Boolean? = null

    @ExperimentalGetImage
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        val tStart = System.nanoTime()
        var mlkitNs = 0L
        hasFace = false; poseOkFrame = false; ranFas = false
        bitmapNs = 0L; lastScore = Float.NaN; lastLive = null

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
            onFrame?.let { cb -> main.post { cb(FaceFrame(faces?.size ?: 0, face?.boundingBox, finalWidth, finalHeight)) } }

            if (face == null) {
                recentScores.clear()
                post(false, 0f, 0f, 0f, null, null, null, 0f, 0f, finalWidth, finalHeight, FaceExtraPoints(), null)
                return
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

            val poseOk = avgEar >= FaceMissionConfig.THRESHOLD_EAR &&
                    smileProb >= FaceMissionConfig.THRESHOLD_SMILE

            // Chỉ chấm chống giả mạo khi đã cười + mở mắt: tiết kiệm pin và đó là lúc duy nhất cần chặn.
            // Mất tư thế thì xoá cửa sổ, để không mang điểm "thật" cũ sang một khuôn mặt khác đưa vào sau.
            poseOkFrame = poseOk
            if (!poseOk) recentScores.clear()
            val isLive: Boolean? = if (poseOk && liveness != null) checkLive(imageProxy, rotation, face.boundingBox) else null
            lastLive = isLive
            val isQualified = poseOk && isLive != false

            post(
                isQualified, leftEye, rightEye, smileProb,
                face.getLandmark(FaceLandmark.LEFT_EYE)?.position,
                face.getLandmark(FaceLandmark.RIGHT_EYE)?.position,
                face.getLandmark(FaceLandmark.MOUTH_BOTTOM)?.position,
                face.boundingBox.width().toFloat(), face.headEulerAngleZ,
                finalWidth, finalHeight, extraPoints, isLive
            )
        } finally {
            if (FaceMissionConfig.TIMING_LOG) {
                val totalNs = System.nanoTime() - tStart
                logTiming(imageProxy, tStart, finalWidth, finalHeight, mlkitNs, totalNs)
            }
            imageProxy.close()
        }
    }

    /**
     * Một dòng CSV mỗi khung, tag FAS_DO. Cột:
     * i, t_ms (từ khung đầu), rong, cao, co_mat, tu_the_ok, chay_fas,
     * mlkit_ms, bitmap_ms (toBitmap + xoay), cat_ms (cắt + chuẩn hoá), mo_hinh_ms, tong_ms,
     * p_live, tb_cua_so, n_cua_so, ket_luan (1/0/-), luma_khung (0–255), luma_mat (0–255)
     * Đo luma sau khi đã chốt tong_ms nên không tính vào độ trễ.
     */
    private fun logTiming(imageProxy: ImageProxy, tStart: Long, w: Int, h: Int, mlkitNs: Long, totalNs: Long) {
        if (frameIdx == 0L) {
            firstFrameNs = tStart
            Log.i(TIMING_TAG, "HEADER,i,t_ms,rong,cao,co_mat,tu_the_ok,chay_fas,mlkit_ms,bitmap_ms,cat_ms," +
                    "mo_hinh_ms,tong_ms,p_live,tb_cua_so,n_cua_so,ket_luan,luma_khung,luma_mat," +
                    "tau=${LivenessChecker.THRESHOLD},luong=${LivenessChecker.NUM_THREADS}")
        }
        val ms = { ns: Long -> "%.3f".format(java.util.Locale.US, ns / 1e6) }
        val checker = liveness
        val prep = if (ranFas && checker != null) checker.lastPrepNs else 0L
        val infer = if (ranFas && checker != null) checker.lastInferNs else 0L
        val faceLuma = if (ranFas && checker != null) "%.1f".format(java.util.Locale.US, checker.lastFaceLuma) else ""
        val mean = if (recentScores.isNotEmpty()) "%.5f".format(java.util.Locale.US, recentScores.average()) else ""
        val p = if (ranFas && !lastScore.isNaN()) "%.5f".format(java.util.Locale.US, lastScore) else ""
        val live = when (lastLive) { true -> "1"; false -> "0"; null -> "-" }
        Log.i(
            TIMING_TAG,
            listOf(
                frameIdx, ms(tStart - firstFrameNs), w, h,
                if (hasFace) 1 else 0, if (poseOkFrame) 1 else 0, if (ranFas) 1 else 0,
                ms(mlkitNs), ms(if (ranFas) bitmapNs else 0L), ms(prep), ms(infer), ms(totalNs),
                p, mean, recentScores.size, live,
                "%.1f".format(java.util.Locale.US, frameLuma(imageProxy)), faceLuma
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

    /**
     * Trả về true/false khi đã đủ khung để kết luận; trước đó (vài khung đầu) trả false
     * để không cộng điểm cho tới khi mô hình xác nhận.
     */
    private fun checkLive(imageProxy: ImageProxy, rotation: Int, box: Rect): Boolean {
        val checker = liveness ?: return true
        val score = try {
            val tb = System.nanoTime()
            val upright = imageProxy.toBitmap().rotated(rotation)
            bitmapNs = System.nanoTime() - tb
            checker.score(upright, box).also { upright.recycle(); ranFas = true; lastScore = it }
        } catch (e: Exception) {
            Log.w(TAG, "Lỗi chấm chống giả mạo, bỏ qua khung này", e)
            return recentScores.isNotEmpty() && recentScores.average() >= LivenessChecker.THRESHOLD
        }
        recentScores.addLast(score)
        while (recentScores.size > FaceMissionConfig.LIVENESS_WINDOW) recentScores.removeFirst()
        val mean = recentScores.average()
        Log.d(TAG, "p_that=%.4f tb%d=%.4f tau=%.4f".format(score, recentScores.size, mean, LivenessChecker.THRESHOLD))
        if (recentScores.size < FaceMissionConfig.LIVENESS_MIN_FRAMES) return false
        return mean >= LivenessChecker.THRESHOLD
    }

    private fun Bitmap.rotated(degrees: Int): Bitmap {
        if (degrees == 0) return this
        val m = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(this, 0, 0, width, height, m, true).also { if (it !== this) recycle() }
    }

    private fun post(
        isQualified: Boolean, l: Float, r: Float, s: Float,
        le: PointF?, re: PointF?, mo: PointF?,
        fw: Float, rz: Float, w: Int, h: Int, extra: FaceExtraPoints, isLive: Boolean?
    ) {
        main.post { onFaceTracked(isQualified, l, r, s, le, re, mo, fw, rz, w, h, extra, isLive) }
    }

    private companion object {
        const val TAG = "FaceMissionAnalyzer"
        const val TIMING_TAG = "FAS_DO"
    }
}
