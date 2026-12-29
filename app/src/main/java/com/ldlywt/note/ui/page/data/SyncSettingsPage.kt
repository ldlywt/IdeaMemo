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
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.component.CompactSwitch
import com.ldlywt.note.R
import com.ldlywt.note.backup.ConflictResolution
import com.ldlywt.note.backup.SyncDirection
import com.ldlywt.note.backup.SyncProvider
import com.ldlywt.note.backup.SyncStage
import com.ldlywt.note.backup.SyncState
import com.ldlywt.note.component.ConfirmDialog
import com.ldlywt.note.component.DesignMono
import com.ldlywt.note.component.LineIcon
import com.ldlywt.note.component.LineIconKind
import com.ldlywt.note.component.RYDialog
import com.ldlywt.note.component.TitleBar
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.MotionProgressBar
import com.ldlywt.note.ui.motion.motionClickable
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.theme.LocalThemeTokens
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
    // 底栏「数据同步」内嵌时由首页顶栏提供标题，本页不再渲染自己的标题栏
    embedded: Boolean = false,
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
            .then(if (embedded) Modifier else Modifier.statusBarsPadding())
    ) {
        if (!embedded) {
            TitleBar(
                onBack = { navController.debouncedPopBackStack() },
                text = R.string.sync_title.str
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = tokens.spaceXs, bottom = 31.dp),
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
                        icon = LineIconKind.Cloud,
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
                        icon = LineIconKind.Database,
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
                        icon = LineIconKind.Download,
                        title = R.string.sync_auto_pull.str,
                        desc = R.string.sync_auto_pull_desc.str,
                        enabled = autoPull,
                        showDivider = true,
                        onChange = viewModel::setAutoPull,
                    )
                    SyncSwitchRow(
                        icon = LineIconKind.Upload,
                        title = R.string.sync_auto_push.str,
                        desc = R.string.sync_auto_push_desc.str,
                        enabled = autoPush,
                        showDivider = true,
                        onChange = viewModel::setAutoPush,
                    )
                    SyncSwitchRow(
                        icon = LineIconKind.Wifi,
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
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LocalAppPalette.current.strong,
                            contentColor = LocalAppPalette.current.onStrong,
                        ),
                    ) {
                        LineIcon(
                            kind = LineIconKind.Sync,
                            color = LocalAppPalette.current.onStrong,
                            modifier = Modifier.size(tokens.iconGlyph),
                        )
                        Spacer(Modifier.width(tokens.spaceS))
                        Text(R.string.sync_now.str, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(tokens.sectionGap)) {
                        OutlinedButton(
                            onClick = { runManual { viewModel.pullNow() } },
                            enabled = configured && !syncing,
                            modifier = Modifier.weight(1f).height(tokens.menuItemMinHeight),
                            shape = RoundedCornerShape(9.dp),
                        ) {
                            LineIcon(LineIconKind.Download, SaltTheme.colors.text, Modifier.size(14.dp))
                            Spacer(Modifier.width(tokens.spaceS))
                            Text(R.string.sync_pull_now.str, fontSize = 15.5.sp)
                        }
                        OutlinedButton(
                            onClick = { runManual { viewModel.pushNow() } },
                            enabled = configured && !syncing,
                            modifier = Modifier.weight(1f).height(tokens.menuItemMinHeight),
                            shape = RoundedCornerShape(9.dp),
                        ) {
                            LineIcon(LineIconKind.Upload, SaltTheme.colors.text, Modifier.size(14.dp))
                            Spacer(Modifier.width(tokens.spaceS))
                            Text(R.string.sync_push_now.str, fontSize = 15.5.sp)
                        }
                    }
                }
            }

            item {
                SyncGroupCard {
                    SyncRow(
                        icon = LineIconKind.Phone,
                        title = R.string.sync_device.str,
                        desc = R.string.sync_device_desc.str,
                        trailingText = deviceName,
                        showDivider = configured,
                        onClick = { showDeviceDialog = true },
                    )
                    if (configured) {
                        SyncRow(
                            icon = LineIconKind.Link,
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
                            fontSize = 14.5.sp,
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
                    fontSize = 16.sp,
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
            LineIconKind.Cloud,
            R.string.sync_status_not_configured.str,
            R.string.sync_status_not_configured_desc.str,
        )
        is SyncState.Idle -> Triple(
            LineIconKind.Sync,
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
            LineIconKind.Sync,
            R.string.sync_status_syncing.str,
            stageLabel(state.stage),
        )
        is SyncState.Conflict -> Triple(
            LineIconKind.Alert,
            R.string.sync_status_conflict.str,
            R.string.sync_conflict_pending.str,
        )
        is SyncState.Failed -> Triple(
            LineIconKind.Alert,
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
        else -> SaltTheme.colors.text
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = tokens.pagePaddingH)
            .clip(RoundedCornerShape(LocalThemeTokens.current.groupCorner))
            .background(syncCardColor())
            .clickable(enabled = isConflictPending || state is SyncState.Conflict) {
                onConflictClick()
            }
            .padding(horizontal = tokens.spaceL, vertical = tokens.spaceL),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 状态圆标：灰圆 + 线条图标，同步中持续旋转（设计稿 sync-orb）
            val spin = remember { Animatable(0f) }
            LaunchedEffect(state is SyncState.Syncing) {
                if (state is SyncState.Syncing) {
                    while (true) {
                        spin.animateTo(spin.value + 360f, tween(1000, easing = LinearEasing))
                    }
                } else {
                    spin.snapTo(0f)
                }
            }
            Box(
                modifier = Modifier
                    .size(43.dp)
                    .clip(CircleShape)
                    .background(palette.soft),
                contentAlignment = Alignment.Center,
            ) {
                LineIcon(
                    kind = icon,
                    color = accent,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = spin.value },
                )
            }
            Spacer(Modifier.width(tokens.rowPaddingH))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text,
                )
                Spacer(Modifier.height(tokens.spaceXs))
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    lineHeight = 17.5.sp,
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
                height = 4.dp,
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
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(tokens.spaceM)
            ) {
                Text(
                    text = R.string.sync_conflict_desc.str,
                    fontSize = 14.5.sp,
                    lineHeight = 18.5.sp,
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
    icon: LineIconKind,
    title: String,
    lines: List<String>,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalDensityTokens.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(19.dp))
            .background(SaltTheme.colors.subBackground)
            .padding(horizontal = tokens.spaceM, vertical = tokens.spaceM),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = SaltTheme.colors.text, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(tokens.spaceS))
            Text(title, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = SaltTheme.colors.text)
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
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.soft else Color.Transparent)
            .motionClickable(onClick = onClick)
            .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceM),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SyncRadio(selected = selected)
        Spacer(Modifier.width(tokens.spaceM))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = SaltTheme.colors.text)
            Spacer(Modifier.height(2.dp))
            Text(desc, fontSize = 13.sp, lineHeight = 17.5.sp, color = SaltTheme.colors.subText)
        }
    }
}

@Composable
private fun SyncRadio(selected: Boolean) {
    val palette = LocalAppPalette.current
    Box(
        modifier = Modifier
            .size(18.dp)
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
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(palette.primary)
            )
        }
    }
}

// ---- 与数据管理页同规格的基础组件（该页组件为 private，这里同名规格复刻） ----

@Composable
private fun syncCardColor(): Color = SaltTheme.colors.subBackground

@Composable
private fun SyncSectionLabel(title: String) {
    val tokens = LocalDensityTokens.current
    Text(
        text = title,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = SaltTheme.colors.subText,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)
    )
}

@Composable
private fun SyncGroupCard(content: @Composable ColumnScope.() -> Unit) {
    val tokens = LocalDensityTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = tokens.pagePaddingH)
            .clip(RoundedCornerShape(LocalThemeTokens.current.groupCorner))
            .background(syncCardColor())
            .padding(vertical = 4.dp),
        content = content
    )
}

@Composable
private fun SyncRowIcon(icon: LineIconKind, accent: Color) {
    Box(
        modifier = Modifier.size(22.dp),
        contentAlignment = Alignment.Center
    ) {
        LineIcon(kind = icon, color = accent, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SyncRowDivider() {
    val tokens = LocalDensityTokens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = tokens.rowDividerIndent, end = tokens.rowPaddingH)
            .height(1.dp)
            .background(SaltTheme.colors.stroke)
    )
}

@Composable
private fun SyncRow(
    icon: LineIconKind,
    title: String,
    desc: String?,
    onClick: () -> Unit,
    trailingText: String? = null,
    danger: Boolean = false,
    showDivider: Boolean = false,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val accent = if (danger) Color(0xFFE5484D) else SaltTheme.colors.text
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 62.dp)
                .clickable { onClick() }
                .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SyncRowIcon(icon = icon, accent = accent)
            Spacer(Modifier.width(tokens.rowIconGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (danger) accent else SaltTheme.colors.text
                )
                if (!desc.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(desc, fontSize = 13.sp, lineHeight = 16.sp, color = SaltTheme.colors.subText)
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
                modifier = Modifier.size(14.dp)
            )
        }
        if (showDivider) SyncRowDivider()
    }
}

@Composable
private fun SyncSwitchRow(
    icon: LineIconKind,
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
                .heightIn(min = 62.dp)
                .clickable { onChange(!enabled) }
                .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SyncRowIcon(icon = icon, accent = SaltTheme.colors.text)
            Spacer(Modifier.width(tokens.rowIconGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = SaltTheme.colors.text)
                if (!desc.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(desc, fontSize = 13.sp, lineHeight = 16.sp, color = SaltTheme.colors.subText)
                }
            }
            CompactSwitch(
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
    icon: LineIconKind,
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
                .heightIn(min = 62.dp)
                .clickable { onClick() }
                .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SyncRowIcon(icon = icon, accent = SaltTheme.colors.text)
            Spacer(Modifier.width(tokens.rowIconGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = SaltTheme.colors.text)
                Spacer(Modifier.height(2.dp))
                Text(desc, fontSize = 13.sp, lineHeight = 16.sp, color = SaltTheme.colors.subText)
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
        SyncDirection.PULL -> LineIconKind.Download
        SyncDirection.PUSH -> LineIconKind.Upload
        SyncDirection.MERGE -> LineIconKind.Sync
        SyncDirection.CONFLICT -> LineIconKind.Alert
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
                accent = if (success) SaltTheme.colors.text else Color(0xFFE5484D),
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
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = time.toTime() + if (detail.isBlank()) "" else " · $detail",
                    fontSize = 12.sp,
                    lineHeight = 16.5.sp,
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
