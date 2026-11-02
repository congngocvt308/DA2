package com.cong.smartalarm.core.designsystem.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.cong.smartalarm.core.designsystem.theme.Sticker

/** Nền gốc của cả app: bầu trời đêm → bình minh của thiết kế sticker, đứng yên. */
@Composable
fun CalmBackground(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .fillMaxSize()
            .drawBehind { drawCalmBackground(size) }
    ) { content() }
}

/** Tím đêm ở trên, tím mận từ 85%, hồng mận ở đáy. */
fun DrawScope.drawCalmBackground(canvas: Size) {
    if (canvas.width <= 0f || canvas.height <= 0f) return
    drawRect(
        Brush.verticalGradient(
            0f to Sticker.SkyTop,
            0.55f to Sticker.SkyMid,
            0.85f to Sticker.SkyLow,
            1f to Sticker.SkyBottom,
            endY = canvas.height
        ),
        size = canvas
    )
}
