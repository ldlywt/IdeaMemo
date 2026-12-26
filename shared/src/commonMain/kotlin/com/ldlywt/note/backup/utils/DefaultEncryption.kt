package com.ldlywt.note.backup.utils

import com.ldlywt.note.backup.api.Encryption
import com.ldlywt.note.platform.platformBase64Decode
import com.ldlywt.note.platform.platformBase64Encode

/**
 * 默认「加密」实现（Base64）。阶段 2 迁入 commonMain：
 * Android actual 保持 android.util.Base64.DEFAULT 原行为，
 * 桌面 actual 用 java.util.Base64 MIME，编码格式互通。
 */
class DefaultEncryption : Encryption {

    override fun encode(key: String?): String? {
        return key?.let { platformBase64Encode(it) }
    }

    override fun decode(password: String?): String? {
        return password?.let { platformBase64Decode(it) }
    }
}
