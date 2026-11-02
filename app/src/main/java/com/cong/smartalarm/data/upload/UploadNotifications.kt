package com.cong.smartalarm.data.upload

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import java.util.Locale

/** Thông báo của việc gửi clip: một thông báo tiến độ (gắn với foreground service) và một thông báo kết quả. */
object UploadNotifications {
    private const val Channel = "contribution_upload"
    const val ProgressId = 4101
    private const val ResultId = 4102

    fun progress(context: Context, sent: Long, total: Long): Notification {
        ensureChannel(context)
        val percent = if (total > 0) (sent * 100 / total).toInt().coerceIn(0, 100) else 0
        return NotificationCompat.Builder(context, Channel)
            .setSmallIcon(android.R.drawable.stat_sys_upload)
            .setContentTitle("Đang gửi clip đóng góp")
            .setContentText("$percent% · ${megabytes(sent)} / ${megabytes(total)} MB")
            .setProgress(100, percent, total <= 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openApp(context))
            .build()
    }

    /** Báo kết quả khi người dùng đã rời app. Không có quyền thông báo thì bỏ qua. */
    fun result(context: Context, title: String, text: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, Channel)
            .setSmallIcon(android.R.drawable.stat_sys_upload_done)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(openApp(context))
            .build()
        context.getSystemService(NotificationManager::class.java).notify(ResultId, notification)
    }

    fun megabytes(bytes: Long): String = String.format(Locale("vi"), "%.1f", bytes / 1_048_576.0)

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(Channel) != null) return
        manager.createNotificationChannel(
            NotificationChannel(Channel, "Gửi dữ liệu đóng góp", NotificationManager.IMPORTANCE_LOW)
        )
    }

    private fun openApp(context: Context): PendingIntent? {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        return PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }
}
