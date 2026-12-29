package com.ldlywt.note.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.gentleFloat
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme

@Composable
fun EmptyComponent(
    modifier: Modifier = Modifier.fillMaxSize(),
    text: String = "NoThing ~"
) {
    val tokens = LocalDensityTokens.current
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.motionEnter(kind = MotionEnterKind.Up, durationMs = Motion.Standard),
        ) {
            // 空状态插画轻浮（克制循环）
            Image(
                painter = painterResource(id = R.drawable.ic_empty),
                contentDescription = null,
                modifier = Modifier.gentleFloat(),
            )
            Spacer(modifier = Modifier.height(tokens.spaceM))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge.copy(color = SaltTheme.colors.subText, fontWeight = FontWeight.Normal, fontSize = 14.sp)
            )
        }
    }
}