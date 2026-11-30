package com.cong.smartalarm.domain

import kotlin.math.log10

/**
 * Tập dữ liệu kiểm thử của đồ án chia theo ô: loại mẫu × mức sáng (báo cáo tuần 2).
 * Mỗi ô cần [ClipsPerCell] clip của mỗi người tham gia.
 */
const val ClipsPerCell = 2

/** Loại mẫu: mặt thật, hoặc tấn công bằng ảnh in / điện thoại khác hiện mặt mình để tắt báo thức. */
enum class ClipKind(val id: String, val title: String, val caption: String, val instruction: String) {
    Real("real", "Mặt thật", "Tự thu khi bạn tắt báo thức", "Nhìn thẳng vào khung và mỉm cười."),
    Print(
        "print", "Ảnh in", "Ảnh in khuôn mặt bạn",
        "Đưa ảnh in khuôn mặt bạn vào khung như khi tắt báo thức, giữ ảnh phẳng. Mặt thật của bạn để ngoài khung"
    ),
    Screen(
        "screen", "Điện thoại khác", "Màn hình hiện ảnh hoặc video mặt bạn",
        "Đưa màn hình điện thoại khác đang hiện mặt bạn vào khung. Mặt thật của bạn để ngoài khung"
    );

    companion object {
        fun of(id: String): ClipKind? = entries.firstOrNull { it.id == id }
    }
}

/** Phòng đang thế nào so với mức sáng cần đạt. [OutOfRange] = tối hơn 1 lux, camera không nhận diện được. */
enum class LightStatus { Ok, TooBright, TooDark, OutOfRange }

/**
 * Ba mức sáng của bộ đánh giá: L1 > 100 lux, L2 10–100 lux, L3 1–10 lux; dưới 1 lux nằm ngoài phạm vi.
 * Người dùng không đọc lux: mỗi mức đi kèm thời điểm trong ngày dễ đạt được mức đó.
 */
enum class LightLevel(val id: String, val title: String, val whenToRecord: String) {
    L1("L1", "Sáng", "6h–17h, hoặc bật đèn"),
    L2("L2", "Tối vừa", "17h–19h, hoặc đèn ngủ"),
    L3("L3", "Rất tối", "Sau 22h, tắt đèn");

    fun statusFor(lux: Float): LightStatus {
        val now = forLux(lux)
        return when {
            now == this -> LightStatus.Ok
            now == null -> LightStatus.OutOfRange
            now.ordinal < ordinal -> LightStatus.TooBright
            else -> LightStatus.TooDark
        }
    }

    companion object {
        fun of(id: String): LightLevel? = entries.firstOrNull { it.id == id }

        /** Mức sáng ứng với [lux]; null khi tối hơn 1 lux (ngoài phạm vi đồ án). */
        fun forLux(lux: Float): LightLevel? = when {
            lux > 100f -> L1
            lux >= 10f -> L2
            lux >= 1f -> L3
            else -> null
        }

        /**
         * Vị trí 0..1 của [lux] trên thanh Sáng → Tối chia ba đoạn đều (L1 | L2 | L3), thang log:
         * 1000 lux ở mép trái, 100 và 10 lux ở hai vạch chia, 1 lux ở mép phải.
         */
        fun meterPosition(lux: Float): Float =
            ((3f - log10(lux.coerceIn(1f, 1000f))) / 3f).coerceIn(0f, 1f)
    }
}
