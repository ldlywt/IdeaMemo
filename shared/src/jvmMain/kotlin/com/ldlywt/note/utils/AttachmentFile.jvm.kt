package com.ldlywt.note.utils

import com.ldlywt.note.platform.PlatformDirs

/** 删除附件文件（只允许桌面数据目录内），与 Android 版同签名。 */
fun deleteAttachmentFile(path: String) = PlatformDirs.deleteAttachmentFile(path)
