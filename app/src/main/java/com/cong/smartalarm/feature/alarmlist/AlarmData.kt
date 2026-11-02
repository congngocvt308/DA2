package com.cong.smartalarm.feature.alarmlist

data class AlarmData(
    val id: Int,
    val days: String,
    val time: String,
    val label: String?,
    var isEnabled: Boolean,
    /** Mã ngày lặp "T2".."CN"; rỗng = một lần. */
    val dayCodes: Set<String> = emptySet()
)

/** Thứ tự ngày trong tuần như trên lịch Việt Nam. */
val DayOrder = listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")

/** Ô "Mặt trời mọc sau" trên đầu danh sách. */
sealed interface NextAlarmState {
    data object Loading : NextAlarmState
    data object None : NextAlarmState
    /** [text] đã định dạng, vd. "7 giờ 25 phút". */
    data class In(val text: String) : NextAlarmState
}
