package com.cong.smartalarm.feature.contribution

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.cong.smartalarm.R

/**
 * Màn đồng ý dạng chiếu chỉ (thiết kế "Dong gop du lieu v3", màn 00): hai trục gỗ hai bên, khung viền sọc,
 * giấy vàng có chữ 詔 chìm, 6 điều khoản đánh số 一…六 và ấn đỏ "大哥之寶".
 * Font Noto Serif / Noto Serif TC chỉ chứa đúng các chữ dùng ở đây (res/font), đổi chữ thì phải lấy lại font.
 */
private val EdictSerif = FontFamily(
    Font(R.font.noto_serif_extrabold, FontWeight.ExtraBold),
    Font(R.font.noto_serif_bold_italic, FontWeight.Bold, FontStyle.Italic)
)
private val EdictHan = FontFamily(Font(R.font.noto_serif_tc_black, FontWeight.Black))

private object Edict {
    val Ink = Color(0xFF180904)
    val SubInk = Color(0xFF44250C)
    val Red = Color(0xFFBE0004)
    val SealGold = Color(0xFFF5CB70)
    val Watermark = Color(0xFF9B4B00).copy(alpha = 0.12f)
    val Cap = listOf(Color(0xFF030101), Color(0xFF3C302B), Color(0xFF0D0806), Color(0xFF010000))
    val Neck = listOf(Color(0xFF633F0C), Color(0xFFD1A84B), Color(0xFF633F0C))
    val Rod = listOf(Color(0xFF793900), Color(0xFFD59800), Color(0xFFFADC7D), Color(0xFFD19000), Color(0xFF6B2F00))
    val RodLine = Color(0xFF511A00).copy(alpha = 0.35f)
    val StripeA = Color(0xFFAE5600)
    val StripeB = Color(0xFFD08600)
    val EdgeShade = Color(0xFF270E01).copy(alpha = 0.6f)
    val PaperCenter = Color(0xFFFACB39)
    val PaperMid = Color(0xFFE5A300)
    val PaperEdge = Color(0xFFBD6700)
    val Glow = Color(0xFFFFEE8E)
    val Stain = Color(0xFFAB5900)
    val Fiber = Color(0xFF6D3800).copy(alpha = 0.06f)
    val Burn = Color(0xFF763000)
}

private val Terms = listOf(
    "一" to ("Chỉ quay hình, không ghi âm" to "Khung có cả phòng, dọn xíu nhé"),
    "二" to ("Nằm trong máy" to "Không lọt vào thư viện ảnh"),
    "三" to ("Bấm Gửi mới bay đi" to "Lên Cloudflare, châu Á – Thái Bình Dương"),
    "四" to ("Ẩn danh" to "Không tên, chỉ một mã ngẫu nhiên"),
    "五" to ("Xong đồ án là xoá" to "Máy chủ dọn sạch"),
    "六" to ("Đổi ý lúc nào cũng được" to "Xoá hoặc rút lại, kể cả trên máy chủ")
)

@Composable
internal fun ConsentEdict(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth()) {
        EdictPaper(Modifier.padding(horizontal = 22.dp, vertical = 20.dp))
        // Hai trục cao bằng cả cuộn (giấy + phần trục thò ra trên dưới)
        Row(Modifier.matchParentSize()) {
            Roller()
            Spacer(Modifier.weight(1f))
            Roller()
        }
    }
}

/** Trục gỗ: đầu đen, cổ đồng, thân vàng có vân ngang. */
@Composable
private fun Roller() {
    Column(Modifier.width(30.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
        RollerCap(top = true)
        Box(Modifier.size(6.dp).background(Brush.horizontalGradient(Edict.Neck)))
        Box(
            Modifier
                .weight(1f)
                .width(24.dp)
                .shadow(6.dp, RoundedCornerShape(3.dp))
                .background(Brush.horizontalGradient(0f to Edict.Rod[0], 0.25f to Edict.Rod[1], 0.4f to Edict.Rod[2], 0.6f to Edict.Rod[3], 1f to Edict.Rod[4]), RoundedCornerShape(3.dp))
                .drawBehind {
                    val step = 24.dp.toPx()
                    val line = 2.dp.toPx()
                    var y = 22.dp.toPx()
                    while (y < size.height) {
                        drawRect(Edict.RodLine, topLeft = Offset(0f, y), size = androidx.compose.ui.geometry.Size(size.width, line))
                        y += step
                    }
                }
        )
        Box(Modifier.size(6.dp).background(Brush.horizontalGradient(Edict.Neck)))
        RollerCap(top = false)
    }
}

@Composable
private fun RollerCap(top: Boolean) {
    val shape = if (top) RoundedCornerShape(9.dp, 9.dp, 4.dp, 4.dp) else RoundedCornerShape(4.dp, 4.dp, 9.dp, 9.dp)
    Box(
        Modifier
            .size(width = 30.dp, height = 20.dp)
            .shadow(3.dp, shape)
            .background(Brush.horizontalGradient(0f to Edict.Cap[0], 0.35f to Edict.Cap[1], 0.6f to Edict.Cap[2], 1f to Edict.Cap[3]), shape)
    )
}

@Composable
private fun EdictPaper(modifier: Modifier) {
    // Khung viền sọc chéo 45°, mỗi sọc 4dp
    Box(
        modifier
            .fillMaxWidth()
            .shadow(10.dp, RectangleShape)
            .drawBehind {
                val period = 8.dp.toPx() / 1.4142f
                drawRect(
                    Brush.linearGradient(
                        0f to Edict.StripeA, 0.5f to Edict.StripeA, 0.5f to Edict.StripeB, 1f to Edict.StripeB,
                        start = Offset.Zero, end = Offset(period, period), tileMode = TileMode.Repeated
                    )
                )
                // Bóng của trục đổ lên hai mép
                val reach = 8.dp.toPx()
                drawRect(Brush.horizontalGradient(listOf(Edict.EdgeShade, Color.Transparent), startX = 0f, endX = reach), size = size.copy(width = reach))
                drawRect(
                    Brush.horizontalGradient(listOf(Color.Transparent, Edict.EdgeShade), startX = size.width - reach, endX = size.width),
                    topLeft = Offset(size.width - reach, 0f), size = size.copy(width = reach)
                )
            }
            .padding(6.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .drawBehind { drawPaper() }
                .border(1.dp, Edict.Burn.copy(alpha = 0.6f))
                .padding(12.dp)
        ) {
            Text(
                "詔",
                style = TextStyle(fontFamily = EdictHan, fontWeight = FontWeight.Black, fontSize = 220.sp, lineHeight = 220.sp, color = Edict.Watermark),
                modifier = Modifier.align(Alignment.Center)
            )
            EdictText()
        }
    }
}

/** Giấy vàng: nền loang tròn, vài vệt sáng / sạm, thớ giấy mảnh và mép sạm như lửa hơ. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPaper() {
    val w = size.width
    val h = size.height
    val c = Offset(w * 0.5f, h * 0.45f)
    drawRect(
        Brush.radialGradient(0f to Edict.PaperCenter, 0.55f to Edict.PaperMid, 1f to Edict.PaperEdge, center = c, radius = maxOf(w, h) * 0.62f)
    )
    fun spot(x: Float, y: Float, color: Color, reach: Float) =
        drawRect(Brush.radialGradient(listOf(color, Color.Transparent), center = Offset(w * x, h * y), radius = maxOf(w, h) * reach))
    spot(0.18f, 0.22f, Edict.Glow.copy(alpha = 0.55f), 0.30f)
    spot(0.80f, 0.70f, Edict.Glow.copy(alpha = 0.40f), 0.32f)
    spot(0.70f, 0.15f, Edict.Stain.copy(alpha = 0.25f), 0.25f)
    spot(0.25f, 0.85f, Edict.Stain.copy(alpha = 0.30f), 0.28f)
    // Thớ giấy: kẻ ngang trắng mờ, kẻ dọc nâu mờ, cách 3px
    var y = 0f
    while (y < h) { drawRect(Color.White.copy(alpha = 0.05f), Offset(0f, y), androidx.compose.ui.geometry.Size(w, 1f)); y += 3f }
    var x = 0f
    while (x < w) { drawRect(Edict.Fiber, Offset(x, 0f), androidx.compose.ui.geometry.Size(1f, h)); x += 3f }
    // Mép sạm vào trong 26dp
    val burn = 26.dp.toPx()
    val edge = Edict.Burn.copy(alpha = 0.5f)
    drawRect(Brush.verticalGradient(listOf(edge, Color.Transparent), 0f, burn), size = size.copy(height = burn))
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, edge), h - burn, h), topLeft = Offset(0f, h - burn), size = size.copy(height = burn))
    drawRect(Brush.horizontalGradient(listOf(edge, Color.Transparent), 0f, burn), size = size.copy(width = burn))
    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, edge), w - burn, w), topLeft = Offset(w - burn, 0f), size = size.copy(width = burn))
}

@Composable
private fun EdictText() {
    val han = TextStyle(fontFamily = EdictHan, fontWeight = FontWeight.Black, color = Edict.Ink)
    val italic = TextStyle(fontFamily = EdictSerif, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, color = Edict.Ink)
    Column(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("奉天承運", style = han.copy(fontSize = 19.sp, letterSpacing = 0.28.em))
            Text("Phụng thiên thừa vận, chiếu viết:", style = italic.copy(fontSize = 14.sp))
            Box(
                Modifier
                    .padding(top = 4.dp)
                    .fillMaxWidth(0.7f)
                    .height(1.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFF511A00).copy(alpha = 0.6f), Color.Transparent)))
            )
        }
        Column(Modifier.padding(top = 4.dp)) {
            Terms.forEach { (numeral, term) -> Term(numeral, term.first, term.second) }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Seal()
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("欽此", style = han.copy(fontSize = 19.sp, letterSpacing = 0.2.em))
                Text("Khâm thử.", style = italic.copy(fontSize = 13.sp))
            }
        }
    }
}

@Composable
private fun Term(numeral: String, title: String, detail: String) {
    Row(Modifier.padding(vertical = 3.dp)) {
        Text(
            numeral,
            style = TextStyle(fontFamily = EdictHan, fontWeight = FontWeight.Black, fontSize = 17.sp, color = Edict.Red, textAlign = TextAlign.Center),
            modifier = Modifier.width(22.dp)
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                title,
                style = TextStyle(fontFamily = EdictSerif, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, lineHeight = 18.sp, color = Edict.Ink)
            )
            Text(detail, style = ContributeText.copy(color = Edict.SubInk, fontSize = 12.sp, lineHeight = 16.sp))
        }
    }
}

/** Ấn đỏ "大哥之寶" (báu vật của đại ca), hơi nghiêng như đóng tay. */
@Composable
private fun Seal() {
    Box(
        Modifier
            .size(50.dp)
            .rotate(-3f)
            .alpha(0.85f)
            .border(2.5.dp, Edict.Red)
            .padding(3.dp)
            .background(Edict.Red)
    ) {
        val style = TextStyle(fontFamily = EdictHan, fontWeight = FontWeight.Black, fontSize = 15.sp, lineHeight = 15.sp, color = Edict.SealGold)
        Column(Modifier.fillMaxSize()) {
            listOf("大哥", "之寶").forEach { pair ->
                Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    pair.forEach { ch ->
                        Text(ch.toString(), style = style, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
