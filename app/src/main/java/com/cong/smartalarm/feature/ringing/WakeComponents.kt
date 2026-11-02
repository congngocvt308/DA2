package com.cong.smartalarm.feature.ringing

import android.app.Activity
import android.view.Window
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.cong.smartalarm.core.designsystem.theme.Wake
import java.util.WeakHashMap

/** Nhiệm vụ phải làm để tắt báo thức: tên hiện trên màn reo + câu chúc trên màn hoàn thành. */
enum class WakeMission(val title: String?, val cheer: String) {
    Smile("Thử thách nụ cười", "Nụ cười đẹp lắm. Chúc bạn một ngày thật vui."),
    Quiz("Trả lời câu hỏi", "Đầu óc tỉnh táo rồi đó. Chúc bạn một ngày thật vui."),
    Qr("Quét mã QR", "Bạn đã rời giường rồi. Chúc bạn một ngày thật vui."),
    /** Không có nhiệm vụ: màn reo hiện tên báo thức. */
    None(null, "Chúc bạn một ngày thật vui.")
}

/** Nền trời kem đào của màn reo / màn hoàn thành. */
fun Modifier.wakeSky(): Modifier = background(
    Brush.verticalGradient(0f to Wake.SkyTop, 0.55f to Wake.SkyMid, 1f to Wake.SkyBottom)
)

/** Màu thanh hệ thống trước khi màn đánh thức đầu tiên mở, kèm số màn đang giữ thanh trên cửa sổ đó. */
private class SavedBars(val status: Int, val nav: Int, val lightStatus: Boolean, val lightNav: Boolean) {
    var users = 0
}

private val savedBars = WeakHashMap<Window, SavedBars>()

/** Thanh hệ thống sáng của màn hoàn thành (trời kem đào). */
@Composable
fun LightSystemBars(top: Color = Wake.SkyTop, bottom: Color = Wake.SkyBottom) =
    WakeSystemBars(top, bottom, lightStatus = true, lightNav = true)

/**
 * Activity chứa màn reo còn có quiz / quét mặt theo màu chung của app, nên chỉ đổi thanh hệ thống
 * khi màn đánh thức đang hiện và trả lại như cũ khi rời đi.
 * Đếm số màn đang giữ thanh hệ thống: khi màn reo chuyển sang màn hoàn thành, màn mới vào trước màn cũ rời đi,
 * nên chỉ trả màu cũ khi màn cuối cùng đóng.
 * @param lightStatus true = biểu tượng thanh trạng thái tối (đặt trên nền sáng).
 */
@Suppress("DEPRECATION") // statusBarColor: Android 15+ tự vẽ sau thanh hệ thống, khi đó chỉ còn đổi màu icon
@Composable
fun WakeSystemBars(top: Color, bottom: Color, lightStatus: Boolean, lightNav: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(view) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        val saved = savedBars.getOrPut(window) {
            SavedBars(
                window.statusBarColor,
                window.navigationBarColor,
                controller.isAppearanceLightStatusBars,
                controller.isAppearanceLightNavigationBars
            )
        }
        saved.users++
        window.statusBarColor = top.toArgb()
        window.navigationBarColor = bottom.toArgb()
        controller.isAppearanceLightStatusBars = lightStatus
        controller.isAppearanceLightNavigationBars = lightNav
        onDispose {
            saved.users--
            if (saved.users == 0) {
                savedBars.remove(window)
                window.statusBarColor = saved.status
                window.navigationBarColor = saved.nav
                controller.isAppearanceLightStatusBars = saved.lightStatus
                controller.isAppearanceLightNavigationBars = saved.lightNav
            }
        }
    }
}

/** Nút viên thuốc của màn hoàn thành: nền đặc hoặc chỉ có viền. */
@Composable
fun WakePillButton(
    onClick: () -> Unit,
    height: Dp,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    border: BorderStroke? = null,
    inner: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = container,
        contentColor = content,
        border = border,
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        Box(contentAlignment = Alignment.Center) { inner() }
    }
}

