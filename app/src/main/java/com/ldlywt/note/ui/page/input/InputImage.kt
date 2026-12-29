package com.ldlywt.note.ui.page.input

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.ui.theme.LocalDensityTokens

/** 圆角方形缩略图 + 右上角半透明圆形删除角标（编辑态）。 */
@Composable
fun InputImage(
    attachment: Attachment,
    isEdit: Boolean,
    delete: (path: String) -> Unit,
    onclick: () -> Unit = {}
) {
    val tokens = LocalDensityTokens.current
    Box {
        AsyncImage(
            model = attachment.path,
            contentDescription = null,
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(tokens.groupCardCorner - 4.dp))
                .clickable(enabled = !isEdit) { onclick() },
            contentScale = ContentScale.Crop
        )
        if (isEdit) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(tokens.spaceXs)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable { delete(attachment.path) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}