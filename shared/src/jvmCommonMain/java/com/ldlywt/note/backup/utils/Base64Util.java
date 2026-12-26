package com.ldlywt.note.backup.utils;

import java.io.UnsupportedEncodingException;
import java.util.Base64;

/**
 * Base64 编解码。阶段 2 从 android.util.Base64 迁到 java.util.Base64，
 * Android 与桌面 JVM 共用。MIME 编码与 Android Base64.DEFAULT 同为
 * 76 列换行 + padding，两端解码器都容忍空白，历史数据可互读。
 */
public class Base64Util {
    public static String encodeToString(String str) {
        try {
            return Base64.getMimeEncoder().encodeToString(str.getBytes("UTF-8"));
        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
        }
        return "";
    }

    public static String decodeToString(String str) {
        try {
            return new String(Base64.getMimeDecoder().decode(str.getBytes("UTF-8")), "UTF-8");
        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
        }
        return "";
    }
}
