package com.ldlywt.note.component

// 阶段 4：ImageCard 本体已迁 shared commonMain（Coil 3 KMP），
// 本文件是 Android 薄包装：点击跳图片查看页，保持原签名。

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import com.ldlywt.note.bean.Note
import com.ldlywt.note.ui.page.router.Screen

@Composable
fun ImageCard(note: Note, navHostController: NavHostController?) {
    ImageCard(note) { paths, index ->
        navHostController?.navigate(
            Screen.PictureDisplay(ArrayList(paths), index, listOf(note.createTime))
        )
    }
}
