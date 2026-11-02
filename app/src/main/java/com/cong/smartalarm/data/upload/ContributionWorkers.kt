package com.cong.smartalarm.data.upload

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.SystemClock
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.cong.smartalarm.core.di.appContainer
import java.io.IOException
import java.util.concurrent.atomic.AtomicLong

/**
 * Gửi các clip chưa gửi lên máy chủ, chạy nền dưới dạng foreground service (dataSync) có thông báo tiến độ,
 * nên tiếp tục khi người dùng thoát app hoặc tắt màn hình. Mất mạng thì WorkManager thử lại khi có mạng.
 * Mỗi clip gửi xong cả 3 file mới được đánh dấu đã gửi.
 */
class ContributionUploadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    private val repository = context.appContainer.contributionRepository

    override suspend fun getForegroundInfo(): ForegroundInfo = foregroundInfo(0, 0)

    override suspend fun doWork(): Result {
        val pending = repository.pendingUploads()
        if (pending.isEmpty()) return Result.success(workDataOf(KeyClips to 0))

        val total = pending.sumOf { clip -> clip.files.sumOf { it.length() } }
        val sent = AtomicLong(0)
        // report() được gọi từ luồng của OkHttp nên dùng biến nguyên tử
        val lastReport = AtomicLong(0)
        fun report(force: Boolean = false) {
            val now = SystemClock.elapsedRealtime()
            if (!force && now - lastReport.get() < ReportEveryMillis) return
            lastReport.set(now)
            val done = sent.get().coerceAtMost(total)
            setProgressAsync(workDataOf(KeySent to done, KeyTotal to total))
            notifyProgress(done, total)
        }

        try {
            setForeground(foregroundInfo(0, total))
        } catch (e: IllegalStateException) {
            // Android 12+ không cho mở foreground service khi app đang ở nền: vẫn gửi, chỉ là không có thông báo
        }
        report(force = true)

        return try {
            val token = repository.uploadToken()
                ?: return Result.success(workDataOf(KeyClips to 0)) // đã rút lại đồng ý
            var clips = 0
            for (clip in pending) {
                // Clip bị xoá trong lúc đang gửi thì bỏ qua
                if (clip.files.any { !it.exists() }) {
                    sent.addAndGet(clip.files.sumOf { it.length() })
                    continue
                }
                for (file in clip.files) {
                    repository.api.upload(token, clip.entity.dirName, file) { bytes ->
                        sent.addAndGet(bytes)
                        report()
                    }
                }
                repository.markUploaded(clip.entity.clipId)
                clips++
            }
            report(force = true)
            if (clips > 0) {
                UploadNotifications.result(applicationContext, "Đã gửi xong", "Đã gửi $clips clip. Cảm ơn bạn!")
            }
            Result.success(workDataOf(KeyClips to clips))
        } catch (e: ContributionApi.HttpError) {
            when (e.code) {
                401 -> {
                    // Token không còn hợp lệ (máy chủ đổi khoá): xin token mới ở lần thử sau
                    repository.clearToken()
                    if (runAttemptCount < MaxAttempts) Result.retry() else fail("Máy chủ không nhận mã của bạn")
                }
                409 -> fail("Máy chủ đã đủ 18 clip của bạn")
                in 500..599 -> if (runAttemptCount < MaxAttempts) Result.retry() else fail("Máy chủ đang lỗi, thử lại sau")
                else -> fail("Máy chủ từ chối clip (mã ${e.code})")
            }
        } catch (e: IOException) {
            // Mất mạng giữa chừng: clip đã gửi xong giữ nguyên, lần sau gửi tiếp phần còn lại
            Result.retry()
        }
    }

    private fun fail(message: String): Result {
        UploadNotifications.result(applicationContext, "Gửi clip chưa xong", message)
        return Result.failure(workDataOf(KeyError to message))
    }

    private fun notifyProgress(sent: Long, total: Long) {
        applicationContext.getSystemService(android.app.NotificationManager::class.java)
            .notify(UploadNotifications.ProgressId, UploadNotifications.progress(applicationContext, sent, total))
    }

    private fun foregroundInfo(sent: Long, total: Long): ForegroundInfo {
        val notification = UploadNotifications.progress(applicationContext, sent, total)
        return if (Build.VERSION.SDK_INT >= 29) {
            ForegroundInfo(UploadNotifications.ProgressId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(UploadNotifications.ProgressId, notification)
        }
    }

    companion object {
        const val KeySent = "sent"
        const val KeyTotal = "total"
        const val KeyClips = "clips"
        const val KeyError = "error"
        private const val ReportEveryMillis = 500L
        private const val MaxAttempts = 5
    }
}

/**
 * Xoá mọi dữ liệu đã lên máy chủ của người tham gia (nút Hủy, hoặc Rút lại đồng ý). Thử lại khi mất mạng.
 * Rút lại đồng ý truyền token qua [KeyToken] vì lúc đó mã trong máy đã bị xoá.
 */
class ContributionDeleteWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    private val repository = context.appContainer.contributionRepository

    override suspend fun doWork(): Result {
        val token = inputData.getString(KeyToken) ?: repository.existingToken()
        if (token == null) {
            // Chưa từng gửi gì lên máy chủ
            repository.markAllNotUploaded()
            return Result.success()
        }
        return try {
            repository.api.deleteAll(token)
            repository.markAllNotUploaded()
            Result.success()
        } catch (e: ContributionApi.HttpError) {
            if (e.code in 500..599) Result.retry()
            else Result.failure(workDataOf(ContributionUploadWorker.KeyError to "Không xoá được dữ liệu trên máy chủ (mã ${e.code})"))
        } catch (e: IOException) {
            Result.retry()
        }
    }

    companion object {
        const val KeyToken = "token"
    }
}
