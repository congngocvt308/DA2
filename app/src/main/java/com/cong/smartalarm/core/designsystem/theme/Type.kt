package com.cong.smartalarm.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.cong.smartalarm.R

@OptIn(ExperimentalTextApi::class)
private fun variableFont(res: Int, weight: Int) =
    Font(res, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

/** "Wellness Calm": Lora (tiêu đề, nét cong hữu cơ) + Raleway (nội dung). Cả hai hỗ trợ tiếng Việt. */
val Lora = FontFamily(
    variableFont(R.font.lora, 400),
    variableFont(R.font.lora, 500),
    variableFont(R.font.lora, 600),
    variableFont(R.font.lora, 700)
)

val Raleway = FontFamily(
    variableFont(R.font.raleway, 300),
    variableFont(R.font.raleway, 400),
    variableFont(R.font.raleway, 500),
    variableFont(R.font.raleway, 600),
    variableFont(R.font.raleway, 700),
    variableFont(R.font.raleway, 800)
)

/** Chữ tròn, dày cho các màn "đánh thức" (chuông reo, hoàn thành) theo thiết kế. */
val Nunito = FontFamily(
    variableFont(R.font.nunito, 600),
    variableFont(R.font.nunito, 700),
    variableFont(R.font.nunito, 800),
    variableFont(R.font.nunito, 900)
)

/** Màn Đóng góp dữ liệu (thiết kế "Dong gop du lieu v2"). Bản tĩnh từng độ đậm: font gốc không có bản variable. */
val BeVietnamPro = FontFamily(
    Font(R.font.be_vietnam_pro_regular, FontWeight.Normal),
    Font(R.font.be_vietnam_pro_medium, FontWeight.Medium),
    Font(R.font.be_vietnam_pro_semibold, FontWeight.SemiBold),
    Font(R.font.be_vietnam_pro_bold, FontWeight.Bold),
    Font(R.font.be_vietnam_pro_extrabold, FontWeight.ExtraBold)
)

/** Chữ tiêu đề tròn, dày của phong cách sticker (thiết kế "Alarm Redesign"). */
val Baloo2 = FontFamily(
    Font(R.font.baloo2_600, FontWeight.SemiBold),
    Font(R.font.baloo2_700, FontWeight.Bold),
    Font(R.font.baloo2_800, FontWeight.ExtraBold)
)

// Raleway mặc định dùng số kiểu cổ (old-style) -> ép số thẳng hàng (lnum) để giờ báo thức dễ đọc.
// Lora vốn đã có số thẳng hàng; KHÔNG bật tnum cho Lora: tnum của Lora đổi cả dấu cách sang bản rộng
// (325 so với 263 đơn vị) làm tiêu đề bị giãn chữ.
private fun numeralsFor(family: FontFamily): String? = if (family == Raleway) "lnum" else null

private fun TextStyle.calm(family: FontFamily, minWeight: FontWeight = FontWeight.Normal) = copy(
    fontFamily = family,
    fontFeatureSettings = numeralsFor(family),
    fontWeight = maxOf(fontWeight ?: FontWeight.Normal, minWeight)
)

// Sticker: Baloo 2 cho số lớn và tiêu đề, Be Vietnam Pro cho phần còn lại.
internal val CalmTypography = Typography().let { t ->
    Typography(
        displayLarge = t.displayLarge.calm(Baloo2, FontWeight.ExtraBold),
        displayMedium = t.displayMedium.calm(Baloo2, FontWeight.ExtraBold),
        displaySmall = t.displaySmall.calm(Baloo2, FontWeight.ExtraBold),
        headlineLarge = t.headlineLarge.calm(Baloo2, FontWeight.ExtraBold),
        headlineMedium = t.headlineMedium.calm(Baloo2, FontWeight.ExtraBold),
        headlineSmall = t.headlineSmall.calm(Baloo2, FontWeight.ExtraBold),
        titleLarge = t.titleLarge.calm(Baloo2, FontWeight.ExtraBold),
        titleMedium = t.titleMedium.calm(BeVietnamPro, FontWeight.SemiBold),
        titleSmall = t.titleSmall.calm(BeVietnamPro, FontWeight.SemiBold),
        bodyLarge = t.bodyLarge.calm(BeVietnamPro),
        bodyMedium = t.bodyMedium.calm(BeVietnamPro),
        bodySmall = t.bodySmall.calm(BeVietnamPro),
        labelLarge = t.labelLarge.calm(BeVietnamPro, FontWeight.Bold),
        labelMedium = t.labelMedium.calm(BeVietnamPro, FontWeight.SemiBold),
        labelSmall = t.labelSmall.calm(BeVietnamPro, FontWeight.SemiBold)
    )
}
