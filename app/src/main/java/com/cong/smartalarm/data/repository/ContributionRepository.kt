package com.cong.smartalarm.data.repository

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.cong.smartalarm.core.database.dao.ContributionDao
import com.cong.smartalarm.core.database.entity.ContributionClipEntity
import com.cong.smartalarm.data.upload.ContributionApi
import com.cong.smartalarm.data.upload.ContributionDeleteWorker
import com.cong.smartalarm.data.upload.ContributionUploadWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Đồng ý tham gia + clip đã thu cho tập dữ liệu. Clip nằm trong máy (filesDir/contribution, có .nomedia)
 * cho tới khi người dùng bấm Gửi; việc gửi và huỷ chạy nền qua WorkManager (data/upload).
 */
class ContributionRepository(
    context: Context,
    private val dao: ContributionDao,
    val api: ContributionApi
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("contribution", Context.MODE_PRIVATE)
    private val workManager by lazy { WorkManager.getInstance(appContext) }

    val root: File = File(appContext.filesDir, "contribution")

    private val _participantId = MutableStateFlow(prefs.getString(KEY_PARTICIPANT, null))
    /** Mã ngẫu nhiên tạo lúc đồng ý; null = chưa đồng ý. Không gắn với tên hay email. */
    val participantId: StateFlow<String?> = _participantId.asStateFlow()

    private val _consentVersion = MutableStateFlow(prefs.getString(KEY_CONSENT_VERSION, null))
    /** Phiên bản nội dung đồng ý người dùng đã bấm; khác [CONSENT_VERSION] thì phải đồng ý lại. */
    val acceptedConsentVersion: StateFlow<String?> = _consentVersion.asStateFlow()

    private val _allowMobileData = MutableStateFlow(prefs.getBoolean(KEY_ALLOW_MOBILE, false))
    /** Mặc định chỉ gửi qua Wi-Fi; người dùng bật thì gửi cả bằng 4G. */
    val allowMobileData: StateFlow<Boolean> = _allowMobileData.asStateFlow()

    val clips: Flow<List<ContributionClipEntity>> = dao.observeAll()

    /** Trạng thái việc gửi / huỷ (một chuỗi việc duy nhất [SYNC_WORK]). */
    val syncWork: Flow<List<WorkInfo>> by lazy { workManager.getWorkInfosForUniqueWorkFlow(SYNC_WORK) }

    val hasLightSensor: Boolean =
        appContext.getSystemService(SensorManager::class.java)?.getDefaultSensor(Sensor.TYPE_LIGHT) != null

    /** Đồng ý (lần đầu hoặc đồng ý lại nội dung mới). Giữ mã cũ nếu đã có để clip cũ vẫn cùng một người. */
    fun giveConsent() {
        val id = _participantId.value ?: UUID.randomUUID().toString()
        prefs.edit()
            .putString(KEY_PARTICIPANT, id)
            .putString(KEY_CONSENT_VERSION, CONSENT_VERSION)
            .putLong(KEY_CONSENT_AT, System.currentTimeMillis())
            .apply()
        _participantId.value = id
        _consentVersion.value = CONSENT_VERSION
    }

    /** Thư mục mới cho một clip, tên theo thời gian + loại + mức sáng để dễ đọc khi gom về máy tính. */
    fun newClipDir(kind: String, level: String?): File {
        if (!root.exists()) root.mkdirs()
        File(root, ".nomedia").takeIf { !it.exists() }?.createNewFile()
        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss_SSS", java.util.Locale.US).format(java.util.Date())
        return File(root, "${stamp}_${kind}_${level ?: "unknown"}").apply { mkdirs() }
    }

    /**
     * Xoá thư mục clip không có trong bảng (clip bị bỏ, app bị tắt giữa chừng). Bỏ qua thư mục vừa tạo:
     * có thể clip đó đang quay.
     */
    suspend fun cleanOrphans() = withContext(Dispatchers.IO) {
        val known = dao.allDirNames().toSet()
        val cutoff = System.currentTimeMillis() - 60_000
        root.listFiles()?.filter { it.isDirectory && it.name !in known && it.lastModified() < cutoff }
            ?.forEach { it.deleteRecursively() }
    }

    /**
     * Trước khi có máy chủ, nút Gửi chỉ đánh dấu "đã gửi" mà không gửi gì. Chưa có token nghĩa là chưa
     * từng gửi thật, nên mọi clip được coi là chưa gửi.
     */
    suspend fun resetLegacySentFlags() {
        if (existingToken() == null) dao.markAllNotUploaded()
    }

    suspend fun add(clip: ContributionClipEntity): Long = dao.insert(clip)

    suspend fun delete(clip: ContributionClipEntity) = withContext(Dispatchers.IO) {
        File(root, clip.dirName).deleteRecursively()
        dao.delete(clip.clipId)
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        root.deleteRecursively()
        dao.deleteAll()
    }

    /**
     * Nút "Xoá clip đã thu": xoá mọi clip trong máy và cả phần đã lên máy chủ (chạy nền), giữ đồng ý và mã
     * người tham gia để thu lại từ đầu. Chỉ xoá trong máy thì clip cũ trên máy chủ vẫn chiếm giới hạn số clip.
     */
    suspend fun clearClips() {
        val token = existingToken()
        if (token != null) enqueueDelete(token) else workManager.cancelUniqueWork(SYNC_WORK)
        deleteAll()
    }

    /**
     * Rút lại đồng ý: xoá dữ liệu trên máy chủ (chạy nền, thử lại khi có mạng), xoá mọi clip và mã người
     * tham gia; lần sau phải đồng ý lại.
     */
    suspend fun withdraw() {
        clearClips()
        prefs.edit().clear().apply()
        _participantId.value = null
        _consentVersion.value = null
        _allowMobileData.value = false
    }

    fun consentVersion(): String = prefs.getString(KEY_CONSENT_VERSION, CONSENT_VERSION) ?: CONSENT_VERSION

    fun setAllowMobileData(allow: Boolean) {
        prefs.edit().putBoolean(KEY_ALLOW_MOBILE, allow).apply()
        _allowMobileData.value = allow
    }

    /** Bấm Gửi. [restart] = đang chờ mạng mà vừa đổi Wi-Fi/4G: xếp lại với điều kiện mạng mới. */
    fun startUpload(restart: Boolean = false) {
        val network = if (_allowMobileData.value) NetworkType.CONNECTED else NetworkType.UNMETERED
        val request = OneTimeWorkRequestBuilder<ContributionUploadWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(network).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(TAG_UPLOAD)
            .build()
        val policy = if (restart) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.APPEND_OR_REPLACE
        workManager.enqueueUniqueWork(SYNC_WORK, policy, request)
    }

    /** Bấm Hủy: dừng việc gửi đang chạy và xoá phần đã lên máy chủ. Clip trong máy giữ lại để gửi sau. */
    fun cancelUpload() {
        enqueueDelete(token = null)
    }

    private fun enqueueDelete(token: String?) {
        val request = OneTimeWorkRequestBuilder<ContributionDeleteWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .setInputData(if (token != null) workDataOf(ContributionDeleteWorker.KeyToken to token) else workDataOf())
            .addTag(TAG_DELETE)
            .build()
        workManager.enqueueUniqueWork(SYNC_WORK, ExistingWorkPolicy.REPLACE, request)
    }

    /** Clip chưa gửi kèm các file có thật trên đĩa. */
    suspend fun pendingUploads(): List<PendingClip> = withContext(Dispatchers.IO) {
        dao.unsent().mapNotNull { clip ->
            val dir = File(root, clip.dirName)
            val files = ContributionApi.ClipFiles.map { File(dir, it) }.filter { it.isFile && it.length() > 0 }
            if (files.isEmpty()) null else PendingClip(clip, files)
        }
    }

    suspend fun markUploaded(clipId: Int) = dao.markUploaded(clipId)

    suspend fun markAllNotUploaded() = dao.markAllNotUploaded()

    fun existingToken(): String? = prefs.getString(KEY_TOKEN, null)

    fun clearToken() = prefs.edit().remove(KEY_TOKEN).apply()

    /** Token gửi dữ liệu; chưa có thì xin máy chủ cấp. Null khi người dùng đã rút lại đồng ý. */
    suspend fun uploadToken(): String? {
        existingToken()?.let { return it }
        val id = _participantId.value ?: return null
        val token = api.register(id)
        prefs.edit().putString(KEY_TOKEN, token).apply()
        return token
    }

    class PendingClip(val entity: ContributionClipEntity, val files: List<File>)

    companion object {
        /** Tăng khi nội dung màn đồng ý thay đổi: clip ghi lại phiên bản người dùng đã đồng ý. */
        const val CONSENT_VERSION = "2"
        const val TAG_UPLOAD = "contribution_upload"
        const val TAG_DELETE = "contribution_delete"
        private const val SYNC_WORK = "contribution_sync"
        private const val KEY_PARTICIPANT = "participant_id"
        private const val KEY_CONSENT_VERSION = "consent_version"
        private const val KEY_CONSENT_AT = "consent_at"
        private const val KEY_TOKEN = "upload_token"
        private const val KEY_ALLOW_MOBILE = "allow_mobile_data"
    }
}
