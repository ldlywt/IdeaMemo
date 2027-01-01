package com.ldlywt.note.biometric

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import com.ldlywt.note.R
import com.ldlywt.note.ui.page.main.MainActivity
import com.ldlywt.note.utils.str
import javax.inject.Inject

class AppBioMetricManager @Inject constructor(private val appContext: Context) {

    private var biometricPrompt: BiometricPrompt? = null
    private val biometricManager = BiometricManager.from(appContext)

    /**
     * 强生物识别或锁屏凭据（PIN/图案/密码）任一可用即可验证（P1-22）：
     * 用户删掉指纹录入 / 传感器故障时，退到锁屏密码验证，而不是
     * canAuthenticate(BIOMETRIC_STRONG) 为 false 就直接放行进笔记。
     * API 29 及以下不支持 BIOMETRIC_STRONG or DEVICE_CREDENTIAL 组合，
     * 锁屏是否已设置改用 KeyguardManager.isDeviceSecure 判断。
     */
    fun canAuthenticate(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            ) == BiometricManager.BIOMETRIC_SUCCESS
        }
        if (biometricManager.canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
            ) == BiometricManager.BIOMETRIC_SUCCESS
        ) {
            return true
        }
        val keyguard = appContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return keyguard?.isDeviceSecure == true
    }

    fun initBiometricPrompt(activity: MainActivity, listener: BiometricAuthListener) {
        biometricPrompt = BiometricPrompt(
            activity,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    val cancelled = errorCode in arrayListOf(
                        BiometricPrompt.ERROR_CANCELED,
                        BiometricPrompt.ERROR_USER_CANCELED,
                        BiometricPrompt.ERROR_NEGATIVE_BUTTON
                    )
                    if (cancelled) {
                        listener.onUserCancelled()
                    } else {
                        listener.onErrorOccurred()
                    }
                }

                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    listener.onBiometricAuthSuccess()
                }
            }
        )

        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(R.string.biometric_authentication.str)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // 允许锁屏凭据兜底时系统自带「使用密码」入口，
            // 不能再 setNegativeButtonText（会抛 IllegalArgumentException）。
            builder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            // API 26~29：组合式 authenticators 不支持，用旧开关允许锁屏凭据，
            // 同样不能再设 negative button。
            builder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }
        biometricPrompt?.authenticate(builder.build())
    }
}
