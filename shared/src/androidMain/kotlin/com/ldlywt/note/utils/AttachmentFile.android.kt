package com.ldlywt.note.utils

import com.ldlywt.note.platform.PlatformDirs

/**
 * 删除附件文件（只允许应用私有目录内）。
 * 阶段 2 实现收敛到 shared 平台层 [PlatformDirs]，签名与原 app 版一致。
 */
fun deleteAttachmentFile(path: String) = PlatformDirs.deleteAttachmentFile(path)
