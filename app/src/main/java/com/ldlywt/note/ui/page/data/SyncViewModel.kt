package com.ldlywt.note.ui.page.data

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ldlywt.note.backup.ConflictResolution
import com.ldlywt.note.backup.SyncEngine
import com.ldlywt.note.backup.SyncProvider
import com.ldlywt.note.utils.SharedPreferencesUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * 双端同步 UI 的状态与动作入口：引擎是单例，状态/历史直接透传，
 * 开关与通道配置走 SharedPreferencesUtils 的 Flow，页面 collect 即可。
 */
@HiltViewModel
class SyncViewModel @Inject constructor(
    private val syncEngine: SyncEngine,
) : ViewModel() {

    val syncState = syncEngine.state
    val syncHistory = syncEngine.history

    val autoPull: Flow<Boolean> = SharedPreferencesUtils.syncAutoPull
    val autoPush: Flow<Boolean> = SharedPreferencesUtils.syncAutoPush
    val wifiOnly: Flow<Boolean> = SharedPreferencesUtils.syncWifiOnly
    val selectedProvider: Flow<String> = SharedPreferencesUtils.syncProvider
    val disconnected: Flow<Boolean> = SharedPreferencesUtils.syncDisconnected
    val webDavConfigured: Flow<Boolean> = SharedPreferencesUtils.davLoginSuccess
    val s3Configured: Flow<Boolean> = SharedPreferencesUtils.s3Configured

    init {
        viewModelScope.launch { syncEngine.refresh() }
    }

    suspend fun deviceName(): String = syncEngine.deviceName()

    fun refresh() {
        viewModelScope.launch { syncEngine.refresh() }
    }

    fun selectProvider(provider: SyncProvider) {
        viewModelScope.launch { syncEngine.selectProvider(provider) }
    }

    fun disconnect() {
        viewModelScope.launch { syncEngine.disconnect() }
    }

    fun setAutoPull(enabled: Boolean) {
        viewModelScope.launch { SharedPreferencesUtils.updateSyncAutoPull(enabled) }
    }

    fun setAutoPush(enabled: Boolean) {
        viewModelScope.launch { SharedPreferencesUtils.updateSyncAutoPush(enabled) }
    }

    fun setWifiOnly(enabled: Boolean) {
        viewModelScope.launch { SharedPreferencesUtils.updateSyncWifiOnly(enabled) }
    }

    fun setDeviceName(name: String) {
        viewModelScope.launch { SharedPreferencesUtils.updateSyncDeviceName(name) }
    }

    suspend fun syncNow() = syncEngine.syncNow()

    suspend fun pullNow() = syncEngine.pullNow()

    suspend fun pushNow() = syncEngine.pushNow()

    fun resolveConflict(resolution: ConflictResolution) {
        viewModelScope.launch { syncEngine.resolveConflict(resolution) }
    }

    fun dismissConflict() {
        viewModelScope.launch { syncEngine.dismissConflict() }
    }

    /** 冲突待处理（已点稍后）时重新拉起冲突判定，供状态卡/角标点击进入。 */
    fun reopenConflict() {
        viewModelScope.launch { syncEngine.syncNow() }
    }
}
