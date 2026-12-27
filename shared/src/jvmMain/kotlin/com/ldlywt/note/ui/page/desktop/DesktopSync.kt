package com.ldlywt.note.ui.page.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ldlywt.note.backup.ConflictResolution
import com.ldlywt.note.backup.S3BackupManager
import com.ldlywt.note.backup.SyncConflictInfo
import com.ldlywt.note.backup.SyncDirection
import com.ldlywt.note.backup.SyncEngine
import com.ldlywt.note.backup.SyncManager
import com.ldlywt.note.backup.SyncProvider
import com.ldlywt.note.backup.SyncStage
import com.ldlywt.note.backup.SyncState
import com.ldlywt.note.shared.resources.*
import com.ldlywt.note.ui.theme.AppTheme
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toast
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.core.context.GlobalContext

/**
 * 桌面双端同步 UI（阶段 1）：首次启动引导、左栏底部状态指示、
 * 冲突弹窗（手机版/电脑版并排、两份都留默认）、同步历史。
 * 全部状态来自 shared 的 [SyncEngine]，本文件只做展示与表单收集，
 * Android 不编译 jvmMain，手机端不受影响。
 */

private val SyncOkColor = Color(0xFF2E9E5B)
private val SyncWarnColor = Color(0xFFE08A00)

internal fun formatSyncTime(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))

@Composable
internal fun syncStageLabel(stage: SyncStage): String = stringResource(
    when (stage) {
        SyncStage.CHECKING -> Res.string.desktop_sync_stage_checking
        SyncStage.PULLING -> Res.string.desktop_sync_stage_pulling
        SyncStage.PUSHING -> Res.string.desktop_sync_stage_pushing
        SyncStage.SAVING_COPY -> Res.string.desktop_sync_stage_saving_copy
        SyncStage.MERGING -> Res.string.desktop_sync_stage_merging
    }
)

private fun providerLabel(provider: SyncProvider): String = when (provider) {
    SyncProvider.WEBDAV -> "WebDAV"
    SyncProvider.S3 -> "S3"
}

/** 左栏底部同步状态指示：已同步 / 同步中 / 冲突 / 失败重试 / 未配置。 */
@Composable
internal fun DesktopSyncIndicator(
    state: SyncState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAppPalette.current
    val (dotColor, label, subLabel) = when (state) {
        SyncState.NotConfigured -> Triple(
            AppTheme.colors.subText,
            stringResource(Res.string.desktop_sync_not_configured),
            null,
        )
        is SyncState.Idle -> Triple(
            SyncOkColor,
            if (state.lastSyncAt > 0L) {
                stringResource(
                    Res.string.desktop_sync_synced_at,
                    formatSyncTime(state.lastSyncAt),
                )
            } else {
                stringResource(Res.string.desktop_sync_never)
            },
            providerLabel(state.provider),
        )
        is SyncState.Syncing -> Triple(
            palette.primary,
            syncStageLabel(state.stage),
            state.progress?.let { "${(it * 100).toInt()}%" },
        )
        is SyncState.Conflict -> Triple(
            SyncWarnColor,
            stringResource(Res.string.desktop_sync_conflict_short),
            providerLabel(state.info.provider),
        )
        is SyncState.Failed -> Triple(
            AppTheme.colors.error,
            stringResource(Res.string.desktop_sync_failed_retry),
            state.message.takeIf { it.isNotBlank() },
        )
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AppTheme.colors.subText.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state is SyncState.Syncing) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = palette.primary,
                strokeWidth = 2.dp,
                trackColor = palette.primary.copy(alpha = 0.15f),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = AppTheme.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subLabel.isNullOrBlank()) {
                Text(
                    text = subLabel,
                    fontSize = 11.sp,
                    color = AppTheme.colors.subText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            imageVector = when (state) {
                is SyncState.Failed -> Icons.Outlined.Refresh
                is SyncState.Conflict -> Icons.Outlined.Sync
                is SyncState.Idle -> Icons.Outlined.CheckCircleOutline
                else -> Icons.Outlined.Cloud
            },
            contentDescription = null,
            tint = dotColor,
            modifier = Modifier.size(17.dp),
        )
    }
}

/** 左栏收起（图标轨）时的同步状态按钮：图标 + 状态色点。 */
@Composable
internal fun DesktopSyncRailButton(
    state: SyncState,
    onClick: () -> Unit,
) {
    val dotColor = when (state) {
        SyncState.NotConfigured -> AppTheme.colors.subText
        is SyncState.Idle -> SyncOkColor
        is SyncState.Syncing -> LocalAppPalette.current.primary
        is SyncState.Conflict -> SyncWarnColor
        is SyncState.Failed -> AppTheme.colors.error
    }
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.Sync,
            contentDescription = stringResource(Res.string.desktop_sync_history),
            tint = AppTheme.colors.subText,
            modifier = Modifier.size(21.dp),
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 7.dp, end = 7.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
    }
}

@Composable
private fun SyncDialogShell(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier.width(560.dp).heightIn(max = 680.dp),
            shape = RoundedCornerShape(18.dp),
            color = AppTheme.colors.popup,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 22.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
private fun SyncProgressBlock(state: SyncState.Syncing) {
    val palette = LocalAppPalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = syncStageLabel(state.stage),
            fontSize = 14.sp,
            color = AppTheme.colors.text,
        )
        Spacer(Modifier.height(12.dp))
        val progress = state.progress
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = palette.primary,
                trackColor = palette.primary.copy(alpha = 0.12f),
                strokeCap = StrokeCap.Round,
                drawStopIndicator = {},
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "${(progress * 100).toInt()}%",
                fontSize = 12.sp,
                color = AppTheme.colors.subText,
            )
        } else {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = palette.primary,
                trackColor = palette.primary.copy(alpha = 0.12f),
                strokeCap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun SyncField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    isPassword: Boolean = false,
    enabled: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        visualTransformation = if (isPassword) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * 首次启动同步引导：WebDAV/S3 切换填表 → 测试连接 → 连接并首次同步（带进度）。
 * 测试只验连通不落盘；连接成功才保存配置、选定通道、开启自动同步并标记引导完成。
 */
@Composable
internal fun DesktopSyncSetupDialog(
    engine: SyncEngine,
    onDismiss: () -> Unit,
    onConfigured: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val syncManager = remember { GlobalContext.get().get<SyncManager>() }
    val s3BackupManager = remember { GlobalContext.get().get<S3BackupManager>() }
    val syncState by engine.state.collectAsState()

    var provider by remember { mutableStateOf(SyncProvider.WEBDAV) }
    var providerTouched by remember { mutableStateOf(false) }
    // 重新配置时预选当前生效通道，用户手动切换后不再覆盖
    LaunchedEffect(Unit) {
        if (!providerTouched) {
            engine.configuredProvider()?.let { provider = it }
        }
    }
    var busy by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var syncing by remember { mutableStateOf(false) }
    var sawSyncing by remember { mutableStateOf(false) }
    var syncError by remember { mutableStateOf<String?>(null) }

    // WebDAV 表单（预填已有配置）
    val initialDavUrl by SharedPreferencesUtils.davServerUrl.collectAsState(null)
    val initialDavUser by SharedPreferencesUtils.davUserName.collectAsState(null)
    val initialDavPassword by SharedPreferencesUtils.davPassword.collectAsState(null)
    var davUrl by remember(initialDavUrl) {
        mutableStateOf(initialDavUrl ?: "https://dav.jianguoyun.com/dav/")
    }
    var davUser by remember(initialDavUser) { mutableStateOf(initialDavUser.orEmpty()) }
    var davPassword by remember(initialDavPassword) {
        mutableStateOf(initialDavPassword.orEmpty())
    }

    // S3 表单（预填已有配置）
    val initialEndpoint by SharedPreferencesUtils.s3Endpoint.collectAsState("")
    val initialRegion by SharedPreferencesUtils.s3Region.collectAsState("")
    val initialBucket by SharedPreferencesUtils.s3Bucket.collectAsState("")
    val initialPrefix by SharedPreferencesUtils.s3Prefix.collectAsState("")
    val initialAk by SharedPreferencesUtils.s3AccessKey.collectAsState("")
    val initialSk by SharedPreferencesUtils.s3SecretKey.collectAsState("")
    val initialPathStyle by SharedPreferencesUtils.s3PathStyle.collectAsState(false)
    var endpoint by remember(initialEndpoint) { mutableStateOf(initialEndpoint) }
    var region by remember(initialRegion) { mutableStateOf(initialRegion) }
    var bucket by remember(initialBucket) { mutableStateOf(initialBucket) }
    var prefix by remember(initialPrefix) { mutableStateOf(initialPrefix) }
    var accessKey by remember(initialAk) { mutableStateOf(initialAk) }
    var secretKey by remember(initialSk) { mutableStateOf(initialSk) }
    var pathStyle by remember(initialPathStyle) { mutableStateOf(initialPathStyle) }

    fun requiredFilled(): Boolean = when (provider) {
        SyncProvider.WEBDAV ->
            davUrl.isNotBlank() && davUser.isNotBlank() && davPassword.isNotBlank()
        SyncProvider.S3 ->
            endpoint.isNotBlank() && bucket.isNotBlank() &&
                accessKey.isNotBlank() && secretKey.isNotBlank()
    }

    fun normalizedDavUrl(): String = davUrl.trim().let {
        if (it.endsWith("/")) it else "$it/"
    }

    fun runTest() {
        if (busy || syncing) return
        if (!requiredFilled()) {
            testResult = false to Res.string.desktop_sync_field_required.str
            return
        }
        busy = true
        testResult = null
        scope.launch {
            testResult = try {
                when (provider) {
                    SyncProvider.WEBDAV -> {
                        val (ok, message) = syncManager.testConnection(
                            normalizedDavUrl(), davUser.trim(), davPassword
                        )
                        ok to if (ok) Res.string.desktop_sync_test_ok.str else message
                    }
                    SyncProvider.S3 -> {
                        s3BackupManager.test(
                            endpoint, region, bucket, accessKey, secretKey, pathStyle
                        )
                        true to Res.string.desktop_sync_test_ok.str
                    }
                }
            } catch (e: Exception) {
                false to (e.message ?: e.javaClass.simpleName)
            }
            busy = false
        }
    }

    fun runConnect() {
        if (busy || syncing) return
        if (!requiredFilled()) {
            testResult = false to Res.string.desktop_sync_field_required.str
            return
        }
        busy = true
        testResult = null
        syncError = null
        scope.launch {
            try {
                // 先测试、通过才落盘：填错不会覆盖/清除已有配置
                when (provider) {
                    SyncProvider.WEBDAV -> {
                        val url = normalizedDavUrl()
                        val (ok, message) = syncManager.testConnection(
                            url, davUser.trim(), davPassword
                        )
                        if (!ok) throw IllegalStateException(message)
                        SharedPreferencesUtils.updateDavServerUrl(url)
                        SharedPreferencesUtils.updateDavUserName(davUser.trim())
                        SharedPreferencesUtils.updateDavPassword(davPassword)
                        SharedPreferencesUtils.updateDavLoginSuccess(true)
                    }
                    SyncProvider.S3 -> {
                        s3BackupManager.testAndSave(
                            endpoint, region, bucket, prefix,
                            accessKey, secretKey, pathStyle,
                        )
                    }
                }
                val previousProvider = SharedPreferencesUtils.syncProvider.first()
                if (previousProvider.isNotBlank() && previousProvider != provider.key) {
                    SharedPreferencesUtils.resetSyncBaseline()
                }
                SharedPreferencesUtils.updateSyncProvider(provider.key)
                SharedPreferencesUtils.updateSyncAutoEnabled(true)
                SharedPreferencesUtils.updateSyncOnboardingDone(true)
                busy = false
                syncing = true
                sawSyncing = false
                // 首次拉取（或两边都有数据时进冲突弹窗，由 Shell 接管展示）
                engine.syncNow()
            } catch (e: Exception) {
                busy = false
                testResult = false to (e.message ?: e.javaClass.simpleName)
            }
        }
    }

    // 首次同步进度/结果观察：见到 Syncing 后，Idle/Conflict 即关闭引导
    LaunchedEffect(syncState, syncing) {
        if (!syncing) return@LaunchedEffect
        when (val current = syncState) {
            is SyncState.Syncing -> sawSyncing = true
            is SyncState.Idle -> if (sawSyncing) {
                toast(Res.string.desktop_sync_done.str)
                onConfigured()
            }
            is SyncState.Conflict -> if (sawSyncing) onConfigured()
            is SyncState.Failed -> if (sawSyncing) {
                syncing = false
                syncError = current.message
            }
            SyncState.NotConfigured -> Unit
        }
    }

    SyncDialogShell(onDismissRequest = { if (!syncing) onDismiss() }) {
        Text(
            text = stringResource(Res.string.desktop_sync_title),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = AppTheme.colors.text,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(Res.string.desktop_sync_subtitle),
            fontSize = 13.5.sp,
            color = AppTheme.colors.subText,
        )
        Spacer(Modifier.height(18.dp))

        if (syncing) {
            val current = syncState
            if (current is SyncState.Syncing) {
                SyncProgressBlock(current)
            } else {
                SyncProgressBlock(SyncState.Syncing(SyncStage.CHECKING, null))
            }
        } else {
            // 通道切换
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AppTheme.colors.subText.copy(alpha = 0.08f))
                    .padding(4.dp),
            ) {
                SyncProvider.entries.forEach { candidate ->
                    val selected = provider == candidate
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (selected) AppTheme.colors.popup else Color.Transparent
                            )
                            .clickable(enabled = !busy) {
                                provider = candidate
                                providerTouched = true
                                testResult = null
                            }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = providerLabel(candidate),
                            fontSize = 14.sp,
                            fontWeight = if (selected) {
                                FontWeight.SemiBold
                            } else {
                                FontWeight.Normal
                            },
                            color = AppTheme.colors.text,
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (provider) {
                    SyncProvider.WEBDAV -> {
                        SyncField(
                            label = stringResource(Res.string.server_url),
                            value = davUrl,
                            onChange = { davUrl = it },
                            enabled = !busy,
                        )
                        SyncField(
                            label = stringResource(Res.string.username),
                            value = davUser,
                            onChange = { davUser = it },
                            enabled = !busy,
                        )
                        SyncField(
                            label = stringResource(Res.string.password),
                            value = davPassword,
                            onChange = { davPassword = it },
                            isPassword = true,
                            enabled = !busy,
                        )
                    }
                    SyncProvider.S3 -> {
                        SyncField(
                            label = stringResource(Res.string.s3_field_endpoint),
                            value = endpoint,
                            onChange = { endpoint = it },
                            enabled = !busy,
                        )
                        SyncField(
                            label = stringResource(Res.string.s3_field_bucket),
                            value = bucket,
                            onChange = { bucket = it },
                            enabled = !busy,
                        )
                        SyncField(
                            label = stringResource(Res.string.s3_field_ak),
                            value = accessKey,
                            onChange = { accessKey = it },
                            enabled = !busy,
                        )
                        SyncField(
                            label = stringResource(Res.string.s3_field_sk),
                            value = secretKey,
                            onChange = { secretKey = it },
                            isPassword = true,
                            enabled = !busy,
                        )
                        SyncField(
                            label = stringResource(Res.string.s3_field_region),
                            value = region,
                            onChange = { region = it },
                            enabled = !busy,
                        )
                        SyncField(
                            label = stringResource(Res.string.s3_field_prefix),
                            value = prefix,
                            onChange = { prefix = it },
                            enabled = !busy,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(Res.string.s3_path_style),
                                    fontSize = 14.sp,
                                    color = AppTheme.colors.text,
                                )
                                Text(
                                    text = stringResource(Res.string.s3_path_style_desc),
                                    fontSize = 12.sp,
                                    color = AppTheme.colors.subText,
                                )
                            }
                            Switch(
                                checked = pathStyle,
                                onCheckedChange = { pathStyle = it },
                                enabled = !busy,
                            )
                        }
                    }
                }
            }

            testResult?.let { (ok, message) ->
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (ok) {
                        message
                    } else {
                        stringResource(Res.string.desktop_sync_test_failed, message)
                    },
                    fontSize = 13.sp,
                    color = if (ok) SyncOkColor else AppTheme.colors.error,
                )
            }
            syncError?.let { message ->
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(Res.string.desktop_sync_test_failed, message),
                    fontSize = 13.sp,
                    color = AppTheme.colors.error,
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(Res.string.desktop_sync_auto_note),
                fontSize = 12.sp,
                color = AppTheme.colors.subText,
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onDismiss, enabled = !busy) {
                    Text(stringResource(Res.string.desktop_sync_later))
                }
                Spacer(Modifier.weight(1f))
                OutlinedButton(onClick = { runTest() }, enabled = !busy) {
                    Text(
                        if (busy) {
                            stringResource(Res.string.desktop_sync_syncing)
                        } else {
                            stringResource(Res.string.desktop_sync_test)
                        }
                    )
                }
                Button(onClick = { runConnect() }, enabled = !busy) {
                    Text(stringResource(Res.string.desktop_sync_connect))
                }
            }
        }
    }
}

/** 冲突弹窗：手机版/电脑版并排概况 + 三种处理（两份都留默认选中）。 */
@Composable
internal fun DesktopSyncConflictDialog(
    engine: SyncEngine,
    info: SyncConflictInfo,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val syncState by engine.state.collectAsState()
    var resolution by remember { mutableStateOf(ConflictResolution.KEEP_BOTH) }
    var resolving by remember { mutableStateOf(false) }
    var sawSyncing by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(syncState, resolving) {
        if (!resolving) return@LaunchedEffect
        when (val current = syncState) {
            is SyncState.Syncing -> sawSyncing = true
            is SyncState.Idle -> if (sawSyncing) {
                resolving = false
                finished = true
            }
            is SyncState.Failed -> if (sawSyncing) {
                resolving = false
                error = current.message
            }
            else -> Unit
        }
    }

    SyncDialogShell(onDismissRequest = { if (!resolving) onDismiss() }) {
        Text(
            text = stringResource(Res.string.desktop_sync_conflict_title),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = AppTheme.colors.text,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(Res.string.desktop_sync_conflict_desc),
            fontSize = 13.5.sp,
            color = AppTheme.colors.subText,
        )
        Spacer(Modifier.height(18.dp))

        // 手机版 / 电脑版并排
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SyncVersionCard(
                title = stringResource(Res.string.desktop_sync_phone_version),
                versionAt = info.remoteVersionAt,
                noteCount = info.remoteNoteCount,
                extra = info.remoteLabel.takeIf { it.isNotBlank() }?.let {
                    stringResource(Res.string.desktop_sync_remote_file, it)
                },
                modifier = Modifier.weight(1f),
            )
            SyncVersionCard(
                title = stringResource(Res.string.desktop_sync_computer_version),
                versionAt = info.localVersionAt,
                noteCount = info.localNoteCount,
                extra = providerLabel(info.provider),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(18.dp))

        when {
            resolving -> {
                val current = syncState
                if (current is SyncState.Syncing) {
                    SyncProgressBlock(current)
                } else {
                    SyncProgressBlock(SyncState.Syncing(SyncStage.MERGING, null))
                }
            }
            finished -> {
                Text(
                    text = stringResource(Res.string.desktop_sync_done),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SyncOkColor,
                )
                Spacer(Modifier.height(18.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    Spacer(Modifier.weight(1f))
                    Button(onClick = onDismiss) {
                        Text(stringResource(Res.string.close))
                    }
                }
            }
            else -> {
                ConflictOptionRow(
                    title = stringResource(Res.string.desktop_sync_keep_both),
                    desc = stringResource(Res.string.desktop_sync_keep_both_desc),
                    selected = resolution == ConflictResolution.KEEP_BOTH,
                    onClick = { resolution = ConflictResolution.KEEP_BOTH },
                )
                ConflictOptionRow(
                    title = stringResource(Res.string.desktop_sync_use_phone),
                    desc = stringResource(Res.string.desktop_sync_use_phone_desc),
                    selected = resolution == ConflictResolution.USE_REMOTE,
                    onClick = { resolution = ConflictResolution.USE_REMOTE },
                )
                ConflictOptionRow(
                    title = stringResource(Res.string.desktop_sync_use_computer),
                    desc = stringResource(Res.string.desktop_sync_use_computer_desc),
                    selected = resolution == ConflictResolution.USE_LOCAL,
                    onClick = { resolution = ConflictResolution.USE_LOCAL },
                )
                error?.let { message ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(
                            Res.string.desktop_sync_test_failed, message
                        ),
                        fontSize = 13.sp,
                        color = AppTheme.colors.error,
                    )
                }
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(Res.string.cancel))
                    }
                    Button(onClick = {
                        resolving = true
                        sawSyncing = false
                        error = null
                        scope.launch { engine.resolveConflict(resolution) }
                    }) {
                        Text(stringResource(Res.string.desktop_sync_resolve))
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncVersionCard(
    title: String,
    versionAt: Long,
    noteCount: Int?,
    extra: String?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(AppTheme.colors.subBackground)
            .border(0.5.dp, AppTheme.colors.stroke, RoundedCornerShape(14.dp))
            .padding(14.dp),
    ) {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppTheme.colors.text,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(
                Res.string.desktop_sync_version_time,
                formatSyncTime(versionAt),
            ),
            fontSize = 12.5.sp,
            color = AppTheme.colors.subText,
        )
        if (noteCount != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.desktop_notes_count, noteCount),
                fontSize = 12.5.sp,
                color = AppTheme.colors.subText,
            )
        }
        if (!extra.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = extra,
                fontSize = 11.5.sp,
                color = AppTheme.colors.subText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ConflictOptionRow(
    title: String,
    desc: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f).padding(top = 10.dp)) {
            Text(
                text = title,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                color = AppTheme.colors.text,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = desc,
                fontSize = 12.5.sp,
                color = AppTheme.colors.subText,
            )
        }
    }
}

/** 同步历史：记录列表 + 自动同步开关 + 立即同步 / 更换账号。 */
@Composable
internal fun DesktopSyncHistoryDialog(
    engine: SyncEngine,
    onDismiss: () -> Unit,
    onReconfigure: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val history by engine.history.collectAsState()
    val syncState by engine.state.collectAsState()
    val autoEnabled by SharedPreferencesUtils.syncAutoEnabled.collectAsState(true)

    LaunchedEffect(Unit) { engine.refresh() }

    SyncDialogShell(onDismissRequest = onDismiss) {
        Text(
            text = stringResource(Res.string.desktop_sync_history),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = AppTheme.colors.text,
        )
        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.desktop_sync_auto),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = AppTheme.colors.text,
                )
                Text(
                    text = stringResource(Res.string.desktop_sync_auto_desc),
                    fontSize = 12.sp,
                    color = AppTheme.colors.subText,
                )
            }
            Switch(
                checked = autoEnabled,
                onCheckedChange = { enabled ->
                    scope.launch { engine.setAutoSyncEnabled(enabled) }
                },
            )
        }
        Spacer(Modifier.height(14.dp))
        HorizontalDivider(color = AppTheme.colors.stroke)
        Spacer(Modifier.height(14.dp))

        if (syncState is SyncState.Syncing) {
            SyncProgressBlock(syncState as SyncState.Syncing)
            Spacer(Modifier.height(14.dp))
        }

        if (history.isEmpty()) {
            Text(
                text = stringResource(Res.string.desktop_sync_history_empty),
                fontSize = 13.5.sp,
                color = AppTheme.colors.subText,
                modifier = Modifier.padding(vertical = 18.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                itemsIndexed(history, key = { index, entry -> "$index-${entry.time}-${entry.direction}" }) { _, entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AppTheme.colors.subText.copy(alpha = 0.05f))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (entry.success) {
                                        SyncOkColor
                                    } else {
                                        AppTheme.colors.error
                                    }
                                )
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = buildString {
                                    append(
                                        when (entry.direction) {
                                            SyncDirection.PULL ->
                                                Res.string.desktop_sync_dir_pull.str
                                            SyncDirection.PUSH ->
                                                Res.string.desktop_sync_dir_push.str
                                            SyncDirection.MERGE ->
                                                Res.string.desktop_sync_dir_merge.str
                                            SyncDirection.CONFLICT ->
                                                Res.string.desktop_sync_dir_conflict.str
                                        }
                                    )
                                    entry.provider?.let { append(" · ${providerLabel(it)}") }
                                    append(" · ")
                                    append(
                                        if (entry.success) {
                                            Res.string.desktop_sync_result_ok.str
                                        } else {
                                            Res.string.desktop_sync_result_failed.str
                                        }
                                    )
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = AppTheme.colors.text,
                            )
                            if (entry.detail.isNotBlank()) {
                                Text(
                                    text = entry.detail,
                                    fontSize = 11.5.sp,
                                    color = AppTheme.colors.subText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Text(
                            text = formatSyncTime(entry.time),
                            fontSize = 11.5.sp,
                            color = AppTheme.colors.subText,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onReconfigure) {
                Text(stringResource(Res.string.desktop_sync_reconfigure))
            }
            Spacer(Modifier.weight(1f))
            OutlinedButton(
                onClick = { scope.launch { engine.syncNow() } },
                enabled = syncState !is SyncState.Syncing &&
                    syncState !is SyncState.NotConfigured,
            ) {
                Text(stringResource(Res.string.desktop_sync_now))
            }
            Button(onClick = onDismiss) {
                Text(stringResource(Res.string.close))
            }
        }
    }
}
