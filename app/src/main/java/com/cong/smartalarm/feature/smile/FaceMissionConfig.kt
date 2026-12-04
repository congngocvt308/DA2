package com.cong.smartalarm.feature.smile

object FaceMissionConfig {
    // Ngưỡng mở mắt (0.0: nhắm hoàn toàn -> 1.0: mở to)
    const val THRESHOLD_EAR = 0.15f

    // Ngưỡng nụ cười (0.0: mặt lạnh -> 1.0: cười hết cỡ)
    const val THRESHOLD_SMILE = 0.3f

    // Tổng điểm cần đạt để xong nhiệm vụ (Số frame đúng liên tục)
    const val TARGET_SCORE = 60f

    // Tốc độ tăng / giảm điểm
    const val SCORE_INCREMENT = 1.0f  // Điểm cộng mỗi frame làm ĐÚNG
    const val SCORE_DECREMENT = 2.0f  // Điểm trừ mỗi frame làm SAI

    // Chống giả mạo khuôn mặt (mô hình H5 của đồ án, xem LivenessChecker)
    const val LIVENESS_ENABLED = true
    const val LIVENESS_WINDOW = 5       // Trung bình p_thật trên 5 khung gần nhất rồi so với τ
    const val LIVENESS_MIN_FRAMES = 3   // Cần ít nhất 3 khung mới kết luận

    // Ghi thời gian từng bước mỗi khung ra logcat (tag FAS_DO) để đo độ trễ đầu cuối cho báo cáo.
    // Tắt (false) trước khi phát hành.
    const val TIMING_LOG = true
}