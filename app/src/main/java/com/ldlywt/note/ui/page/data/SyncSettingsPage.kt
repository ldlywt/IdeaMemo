package com.ldlywt.note.ui.page.data

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.backup.ConflictResolution
import com.ldlywt.note.backup.SyncDirection
import com.ldlywt.note.backup.SyncProvider
import com.ldlywt.note.backup.SyncStage
import com.ldlywt.note.backup.SyncState
import com.ldlywt.note.component.ConfirmDialog
import com.ldlywt.note.component.RYDialog
import com.ldlywt.note.component.TitleBar
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.MotionProgressBar
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toTime
import com.ldlywt.note.utils.toast
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.TextButton
import kotlinx.coroutines.launch

/**
 * 双端同步设置页（阶段 2 手机端）：状态卡、通道选择、自动拉取/推送/仅 Wi-Fi 开关、
 * 手动立即同步/拉取/推送、设备名、断开同步与同步历史。
 * 冲突弹窗 [SyncConflictDialog] 同时挂在主页全局，启动自动拉取撞到冲突时直接弹出。
 */
@Composable
fun SyncSettingsPage(
    navController: NavHostController,
    viewModel: SyncViewModel = hiltViewModel(),
) {
    val tokens = LocalDensityTokens.current
    val state by viewModel.syncState.collectAsState()
    val history by viewModel.syncHistory.collectAsState()
    val autoPull by viewModel.autoPull.collectAsState(true)
    val autoPush by viewModel.autoPush.collectAsState(true)
    val wifiOnly by viewModel.wifiOnly.collectAsState(false)
    val selectedProvider by viewModel.selectedProvider.collectAsState("")
    val webDavConfigured by viewModel.webDavConfigured.collectAsState(false)
    val s3Configured by viewModel.s3Configured.collectAsState(false)
    val scope = rememberCoroutineScope()

    var deviceName by remember { mutableStateOf("") }
    var showDeviceDialog by remember { mutableStateOf(false) }
    var showDisconnectConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refresh()
        deviceName = viewModel.deviceName()
    }

    val syncing = state is SyncState.Syncing
    val configured = state !is SyncState.NotConfigured

    fun runManual(action: suspend () -> Unit) {
        scope.launch {
            action()
            when (val result = viewModel.syncState.value) {
                is SyncState.Idle -> toast(R.string.sync_done_toast.str)
                is SyncState.Failed -> toast(
                    if (result.message == "conflict-pending") {
                        R.string.sync_conflict_pending.str
                    } else {
                        R.string.sync_failed_toast.str.format(result.message)
                    }
                )
                else -> Unit // 冲突由弹窗处理，同步中不重复提示
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = SaltTheme.colors.background)
            .statusBarsPadding()
    ) {
        TitleBar(
            onBack = { navController.debouncedPopBackStack() },
            text = R.string.sync_title.str
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = tokens.spaceXs, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(tokens.sectionGap)
        ) {
            item {
                SyncStatusCard(
                    state = state,
                    deviceName = deviceName,
                    onConflictClick = { viewModel.reopenConflict() },
                )
            }

            item { SyncSectionLabel(R.string.sync_provider_section.str) }
            item {
                SyncGroupCard {
                    SyncProviderRow(
                        icon = Icons.Outlined.Language,
                        title = "WebDAV",
                        desc = if (webDavConfigured) {
                            R.string.sync_provider_webdav_desc.str
                        } else {
                            R.string.sync_provider_not_configured.str
                        },
                        selected = configured && effectiveProvider(
                            selectedProvider, webDavConfigured, s3Configured
                        ) == SyncProvider.WEBDAV,
                        showDivider = true,
                        onClick = {
                            if (webDavConfigured) {
                                viewModel.selectProvider(SyncProvider.WEBDAV)
                            } else {
                                navController.navigate(Screen.DataManager)
                            }
                        },
                    )
                    SyncProviderRow(
                        icon = Icons.Outlined.Storage,
                        title = "S3",
                        desc = if (s3Configured) {
                            R.string.sync_provider_s3_desc.str
                        } else {
                            R.string.sync_provider_not_configured.str
                        },
                        selected = configured && effectiveProvider(
                            selectedProvider, webDavConfigured, s3Configured
                        ) == SyncProvider.S3,
                        onClick = {
                            if (s3Configured) {
                                viewModel.selectProvider(SyncProvider.S3)
                            } else {
                                navController.navigate(Screen.S3Config)
                            }
                        },
                    )
                }
            }

            item { SyncSectionLabel(R.string.sync_auto_section.str) }
            item {
                SyncGroupCard {
                    SyncSwitchRow(
                        icon = Icons.Outlined.CloudDownload,
                        title = R.string.sync_auto_pull.str,
                        desc = R.string.sync_auto_pull_desc.str,
                        enabled = autoPull,
                        showDivider = true,
                        onChange = viewModel::setAutoPull,
                    )
                    SyncSwitchRow(
                        icon = Icons.Outlined.CloudUpload,
                        title = R.string.sync_auto_push.str,
                        desc = R.string.sync_auto_push_desc.str,
                        enabled = autoPush,
                        showDivider = true,
                        onChange = viewModel::setAutoPush,
                    )
                    SyncSwitchRow(
                        icon = Icons.Outlined.Wifi,
                        title = R.string.sync_wifi_only.str,
                        desc = R.string.sync_wifi_only_desc.str,
                        enabled = wifiOnly,
                        onChange = viewModel::setWifiOnly,
                    )
                }
            }

            item { SyncSectionLabel(R.string.sync_manual_section.str) }
            item {
                Column(
                    modifier = Modifier.padding(horizontal = tokens.spaceL),
                    verticalArrangement = Arrangement.spacedBy(tokens.sectionGap),
                ) {
                    Button(
                        onClick = { runManual { viewModel.syncNow() } },
                        enabled = configured && !syncing,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(tokens.groupCardCorner - 4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LocalAppPalette.current.primary,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(tokens.iconGlyph))
                        Spacer(Modifier.width(tokens.spaceS))
                        Text(R.string.sync_now.str, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(tokens.sectionGap)) {
                        OutlinedButton(
                            onClick = { runManual { viewModel.pullNow() } },
                            enabled = configured && !syncing,
                            modifier = Modifier.weight(1f).height(tokens.menuItemMinHeight),
                            shape = RoundedCornerShape(tokens.groupCardCorner - 4.dp),
                        ) {
                            Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(tokens.spaceS - 2.dp))
                            Text(R.string.sync_pull_now.str, fontSize = 15.sp)
                        }
                        OutlinedButton(
                            onClick = { runManual { viewModel.pushNow() } },
                            enabled = configured && !syncing,
                            modifier = Modifier.weight(1f).height(tokens.menuItemMinHeight),
                            shape = RoundedCornerShape(tokens.groupCardCorner - 4.dp),
                        ) {
                            Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(tokens.spaceS - 2.dp))
                            Text(R.string.sync_push_now.str, fontSize = 15.sp)
                        }
                    }
                }
            }

            item {
                SyncGroupCard {
                    SyncRow(
                        icon = Icons.Outlined.Smartphone,
                        title = R.string.sync_device.str,
                        desc = R.string.sync_device_desc.str,
                        trailingText = deviceName,
                        showDivider = configured,
                        onClick = { showDeviceDialog = true },
                    )
                    if (configured) {
                        SyncRow(
                            icon = Icons.Outlined.LinkOff,
                            title = R.string.sync_disconnect.str,
                            desc = R.string.sync_disconnect_desc.str,
                            danger = true,
                            onClick = { showDisconnectConfirm = true },
                        )
                    }
                }
            }

            item { SyncSectionLabel(R.string.sync_history.str) }
            if (history.isEmpty()) {
                item {
                    SyncGroupCard {
                        Text(
                            text = R.string.sync_history_empty.str,
                            fontSize = 14.sp,
                            color = SaltTheme.colors.subText,
                            modifier = Modifier.padding(horizontal = tokens.spaceL, vertical = tokens.spaceL),
                        )
                    }
                }
            } else {
                item {
                    SyncGroupCard {
                        history.forEachIndexed { index, entry ->
                            SyncHistoryRow(
                                direction = entry.direction,
                                success = entry.success,
                                time = entry.time,
                                provider = entry.provider,
                                detail = entry.detail,
                                showDivider = index != history.lastIndex,
                            )
                        }
                    }
                }
            }
        }
    }

    // 本页内的冲突弹窗（主页全局也挂了一份，状态同源不会重复弹两层：
    // 本页打开时主页在导航栈下层不组合）。
    SyncConflictDialog(viewModel = viewModel)

    if (showDeviceDialog) {
        var draft by remember(deviceName) { mutableStateOf(deviceName) }
        RYDialog(
            visible = true,
            onDismissRequest = { showDeviceDialog = false },
            title = {
                Text(
                    text = R.string.sync_device_edit_title.str,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text,
                )
            },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text(R.string.sync_device_hint.str) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.setDeviceName(draft)
                        deviceName = draft.trim().ifBlank { deviceName }
                        showDeviceDialog = false
                        scope.launch { deviceName = viewModel.deviceName() }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(R.string.ok),
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeviceDialog = false },
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(R.string.cancel),
                    textColor = SaltTheme.colors.subText,
                    backgroundColor = SaltTheme.colors.subBackground,
                )
            },
        )
    }

    ConfirmDialog(
        visible = showDisconnectConfirm,
        title = R.string.sync_disconnect_confirm_title.str,
        content = R.string.sync_disconnect_confirm_desc.str,
        onDismissRequest = { showDisconnectConfirm = false },
        onConfirmRequest = {
            showDisconnectConfirm = false
            viewModel.disconnect()
        },
    )
}

/** 与引擎 configuredProvider 相同的推断（不含断开判断，调用方已处理），仅供通道行选中态展示。 */
private fun effectiveProvider(
    selected: String,
    webDavConfigured: Boolean,
    s3Configured: Boolean,
): SyncProvider? {
    val chosen = SyncProvider.fromKey(selected)
    if (chosen != null) {
        val ok = if (chosen == SyncProvider.WEBDAV) webDavConfigured else s3Configured
        if (ok) return chosen
    }
    return when {
        s3Configured -> SyncProvider.S3
        webDavConfigured -> SyncProvider.WEBDAV
        else -> null
    }
}

/** 状态卡：云朵图标 + 状态文案 + 通道/设备/上次同步 + 同步进度。 */
@Composable
private fun SyncStatusCard(
    state: SyncState,
    deviceName: String,
    onConflictClick: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val isConflictPending = state is SyncState.Failed && state.message == "conflict-pending"
    val (icon, title, subtitle) = when (state) {
        is SyncState.NotConfigured -> Triple(
            Icons.Outlined.Cloud,
            R.string.sync_status_not_configured.str,
            R.string.sync_status_not_configured_desc.str,
        )
        is SyncState.Idle -> Triple(
            Icons.Outlined.CheckCircleOutline,
            if (state.lastSyncAt == 0L) {
                R.string.sync_status_never.str
            } else {
                R.string.sync_status_idle.str
            },
            listOfNotNull(
                providerLabel(state.provider),
                deviceName.takeIf { it.isNotBlank() },
                if (state.lastSyncAt == 0L) null
                else R.string.sync_last_at.str.format(state.lastSyncAt.toTime()),
            ).joinToString(" · "),
        )
        is SyncState.Syncing -> Triple(
            Icons.Outlined.Sync,
            R.string.sync_status_syncing.str,
            stageLabel(state.stage),
        )
        is SyncState.Conflict -> Triple(
            Icons.Outlined.ErrorOutline,
            R.string.sync_status_conflict.str,
            R.string.sync_conflict_pending.str,
        )
        is SyncState.Failed -> Triple(
            Icons.Outlined.ErrorOutline,
            if (isConflictPending) {
                R.string.sync_status_conflict.str
            } else {
                R.string.sync_status_failed.str
            },
            if (isConflictPending) {
                R.string.sync_conflict_pending.str
            } else {
                state.message
            },
        )
    }
    val accent = when (state) {
        is SyncState.Conflict -> Color(0xFFE5484D)
        is SyncState.Failed -> Color(0xFFE5484D)
        is SyncState.NotConfigured -> SaltTheme.colors.subText
        else -> palette.primary
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = tokens.spaceL)
            .clip(RoundedCornerShape(tokens.groupCardCorner))
            .background(syncCardColor())
            .clickable(enabled = isConflictPending || state is SyncState.Conflict) {
                onConflictClick()
            }
            .padding(horizontal = tokens.spaceL, vertical = tokens.spaceL),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(tokens.iconBox + 8.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(tokens.iconGlyph + 6.dp))
            }
            Spacer(Modifier.width(tokens.rowPaddingH))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text,
                )
                Spacer(Modifier.height(tokens.spaceXs - 1.dp))
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = SaltTheme.colors.subText,
                )
            }
        }
        if (state is SyncState.Syncing) {
            Spacer(Modifier.height(tokens.rowPaddingH))
            // 真实进度条 + 阶段文案；未知总量时微光扫过，不假装完成
            MotionProgressBar(
                progress = state.progress,
                modifier = Modifier.fillMaxWidth(),
                trackColor = palette.track,
                fillColor = palette.primary,
                height = 6.dp,
            )
        }
    }
}

/**
 * 冲突弹窗：电脑版 / 手机版并排概况 + 三选一（默认预选两份都留）。
 * 挂在主页全局与同步设置页，引擎状态为 Conflict 时弹出；
 * 「稍后处理」只收起弹窗，冲突保留待下次同步再判定。
 */
@Composable
fun SyncConflictDialog(viewModel: SyncViewModel = hiltViewModel()) {
    val tokens = LocalDensityTokens.current
    val state by viewModel.syncState.collectAsState()
    val conflict = (state as? SyncState.Conflict)?.info ?: return
    var resolution by remember(conflict) { mutableStateOf(ConflictResolution.KEEP_BOTH) }

    RYDialog(
        visible = true,
        onDismissRequest = { viewModel.dismissConflict() },
        title = {
            Text(
                text = R.string.sync_conflict_title.str,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(tokens.spaceM)
            ) {
                Text(
                    text = R.string.sync_conflict_desc.str,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = SaltTheme.colors.subText,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(tokens.sectionGap)) {
                    SyncVersionCard(
                        modifier = Modifier.weight(1f).motionEnter(
                            index = 0, kind = MotionEnterKind.Left, durationMs = Motion.Standard
                        ),
                        icon = Icons.Outlined.Computer,
                        title = R.string.sync_conflict_remote.str,
                        lines = listOfNotNull(
                            R.string.sync_conflict_updated_at.str
                                .format(conflict.remoteVersionAt.toTime()),
                            conflict.remoteNoteCount?.let {
                                R.string.sync_conflict_note_count.str.format(it)
                            },
                            conflict.remoteLabel.takeIf { it.isNotBlank() }?.let {
                                R.string.sync_conflict_remote_file.str.format(it)
                            },
                        ),
                    )
                    SyncVersionCard(
                        modifier = Modifier.weight(1f).motionEnter(
                            index = 1, kind = MotionEnterKind.Left, durationMs = Motion.Standard
                        ),
                        icon = Icons.Outlined.Smartphone,
                        title = R.string.sync_conflict_local.str,
                        lines = listOf(
                            R.string.sync_conflict_updated_at.str
                                .format(conflict.localVersionAt.toTime()),
                            R.string.sync_conflict_note_count.str
                                .format(conflict.localNoteCount),
                        ),
                    )
                }
                SyncResolutionRow(
                    title = R.string.sync_keep_both.str,
                    desc = R.string.sync_keep_both_desc.str,
                    selected = resolution == ConflictResolution.KEEP_BOTH,
                    onClick = { resolution = ConflictResolution.KEEP_BOTH },
                )
                SyncResolutionRow(
                    title = R.string.sync_use_remote.str,
                    desc = R.string.sync_use_remote_desc.str,
                    selected = resolution == ConflictResolution.USE_REMOTE,
                    onClick = { resolution = ConflictResolution.USE_REMOTE },
                )
                SyncResolutionRow(
                    title = R.string.sync_use_local.str,
                    desc = R.string.sync_use_local_desc.str,
                    selected = resolution == ConflictResolution.USE_LOCAL,
                    onClick = { resolution = ConflictResolution.USE_LOCAL },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { viewModel.resolveConflict(resolution) },
                modifier = Modifier.fillMaxWidth(),
                text = R.string.sync_resolve.str,
            )
        },
        dismissButton = {
            TextButton(
                onClick = { viewModel.dismissConflict() },
                modifier = Modifier.fillMaxWidth(),
                text = R.string.sync_later.str,
                textColor = SaltTheme.colors.subText,
                backgroundColor = SaltTheme.colors.subBackground,
            )
        },
    )
}

@Composable
private fun SyncVersionCard(
    icon: ImageVector,
    title: String,
    lines: List<String>,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalDensityTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(tokens.groupCardCorner - 4.dp))
            .background(SaltTheme.colors.subBackground)
            .padding(horizontal = tokens.spaceM, vertical = tokens.spaceM),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = SaltTheme.colors.text, modifier = Modifier.size(tokens.iconGlyph - 2.dp))
            Spacer(Modifier.width(tokens.spaceS - 2.dp))
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = SaltTheme.colors.text)
        }
        lines.forEach { line ->
            Spacer(Modifier.height(tokens.spaceXs))
            Text(line, fontSize = 12.sp, lineHeight = 16.sp, color = SaltTheme.colors.subText)
        }
    }
}

@Composable
private fun SyncResolutionRow(
    title: String,
    desc: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(tokens.groupCardCorner - 4.dp))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) palette.primary else SaltTheme.colors.subText.copy(alpha = 0.25f),
                shape = RoundedCornerShape(tokens.groupCardCorner - 4.dp),
            )
            .background(if (selected) palette.soft else Color.Transparent)
            .motionClickable(onClick = onClick)
            .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SyncRadio(selected = selected)
        Spacer(Modifier.width(tokens.spaceM))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = SaltTheme.colors.text)
            Spacer(Modifier.height(2.dp))
            Text(desc, fontSize = 13.sp, lineHeight = 18.sp, color = SaltTheme.colors.subText)
        }
    }
}

@Composable
private fun SyncRadio(selected: Boolean) {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .border(
                width = 2.dp,
                color = if (selected) palette.primary else SaltTheme.colors.subText.copy(alpha = 0.5f),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(palette.primary)
            )
        }
    }
}

// ---- 与数据管理页同规格的基础组件（该页组件为 private，这里同名规格复刻） ----

@Composable
private fun syncCardColor(): Color {
    val palette = LocalAppPalette.current
    return if (palette.isDark) SaltTheme.colors.subBackground else Color.White
}

@Composable
private fun SyncSectionLabel(title: String) {
    val tokens = LocalDensityTokens.current
    Text(
        text = title,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = SaltTheme.colors.subText,
        modifier = Modifier.padding(horizontal = tokens.spaceXl, vertical = 2.dp)
    )
}

@Composable
private fun SyncGroupCard(content: @Composable ColumnScope.() -> Unit) {
    val tokens = LocalDensityTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = tokens.spaceL)
            .clip(RoundedCornerShape(tokens.groupCardCorner))
            .background(syncCardColor())
            .padding(vertical = tokens.spaceS - 2.dp),
        content = content
    )
}

@Composable
private fun SyncRowIcon(icon: ImageVector, accent: Color) {
    val tokens = LocalDensityTokens.current
    val isDark = LocalAppPalette.current.isDark
    Box(
        modifier = Modifier
            .size(tokens.iconBox)
            .clip(RoundedCornerShape(tokens.iconBoxCorner))
            .background(accent.copy(alpha = if (isDark) 0.18f else 0.10f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(tokens.iconGlyph))
    }
}

@Composable
private fun SyncRowDivider() {
    val tokens = LocalDensityTokens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = tokens.rowDividerIndent, end = tokens.rowPaddingH)
            .height(0.5.dp)
            .background(SaltTheme.colors.subText.copy(alpha = 0.15f))
    )
}

@Composable
private fun SyncRow(
    icon: ImageVector,
    title: String,
    desc: String?,
    onClick: () -> Unit,
    trailingText: String? = null,
    danger: Boolean = false,
    showDivider: Boolean = false,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val accent = if (danger) Color(0xFFE5484D) else palette.primary
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .clickable { onClick() }
                .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SyncRowIcon(icon = icon, accent = accent)
            Spacer(Modifier.width(tokens.rowIconGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (danger) accent else SaltTheme.colors.text
                )
                if (!desc.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(desc, fontSize = 13.sp, lineHeight = 17.sp, color = SaltTheme.colors.subText)
                }
            }
            if (!trailingText.isNullOrBlank()) {
                Text(trailingText, fontSize = 13.sp, color = SaltTheme.colors.subText)
                Spacer(Modifier.width(tokens.spaceXs))
            }
            Icon(
                Icons.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = SaltTheme.colors.subText.copy(alpha = 0.6f),
                modifier = Modifier.size(tokens.iconGlyph - 2.dp)
            )
        }
        if (showDivider) SyncRowDivider()
    }
}

@Composable
private fun SyncSwitchRow(
    icon: ImageVector,
    title: String,
    desc: String?,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
    showDivider: Boolean = false,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .clickable { onChange(!enabled) }
                .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SyncRowIcon(icon = icon, accent = palette.primary)
            Spacer(Modifier.width(tokens.rowIconGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = SaltTheme.colors.text)
                if (!desc.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(desc, fontSize = 13.sp, lineHeight = 17.sp, color = SaltTheme.colors.subText)
                }
            }
            Switch(
                checked = enabled,
                onCheckedChange = { onChange(it) },
                colors = SwitchDefaults.colors(
                    checkedTrackColor = palette.primary,
                    checkedThumbColor = Color.White
                )
            )
        }
        if (showDivider) SyncRowDivider()
    }
}

@Composable
private fun SyncProviderRow(
    icon: ImageVector,
    title: String,
    desc: String,
    selected: Boolean,
    showDivider: Boolean = false,
    onClick: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .clickable { onClick() }
                .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SyncRowIcon(icon = icon, accent = palette.primary)
            Spacer(Modifier.width(tokens.rowIconGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = SaltTheme.colors.text)
                Spacer(Modifier.height(2.dp))
                Text(desc, fontSize = 13.sp, lineHeight = 17.sp, color = SaltTheme.colors.subText)
            }
            SyncRadio(selected = selected)
        }
        if (showDivider) SyncRowDivider()
    }
}

@Composable
private fun SyncHistoryRow(
    direction: SyncDirection,
    success: Boolean,
    time: Long,
    provider: SyncProvider?,
    detail: String,
    showDivider: Boolean,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val icon = when (direction) {
        SyncDirection.PULL -> Icons.Outlined.CloudDownload
        SyncDirection.PUSH -> Icons.Outlined.CloudUpload
        SyncDirection.MERGE -> Icons.Outlined.Sync
        SyncDirection.CONFLICT -> Icons.Outlined.ErrorOutline
    }
    val dirLabel = when (direction) {
        SyncDirection.PULL -> R.string.sync_dir_pull.str
        SyncDirection.PUSH -> R.string.sync_dir_push.str
        SyncDirection.MERGE -> R.string.sync_dir_merge.str
        SyncDirection.CONFLICT -> R.string.sync_dir_conflict.str
    }
    val resultLabel = if (success) R.string.sync_result_ok.str else R.string.sync_result_failed.str
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = tokens.rowPaddingH, vertical = tokens.sectionGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SyncRowIcon(
                icon = icon,
                accent = if (success) palette.primary else Color(0xFFE5484D),
            )
            Spacer(Modifier.width(tokens.rowIconGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = listOfNotNull(
                        dirLabel,
                        provider?.let { providerLabel(it) },
                        resultLabel,
                    ).joinToString(" · "),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = time.toTime() + if (detail.isBlank()) "" else " · $detail",
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = SaltTheme.colors.subText
                )
            }
        }
        if (showDivider) SyncRowDivider()
    }
}

private fun providerLabel(provider: SyncProvider): String = when (provider) {
    SyncProvider.WEBDAV -> R.string.sync_via_webdav.str
    SyncProvider.S3 -> R.string.sync_via_s3.str
}

private fun stageLabel(stage: SyncStage): String = when (stage) {
    SyncStage.CHECKING -> R.string.sync_stage_checking.str
    SyncStage.PULLING -> R.string.sync_stage_pulling.str
    SyncStage.PUSHING -> R.string.sync_stage_pushing.str
    SyncStage.SAVING_COPY -> R.string.sync_stage_saving_copy.str
    SyncStage.MERGING -> R.string.sync_stage_merging.str
}
