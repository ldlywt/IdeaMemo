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
import com.ldlywt.note.db.desktopDataDir
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.desktop.di.desktopModule
import com.ldlywt.note.di.sharedModule
import com.ldlywt.note.shared.SharedInfo
import com.ldlywt.note.shared.resources.*
import com.ldlywt.note.ui.theme.IdeaMemoTheme
import org.jetbrains.compose.resources.stringResource
import com.ldlywt.note.utils.SortTime
import kotlinx.coroutines.flow.collectLatest
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

fun main() {
    // 阶段 2：Koin DI + shared 业务层（TagNoteRepo / 同步 / AI / 偏好）
    startKoin {
        modules(sharedModule, desktopModule)
    }
    application {
    val state = rememberWindowState(size = DpSize(1100.dp, 750.dp))
    Window(
        onCloseRequest = ::exitApplication,
        state = state,
        title = SharedInfo.APP_NAME,
    ) {
        // 阶段 3：shared 主题（调色板/排印）+ CMP Resources 文案
        IdeaMemoTheme {
            // 阶段 2：经 Koin 取 shared 业务层 TagNoteRepo 显示真实笔记
            var notes by remember { mutableStateOf<List<NoteShowBean>?>(null) }
            var error by remember { mutableStateOf<String?>(null) }
            LaunchedEffect(Unit) {
                try {
                    val repo = GlobalContext.get().get<TagNoteRepo>()
                    repo.queryAllMemosFlow(SortTime.UPDATE_TIME_DESC.name)
                        .collectLatest { notes = it }
                } catch (e: Exception) {
                    error = e.message ?: e.toString()
                }
            }
            Column(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp)
            ) {
                Text(
                    stringResource(Res.string.app_name),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    "阶段 3：资源与主题已进 shared（CMP Resources/调色板/排印）· 数据目录 ${desktopDataDir().absolutePath}",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
                )
                when {
                    error != null -> Text("数据库打开失败：$error", color = Color(0xFFB3261E))
                    notes == null -> Text("正在打开数据库…", color = MaterialTheme.colorScheme.onBackground)
                    notes!!.isEmpty() -> Text(
                        "暂无笔记（空库）。WebDAV/S3 同步与 ZIP 导入已进 shared，配置同一账号后可拉取手机备份。",
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    else -> {
                        Text(
                            "共 ${notes!!.size} 条笔记",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        LazyColumn {
                            items(notes!!) { bean ->
                                Column(
                                    modifier = Modifier.fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                                        .padding(14.dp)
                                ) {
                                    bean.note.noteTitle?.takeIf { it.isNotBlank() }?.let {
                                        Text(it, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                                    }
                                    Text(
                                        bean.note.content.take(200),
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    if (bean.tagList.isNotEmpty()) {
                                        Text(
                                            bean.tagList.joinToString(" ") { it.tag },
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.primary,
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
}
