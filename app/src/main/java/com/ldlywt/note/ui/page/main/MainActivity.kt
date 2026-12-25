package com.ldlywt.note.ui.page.main

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.Composable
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
import com.ldlywt.note.utils.FirstTimeManager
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
    lateinit var firstTimeManager: FirstTimeManager

    @Inject
    lateinit var appBioMetricManager: AppBioMetricManager

    @Inject
    lateinit var s3BackupManager: com.ldlywt.note.backup.S3BackupManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 设置全局异常捕获处理
//        setGlobalExceptionHandler()

        installSplashScreen()
        enableEdgeToEdge()

        //https://github.com/android/compose-samples/issues/1256
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { _, insets -> insets }

        firstTimeManager.generateIntroduceNoteList()
        handleIncomingShare(intent)

        // 如果之前开启过悬浮球，启动应用时把服务重新拉起（例如被系统回收后）
        lifecycleScope.launch {
            if (SettingsPreferences.floatingBallEnabled.first()) {
                FloatingBallManager.start(this@MainActivity)
            }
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

    // 提取公共的 setContent 逻辑
    private fun setupContent() {
        setContent {
            SettingsProvider {
                App()
            }
        }
    }

    private suspend fun handleAuthentication() {
        val useSafe = SharedPreferencesUtils.useSafe.firstOrNull() ?: false
        if (useSafe && appBioMetricManager.canAuthenticate()) {
            showBiometricPrompt {
                setupContent()
            }
        } else {
            setupContent()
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


    /** 应用正常退出时触发一次 S3 自动备份（开关开启且未达每日上限时才执行）。 */
    override fun onDestroy() {
        if (isFinishing) {
            (application as? com.ldlywt.note.App)?.applicationScope?.launch(Dispatchers.IO) {
                s3BackupManager.autoBackupOnExit()
            }
        }
        super.onDestroy()
    }

    private fun showBiometricPrompt(success: (Boolean) -> Unit) {
        appBioMetricManager.initBiometricPrompt(activity = this, listener = object : BiometricAuthListener {
            override fun onBiometricAuthSuccess() {
                // 验证完成后显示主界面
                success(true)
            }

            override fun onUserCancelled() {
                finish()
            }

            override fun onErrorOccurred() {
                finish()
            }
        })
    }

}

