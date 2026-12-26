package com.ldlywt.note.shared

/** 阶段 0 占位：验证 shared KMP 模块被 Android 与桌面两端共同依赖。后续阶段数据层/UI 迁入此处。 */
object SharedInfo {
    const val APP_NAME = "IdeaMemo"
    const val STAGE = "阶段 2：业务层已进 shared（TagNoteRepo/同步/AI/偏好/Koin）"
}

expect fun platformName(): String
