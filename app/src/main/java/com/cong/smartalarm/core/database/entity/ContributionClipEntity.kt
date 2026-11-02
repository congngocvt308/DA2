package com.cong.smartalarm.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Một clip đóng góp cho tập dữ liệu chống giả mạo khuôn mặt.
 * File thật nằm ở filesDir/contribution/[dirName]/ (video.mp4, frames.csv, meta.json); bảng này chỉ là chỉ mục
 * để checklist đếm nhanh và để sau này biết clip nào đã gửi.
 */
@Entity(tableName = "contribution_clips")
data class ContributionClipEntity(
    @PrimaryKey(autoGenerate = true) val clipId: Int = 0,
    /** real / print / screen */
    val kind: String,
    /** L1 / L2 / L3 */
    val lightLevel: String,
    /** alarm: tự thu khi tắt báo thức; capture: người dùng tự quay theo hướng dẫn */
    val source: String,
    /** Ánh sáng phòng (phân vị 90 các số đo trong clip); null khi máy không có cảm biến ánh sáng. */
    val luxAmbient: Float?,
    val dirName: String,
    val sizeBytes: Long,
    val createdAt: Long,
    val uploaded: Boolean = false
)
