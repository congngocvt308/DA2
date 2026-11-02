package com.cong.smartalarm.feature.contribution

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.core.designsystem.theme.BeVietnamPro
import com.cong.smartalarm.core.designsystem.theme.Contribute
import com.cong.smartalarm.domain.LightLevel

/** Kiểu chữ chung của các màn Đóng góp dữ liệu. */
internal val ContributeText = TextStyle(fontFamily = BeVietnamPro, color = Contribute.Text)

internal val LightLevel.color: Color
    get() = when (this) {
        LightLevel.L1 -> Contribute.Day
        LightLevel.L2 -> Contribute.Dusk
        LightLevel.L3 -> Contribute.Night
    }

internal val LightLevel.background: Color
    get() = when (this) {
        LightLevel.L1 -> Contribute.DayBg
        LightLevel.L2 -> Contribute.DuskBg
        LightLevel.L3 -> Contribute.NightBg
    }

/** Biểu tượng mức sáng trong vòng tròn màu: mặt trời / mặt trời lặn nửa vời / trăng khuyết. */
@Composable
internal fun LevelIcon(level: LightLevel, size: Dp, modifier: Modifier = Modifier) {
    Canvas(
        modifier
            .size(size)
            .background(level.background, CircleShape)
    ) {
        // Vẽ theo khung 52 của thiết kế rồi co giãn
        val k = this.size.width / 52f
        val c = Offset(this.size.width / 2, this.size.height / 2)
        when (level) {
            LightLevel.L1 -> {
                drawCircle(level.color.copy(alpha = 0.25f), radius = 14f * k, center = c)
                drawCircle(level.color, radius = 10f * k, center = c)
            }
            LightLevel.L2 -> {
                // Nửa mặt trời trên đường chân trời
                drawArc(
                    level.color, 180f, 180f, useCenter = true,
                    topLeft = Offset(c.x - 11f * k, c.y - 1.5f * k),
                    size = Size(22f * k, 22f * k)
                )
            }
            LightLevel.L3 -> rotate(-20f, pivot = c) {
                val r = 10f * k
                val moon = Path().apply { addOval(Rect(c, r)) }
                val bite = Path().apply { addOval(Rect(Offset(c.x - 6f * k, c.y - 3f * k), r)) }
                drawPath(Path.combine(PathOperation.Difference, moon, bite), level.color)
            }
        }
    }
}
