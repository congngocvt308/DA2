package com.cong.smartalarm.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Token màu "Đêm → bình minh — sticker" (thiết kế "Alarm Redesign" 1b): nền tím đêm ngả hồng ở đáy,
 * thẻ tím than viền mực dày + bóng cứng lệch, vàng nắng cho hành động chính, tím oải hương / đào / bạc hà
 * làm màu phụ. Bảng chi tiết của phong cách nằm ở [Sticker]; Calm giữ tên cũ để mọi màn đổi theo.
 *
 * Trên nền vàng / tím nhạt / bạc hà / đỏ san hô, chữ phải là màu On* (mực tối).
 */
object Calm {
    /** Vàng nắng: nút chính, công tắc bật, tab đang chọn. */
    val Primary = Sticker.Yellow
    /** Chữ / biểu tượng đặt trên nền [Primary]. */
    val OnPrimary = Sticker.InkText
    /** Chữ đặt trên nền sáng có sẵn (giấy ảnh polaroid, khung ảnh pastel). */
    val OnLight = Sticker.InkText

    /** Chữ chính (kem). */
    val Foreground = Sticker.Cream
    /** Chữ phụ. */
    val MutedForeground = Sticker.Muted

    /** Tím oải hương: điểm nhấn phụ, cột biểu đồ. */
    val Accent = Sticker.Lilac
    /** Viền chọn, rãnh trống, chỉ báo phụ. Không dùng làm màu chữ. */
    val Subtle = Sticker.Faint
    /** Ô / hàng lõm bên trong thẻ. */
    val Raised = Sticker.Deep

    /** Bạc hà: thành công, đạt mục tiêu. */
    val Wellness = Sticker.Mint
    val WellnessText = Sticker.Mint
    val WellnessMist = Color(0xFF1F3B44)
    val OnWellness = Sticker.InkText

    /** Nền màn hình. */
    val Background = Color(0xFF1F1A42)
    /** Thẻ, dialog, thanh điều hướng. */
    val Surface = Sticker.Card
    /** Rãnh công tắc tắt, thanh tiến độ trống. */
    val Muted = Sticker.Track
    /** Viền mực của sticker. */
    val Border = Sticker.Ink

    /** Đỏ san hô (chữ, biểu tượng, nền nút xoá). */
    val Destructive = Sticker.Coral
    val DestructiveMist = Color(0xFF45253F)
    val OnDestructive = Sticker.InkText

    val Warm = Sticker.Yellow
    val WarmMist = Color(0xFF3D3352)

    /** Bóng cứng của sticker. */
    val ShadowDark = Sticker.Ink
    val ShadowLight = Color(0xFFFFFFFF)
}

/** Bảng màu đầy đủ của phong cách sticker (thiết kế "AlarmAppB"). */
object Sticker {
    /** Viền + bóng cứng. */
    val Ink = Color(0xFF0C0A1C)
    /** Chữ trên nền sáng, nền thanh điều hướng, ô lõm. */
    val InkText = Color(0xFF14112A)
    val Deep = Color(0xFF14112A)
    val Cream = Color(0xFFFFF6EC)
    val Muted = Color(0xFFB4ACD0)
    /** Chữ phụ sáng hơn trên nền gradient. */
    val Lavender = Color(0xFFD9D0F5)
    /** Số phụ của bánh xe giờ, chữ gợi ý. */
    val Dim = Color(0xFF8C84B0)
    val Wheel = Color(0xFF7E74AE)

    val Yellow = Color(0xFFFFD66B)
    val YellowShine = Color(0xFFFFF1C2)
    /** Chữ ngày tắt trên thẻ vàng. */
    val YellowDim = Color(0xFF9A8440)
    val Peach = Color(0xFFFF9F7A)
    val Lilac = Color(0xFFB9A6FF)
    val Mint = Color(0xFF7FE0B5)
    val Coral = Color(0xFFFF8A7A)

    /** Thẻ thường. */
    val Card = Color(0xFF2A2452)
    /** Nút vuông nhỏ (⋮, ×, kính lúp). */
    val Button = Color(0xFF2E2857)
    /** Thẻ báo thức đang tắt. */
    val CardOff = Color(0xFF221E40)
    /** Rãnh công tắc tắt, ô trống. */
    val Track = Color(0xFF3A3466)
    val Faint = Color(0xFF5A5390)
    val Slot = Color(0xFF4A4380)

    /** Bầu trời nền: tím đêm trên cùng → hồng mận ở đáy. */
    val SkyTop = Color(0xFF14122B)
    val SkyMid = Color(0xFF1F1A42)
    val SkyLow = Color(0xFF3A2853)
    val SkyBottom = Color(0xFF5E3B58)

    /** Lớp tối dưới menu / bottom sheet. */
    val Scrim = Color(0xA6080614)
}

/** Bộ màu sáng ấm chỉ dành cho màn chuông reo (bầu trời bình minh). */
object Dawn {
    val SkyTop = Color(0xFFFFE4C7)
    val SkyMid = Color(0xFFFFD7A8)
    val SkyHorizon = Color(0xFFFFC07A)
    val Sun = Color(0xFFFFB347)
    /** Biểu tượng mặt trời trên bề mặt sáng (đậm hơn [Sun] để thấy rõ). */
    val SunIcon = Color(0xFFD97706)
    /** Chữ chính trên nền bình minh. */
    val Text = Color(0xFF3B2412)
    /** Chữ phụ trên nền bình minh. */
    val MutedText = Color(0xFF6B4A2E)
    /** Bề mặt kính sữa trên nền bình minh. */
    val Surface = Color(0xE6FFF7ED)
}

/**
 * Màn chuông reo + màn hoàn thành (thiết kế "Màn hình chuông reo" / "Màn hình hoàn thành v2"):
 * trời sáng màu kem đào, mặt trời tròn có mặt, chữ nâu đậm.
 */
object Wake {
    val SkyTop = Color(0xFFFFE3C2)
    val SkyMid = Color(0xFFFFF3E4)
    val SkyBottom = Color(0xFFFFF8F0)
    /** Chữ chính, nút "Tắt báo thức", nét mặt của mặt trời. */
    val Ink = Color(0xFF3A2414)
    /** Chữ đặt trên nền [Ink]. */
    val OnInk = Color(0xFFFFF3E4)
    /** Ngày trên màn reo. */
    val DateText = Color(0xFFA07A5C)
    /** Câu chúc trên màn hoàn thành. */
    val BodyText = Color(0xFF8A6A52)
    /** Dòng gợi ý nhỏ dưới nút. */
    val HintText = Color(0xFFA88A72)
    val Sun = Color(0xFFFFB938)
    val SunHalo = Color(0xFFFFC56A)
    val SunGlow = Color(0xFFFFD27A)
    val Cheek = Color(0xFFFF8F7A)
    val Snore = Color(0xFFC99A6E)
    /** Chấm trước tên nhiệm vụ, thanh đếm ngược trong nút. */
    val Amber = Color(0xFFF5A623)
    val Pill = Color(0xFFFFFFFF)
    val PillShadow = Color(0xFFA06428)
    /** Viền nút "Báo lại". */
    val Outline = Color(0xFFE8CDB0)
}

/** Màn Đóng góp dữ liệu (thiết kế "Dong gop du lieu v2", oklch đổi sang sRGB). */
object Contribute {
    val Background = Color(0xFF090E1F)
    /** Thẻ đo ánh sáng, nền thanh tab. */
    val Surface = Color(0xFF141A2B)
    val Text = Color(0xFFFFFFFF)
    val Muted = Color(0xFF9CA4B8)
    val Hairline = Color(0x14FFFFFF)
    /** Vàng: số mục còn lại, tab đang chọn, nút chính. */
    val Accent = Color(0xFFFFC73A)
    /** Chữ đặt trên nền [Accent]. */
    val OnAccent = Color(0xFF0E1528)
    val TabText = Color(0xFFB5BED2)
    /** Ô nhỏ của hàng mức sáng đang thu gọn, nút gửi khi chưa có clip. */
    val Raised = Color(0xFF232A3D)
    val Zero = Color(0xFF788093)
    val Empty = Color(0x24FFFFFF)
    val Ok = Color(0xFF56DB8F)
    val Warn = Color(0xFFFFBB49)
    val Danger = Color(0xFFFF8689)
    /** Vùng sọc "ngoài phạm vi" ở cuối thanh đo sáng. */
    val StripeLight = Color(0xFF6C6F7E)
    val StripeDark = Color(0xFF3B3E4B)
    /** Lớp tối phủ quanh khung oval trên camera. */
    val Dim = Color(0x66030511)

    val Day = Color(0xFFFFC73A)
    val DayBg = Color(0xFF4A2F00)
    val Dusk = Color(0xFFFE8674)
    val DuskBg = Color(0xFF4E201E)
    val Night = Color(0xFFAA9AFC)
    val NightBg = Color(0xFF2B2654)
}

internal val CalmColorScheme = darkColorScheme(
    primary = Calm.Primary,
    onPrimary = Calm.OnPrimary,
    primaryContainer = Color(0xFF4A3E2C),
    onPrimaryContainer = Sticker.YellowShine,
    secondary = Calm.Accent,
    onSecondary = Calm.OnPrimary,
    secondaryContainer = Sticker.Track,
    onSecondaryContainer = Sticker.Lavender,
    tertiary = Calm.WellnessText,
    onTertiary = Calm.OnWellness,
    tertiaryContainer = Calm.WellnessMist,
    onTertiaryContainer = Sticker.Mint,
    // Trong suốt để thấy bầu trời sticker phía sau Scaffold
    background = Color.Transparent,
    onBackground = Calm.Foreground,
    surface = Calm.Surface,
    onSurface = Calm.Foreground,
    surfaceVariant = Calm.Raised,
    onSurfaceVariant = Calm.MutedForeground,
    surfaceTint = Color.Transparent,
    surfaceBright = Calm.Raised,
    surfaceDim = Calm.Background,
    surfaceContainerLowest = Calm.Background,
    surfaceContainerLow = Sticker.CardOff,
    surfaceContainer = Calm.Surface,
    surfaceContainerHigh = Calm.Surface,
    surfaceContainerHighest = Calm.Raised,
    inverseSurface = Calm.Foreground,
    inverseOnSurface = Calm.Background,
    inversePrimary = Sticker.YellowDim,
    // Viền ô nhập cần ≥ 3:1 trên nền thẻ
    outline = Sticker.Dim,
    outlineVariant = Calm.Border,
    error = Calm.Destructive,
    onError = Calm.OnDestructive,
    errorContainer = Calm.DestructiveMist,
    onErrorContainer = Sticker.Coral,
    scrim = Color(0xFF000000)
)
