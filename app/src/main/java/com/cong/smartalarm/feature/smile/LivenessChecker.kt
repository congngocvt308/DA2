package com.cong.smartalarm.feature.smile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.util.Log
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Chống giả mạo khuôn mặt bằng mô hình H5 (RIC-MobileFaceNet) của đồ án, TFLite FP32.
 *
 * Tiền xử lý phải khớp đúng lúc huấn luyện / chấm self_test (P2_self_test/danh_gia_self_test.py):
 *  1. Cắt hình vuông cạnh 1,2 × max(rộng, cao) của khung mặt ML Kit, tâm là tâm khung mặt,
 *     phần tràn ra ngoài ảnh tô đen.
 *  2. Thu về 128×128 RGB (song tuyến).
 *  3. Chuẩn hoá (x/255 − 0,5)/0,5; đầu vào NHWC [1,128,128,3] float32.
 * Đầu ra là 2 logit [giả, thật]; p_thật = softmax lấy phần tử 1.
 */
class LivenessChecker private constructor(context: Context) {

    private val interpreter: Interpreter = Interpreter(
        loadModel(context, MODEL_ASSET),
        Interpreter.Options().setNumThreads(NUM_THREADS)
    )
    private val input: ByteBuffer = ByteBuffer.allocateDirect(4 * SIZE * SIZE * 3).order(ByteOrder.nativeOrder())
    private val output = Array(1) { FloatArray(2) }
    private val pixels = IntArray(SIZE * SIZE)
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)

    /** Thời gian (ns) của lần [score] gần nhất, để đo độ trễ trong app (Mục RQ4 của báo cáo). */
    var lastPrepNs: Long = 0L
        private set
    var lastInferNs: Long = 0L
        private set
    /** Độ sáng trung bình (0–255, luma BT.601) của ảnh mặt 128×128 đưa vào mô hình ở lần gần nhất. */
    var lastFaceLuma: Float = 0f
        private set

    /** p_thật ∈ [0,1] cho khuôn mặt [face] (toạ độ trên [upright], ảnh đã xoay đứng). */
    @Synchronized
    fun score(upright: Bitmap, face: Rect): Float {
        val t0 = System.nanoTime()
        val crop = cropFace(upright, face)
        crop.getPixels(pixels, 0, SIZE, 0, 0, SIZE, SIZE)
        crop.recycle()
        input.rewind()
        var lumaSum = 0f
        for (p in pixels) {
            val r = p shr 16 and 0xFF
            val g = p shr 8 and 0xFF
            val b = p and 0xFF
            lumaSum += 0.299f * r + 0.587f * g + 0.114f * b
            input.putFloat((r / 255f - 0.5f) / 0.5f)
            input.putFloat((g / 255f - 0.5f) / 0.5f)
            input.putFloat((b / 255f - 0.5f) / 0.5f)
        }
        input.rewind()
        val t1 = System.nanoTime()
        interpreter.run(input, output)
        val t2 = System.nanoTime()
        lastPrepNs = t1 - t0
        lastInferNs = t2 - t1
        lastFaceLuma = lumaSum / pixels.size
        val (fake, live) = output[0]
        return 1f / (1f + exp(fake - live))
    }

    /** Cắt vuông 1,2× quanh khung mặt, tràn biên tô đen (như PIL.crop), rồi thu về 128×128. */
    private fun cropFace(src: Bitmap, face: Rect): Bitmap {
        val side = max(face.width(), face.height()) * CROP_SCALE
        val cx = face.exactCenterX()
        val cy = face.exactCenterY()
        val l = (cx - side / 2f).roundToInt()
        val t = (cy - side / 2f).roundToInt()
        val s = side.roundToInt().coerceAtLeast(1)

        // Bước 1: ô vuông đúng độ phân giải gốc, nền đen
        var cur = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        Canvas(cur).apply {
            drawColor(Color.BLACK)
            val srcRect = Rect(max(l, 0), max(t, 0), minOf(l + s, src.width), minOf(t + s, src.height))
            if (srcRect.width() > 0 && srcRect.height() > 0) {
                val dst = Rect(srcRect.left - l, srcRect.top - t, srcRect.right - l, srcRect.bottom - t)
                drawBitmap(src, srcRect, dst, null)
            }
        }
        // Bước 2: thu nhỏ dần một nửa để giảm răng cưa (gần với PIL bilinear có chống răng cưa)
        while (cur.width >= SIZE * 4) {
            val half = Bitmap.createScaledBitmap(cur, cur.width / 2, cur.height / 2, true)
            cur.recycle()
            cur = half
        }
        val out = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(cur, Rect(0, 0, cur.width, cur.height), Rect(0, 0, SIZE, SIZE), paint)
        cur.recycle()
        return out
    }

    companion object {
        private const val TAG = "LivenessChecker"
        /**
         * RIC-MobileFaceNet θ = 0,2, seed 42, FP32 — đúng bản đã đo 14,04 ms trong báo cáo
         * (Data/6. Xuất TFLite & Đo điện thoại/tflite_th02_do/H5_arch_fp32.tflite, xuất ở "Lần 5").
         * Bản cũ fas/h5_arch_s42_fp32.tflite là θ = 0,7, không dùng nữa.
         */
        private const val MODEL_ASSET = "fas/h5_th02_s42_fp32.tflite"
        private const val SIZE = 128
        const val CROP_SCALE = 1.2f
        const val NUM_THREADS = 4

        /**
         * Ngưỡng τ của RIC-MobileFaceNet θ = 0,2 seed 42: BPCER = 5% trên tập val điều kiện thường
         * (cột nguong của Lần 4, diem_tung_mau.csv; báo cáo ghi 0,873). Không chỉnh theo dữ liệu trên máy.
         * (τ cũ 0,9558 thuộc bản θ = 0,7.)
         */
        const val THRESHOLD = 0.8726838231086731f

        @Volatile private var instance: LivenessChecker? = null
        @Volatile private var loadFailed = false

        /** null nếu không nạp được mô hình (khi đó thử thách chạy như cũ, không chặn người dùng). */
        fun get(context: Context): LivenessChecker? {
            if (loadFailed) return null
            instance?.let { return it }
            return synchronized(this) {
                instance ?: try {
                    LivenessChecker(context.applicationContext).also { instance = it }
                } catch (e: Exception) {
                    Log.e(TAG, "Không nạp được mô hình chống giả mạo", e)
                    loadFailed = true
                    null
                }
            }
        }

        private fun loadModel(context: Context, asset: String): ByteBuffer {
            context.assets.openFd(asset).use { fd ->
                FileInputStream(fd.fileDescriptor).use { stream ->
                    return stream.channel.map(FileChannel.MapMode.READ_ONLY, fd.startOffset, fd.declaredLength)
                }
            }
        }
    }
}
