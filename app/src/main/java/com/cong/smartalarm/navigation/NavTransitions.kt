package com.cong.smartalarm.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.NavBackStackEntry

/**
 * Chuyển màn của NavHost.
 * - Giữa 3 tab: đổi màn ngay, không hiệu ứng — đúng thiết kế "Alarm Redesign", chuyển động chỉ nằm ở
 *   viên vàng của thanh tab (GooeyTabIndicator).
 * - Mở màn con: màn mới trượt nhẹ vào từ phải; quay lại thì ngược lại.
 */
private val TabRoutes = listOf(Screen.ALARM_TAB, Screen.TOPIC_TAB, Screen.STATS_TAB)

private const val Duration = 320
private val Ease = FastOutSlowInEasing

private typealias NavScope = AnimatedContentTransitionScope<NavBackStackEntry>

/** Cả hai đầu đều là tab (chuyển bằng thanh tab hoặc nút quay lại giữa các tab). */
private fun NavScope.betweenTabs(): Boolean =
    initialState.destination.route in TabRoutes && targetState.destination.route in TabRoutes

internal fun NavScope.navEnter(): EnterTransition =
    if (betweenTabs()) EnterTransition.None
    else slideInHorizontally(tween(Duration, easing = Ease)) { it / 5 } + fadeIn(tween(Duration))

internal fun NavScope.navExit(): ExitTransition =
    if (betweenTabs()) ExitTransition.None
    else slideOutHorizontally(tween(Duration, easing = Ease)) { -it / 8 } + fadeOut(tween(Duration / 2))

internal fun NavScope.navPopEnter(): EnterTransition =
    if (betweenTabs()) EnterTransition.None
    else slideInHorizontally(tween(Duration, easing = Ease)) { -it / 8 } + fadeIn(tween(Duration))

internal fun NavScope.navPopExit(): ExitTransition =
    if (betweenTabs()) ExitTransition.None
    else slideOutHorizontally(tween(Duration, easing = Ease)) { it / 5 } + fadeOut(tween(Duration / 2))
