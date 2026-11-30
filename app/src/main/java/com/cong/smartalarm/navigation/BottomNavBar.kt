package com.cong.smartalarm.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import com.cong.smartalarm.core.designsystem.component.TabBarScrim
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.sticker
import com.cong.smartalarm.core.designsystem.theme.Sticker

/** Chiều cao thanh điều hướng + khoảng cách tới đáy; các màn tab chừa chỗ theo số này. */
val BottomNavReserved = 68.dp + 18.dp

private val TabGap = 4.dp
private val TabBarInset = 6.dp

/** Thanh điều hướng sticker 3 tab (Báo thức / Chủ đề / Thống kê): tab đang chọn là viên vàng. */
@Composable
fun BottomNavBar(navController: NavHostController, currentRoute: String?) {
    val items = listOf("Báo thức", "Chủ đề", "Thống kê")
    val routes = listOf(Screen.ALARM_TAB, Screen.TOPIC_TAB, Screen.STATS_TAB)
    // Tab hiện tại nhận từ MainScreen: tự đọc currentBackStackEntryAsState() ở đây thì khung hình đầu là null
    // (= tab 0), nên khi thanh hiện lại sau màn con, viên vàng chạy từ "Báo thức" sang tab đúng.
    val selectedIndex = routes.indexOf(currentRoute).coerceAtLeast(0)
    val dismissOverlay = TabBarScrim.onDismiss
    val dimmed = dismissOverlay != null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 18.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .sticker(RoundedCornerShape(26.dp), Sticker.Deep, shadow = 4.dp)
                .drawWithContent {
                    drawContent()
                    // Menu nút + đang mở: thanh tối cùng màn
                    if (dimmed) drawRoundRect(Sticker.Scrim, cornerRadius = CornerRadius(26.dp.toPx()))
                }
        ) {
            // Viên vàng "giọt chất lỏng" chạy sang tab được chọn (GooeyTabIndicator.kt)
            GooeyTabIndicator(
                selectedIndex = selectedIndex,
                tabCount = items.size,
                gap = TabGap,
                inset = TabBarInset,
                modifier = Modifier.matchParentSize()
            )
        Row(Modifier.fillMaxSize().padding(TabBarInset), horizontalArrangement = Arrangement.spacedBy(TabGap)) {
            items.forEachIndexed { index, item ->
                val isSelected = selectedIndex == index
                // Chữ đổi màu khi viên vàng đã chạy được một đoạn (trễ 180 ms như thiết kế)
                val textColor by animateColorAsState(
                    if (isSelected) Sticker.InkText else Sticker.Muted,
                    tween(250, delayMillis = 180),
                    label = "tabText"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .selectable(selected = isSelected, role = Role.Tab) {
                            if (currentRoute != routes[index]) {
                                navController.navigate(routes[index]) {
                                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item,
                        style = StickerBody,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
        }
        if (dismissOverlay != null) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { dismissOverlay() }
            )
        }
    }
}
