package com.ldlywt.note.ui.page.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ldlywt.note.platform.requestBiometricAuth
import com.ldlywt.note.utils.SharedPreferencesUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SettingsViewModel : ViewModel() {

    private val _biometricAuthState = MutableStateFlow(false)
    val biometricAuthState: StateFlow<Boolean> = _biometricAuthState

    init {
        viewModelScope.launch(Dispatchers.IO) {
            _biometricAuthState.value = SharedPreferencesUtils.useSafe.first()
        }
    }

    /** 生物识别验证通过后翻转应用锁开关（桌面无此功能，入口已隐藏）。 */
    fun showBiometricPrompt() {
        requestBiometricAuth(
            onSuccess = {
                viewModelScope.launch {
                    SharedPreferencesUtils.updateUseSafe(!_biometricAuthState.value)
                    _biometricAuthState.value = !_biometricAuthState.value
                }
            }
        )
    }
}
