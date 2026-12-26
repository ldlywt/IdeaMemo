package com.ldlywt.note.shared

/** 阶段 0 占位：验证 shared KMP 模块被 Android 与桌面两端共同依赖。后续阶段数据层/UI 迁入此处。 */
object SharedInfo {
    const val APP_NAME = "IdeaMemo"
    const val STAGE = "阶段 0：构建地基（shared KMP 模块已接入）"
}

expect fun platformName(): String
