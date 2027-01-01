package com.ldlywt.note.ui.page.main

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ldlywt.note.R
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.breathing
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.ViewCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.lifecycleScope
import com.ldlywt.note.biometric.AppBioMetricManager
import com.ldlywt.note.biometric.BiometricAuthListener
import com.ldlywt.note.state.NoteState
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.NoteViewModel
import com.ldlywt.note.ui.page.floating.FloatingBallManager
import com.ldlywt.note.ui.page.router.App
import com.ldlywt.note.ui.page.share.ShareDraftHolder
import com.ldlywt.note.ui.page.share.ShareReceiverActivity
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.SharedPreferencesUtils
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var appBioMetricManager: AppBioMetricManager

    @Inject
    lateinit var s3BackupManager: com.ldlywt.note.backup.S3BackupManager

    @Inject
    lateinit var syncEngine: com.ldlywt.note.backup.SyncEngine

    /** 旋转等配置变化重建时不重复触发启动自动拉取。 */
    private var isRecreated = false

    /** 主界面已解锁进入后才允许回前台自动同步（锁屏期间不拉取）。 */
    private var contentReady = false

    /** 生物识别锁开关的当前值（设置页切换后即时生效，切后台重锁据此判断）。 */
    private var useSafeEnabled = false

    /** 锁屏覆盖层是否可见；主界面已组合时重锁只盖覆盖层，不销毁导航状态。 */
    private val lockVisible = mutableStateOf(false)

    /** 开了锁但强生物识别与锁屏凭据都不可用：停在锁屏明确提示，不静默放行。 */
    private val lockUnavailable = mutableStateOf(false)

    /** 主界面是否已解锁组合过；首次解锁前不组合 App，避免锁屏后透出内容。 */
    private val showAppContent = mutableStateOf(false)

    private var contentSetupDone = false
    private var authInProgress = false
    private var backgroundedAt = 0L
    private var initialPullDone = false
    private var pendingResumePull = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isRecreated = savedInstanceState != null
        // 设置全局异常捕获处理
//        setGlobalExceptionHandler()

        installSplashScreen()
        enableEdgeToEdge()

        //https://github.com/android/compose-samples/issues/1256
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { _, insets -> insets }

        // 示例笔记在欢迎引导完成时写入（FirstTimeManager.seedFromWelcome），不在启动时写
        handleIncomingShare(intent)

        // 如果之前开启过悬浮球，启动应用时把服务重新拉起（例如被系统回收后）
        lifecycleScope.launch {
            if (SettingsPreferences.floatingBallEnabled.first()) {
                FloatingBallManager.start(this@MainActivity)
            }
        }

        lifecycleScope.launch {
            SharedPreferencesUtils.useSafe.collect { useSafeEnabled = it }
        }
        lifecycleScope.launch {
            handleAuthentication()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingShare(intent)
    }

    /**
     * 兼容外部通过显式组件直接把 ACTION_SEND / ACTION_PROCESS_TEXT 发给 MainActivity 的情况。
     * 处理完清空 action，避免旋转屏幕后重复填入草稿。
     */
    private fun handleIncomingShare(intent: Intent?) {
        ShareReceiverActivity.extractSharedText(intent)?.let(ShareDraftHolder::set)
        intent?.action = null
    }

    // setContent 只做一次：锁屏是覆盖层，首次解锁前不组合 App，
    // 切后台回来重锁时 App 保持组合（导航/滚动状态不丢），只盖上锁屏。
    private fun setupContent() {
        if (contentSetupDone) return
        contentSetupDone = true
        setContent {
            Box(modifier = Modifier.fillMaxSize()) {
                if (showAppContent.value) {
                    SettingsProvider {
                        App()
                    }
                }
                if (lockVisible.value) {
                    BiometricLockScreen(
                        unlocked = lockUnlocked.value,
                        unavailable = lockUnavailable.value,
                        onRetry = { attemptUnlock() },
                        onOpenSettings = { openSecuritySettings() },
                    )
                }
            }
        }
    }

    /** 解锁进入主界面：首次进入触发启动自动拉取，重锁解锁补回前台检查。 */
    private fun enterApp() {
        showAppContent.value = true
        lockVisible.value = false
        lockUnavailable.value = false
        lockUnlocked.value = false
        contentReady = true
        // 双端同步：解锁进入主界面后自动拉取（开关/仅 Wi-Fi 由引擎内部判定；
        // 撞到冲突时主页全局弹窗处理，不覆盖任何一边）
        if (!initialPullDone && !isRecreated) {
            initialPullDone = true
            lifecycleScope.launch {
                syncEngine.autoPullOnLaunch()
            }
        } else if (pendingResumePull) {
            pendingResumePull = false
            lifecycleScope.launch {
                syncEngine.autoPullOnResume()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // 记下切后台时刻，回前台超过宽限期重锁（选文件/分享等短暂离开不打扰）
        if (useSafeEnabled && showAppContent.value && !lockVisible.value &&
            !isChangingConfigurations
        ) {
            backgroundedAt = System.currentTimeMillis()
        }
    }

    override fun onResume() {
        super.onResume()
        if (useSafeEnabled && showAppContent.value && backgroundedAt > 0L) {
            val elapsed = System.currentTimeMillis() - backgroundedAt
            backgroundedAt = 0L
            if (elapsed >= RELOCK_GRACE_MS && !lockVisible.value) {
                lockVisible.value = true
                lockUnlocked.value = false
                pendingResumePull = true
                attemptUnlock()
                return
            }
        }
        // 从系统设置回来（刚设好锁屏密码/录入指纹）：自动重试验证
        if (lockVisible.value && lockUnavailable.value) {
            attemptUnlock()
        }
        // 后台回前台自动检查远端（引擎内节流：正常 30 分钟/有失败 5 分钟）；
        // 锁屏期间不拉取，解锁后由 enterApp 补上
        if (contentReady && !lockVisible.value && !isFinishing) {
            lifecycleScope.launch {
                syncEngine.autoPullOnResume()
            }
        }
    }

    /** 锁屏成功形态：锁图标变形为对勾后进主界面（≤400ms 不拖慢进入）。 */
    private val lockUnlocked = mutableStateOf(false)

    private suspend fun handleAuthentication() {
        val useSafe = SharedPreferencesUtils.useSafe.firstOrNull() ?: false
        useSafeEnabled = useSafe
        setupContent()
        if (!useSafe) {
            enterApp()
            return
        }
        // 开了锁就必须验证：强生物识别不可用时退到锁屏凭据，
        // 两者都不可用（删指纹且没设锁屏密码/传感器故障）停在锁屏
        // 明确提示去系统设置，绝不静默放行（P1-22）。
        lockVisible.value = true
        attemptUnlock()
    }

    private fun attemptUnlock() {
        if (authInProgress || !lockVisible.value) return
        if (!appBioMetricManager.canAuthenticate()) {
            lockUnavailable.value = true
            return
        }
        lockUnavailable.value = false
        authInProgress = true
        showBiometricPrompt(
            onSuccess = {
                authInProgress = false
                lockUnlocked.value = true
                lifecycleScope.launch {
                    kotlinx.coroutines.delay(340)
                    enterApp()
                }
            },
            onFailure = {
                // 取消/失败/锁定：留在锁屏，可点「重新验证」再试，不直接退出
                authInProgress = false
            },
        )
    }

    private fun openSecuritySettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
        }.onFailure {
            runCatching { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        }
    }

    /**
     * 生物识别锁屏：锁图标 + 呼吸光环；成功后锁→对勾变形（320ms），
     * 总停留 ≤400ms 即进主界面，不拖慢进入。
     */
    @Composable
    private fun BiometricLockScreen(
        unlocked: Boolean,
        unavailable: Boolean,
        onRetry: () -> Unit,
        onOpenSettings: () -> Unit,
    ) {
        val dark = isSystemInDarkTheme()
        val bg = if (dark) Color(0xFF17181A) else Color(0xFFF1F1F3)
        val fg = if (dark) Color(0xFFF2F2F3) else Color(0xFF111113)
        val accent = if (dark) Color(0xFFF2F2F3) else Color(0xFF111113)
        Box(
            modifier = Modifier.fillMaxSize().background(bg),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(contentAlignment = Alignment.Center) {
                    // 呼吸光环
                    Box(
                        modifier = Modifier
                            .breathing(scaleTo = 1.22f, periodMs = 1600)
                            .size(104.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = if (unlocked) 0.22f else 0.12f))
                            .border(1.dp, accent.copy(alpha = 0.35f), CircleShape)
                    )
                    AnimatedContent(
                        targetState = unlocked,
                        transitionSpec = {
                            (fadeIn(tween(Motion.Sheet, easing = Motion.StandardEasing)) +
                                scaleIn(
                                    initialScale = 0.6f,
                                    animationSpec = tween(Motion.Sheet, easing = Motion.EaseOut),
                                )) togetherWith
                                (fadeOut(tween(160)) + scaleOut(targetScale = 0.7f))
                        },
                        label = "lockMorph",
                    ) { done ->
                        Icon(
                            imageVector = if (done) Icons.Outlined.Check else Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(44.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.biometric_authentication),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                )
                if (unavailable) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.biometric_unavailable_desc),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = fg.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 32.dp),
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    LockPillButton(
                        text = stringResource(R.string.biometric_open_settings),
                        filled = true,
                        fg = fg,
                        bg = bg,
                        onClick = onOpenSettings,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LockPillButton(
                        text = stringResource(R.string.biometric_retry),
                        filled = false,
                        fg = fg,
                        bg = bg,
                        onClick = onRetry,
                    )
                } else if (!unlocked) {
                    Spacer(modifier = Modifier.height(20.dp))
                    LockPillButton(
                        text = stringResource(R.string.biometric_retry),
                        filled = false,
                        fg = fg,
                        bg = bg,
                        onClick = onRetry,
                    )
                }
            }
        }
    }

    @Composable
    private fun LockPillButton(
        text: String,
        filled: Boolean,
        fg: Color,
        bg: Color,
        onClick: () -> Unit,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(if (filled) fg else Color.Transparent)
                .border(1.dp, fg.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                .clickable { onClick() }
                .padding(horizontal = 20.dp, vertical = 11.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = if (filled) bg else fg,
            )
        }
    }


    @Composable
    fun SettingsProvider(
        noteViewModel: NoteViewModel = hiltViewModel(),
        content: @Composable () -> Unit
    ) {
        val state: NoteState by noteViewModel.state.collectAsState(Dispatchers.IO)
        val tags by noteViewModel.tags.collectAsState(Dispatchers.IO)

        CompositionLocalProvider(
            LocalMemosViewModel provides noteViewModel,
            LocalMemosState provides state,
            LocalTags provides tags,
        ) {
            content()
        }
    }


    /**
     * 应用正常退出时：双端同步自动推送（开关/仅 Wi-Fi 由引擎内部判定，
     * 远端也有新数据时不覆盖、留冲突下次启动处理）；
     * 同步通道不是 S3 时，旧版 S3 自动备份（开关+每日上限）照常执行，
     * 通道是 S3 时由同步推送覆盖，避免退出时重复上传。
     */
    override fun onDestroy() {
        if (isFinishing) {
            (application as? com.ldlywt.note.App)?.applicationScope?.launch(Dispatchers.IO) {
                val provider = syncEngine.configuredProvider()
                syncEngine.pushOnExit()
                if (provider != com.ldlywt.note.backup.SyncProvider.S3) {
                    s3BackupManager.autoBackupOnExit()
                }
            }
        }
        super.onDestroy()
    }

    private fun showBiometricPrompt(onSuccess: () -> Unit, onFailure: () -> Unit) {
        appBioMetricManager.initBiometricPrompt(activity = this, listener = object : BiometricAuthListener {
            override fun onBiometricAuthSuccess() {
                onSuccess()
            }

            override fun onUserCancelled() {
                onFailure()
            }

            override fun onErrorOccurred() {
                onFailure()
            }
        })
    }

    private companion object {
        /** 切后台超过此时长回前台重锁；短暂选文件/分享不打扰。 */
        const val RELOCK_GRACE_MS = 30_000L
    }
}

