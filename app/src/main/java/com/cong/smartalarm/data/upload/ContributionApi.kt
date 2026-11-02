package com.cong.smartalarm.data.upload

import com.cong.smartalarm.core.network.NetworkConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.Buffer
import okio.BufferedSink
import okio.ForwardingSink
import okio.buffer
import org.json.JSONObject
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Gọi Worker nhận dữ liệu đóng góp (alarm_contribution_worker). Mọi request trừ register đều kèm token
 * "<mã người tham gia>.<chữ ký>" do Worker cấp.
 */
class ContributionApi(
    private val client: OkHttpClient,
    private val baseUrl: String = NetworkConfig.CONTRIBUTION_BASE_URL
) {
    /** Máy chủ trả mã lỗi HTTP: 401 token sai, 409 đã đủ clip, 413 file quá lớn, 5xx lỗi tạm thời. */
    class HttpError(val code: Int) : IOException("HTTP $code")

    suspend fun register(participantId: String): String {
        val body = JSONObject().put("participantId", participantId).toString().toRequestBody(JsonType)
        val request = Request.Builder().url(baseUrl + "api/contribution/register").post(body).build()
        return JSONObject(execute(request)).getString("token")
    }

    /** Gửi một file của clip; [onBytes] nhận số byte vừa ghi lên mạng (gọi trên luồng của OkHttp). */
    suspend fun upload(token: String, clipDir: String, file: File, onBytes: (Long) -> Unit) {
        val url = (baseUrl + "api/contribution/upload").toHttpUrl().newBuilder()
            .addQueryParameter("clip", clipDir)
            .addQueryParameter("file", file.name)
            .build()
        val body = CountingBody(file.asRequestBody(mediaTypeOf(file.name)), onBytes)
        val request = Request.Builder().url(url).header("Authorization", "Bearer $token").post(body).build()
        execute(request)
    }

    /** Xoá mọi dữ liệu đã lên của người tham gia; trả về số file đã xoá. */
    suspend fun deleteAll(token: String): Int {
        val request = Request.Builder()
            .url(baseUrl + "api/contribution/delete")
            .header("Authorization", "Bearer $token")
            .post(ByteArray(0).toRequestBody())
            .build()
        return JSONObject(execute(request)).optInt("deleted")
    }

    /** Chạy request, huỷ được khi coroutine bị huỷ (bấm Hủy giữa lúc đang gửi). */
    private suspend fun execute(request: Request): String = suspendCancellableCoroutine { cont ->
        val call = client.newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    response.use {
                        val text = it.body?.string().orEmpty()
                        if (it.isSuccessful) cont.resume(text) else cont.resumeWithException(HttpError(it.code))
                    }
                } catch (e: IOException) {
                    cont.resumeWithException(e)
                }
            }
        })
    }

    private fun mediaTypeOf(name: String) = when {
        name.endsWith(".mp4") -> "video/mp4"
        name.endsWith(".csv") -> "text/csv"
        else -> "application/json"
    }.toMediaType()

    companion object {
        /** Ba file của một clip, đúng tên Worker chấp nhận. */
        val ClipFiles = listOf("video.mp4", "frames.csv", "meta.json")
        private val JsonType = "application/json; charset=utf-8".toMediaType()
    }
}

/** Bọc RequestBody để đếm số byte đã ghi, phục vụ thanh tiến độ. */
private class CountingBody(private val delegate: RequestBody, private val onBytes: (Long) -> Unit) : RequestBody() {
    override fun contentType() = delegate.contentType()
    override fun contentLength() = delegate.contentLength()
    override fun writeTo(sink: BufferedSink) {
        val counting = object : ForwardingSink(sink) {
            override fun write(source: Buffer, byteCount: Long) {
                super.write(source, byteCount)
                onBytes(byteCount)
            }
        }.buffer()
        delegate.writeTo(counting)
        counting.flush()
    }
}
