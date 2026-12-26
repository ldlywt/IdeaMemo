package com.ldlywt.note.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.db.buildAppDatabase
import com.ldlywt.note.db.desktopDataDir
import com.ldlywt.note.shared.SharedInfo
import kotlinx.coroutines.flow.collectLatest

fun main() = application {
    val state = rememberWindowState(size = DpSize(1100.dp, 750.dp))
    Window(
        onCloseRequest = ::exitApplication,
        state = state,
        title = SharedInfo.APP_NAME,
    ) {
        MaterialTheme {
            // 阶段 1：桌面端打开 shared 数据层同结构数据库，显示真实笔记计数/列表
            var notes by remember { mutableStateOf<List<NoteShowBean>?>(null) }
            var error by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(Unit) {
                try {
                    val db = buildAppDatabase()
                    db.getTagNote().getAllNoteByUpdateTime().collectLatest { notes = it }
                } catch (e: Exception) {
                    error = e.message ?: e.toString()
                }
            }
            Column(
                modifier = Modifier.fillMaxSize().background(Color(0xFFFFF3E6)).padding(24.dp)
            ) {
                Text(
                    SharedInfo.APP_NAME,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE0651A),
                )
                Text(
                    "阶段 1：数据层已进 shared（Room KMP）· 数据库目录 ${desktopDataDir().absolutePath}",
                    fontSize = 13.sp,
                    color = Color(0xFF8A6D5A),
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
                )
                when {
                    error != null -> Text("数据库打开失败：$error", color = Color(0xFFB3261E))
                    notes == null -> Text("正在打开数据库…", color = Color(0xFF2B1A0E))
                    notes!!.isEmpty() -> Text(
                        "暂无笔记（空库）。同步/导入将在后续阶段接入，届时这里会显示手机上的笔记。",
                        color = Color(0xFF2B1A0E),
                    )
                    else -> {
                        Text(
                            "共 ${notes!!.size} 条笔记",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2B1A0E),
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        LazyColumn {
                            items(notes!!) { bean ->
                                Column(
                                    modifier = Modifier.fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                        .background(Color.White, RoundedCornerShape(12.dp))
                                        .padding(14.dp)
                                ) {
                                    bean.note.noteTitle?.takeIf { it.isNotBlank() }?.let {
                                        Text(it, fontWeight = FontWeight.Bold, color = Color(0xFF2B1A0E))
                                    }
                                    Text(
                                        bean.note.content.take(200),
                                        fontSize = 14.sp,
                                        color = Color(0xFF2B1A0E),
                                    )
                                    if (bean.tagList.isNotEmpty()) {
                                        Text(
                                            bean.tagList.joinToString(" ") { it.tag },
                                            fontSize = 12.sp,
                                            color = Color(0xFFE0651A),
                                            modifier = Modifier.padding(top = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
