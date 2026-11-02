package com.cong.smartalarm.core.alarm

import android.app.*
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.cong.smartalarm.R
import com.cong.smartalarm.core.di.appContainer
import com.cong.smartalarm.MainActivity
import com.cong.smartalarm.feature.ringing.AlarmRingingActivity
import com.cong.smartalarm.feature.ringing.AlarmRingingScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AlarmService : Service() {
    private var mediaPlayer: MediaPlayer? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var isRinging = false
    // Màn reo đã hiện thì thông báo chuyển sang kênh im lặng, không còn banner che màn hình
    @Volatile private var ringingScreenShown = false
    private var label = ""
    private var alarmId = -1
    private var hasQRCodes = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_RINGING_SCREEN_SHOWN) {
            if (!isRinging) {
                stopSelf(startId)
            } else {
                ringingScreenShown = true
                notifyCurrent()
            }
            return START_NOT_STICKY
        }

        isRinging = true
        alarmId = intent?.getIntExtra("ALARM_ID", -1) ?: -1
        val ringtoneUri = intent?.getStringExtra("ALARM_URI") ?: ""
        val volume = intent?.getFloatExtra("ALARM_VOLUME", 0.7f) ?: 0.7f
        label = intent?.getStringExtra("ALARM_LABEL") ?: "Báo thức"

        // 1. Tạo notification ngay lập tức
        // Mặc định ban đầu chưa biết có QR hay không, ta cứ hiện mặc định hoặc xử lý nhanh
        val notification = createNotification()

        // 2. Gọi startForeground ngay TRƯỚC khi làm bất cứ việc gì khác
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            startForeground(1, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(1, notification)
        }

        // 3. Việc check DB để cập nhật Notification có QR hay không thì làm sau
        serviceScope.launch {
            val dao = appContainer.alarmRepository
            val qrCodeCount = if (alarmId > 0) dao.getQRLinkCountForAlarm(alarmId) else 0
            hasQRCodes = qrCodeCount > 0

            // Cập nhật lại Notification nếu cần (không bắt buộc nhưng giúp UI chuẩn hơn)
            notifyCurrent()

            val activityIntent = Intent(this@AlarmService, AlarmRingingActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                putExtra("ALARM_LABEL", label)
                putExtra("ALARM_ID", alarmId)
                putExtra("HAS_QR_CODES", hasQRCodes)
            }
            startActivity(activityIntent)
        }

        playAlarmSound(ringtoneUri, volume)
        return START_NOT_STICKY
    }

    private fun createNotificationChannel() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channelId = "ALARM_CHANNEL"
            val channelName = "Báo thức hệ thống"

            // 🚨 QUAN TRỌNG: Phải để IMPORTANCE_HIGH để màn hình có thể tự bật lên
            val importance = NotificationManager.IMPORTANCE_HIGH

            val channel = NotificationChannel(channelId, channelName, importance).apply {
                description = "Kênh dùng để hiển thị màn hình báo thức khi đang khóa"

                // Tắt tiếng mặc định của Notification vì bạn đã dùng MediaPlayer phát riêng
                setSound(null, null)

                // Cho phép hiển thị trên màn hình khóa
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC

                enableVibration(true)
            }

            // Kênh im lặng: dùng khi màn reo đã hiện, thông báo chỉ nằm trong thanh thông báo để quay lại màn reo
            val quietChannel = NotificationChannel(QUIET_CHANNEL_ID, "Báo thức đang reo", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Giữ báo thức trong thanh thông báo khi màn hình báo thức đang mở"
                setSound(null, null)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
            manager.createNotificationChannel(quietChannel)
        }
    }

    private fun notifyCurrent() {
        val notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(1, createNotification())
    }

    private fun playAlarmSound(uriString: String, volume: Float) {
        try {
            val uri = if (uriString.isNotBlank()) Uri.parse(uriString) else null

            mediaPlayer = MediaPlayer().apply {
                setDataSource(applicationContext, uri ?: android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setVolume(volume, volume)
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Trong AlarmService.kt, sửa hàm createNotification

    private fun createNotification(): Notification {
        val channelId = "ALARM_CHANNEL"

        // 🚨 ĐỔI MainActivity THÀNH AlarmRingingActivity
        val ringingIntent = Intent(this, AlarmRingingActivity::class.java).apply {
            putExtra("ALARM_LABEL", label)
            putExtra("ALARM_ID", alarmId)
            putExtra("HAS_QR_CODES", hasQRCodes)
            // Flag quan trọng để nó hiện lên ngay cả khi đang khóa
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            alarmId, // Dùng ID để tránh chồng lấn
            ringingIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (label.isBlank()) "Báo thức" else "Báo thức: $label"

        if (ringingScreenShown) {
            return NotificationCompat.Builder(this, QUIET_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText("Đang reo · chạm để mở lại")
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setSilent(true)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build()
        }

        return NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            // 🚨 Dòng này sẽ bật AlarmRingingActivity lên màn hình khóa
            .setFullScreenIntent(pendingIntent, true)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            // Lần cập nhật sau khi đọc DB (có QR hay không) không bật banner lần nữa
            .setOnlyAlertOnce(true)
            .build()
    }

    override fun onDestroy() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        /** Màn reo báo đã hiện lên: đổi thông báo sang kênh im lặng. */
        const val ACTION_RINGING_SCREEN_SHOWN = "com.cong.smartalarm.action.RINGING_SCREEN_SHOWN"
        private const val QUIET_CHANNEL_ID = "ALARM_RINGING_QUIET"
    }
}