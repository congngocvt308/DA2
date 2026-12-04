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
    const val LIVENESS_WINDOW = 5       // Trung bình p_thật trên 5 lần chấm gần nhất rồi so với τ
    const val LIVENESS_MIN_FRAMES = 3   // Cần ít nhất 3 lần chấm mới kết luận

    // Pipeline hai luồng: luồng camera không chờ mô hình, mô hình chấm ở luồng nền.
    // Chưa kết luận THẬT (đang kiểm tra hoặc GIẢ): chấm ngay khi luồng nền rảnh, để có kết luận
    // trước mốc 1 s của thử thách ngắn nhất. Đã THẬT: chấm lại mỗi FAS_DUY_TRI_MS để đỡ nóng máy.
    const val FAS_DUY_TRI_MS = 200L
    // Khoá kép: chỉ thành công khi lần chấm gần nhất còn mới (chặn kiểu xác nhận bằng mặt thật rồi đổi ảnh)
    const val FAS_CON_MOI_MS = 1000L
    // Mất tư thế ngắn hơn mức này (chớp mắt, nụ cười chùng một nhịp) thì giữ nguyên điểm
    const val AN_HAN_TU_THE_MS = 300L
    // Mất mặt lâu hơn mức này thì xoá cửa sổ chấm (có thể là một khuôn mặt khác đưa vào sau)
    const val MAT_MAT_XOA_MS = 500L
    // Phòng tối: đẩy độ sáng màn hình tối đa và viền trắng quanh khung camera để chiếu sáng mặt
    const val TANG_SANG_KHI_TOI = true

    // Chế độ đo (TIMING_LOG) ở màn thử trong cài đặt: đếm số lượt đo và tự đóng sau ngần này giây
    // (cho lượt ảnh phát lại, vốn không bao giờ thành công). Không áp dụng khi chuông reo thật.
    const val DO_GIAY_TOI_DA = 8

    // Ghi thời gian từng bước mỗi khung ra logcat (tag FAS_DO) để đo độ trễ đầu cuối cho báo cáo,
    // và hiện nhãn độ sáng phòng trên khung camera. Tắt (false) trước khi phát hành.
    const val TIMING_LOG = true

    // Mức sáng theo độ sáng trung bình vùng mặt (luma 0–255), cùng thang với báo cáo:
    // mặt người thật khi sáng ≈ 110, sau phép làm tối mô phỏng ≈ 41.
    const val LUMA_SANG = 75f      // ≥ 75: phòng sáng (75 ≈ giữa 41 và 110)
    const val LUMA_RAT_TOI = 25f   // < 25: tối hơn cả vùng mô phỏng; 25–75: tối, cỡ mô phỏng
}