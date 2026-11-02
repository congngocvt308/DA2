package com.cong.smartalarm.feature.museum.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.cong.smartalarm.core.database.entity.PictureEntity
import com.cong.smartalarm.core.designsystem.component.StickerBody
import com.cong.smartalarm.core.designsystem.component.StickerDisplay
import com.cong.smartalarm.core.designsystem.component.sticker
import com.cong.smartalarm.core.designsystem.theme.Sticker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Chú thích dưới ảnh: mô tả người dùng đặt (mặc định là giờ chụp "HH:mm"), trống thì lấy giờ chụp. */
fun PictureEntity.caption(): String =
    description?.takeIf { it.isNotBlank() }
        ?: SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(createdAt))

/** Ảnh nổi bật (mới nhất): polaroid kem lớn nghiêng 3°, nhãn "Mới nhất" màu đào ở góc. */
@Composable
fun FeaturedPolaroidCard(
    picture: PictureEntity,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier.rotate(3f)) {
        Polaroid(
            picture = picture,
            onClick = onCardClick,
            padding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
            radius = 8.dp,
            shadow = 5.dp,
            captionSize = 26,
            modifier = Modifier.width(236.dp)
        )
        Text(
            "Mới nhất",
            style = StickerBody,
            color = Sticker.InkText,
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier
                .offset(x = (-14).dp, y = (-12).dp)
                .rotate(-10f)
                .sticker(RoundedCornerShape(12.dp), Sticker.Peach, shadow = 0.dp)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/** Polaroid nhỏ trong lưới 3 cột. */
@Composable
fun SmallPolaroid(
    picture: PictureEntity,
    rotation: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Polaroid(
        picture = picture,
        onClick = onClick,
        padding = PaddingValues(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 2.dp),
        radius = 6.dp,
        shadow = 3.dp,
        captionSize = 16,
        modifier = modifier.rotate(rotation)
    )
}

@Composable
private fun Polaroid(
    picture: PictureEntity,
    onClick: () -> Unit,
    padding: PaddingValues,
    radius: Dp,
    shadow: Dp,
    captionSize: Int,
    modifier: Modifier
) {
    val shape = RoundedCornerShape(radius)
    Column(
        modifier
            .sticker(shape, Sticker.Cream, shadow = shadow)
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(padding)
    ) {
        AsyncImage(
            model = picture.imageUri,
            contentDescription = picture.caption(),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(radius / 2))
                .background(Sticker.Lavender)
        )
        Text(
            picture.caption(),
            style = StickerDisplay,
            color = Sticker.InkText,
            fontSize = captionSize.sp,
            lineHeight = (captionSize + 4).sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
        )
    }
}
