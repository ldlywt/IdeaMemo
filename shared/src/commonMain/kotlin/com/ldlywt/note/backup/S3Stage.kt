package com.ldlywt.note.backup

/**
 * S3 同步/恢复的阶段标识。文案由平台层提供：
 * Android 读 strings.xml（跟随 App 语言），桌面用默认中文。
 * 这样 S3BackupManager 本体可进 shared，不引用 R。
 */
enum class S3Stage {
    PREPARING,
    UPLOADING_NOTES,
    UPLOADING_FILES,
    LOADING_NOTES,
    DOWNLOADING_BUNDLE,
    DOWNLOADING_FILES,
    IMPORTING,
}

/** 桌面端默认阶段文案（与 Android 中文 strings 一致）。 */
fun defaultS3StageText(stage: S3Stage, count: Int = 0): String = when (stage) {
    S3Stage.PREPARING -> "正在准备数据…"
    S3Stage.UPLOADING_NOTES -> "正在上传变更笔记…"
    S3Stage.UPLOADING_FILES -> "正在上传图片与语音…"
    S3Stage.LOADING_NOTES -> "正在拉取云端笔记…"
    S3Stage.DOWNLOADING_BUNDLE -> "正在下载笔记数据包…"
    S3Stage.DOWNLOADING_FILES -> "正在下载 $count 个图片与语音文件…"
    S3Stage.IMPORTING -> "正在写入本地数据库…"
}
