package com.ldlywt.note.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** AI 通道 Key 连通性测试的结果，UI 层据此选用对应文案。 */
sealed interface AiConnectionTest {
    object Testing : AiConnectionTest
    data class Success(val message: String) : AiConnectionTest
    data class Failure(val message: String) : AiConnectionTest
}

@HiltViewModel
class AiSettingsViewModel @Inject constructor(
    private val repository: DeepSeekSummaryRepository,
) : ViewModel() {

    private val _testState = MutableStateFlow<AiConnectionTest?>(null)
    val testState: StateFlow<AiConnectionTest?> = _testState.asStateFlow()

    fun clearTestResult() {
        _testState.value = null
    }

    /**
     * [draft] 是输入框里尚未保存的 Key：优先用它测试，为空时仓库会读取本机已保存的 Key。
     * [channel] 是正在配置的通道（智谱 / DeepSeek），不必先选中再测试。
     */
    fun testConnection(draft: String, channel: AiChannel) {
        if (_testState.value is AiConnectionTest.Testing) return
        viewModelScope.launch {
            _testState.value = AiConnectionTest.Testing
            runCatching { repository.testConnection(draft, channel) }
                .onSuccess { message -> _testState.value = AiConnectionTest.Success(message) }
                .onFailure { throwable ->
                    _testState.value = AiConnectionTest.Failure(
                        throwable.message?.takeIf { it.isNotBlank() } ?: "未知错误"
                    )
                }
        }
    }
}
