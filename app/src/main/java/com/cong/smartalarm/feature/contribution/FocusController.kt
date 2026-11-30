package com.cong.smartalarm.feature.contribution

import android.os.SystemClock
import androidx.camera.core.Camera
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.MeteringPoint
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import org.json.JSONObject
import kotlin.math.hypot

/**
 * Lấy nét + đo sáng cho màn thu clip:
 * - Tự động theo mặt: dùng khung mặt ML Kit có sẵn, chỉ đặt lại khi mặt dịch đáng kể và không quá 1 lần/giây
 *   (đặt liên tục thì hình "thở" sáng tối).
 * - Chạm tay: lấy nét / đo sáng tại điểm chạm, tạm ngưng tự động [ManualHoldMillis].
 * - [locked] (lúc đang quay): bỏ qua cả hai để nét và độ sáng không đổi giữa clip.
 * Camera trước không có lấy nét tự động thì CameraX bỏ phần nét, vẫn đo sáng.
 */
class FocusController {
    @Volatile private var camera: Camera? = null
    @Volatile private var analysis: ImageAnalysis? = null
    @Volatile var locked = false
    @Volatile private var manualUntil = 0L
    private var lastAutoAt = 0L
    private var lastX = -1f
    private var lastY = -1f
    @Volatile private var last: Snapshot? = null

    /** Lần đặt nét gần nhất: [mode] "auto_face" (toạ độ ảnh thẳng, chưa lật) hoặc "tap" (toạ độ khung xem trước). */
    private class Snapshot(val mode: String, val x: Float, val y: Float, val atMillis: Long)

    fun attach(camera: Camera, analysis: ImageAnalysis) {
        this.camera = camera
        this.analysis = analysis
    }

    /** Gọi từ luồng analyzer cho mỗi frame. */
    fun onFace(frame: FaceFrame) {
        val cam = camera ?: return
        val use = analysis ?: return
        val box = frame.box ?: return
        if (locked || frame.faces != 1 || frame.imageWidth == 0 || frame.imageHeight == 0) return
        val now = SystemClock.elapsedRealtime()
        if (now < manualUntil || now - lastAutoAt < AutoEveryMillis) return
        val ux = box.exactCenterX() / frame.imageWidth
        val uy = box.exactCenterY() / frame.imageHeight
        if (lastX >= 0f && hypot(ux - lastX, uy - lastY) < MoveThreshold) return
        // Khung mặt nằm trong ảnh đã xoay thẳng; điểm đo của CameraX tính trên buffer chưa xoay
        val (bx, by) = when (frame.rotationDegrees) {
            90 -> uy to 1f - ux
            180 -> 1f - ux to 1f - uy
            270 -> 1f - uy to ux
            else -> ux to uy
        }
        val size = (box.width().toFloat() / frame.imageWidth).coerceIn(0.1f, 0.4f)
        val point = SurfaceOrientedMeteringPointFactory(1f, 1f, use).createPoint(bx, by, size)
        meter(cam, point)
        lastAutoAt = now
        lastX = ux
        lastY = uy
        last = Snapshot("auto_face", ux, uy, now)
    }

    /** Chạm vào khung xem trước. [nx], [ny] = vị trí chạm chuẩn hoá 0..1 trên khung (để ghi meta). Trả về false nếu đang khoá. */
    fun tap(point: MeteringPoint, nx: Float, ny: Float): Boolean {
        val cam = camera ?: return false
        if (locked) return false
        val now = SystemClock.elapsedRealtime()
        manualUntil = now + ManualHoldMillis
        lastX = -1f
        meter(cam, point)
        last = Snapshot("tap", nx, ny, now)
        return true
    }

    /** Ghi vào meta.json của clip vừa bắt đầu quay. */
    fun snapshot(): JSONObject = JSONObject().apply {
        val s = last
        if (s == null) {
            put("mode", "none")
        } else {
            put("mode", s.mode)
            put("x", s.x.toDouble())
            put("y", s.y.toDouble())
            put("coords", if (s.mode == "tap") "khung xem trước (đã lật gương), 0..1" else "ảnh phân tích đã xoay thẳng, chưa lật gương, 0..1")
            put("ms_before_start", SystemClock.elapsedRealtime() - s.atMillis)
        }
        put("locked_while_recording", true)
    }

    private fun meter(cam: Camera, point: MeteringPoint) {
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
            .disableAutoCancel()
            .build()
        runCatching { cam.cameraControl.startFocusAndMetering(action) }
    }

    private companion object {
        const val AutoEveryMillis = 1_000L
        const val ManualHoldMillis = 6_000L
        /** Tâm mặt dịch quá 8% khung thì đặt lại điểm nét. */
        const val MoveThreshold = 0.08f
    }
}
