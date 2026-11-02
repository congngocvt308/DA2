package com.cong.smartalarm.feature.contribution

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

/** Cửa sổ lấy mức cao nhất: tay hay vật che cảm biến một lúc không kéo mức sáng phòng xuống. */
private const val AmbientWindowMillis = 3_000L

/**
 * Ánh sáng phòng (lux) từ cảm biến cạnh camera trước; null khi máy không có cảm biến hoặc chưa có số đo.
 * Cảm biến bị tay, ảnh in hay điện thoại khác che là tụt về gần 0 dù phòng vẫn sáng, nên giá trị trả về là
 * mức cao nhất trong [windowMillis] gần nhất (0 = số đo mới nhất, cập nhật liên tục).
 * [onSample] vẫn nhận mọi số đo thô (lưu vào clip).
 */
@Composable
fun rememberLux(windowMillis: Long = AmbientWindowMillis, onSample: ((Float) -> Unit)? = null): State<Float?> {
    val context = LocalContext.current
    val ambient = remember { mutableStateOf<Float?>(null) }
    val sample by rememberUpdatedState(onSample)
    // (thời điểm, lux); chỉ đọc / ghi trên luồng chính (cảm biến báo về luồng chính)
    val window = remember { ArrayDeque<Pair<Long, Float>>() }

    fun refresh(now: Long) {
        while (window.size > 1 && now - window.first().first > windowMillis) window.removeFirst()
        ambient.value = window.maxOfOrNull { it.second }
    }

    DisposableEffect(context) {
        val manager = context.getSystemService(SensorManager::class.java)
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_LIGHT)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val value = event.values[0]
                val now = SystemClock.elapsedRealtime()
                window.addLast(now to value)
                refresh(now)
                sample?.invoke(value)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (sensor != null) manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        onDispose { manager?.unregisterListener(listener) }
    }
    // Cảm biến chỉ báo khi số đo đổi: tự cắt cửa sổ để mức cũ không giữ mãi sau khi tắt đèn
    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            if (window.isNotEmpty()) refresh(SystemClock.elapsedRealtime())
        }
    }
    return ambient
}
