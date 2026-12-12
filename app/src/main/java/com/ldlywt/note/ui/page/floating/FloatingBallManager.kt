package com.ldlywt.note.ui.page.floating

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * 悬浮球快速记录的入口管理：权限判断与前台服务的启停。
 */
object FloatingBallManager {

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    /** 已获得悬浮窗权限时才真正启动服务，避免 WindowManager.addView 抛出异常。 */
    fun start(context: Context) {
        if (!canDrawOverlays(context)) return
        ContextCompat.startForegroundService(
            context,
            Intent(context, FloatingBallService::class.java)
        )
    }

    fun stop(context: Context) {
        context.stopService(Intent(context, FloatingBallService::class.java))
    }
}
