package com.ldlywt.note.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** shared commonMain 占位 UI：桌面端空壳窗口显示此内容，证明 CMP 共享 UI 链路通。 */
@Composable
fun SharedPlaceholder() {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xFFFFF3E6)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .background(Color.White, RoundedCornerShape(16.dp))
                .padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(
                SharedInfo.APP_NAME,
                style = androidx.compose.ui.text.TextStyle(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE0651A),
                ),
            )
            BasicText(
                SharedInfo.STAGE,
                style = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, color = Color(0xFF2B1A0E)),
                modifier = Modifier.padding(top = 8.dp),
            )
            BasicText(
                "平台：${platformName()} · 数据层与页面将在后续阶段迁入 shared",
                style = androidx.compose.ui.text.TextStyle(fontSize = 12.sp, color = Color(0xFF8A6D5A)),
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
