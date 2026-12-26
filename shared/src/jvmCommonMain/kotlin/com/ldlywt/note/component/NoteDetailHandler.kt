package com.ldlywt.note.component

import androidx.compose.runtime.compositionLocalOf

/**
 * 桌面三栏详情拦截（阶段 5b）：宽屏时 MainScreen 注入 handler，
 * 笔记点击改为在右栏打开详情并返回 true；Android/窄屏为 null，
 * 走原导航进详情页。返回 false 表示未拦截、继续导航。
 */
val LocalNoteDetailHandler = compositionLocalOf<((Long) -> Boolean)?> { null }
