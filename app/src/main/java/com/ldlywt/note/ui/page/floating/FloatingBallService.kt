package com.ldlywt.note.ui.page.floating

import android.animation.ValueAnimator
import android.app.Notification
import android.animation.ValueAnimator
import android.app.NotificationChannel
import android.animation.ValueAnimator
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.widget.ImageView
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import com.ldlywt.note.R
import com.ldlywt.note.ui.page.main.MainActivity
import com.ldlywt.note.ui.theme.AccentColor
import com.ldlywt.note.ui.theme.paletteFor
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.str
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * 在其他应用上层显示一个可拖动的悬浮球，点击后打开快速记录卡片。
 *
 * 使用前台服务保证悬浮球在后台不被系统回收；在 Android 14+ 上声明
 * specialUse 类型以满足前台服务类型要求。
 */
class FloatingBallService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var prefs: SharedPreferences
    private lateinit var layoutParams: WindowManager.LayoutParams
    private var ballView: ImageView? = null
    private var ballBackground: GradientDrawable? = null
    private var ballSize = 0
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        ballSize = (dp(56) * BALL_SCALE).toInt()
        addBall()
        serviceScope.launch {
            SettingsPreferences.accentColor.collect { accent ->
                applyBallColor(accent)
            }
        }
    }

    private fun applyBallColor(accent: AccentColor) {
        val dark = SettingsPreferences.isSystemDarkNow(this)
        ballBackground?.setColor(paletteFor(accent, dark).strong.toArgb())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            // 从通知栏关闭时同步关闭设置开关，避免下次启动又自动打开
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                SettingsPreferences.changeFloatingBallEnabled(false)
            }
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        ballView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        ballView = null
        ballBackground = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun addBall() {
        if (!android.provider.Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        val density = resources.displayMetrics.density
        val view = ImageView(this).apply {
            setImageResource(R.drawable.ic_quick_memo)
            alpha = BALL_ALPHA
            // 内边距与描边按缩放比例同步收缩，保证图标相对球体的占比不变
            val padding = (15 * density * BALL_SCALE).toInt().coerceAtLeast(2)
            setPadding(padding, padding, padding, padding)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(paletteFor(AccentColor.GREEN, false).strong.toArgb())
                setStroke((1.5f * density * BALL_SCALE).toInt().coerceAtLeast(1), 0x40FFFFFF)
            }.also { ballBackground = it }
        }

        layoutParams = WindowManager.LayoutParams(
            ballSize,
            ballSize,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = prefs.getInt(KEY_X, resources.displayMetrics.widthPixels - ballSize)
                .coerceIn(0, (resources.displayMetrics.widthPixels - ballSize).coerceAtLeast(0))
            y = prefs.getInt(KEY_Y, resources.displayMetrics.heightPixels / 2)
                .coerceIn(0, (resources.displayMetrics.heightPixels - ballSize).coerceAtLeast(0))
        }

        view.setOnTouchListener(createTouchListener())

        try {
            // 从屏幕边缘弹性滑入 500ms（过冲回弹），半透明收起
            val targetX = layoutParams.x
            val fromLeft = targetX < resources.displayMetrics.widthPixels / 2
            layoutParams.x = if (fromLeft) -ballSize else resources.displayMetrics.widthPixels
            view.alpha = 0f
            view.scaleX = 0.6f
            view.scaleY = 0.6f
            windowManager.addView(view, layoutParams)
            ballView = view
            animateBallX(view, layoutParams.x, targetX, 500L)
            view.animate()
                .alpha(BALL_ALPHA)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(500L)
                .setInterpolator(OvershootInterpolator(1.4f))
                .start()
            scheduleIdleFade(view)
        } catch (e: Exception) {
            stopSelf()
        }
    }

    private fun createTouchListener(): View.OnTouchListener {
        var initialX = 0
        var initialY = 0
        var downRawX = 0f
        var downRawY = 0f
        var dragging = false
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop

        return View.OnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    cancelIdleFade()
                    view.animate().alpha(1f).scaleX(1.08f).scaleY(1.08f)
                        .setDuration(120L).start()
                    initialX = layoutParams.x
                    initialY = layoutParams.y
                    downRawX = event.rawX
                    downRawY = event.rawY
                    dragging = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        dragging = true
                    }
                    if (dragging) {
                        layoutParams.x = (initialX + dx).toInt()
                            .coerceIn(0, (resources.displayMetrics.widthPixels - ballSize).coerceAtLeast(0))
                        layoutParams.y = (initialY + dy).toInt()
                            .coerceIn(0, (resources.displayMetrics.heightPixels - ballSize).coerceAtLeast(0))
                        windowManager.updateViewLayout(view, layoutParams)
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    if (dragging) {
                        snapToEdge()
                        savePosition()
                    } else {
                        openQuickMemo()
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    if (dragging) {
                        snapToEdge()
                        savePosition()
                    }
                    true
                }

                else -> false
            }
        }
    }

    private fun snapToEdge() {
        val screenWidth = resources.displayMetrics.widthPixels
        val maxX = (screenWidth - ballSize).coerceAtLeast(0)
        val leftDistance = layoutParams.x
        val rightDistance = maxX - layoutParams.x
        val targetX = if (leftDistance <= rightDistance) 0 else maxX
        ballView?.let { view ->
            // 松手贴边回弹 500ms 弹性
            animateBallX(view, layoutParams.x, targetX, 500L)
            view.animate().alpha(BALL_ALPHA).scaleX(1f).scaleY(1f)
                .setDuration(280L).start()
            scheduleIdleFade(view)
        }
    }

    private var ballXAnimator: ValueAnimator? = null
    private val idleFadeRunnable = Runnable {
        ballView?.animate()?.alpha(0.5f)?.setDuration(600L)?.start()
    }

    private fun animateBallX(view: View, fromX: Int, toX: Int, durationMs: Long) {
        ballXAnimator?.cancel()
        ballXAnimator = ValueAnimator.ofInt(fromX, toX).apply {
            duration = durationMs
            interpolator = OvershootInterpolator(1.2f)
            addUpdateListener { animator ->
                layoutParams.x = animator.animatedValue as Int
                runCatching { windowManager.updateViewLayout(view, layoutParams) }
            }
            start()
        }
    }

    /** 静置 2.5s 后半透明收起，触摸恢复。 */
    private fun scheduleIdleFade(view: View) {
        cancelIdleFade()
        view.postDelayed(idleFadeRunnable, 2500L)
    }

    private fun cancelIdleFade() {
        ballView?.removeCallbacks(idleFadeRunnable)
    }

    private fun openQuickMemo() {
        val intent = Intent(this, QuickMemoActivity::class.java).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_NO_ANIMATION
        )
        try {
            startActivity(intent)
        } catch (e: Exception) {
            // 后台启动 Activity 被系统拦截时静默失败，悬浮球继续保留
        }
    }

    private fun savePosition() {
        prefs.edit()
            .putInt(KEY_X, layoutParams.x)
            .putInt(KEY_Y, layoutParams.y)
            .apply()
    }

    private fun buildNotification(): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingBallService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_quick_memo)
            .setContentTitle(R.string.floating_ball_notification_title.str)
            .setContentText(R.string.floating_ball_notification_text.str)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, R.string.floating_ball_stop.str, stopIntent)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                R.string.floating_ball_channel_name.str,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val ACTION_STOP = "com.ldlywt.note.action.STOP_FLOATING_BALL"
        private const val CHANNEL_ID = "floating_ball"
        private const val NOTIFICATION_ID = 10086
        private const val PREFS_NAME = "floating_ball"
        private const val KEY_X = "ball_x"
        private const val KEY_Y = "ball_y"
        private const val BALL_ALPHA = 0.85f
        /** 悬浮球相对原始 56dp 的缩放比例（2/3）。 */
        const val BALL_SCALE = 2f / 3f
    }
}
