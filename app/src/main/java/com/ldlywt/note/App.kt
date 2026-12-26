package com.ldlywt.note

import android.app.Application
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import com.ldlywt.note.di.appModule
import com.ldlywt.note.di.pageModule
import com.ldlywt.note.di.sharedModule
import com.ldlywt.note.platform.AndroidPlatformHooks
import com.ldlywt.note.ui.page.floating.FloatingBallManager
import com.ldlywt.note.platform.AndroidPlatform
import com.ldlywt.note.utils.SettingsPreferences
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale

fun getAppName(): String {
    return "IdeaMemo"
}


class App : Application() {

    /** 应用级协程作用域，页面/服务销毁后仍可继续执行后台任务（如快速记录落库）。 */
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        instance = this
        super.onCreate()

        // 阶段 2：shared 平台层初始化 + Koin DI（原 Hilt）。
        // 必须在任何偏好/DataStore 访问之前完成。
        AndroidPlatform.init(this)
        // 悬浮球服务在 :app，shared 平台层经钩子启停（阶段 5）
        AndroidPlatformHooks.floatingBallStarter = { FloatingBallManager.start(this) }
        AndroidPlatformHooks.floatingBallStopper = { FloatingBallManager.stop(this) }
        startKoin {
            androidContext(this@App)
            modules(sharedModule, pageModule, appModule)
        }

        // 冷启动时同步 JVM 默认 Locale 到 App 内已保存的语言（兼容 Locale.getDefault() 相关格式化）
        syncDefaultLocale()

        // 初始化系统深色状态，并主动监听运行时 uiMode 变化（兼容不传播配置变化的国产 ROM）
        SettingsPreferences.updateSystemDark(SettingsPreferences.isSystemDarkNow())
        registerComponentCallbacks(object : ComponentCallbacks2 {
            override fun onConfigurationChanged(newConfig: Configuration) {
                SettingsPreferences.updateSystemDark(
                    (newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
                )
            }

            override fun onLowMemory() {}
            override fun onTrimMemory(level: Int) {}
        })

        applicationScope.launch {

        }

        applicationScope.launch {
            SettingsPreferences.themeMode.collect {
                SettingsPreferences.applyAppCompatThemeMode(it)
            }
        }
    }

    companion object {
        lateinit var instance: App
            private set

        /**
         * 返回一个跟随 App 内语言设置的 Context。
         *
         * 背景：切换语言走 AppCompat 的 setApplicationLocales，它只更新 Activity 的
         * Configuration；在部分国产 ROM 上 Application 的 resources 不会跟随，导致用
         * App.instance.getString() 取到的仍是旧语言。这里基于 AppCompat 当前 application
         * locales 生成一个带正确 Locale 的 Context，供 [com.ldlywt.note.utils.str] 等使用。
         */
        fun localizedContext(): Context {
            val app = instance
            val locale = runCatching {
                AppCompatDelegate.getApplicationLocales()[0]
            }.getOrNull() ?: Locale.getDefault()
            val config = Configuration(app.resources.configuration)
            config.setLocale(locale)
            return app.createConfigurationContext(config)
        }

        /** 切换语言后调用：同步 JVM 默认 Locale，保证 Locale.getDefault() 相关格式化也跟随。 */
        fun syncDefaultLocale(locale: Locale? = null) {
            val target = locale ?: runCatching {
                AppCompatDelegate.getApplicationLocales()[0]
            }.getOrNull() ?: return
            Locale.setDefault(target)
        }
    }
}

