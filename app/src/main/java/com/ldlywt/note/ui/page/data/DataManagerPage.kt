package com.ldlywt.note.ui.page.data

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Timelapse
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.backup.S3BackupManager
import com.ldlywt.note.backup.model.DavData
import com.ldlywt.note.component.LoadingComponent
import com.ldlywt.note.component.RYDialog
import com.ldlywt.note.component.SaltDragHandle
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.motion.Motion
import com.ldlywt.note.ui.motion.MotionEnterKind
import com.ldlywt.note.ui.motion.motionEnter
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.BackUp
import com.ldlywt.note.utils.ChoseFolderContract
import com.ldlywt.note.utils.ExportHtmlContract
import com.ldlywt.note.utils.ExportMarkDownContract
import com.ldlywt.note.utils.ExportTextContract
import com.ldlywt.note.utils.ExportUriMemory
import com.ldlywt.note.utils.ImportHtmlZipContract
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.lunchMain
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toast
import com.moriafly.salt.ui.ItemEdit
import com.moriafly.salt.ui.ItemEditPassword
import com.moriafly.salt.ui.ItemOutHalfSpacer
import com.moriafly.salt.ui.ItemOutSpacer
import com.moriafly.salt.ui.ItemTitle
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text as SaltText
import com.moriafly.salt.ui.TextButton as SaltTextButton
import com.ldlywt.note.component.TitleBar
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.ldlywt.note.ui.theme.saltDimenScale
import com.moriafly.salt.ui.UnstableSaltApi
import com.moriafly.salt.ui.dialog.BasicDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(UnstableSaltApi::class)
@Composable
fun DataManagerPage(
    navController: NavHostController, viewModel: DataManagerViewModel = hiltViewModel()
) {
    val tokens = LocalDensityTokens.current
    val noteState = LocalMemosState.current
    val scope = rememberCoroutineScope()
    var showChoseFolderDialog by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var isSuccess by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<Float?>(null) }
    val onProgress: (Float) -> Unit = { value -> progress = value }
    val webDavList = remember { mutableListOf<DavData>() }
    var openBottomSheet by rememberSaveable { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current as AppCompatActivity
    var webInputDialog: Boolean by remember { mutableStateOf(false) }
    val autoBackSwitchState = SharedPreferencesUtils.localAutoBackup.collectAsState(false)
    val jianGuoCloudSwitchState = SharedPreferencesUtils.davLoginSuccess.collectAsState(false)
    val davServerUrl = SharedPreferencesUtils.davServerUrl.collectAsState("")
    val lastBackupTime = SharedPreferencesUtils.lastBackupTime.collectAsState(0L)
    val lastBackupService = SharedPreferencesUtils.lastBackupService.collectAsState("")
    // ---- S3 对象存储 ----
    val s3Configured = SharedPreferencesUtils.s3Configured.collectAsState(false)
    val s3AutoBackup = SharedPreferencesUtils.s3AutoBackup.collectAsState(false)
    val s3DailyLimit = SharedPreferencesUtils.s3DailyLimit.collectAsState(-1)
    val s3BackupAttachments = SharedPreferencesUtils.s3BackupAttachments.collectAsState(false)
    var s3RestoreConfirm by remember { mutableStateOf(false) }
    var s3StatsDialog by remember { mutableStateOf(false) }
    var s3ClearConfirm by remember { mutableStateOf(false) }
    var s3DailyLimitDialog by remember { mutableStateOf(false) }
    var s3Stats by remember { mutableStateOf<S3BackupManager.S3CloudStats?>(null) }

    fun exportToWebdav() {
        lunchMain {
            isLoading = true
            progress = 0f
            val resultStr = viewModel.exportToWebdav(context, noteState.notes, onProgress)
            progress = null
            isLoading = false
            isSuccess = resultStr.startsWith("Success")
            if (isSuccess) {
                val service = if (davServerUrl.value.orEmpty().contains("jianguoyun")) {
                    "webdav_jianguoyun"
                } else {
                    "webdav"
                }
                SharedPreferencesUtils.recordLastBackup(service)
            }
            if (!isSuccess) {
                toast(resultStr)
            }
        }
    }

    fun restoreForWebdav() {
        lunchMain {
            isLoading = true
            progress = null
            val list: List<DavData> = viewModel.restoreForWebdav()
            webDavList.clear()
            webDavList.addAll(list)
            isLoading = false
            isSuccess = true
            openBottomSheet = true
        }
    }

    /** 增量同步：只上传新增或修改的笔记与附件。 */
    var loadingTitle by remember { mutableStateOf<String?>(null) }
    var loadingSubtitle by remember { mutableStateOf<String?>(null) }

    fun finishLoading() {
        isLoading = false
        progress = null
        loadingTitle = null
        loadingSubtitle = null
    }

    fun s3SyncNow() {
        lunchMain {
            if (!s3Configured.value) {
                toast(R.string.s3_need_config.str)
                return@lunchMain
            }
            loadingTitle = R.string.s3_loading_sync_title.str
            loadingSubtitle = R.string.s3_stage_preparing.str
            isLoading = true
            progress = 0f
            val result = viewModel.s3Sync(
                onProgress = { p -> progress = p },
                onStage = { s -> loadingSubtitle = s },
            )
            finishLoading()
            isSuccess = result.isSuccess
            result.onSuccess {
                scope.launch { SharedPreferencesUtils.recordLastBackup("s3") }
                toast(R.string.s3_sync_done.str.format(it.noteCount, it.attachmentCount))
                if (it.missingAttachmentCount > 0) {
                    toast(R.string.s3_sync_missing.str.format(it.missingAttachmentCount))
                }
            }.onFailure { toast(it.message ?: "Error") }
        }
    }

    /** 确认后从云端全量拉取，按 updateTime 合并到本地。 */
    fun s3RestoreCloud() {
        lunchMain {
            if (!s3Configured.value) {
                toast(R.string.s3_need_config.str)
                return@lunchMain
            }
            s3RestoreConfirm = false
            loadingTitle = R.string.s3_loading_restore_title.str
            loadingSubtitle = R.string.s3_stage_preparing.str
            isLoading = true
            progress = 0f
            val result = viewModel.s3RestoreCloud(
                onProgress = { p -> progress = p },
                onStage = { s -> loadingSubtitle = s },
            )
            finishLoading()
            isSuccess = result.isSuccess
            result.onSuccess {
                if (it == 0) toast(R.string.s3_cloud_empty.str)
                else toast(R.string.s3_restore_done.str.format(it))
            }.onFailure { toast(it.message ?: "Error") }
        }
    }

    /** 云端数据管理：加载统计后弹出管理弹窗。 */
    fun s3ManageCloud() {
        lunchMain {
            if (!s3Configured.value) {
                toast(R.string.s3_need_config.str)
                return@lunchMain
            }
            s3Stats = viewModel.s3CloudStats()
            if (s3Stats != null) s3StatsDialog = true
        }
    }

    val choseFolderLauncher = rememberLauncherForActivityResult(ChoseFolderContract) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            SharedPreferencesUtils.updateLocalBackUri(uri.toString())
            SharedPreferencesUtils.updateLocalAutoBackup(true)
        }
    }

    val exportTxtLauncher = rememberLauncherForActivityResult(ExportTextContract) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        ExportUriMemory.remember(context, uri)
        lunchMain {
            isLoading = true
            progress = 0f
            withContext(Dispatchers.IO) {
                BackUp.exportTXTFile(list = noteState.notes, uri, onProgress)
            }
            progress = null
            isLoading = false
        }
    }

    val exportHtmlLauncher = rememberLauncherForActivityResult(ExportHtmlContract) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        ExportUriMemory.remember(context, uri)
        lunchMain {
            isLoading = true
            progress = 0f
            withContext(Dispatchers.IO) {
                BackUp.exportHtmlZip(list = noteState.notes, uri, includeAttachments = true, onProgress = onProgress)
            }
            progress = null
            isLoading = false
            isSuccess = true
        }
    }

    val exportMarkDownLauncher =
        rememberLauncherForActivityResult(ExportMarkDownContract("IdeaMemo")) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            ExportUriMemory.remember(context, uri)
            lunchMain {
                isLoading = true
                progress = 0f
                withContext(Dispatchers.IO) {
                    BackUp.exportMarkDownFile(list = noteState.notes, uri, onProgress)
                }
                progress = null
                isLoading = false
                toast(R.string.excute_success.str)
            }
        }

    val importHtmlZipLauncher = rememberLauncherForActivityResult(ImportHtmlZipContract) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        lunchMain {
            isLoading = true
            progress = 0f
            val result = BackUp.importFromHtmlZip(context, uri, onProgress)
            progress = null
            isLoading = false
            result.onSuccess { count ->
                isSuccess = true
                Toast.makeText(
                    context,
                    context.getString(R.string.import_success_count, count),
                    Toast.LENGTH_SHORT
                ).show()
            }.onFailure { e ->
                isSuccess = false
                Toast.makeText(
                    context,
                    context.getString(R.string.import_failed, e.message ?: ""),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    // 「从闪念笔记导入」入口已隐藏（2026-12-20）。
//    val importSnapNoteZipLauncher = rememberLauncherForActivityResult(ImportHtmlZipContract) { uri ->
//        if (uri == null) return@rememberLauncherForActivityResult
//        lunchMain {
//            isLoading = true
//            progress = 0f
//            val result = BackUp.importFromSnapNoteZip(context, uri, onProgress)
//            progress = null
//            isLoading = false
//            result.onSuccess { count ->
//                isSuccess = true
//                Toast.makeText(
//                    context,
//                    context.getString(R.string.import_success_count, count),
//                    Toast.LENGTH_SHORT
//                ).show()
//            }.onFailure { e ->
//                isSuccess = false
//                Toast.makeText(
//                    context,
//                    context.getString(R.string.import_failed, e.message ?: ""),
//                    Toast.LENGTH_SHORT
//                ).show()
//            }
//        }
//    }

    val importTextLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        lunchMain {
            isLoading = true
            progress = 0f
            val results = mutableListOf<Result<Int>>()
            uris.forEachIndexed { fileIndex, uri ->
                results.add(
                    BackUp.importFromMarkdownOrText(context, uri) { p ->
                        progress = (fileIndex + p) / uris.size
                    }
                )
            }
            progress = null
            isLoading = false
            val importedCount = results.sumOf { it.getOrDefault(0) }
            val failures = results.mapNotNull { result ->
                result.exceptionOrNull()?.let { it.message ?: it.javaClass.simpleName }
            }
            if (failures.isEmpty()) {
                isSuccess = true
                Toast.makeText(
                    context,
                    context.getString(R.string.import_success_count, importedCount),
                    Toast.LENGTH_SHORT
                ).show()
            } else if (importedCount > 0) {
                isSuccess = false
                Toast.makeText(
                    context,
                    context.getString(
                        R.string.import_partial_result,
                        importedCount,
                        failures.size,
                        failures.firstOrNull().orEmpty()
                    ),
                    Toast.LENGTH_LONG
                ).show()
            } else {
                isSuccess = false
                Toast.makeText(
                    context,
                    context.getString(
                        R.string.import_failed,
                        failures.firstOrNull().orEmpty()
                    ),
                    Toast.LENGTH_SHORT
                ).show()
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
            onBack = {
                navController.debouncedPopBackStack()
            },
            text = R.string.local_data_manager.str
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = tokens.spaceXs, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(tokens.sectionGap)
        ) {
            item {
                Box(
                    modifier = Modifier.motionEnter(
                        kind = MotionEnterKind.Up, durationMs = Motion.Share
                    )
                ) {
                DataOverviewCard(
                    noteCount = noteState.notes.size,
                    imageCount = noteState.notes.sumOf { bean ->
                        bean.note.attachments.count { it.type == Attachment.Type.IMAGE }
                    },
                    lastBackupTime = lastBackupTime.value,
                    lastBackupService = lastBackupService.value
                )
                }
            }
            item { DataSectionLabel(R.string.sync_section.str) }
            item {
                DataGroupCard(modifier = Modifier.motionEnter(index = 1, kind = MotionEnterKind.Up, durationMs = Motion.Share, staggerStepMs = 70)) {
                    DataRow(
                        icon = Icons.Outlined.Sync,
                        title = R.string.sync_title.str,
                        desc = R.string.sync_entry_desc.str,
                        onClick = {
                            // 桌面端数据同步是薪火计划权益：未开启时改跳薪火计划页
                            scope.launch {
                                if (SharedPreferencesUtils.proActivated.first()) {
                                    navController.navigate(Screen.SyncSettings) {
                                        launchSingleTop = true
                                    }
                                } else {
                                    navController.navigate(Screen.DonatePage) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                        }
                    )
                }
            }
            item { DataSectionLabel(R.string.data_section_export.str) }
            item {
                DataGroupCard(modifier = Modifier.motionEnter(index = 2, kind = MotionEnterKind.Up, durationMs = Motion.Share, staggerStepMs = 70)) {
                    DataRow(
                        icon = Icons.Outlined.Description,
                        title = R.string.txt_export.str,
                        desc = R.string.txt_export_desc.str,
                        showDivider = true,
                        onClick = { exportTxtLauncher.launch(null) }
                    )
                    DataRow(
                        icon = Icons.Outlined.Article,
                        title = R.string.mk_export.str,
                        desc = R.string.mk_export_desc.str,
                        showDivider = true,
                        onClick = { exportMarkDownLauncher.launch(null) }
                    )
                    DataRow(
                        icon = Icons.Outlined.Language,
                        title = R.string.html_export.str,
                        desc = R.string.html_export_desc.str,
                        onClick = { exportHtmlLauncher.launch(null) }
                    )
                }
            }

            item { DataSectionLabel(R.string.data_section_import.str) }
            item {
                DataGroupCard(modifier = Modifier.motionEnter(index = 3, kind = MotionEnterKind.Up, durationMs = Motion.Share, staggerStepMs = 70)) {
                    DataRow(
                        icon = Icons.Outlined.UploadFile,
                        title = R.string.html_import.str,
                        desc = R.string.html_import_desc.str,
                        accent = importAccentColor(),
                        showDivider = true,
                        onClick = { importHtmlZipLauncher.launch(null) }
                    )
                    DataRow(
                        icon = Icons.Outlined.FileUpload,
                        title = R.string.import_markdown_txt.str,
                        desc = R.string.import_markdown_txt_desc.str,
                        accent = importAccentColor(),
                        onClick = {
                            importTextLauncher.launch(
                                arrayOf(
                                    "text/plain",
                                    "text/markdown",
                                    "text/x-markdown",
                                    "application/octet-stream"
                                )
                            )
                        }
                    )
                }
            }

            item { DataSectionLabel(R.string.data_section_cloud.str) }
            item {
                DataGroupCard(modifier = Modifier.motionEnter(index = 4, kind = MotionEnterKind.Up, durationMs = Motion.Share, staggerStepMs = 70)) {
                    WebDavRow(
                        enabled = jianGuoCloudSwitchState.value,
                        onChange = {
                            if (jianGuoCloudSwitchState.value) {
                                scope.launch {
                                    SharedPreferencesUtils.clearDavConfig()
                                }
                            } else {
                                webInputDialog = true
                            }
                        }
                    )
                    if (jianGuoCloudSwitchState.value) {
                        WebDavStatusLine(serverUrl = davServerUrl.value.orEmpty())
                        DataRow(
                            icon = Icons.Outlined.Tune,
                            title = R.string.edit_webdav_config.str,
                            desc = null,
                            accent = webDavAccentColor(),
                            showDivider = true,
                            onClick = { webInputDialog = true }
                        )
                        WebDavActionButtons(
                            onBackup = { exportToWebdav() },
                            onRestore = { restoreForWebdav() }
                        )
                    }
                }
            }

            item { DataSectionLabel(R.string.data_section_s3.str) }
            item {
                DataGroupCard(modifier = Modifier.motionEnter(index = 5, kind = MotionEnterKind.Up, durationMs = Motion.Share, staggerStepMs = 70)) {
                    DataRow(
                        icon = Icons.Outlined.Storage,
                        title = R.string.s3_config_title.str,
                        desc = R.string.s3_config_desc.str,
                        accent = s3AccentColor(),
                        showDivider = true,
                        trailingText = if (s3Configured.value) R.string.s3_configured.str
                        else R.string.s3_not_configured.str,
                        onClick = { navController.navigate(Screen.S3Config) }
                    )
                    DataRow(
                        icon = Icons.Outlined.Sync,
                        title = R.string.s3_backup_now.str,
                        desc = R.string.s3_backup_now_desc.str,
                        accent = s3AccentColor(),
                        showDivider = true,
                        onClick = { s3SyncNow() }
                    )
                    DataRow(
                        icon = Icons.Outlined.CloudDownload,
                        title = R.string.s3_restore.str,
                        desc = R.string.s3_restore_desc.str,
                        accent = s3AccentColor(),
                        showDivider = true,
                        onClick = { s3RestoreConfirm = true }
                    )
                    DataRow(
                        icon = Icons.Outlined.DeleteOutline,
                        title = R.string.s3_manage.str,
                        desc = R.string.s3_manage_desc.str,
                        accent = s3AccentColor(),
                        showDivider = true,
                        onClick = { s3ManageCloud() }
                    )
                    DataRowSwitch(
                        icon = Icons.Outlined.Schedule,
                        title = R.string.s3_auto_backup.str,
                        desc = R.string.s3_auto_backup_desc.str,
                        accent = s3AccentColor(),
                        showDivider = true,
                        enabled = s3AutoBackup.value,
                        onChange = { checked -> scope.launch { SharedPreferencesUtils.updateS3AutoBackup(checked) } }
                    )
                    DataRow(
                        icon = Icons.Outlined.Timelapse,
                        title = R.string.s3_daily_limit.str,
                        desc = R.string.s3_daily_limit_desc.str,
                        accent = s3AccentColor(),
                        showDivider = true,
                        trailingText = if (s3DailyLimit.value < 0) R.string.s3_daily_unlimited.str
                        else R.string.s3_daily_times.str.format(s3DailyLimit.value),
                        onClick = { s3DailyLimitDialog = true }
                    )
                    DataRowSwitch(
                        icon = Icons.Outlined.Image,
                        title = R.string.s3_backup_attachments.str,
                        desc = R.string.s3_backup_attachments_desc.str,
                        accent = s3AccentColor(),
                        enabled = s3BackupAttachments.value,
                        onChange = { checked -> scope.launch { SharedPreferencesUtils.updateS3BackupAttachments(checked) } }
                    )
                }
            }

            item {
                DataGroupCard(modifier = Modifier.motionEnter(index = 6, kind = MotionEnterKind.Up, durationMs = Motion.Share, staggerStepMs = 70)) {
                    DataRow(
                        icon = Icons.Outlined.Info,
                        title = R.string.data_help_title.str,
                        desc = R.string.data_help_desc.str,
                        accent = SaltTheme.colors.subText,
                        onClick = { showHelpDialog = true }
                    )
                }
            }
        }

    if (webInputDialog) {
        AccountInputDialog(
            onDismissRequest = {
                webInputDialog = false
            },
            onConfirm = {
                webInputDialog = false
                scope.launch {
                    SharedPreferencesUtils.updateDavLoginSuccess(true)
                }
            },
        )
    }

    if (s3DailyLimitDialog) {
        S3DailyLimitDialog(
            current = s3DailyLimit.value,
            onSelect = { limit ->
                s3DailyLimitDialog = false
                scope.launch { SharedPreferencesUtils.updateS3DailyLimit(limit) }
            },
            onDismissRequest = { s3DailyLimitDialog = false }
        )
    }
}

    LoadingComponent(
        isLoading = isLoading,
        isSuccess = isSuccess,
        progress = progress,
        title = loadingTitle,
        subtitle = loadingSubtitle,
    ) {
        isSuccess = false
    }

    ChoseFolderDialog(
        visible = showChoseFolderDialog,
        onDismissRequest = {
            showChoseFolderDialog = false
        }, onConfirmRequest = {
            choseFolderLauncher.launch(null)
            showChoseFolderDialog = false
        })

    WebRestoreBottomSheet(show = openBottomSheet, list = webDavList, onDismissRequest = {
        openBottomSheet = false
    }, onConfirmRequest = { davData ->
        lunchMain {
            openBottomSheet = false
            isLoading = true
            progress = null
            val resultPath = viewModel.downloadFileByPath(davData)
            if (!resultPath.isNullOrEmpty()) {
                val uri = Uri.fromFile(File(resultPath))
                progress = 0f
                val result = BackUp.importFromHtmlZip(context, uri, onProgress)
                progress = null
                isLoading = false
                result.onSuccess { count ->
                    isSuccess = true
                }.onFailure { e ->
                    isSuccess = false
                    Toast.makeText(
                        context,
                        context.getString(R.string.import_failed, e.message ?: ""),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } else {
                isLoading = false
                isSuccess = false
            }
        }
    })

    if (s3RestoreConfirm) {
        RYDialog(
            visible = true,
            properties = DialogProperties(),
            title = {
                SaltText(
                    text = R.string.s3_restore.str,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text
                )
            },
            text = {
                SaltText(
                    text = R.string.s3_restore_confirm.str,
                    style = SaltTheme.textStyles.paragraph,
                    color = SaltTheme.colors.subText
                )
            },
            confirmButton = {
                SaltTextButton(
                    onClick = { s3RestoreCloud() },
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(R.string.confirm)
                )
            },
            dismissButton = {
                SaltTextButton(
                    onClick = { s3RestoreConfirm = false },
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(R.string.cancel),
                    textColor = SaltTheme.colors.subText,
                    backgroundColor = SaltTheme.colors.subBackground
                )
            }
        )
    }

    if (s3StatsDialog) {
        val stats = s3Stats
        RYDialog(
            visible = true,
            properties = DialogProperties(),
            title = {
                SaltText(
                    text = R.string.s3_manage.str,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text
                )
            },
            text = {
                Column {
                    SaltText(
                        text = R.string.s3_cloud_notes.str.format(stats?.noteCount ?: 0),
                        style = SaltTheme.textStyles.paragraph,
                        color = SaltTheme.colors.text
                    )
                    Spacer(modifier = Modifier.height(tokens.spaceS - 2.dp))
                    SaltText(
                        text = R.string.s3_cloud_attachments.str.format(stats?.attachmentCount ?: 0),
                        style = SaltTheme.textStyles.paragraph,
                        color = SaltTheme.colors.text
                    )
                    Spacer(modifier = Modifier.height(tokens.spaceS - 2.dp))
                    SaltText(
                        text = R.string.s3_cloud_size.str.format((stats?.totalBytes ?: 0L).formatFileSize()),
                        style = SaltTheme.textStyles.paragraph,
                        color = SaltTheme.colors.text
                    )
                }
            },
            confirmButton = {
                Column {
                    SaltTextButton(
                        onClick = {
                            s3StatsDialog = false
                            s3ClearConfirm = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(R.string.s3_clear_cloud),
                        textColor = Color.White,
                        backgroundColor = Color(0xFFD34242)
                    )
                    Spacer(modifier = Modifier.height(tokens.spaceS))
                    SaltTextButton(
                        onClick = { s3StatsDialog = false },
                        modifier = Modifier.fillMaxWidth(),
                        text = stringResource(R.string.cancel),
                        textColor = SaltTheme.colors.subText,
                        backgroundColor = SaltTheme.colors.subBackground
                    )
                }
            }
        )
    }

    if (s3ClearConfirm) {
        RYDialog(
            visible = true,
            properties = DialogProperties(),
            title = {
                SaltText(
                    text = R.string.s3_clear_cloud.str,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text
                )
            },
            text = {
                SaltText(
                    text = R.string.s3_clear_cloud_confirm.str,
                    style = SaltTheme.textStyles.paragraph,
                    color = SaltTheme.colors.subText
                )
            },
            confirmButton = {
                SaltTextButton(
                    onClick = {
                        s3ClearConfirm = false
                        lunchMain {
                            isLoading = true
                            progress = 0f
                            val ok = viewModel.s3ClearCloud { p -> progress = p }
                            progress = null
                            isLoading = false
                            toast(if (ok) R.string.s3_cleared.str else "Clear failed")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(R.string.confirm),
                    textColor = Color.White,
                    backgroundColor = Color(0xFFD34242)
                )
            },
            dismissButton = {
                SaltTextButton(
                    onClick = { s3ClearConfirm = false },
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(R.string.cancel),
                    textColor = SaltTheme.colors.subText,
                    backgroundColor = SaltTheme.colors.subBackground
                )
            }
        )
    }

    if (showHelpDialog) {
        RYDialog(
            visible = true,
            properties = DialogProperties(),
            title = {
                SaltText(
                    text = stringResource(R.string.data_help_title),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = SaltTheme.colors.text
                )
            },
            text = {
                SaltText(
                    text = stringResource(R.string.data_help_message),
                    style = SaltTheme.textStyles.paragraph,
                    color = SaltTheme.colors.subText
                )
            },
            confirmButton = {
                SaltTextButton(
                    onClick = { showHelpDialog = false },
                    modifier = Modifier.fillMaxWidth(),
                    text = stringResource(R.string.confirm)
                )
            },
        )
    }
}

/** 导入组语义色：湖蓝（深色模式下提亮）。 */
@Composable
private fun importAccentColor(): Color =
    if (LocalAppPalette.current.isDark) Color(0xFF5AB0E6) else Color(0xFF1E7FB8)

/** WebDAV 组语义色：青绿（深色模式下提亮）。 */
@Composable
private fun webDavAccentColor(): Color =
    if (LocalAppPalette.current.isDark) Color(0xFF3CC9D1) else Color(0xFF0E8E96)

/** S3 组语义色：紫罗兰（深色模式下提亮）。 */
@Composable
private fun s3AccentColor(): Color =
    if (LocalAppPalette.current.isDark) Color(0xFFA986FF) else Color(0xFF7B4FD6)

/** 条目图标：圆角方形浅 tint 底（边长随密度）+ 同色线性图标。 */
@Composable
private fun DataRowIcon(icon: ImageVector, accent: Color) {
    val tokens = LocalDensityTokens.current
    val isDark = LocalAppPalette.current.isDark
    Box(
        modifier = Modifier
            .size(tokens.iconBox)
            .clip(RoundedCornerShape(tokens.iconBoxCorner))
            .background(accent.copy(alpha = if (isDark) 0.18f else 0.10f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(tokens.iconGlyph)
        )
    }
}

/** 组内分隔线：左缩进与文字对齐。 */
@Composable
private fun DataRowDivider() {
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
private fun DataSectionLabel(title: String) {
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
private fun DataGroupCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val tokens = LocalDensityTokens.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = tokens.spaceL)
            .clip(RoundedCornerShape(tokens.groupCardCorner))
            .background(dataCardColor())
            .padding(vertical = tokens.spaceS - 2.dp),
        content = content
    )
}

/**
 * 顶部数据概览卡（设计稿样式）：主题色对角渐变 + 半透明圆装饰，
 * 三列真实数据（笔记数 / 图片数 / 占用空间）+ 上次备份行。
 */
@Composable
private fun DataOverviewCard(
    noteCount: Int,
    imageCount: Int,
    lastBackupTime: Long,
    lastBackupService: String
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val context = LocalContext.current
    var storageBytes by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(Unit) {
        storageBytes = withContext(Dispatchers.IO) {
            // 笔记相关数据：内部 filesDir + Room 数据库目录 + 外部附件目录（不含缓存）
            listOfNotNull(
                context.filesDir,
                context.getDatabasePath("ssndb").parentFile,
                context.getExternalFilesDir(null)
            ).distinctBy { it.absolutePath }.sumOf { dir ->
                if (dir.exists()) {
                    dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
                } else {
                    0L
                }
            }
        }
    }
    val (storageValue, storageUnit) = formatStorageSize(storageBytes)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = tokens.spaceL)
            .clip(RoundedCornerShape(tokens.groupCardCorner + 4.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(lerp(palette.primary, Color.Black, 0.28f), palette.primary)
                )
            )
    ) {
        // 半透明圆装饰（裁剪在卡内）
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 60.dp, y = (-80).dp)
                .size(200.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 30.dp, y = 90.dp)
                .size(180.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.08f))
        )
        Column(modifier = Modifier.padding(horizontal = tokens.spaceXl, vertical = tokens.spaceXl)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = R.string.data_overview_title.str,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                        .padding(horizontal = tokens.sectionGap, vertical = tokens.spaceXs + 1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(tokens.spaceXs))
                    Text(
                        text = R.string.data_overview_badge.str,
                        fontSize = 12.sp,
                        color = Color.White
                    )
                }
            }
            Spacer(modifier = Modifier.height(tokens.spaceXl))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OverviewStat(
                    value = formatOverviewCount(noteCount),
                    unit = "",
                    label = R.string.data_overview_notes.str,
                    modifier = Modifier.weight(1f)
                )
                OverviewDivider()
                OverviewStat(
                    value = formatOverviewCount(imageCount),
                    unit = "",
                    label = R.string.data_overview_images.str,
                    modifier = Modifier.weight(1f).padding(start = tokens.spaceL)
                )
                OverviewDivider()
                OverviewStat(
                    value = storageValue,
                    unit = storageUnit,
                    label = R.string.data_overview_storage.str,
                    modifier = Modifier.weight(1f).padding(start = tokens.spaceL)
                )
            }
            Spacer(modifier = Modifier.height(tokens.spaceL + 2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(tokens.iconGlyph - 4.dp)
                )
                Spacer(modifier = Modifier.width(tokens.spaceS - 2.dp))
                Text(
                    text = lastBackupText(lastBackupTime, lastBackupService),
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun OverviewStat(value: String, unit: String, label: String, modifier: Modifier = Modifier) {
    val tokens = LocalDensityTokens.current
    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            if (unit.isNotEmpty()) {
                Spacer(modifier = Modifier.width(tokens.spaceXs - 1.dp))
                Text(
                    text = unit,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.padding(bottom = tokens.spaceXs)
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.75f)
        )
    }
}

@Composable
private fun OverviewDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(44.dp)
            .background(Color.White.copy(alpha = 0.25f))
    )
}

/** 千分位格式化，如 1,248。 */
private fun formatOverviewCount(count: Int): String =
    NumberFormat.getIntegerInstance(Locale.getDefault()).format(count)

/** 字节数格式化为 (数值, 单位)，1 位小数；null 表示统计中。 */
private fun formatStorageSize(bytes: Long?): Pair<String, String> {
    if (bytes == null) return "--" to ""
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1 -> String.format(Locale.US, "%.1f", gb) to "GB"
        mb >= 1 -> String.format(Locale.US, "%.1f", mb) to "MB"
        kb >= 1 -> String.format(Locale.US, "%.1f", kb) to "KB"
        else -> bytes.toString() to "B"
    }
}

/** 上次备份文案：无记录显示「尚未备份」，有记录显示 今天/昨天/日期 + 时间 · 服务名。 */
@Composable
private fun lastBackupText(timeMillis: Long, service: String): String {
    if (timeMillis <= 0L) return R.string.data_overview_never_backup.str
    val dateTime = Instant.ofEpochMilli(timeMillis).atZone(ZoneId.systemDefault())
    val today = LocalDate.now()
    val dayText = when (dateTime.toLocalDate()) {
        today -> R.string.calendar_today.str
        today.minusDays(1) -> R.string.data_overview_yesterday.str
        else -> dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
    }
    val timeText = dateTime.format(DateTimeFormatter.ofPattern("HH:mm"))
    val serviceText = when (service) {
        "webdav_jianguoyun" -> R.string.data_overview_service_jianguoyun.str
        "webdav" -> "WebDAV"
        "s3" -> "S3"
        else -> ""
    }
    val detail = if (serviceText.isEmpty()) {
        "$dayText $timeText"
    } else {
        "$dayText $timeText · $serviceText"
    }
    return stringResource(R.string.data_overview_last_backup, detail)
}

@Composable
private fun DataRow(
    icon: ImageVector,
    title: String,
    desc: String?,
    onClick: () -> Unit,
    trailingText: String? = null,
    accent: Color? = null,
    showDivider: Boolean = false,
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
            DataRowIcon(icon = icon, accent = accent ?: palette.primary)
            Spacer(modifier = Modifier.width(tokens.rowIconGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text
                )
                if (!desc.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = desc,
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        color = SaltTheme.colors.subText
                    )
                }
            }
            if (!trailingText.isNullOrBlank()) {
                Text(
                    text = trailingText,
                    fontSize = 12.sp,
                    color = SaltTheme.colors.subText
                )
                Spacer(modifier = Modifier.width(tokens.spaceXs))
            }
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = SaltTheme.colors.subText.copy(alpha = 0.6f),
                modifier = Modifier.size(tokens.iconGlyph - 2.dp)
            )
        }
        if (showDivider) DataRowDivider()
    }
}

@Composable
private fun DataRowSwitch(
    icon: ImageVector,
    title: String,
    desc: String?,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
    accent: Color? = null,
    showDivider: Boolean = false,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val accentColor = accent ?: palette.primary
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .clickable { onChange(!enabled) }
                .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceM),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DataRowIcon(icon = icon, accent = accentColor)
            Spacer(modifier = Modifier.width(tokens.rowIconGap))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text
                )
                if (!desc.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = desc,
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        color = SaltTheme.colors.subText
                    )
                }
            }
            Switch(
                checked = enabled,
                onCheckedChange = { onChange(it) },
                colors = SwitchDefaults.colors(
                    checkedTrackColor = accentColor,
                    checkedThumbColor = Color.White
                )
            )
        }
        if (showDivider) DataRowDivider()
    }
}

@Composable
private fun WebDavRow(
    enabled: Boolean,
    onChange: () -> Unit
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable { onChange() }
            .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceM),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DataRowIcon(icon = Icons.Outlined.Cloud, accent = webDavAccentColor())
        Spacer(modifier = Modifier.width(tokens.rowIconGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = R.string.webdav_auth.str,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = SaltTheme.colors.text
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = R.string.webdav_desc.str,
                fontSize = 13.sp,
                lineHeight = 17.sp,
                color = SaltTheme.colors.subText
            )
        }
        Switch(
            checked = enabled,
            onCheckedChange = { onChange() },
            colors = SwitchDefaults.colors(
                checkedTrackColor = palette.primary,
                checkedThumbColor = Color.White
            )
        )
    }
}

/** WebDAV 已开启时的连接状态行：状态点 + 已配置的服务器地址。 */
@Composable
private fun WebDavStatusLine(serverUrl: String) {
    val tokens = LocalDensityTokens.current
    if (serverUrl.isBlank()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = tokens.rowDividerIndent, end = tokens.rowPaddingH, bottom = tokens.sectionGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(50))
                .background(webDavAccentColor())
        )
        Spacer(modifier = Modifier.width(tokens.spaceS - 1.dp))
        Text(
            text = serverUrl,
            fontSize = 12.sp,
            color = SaltTheme.colors.subText,
            maxLines = 1
        )
    }
}

/** WebDAV 备份 / 还原并排按钮：备份实心主色，还原描边。 */
@Composable
private fun WebDavActionButtons(
    onBackup: () -> Unit,
    onRestore: () -> Unit
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceM),
        horizontalArrangement = Arrangement.spacedBy(tokens.spaceM)
    ) {
        Button(
            onClick = onBackup,
            modifier = Modifier
                .weight(1f)
                .height(46.dp),
            shape = RoundedCornerShape(tokens.groupCardCorner - 6.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = Color.White
            )
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudUpload,
                contentDescription = null,
                modifier = Modifier.size(tokens.iconGlyph - 2.dp)
            )
            Spacer(modifier = Modifier.width(tokens.spaceS - 2.dp))
            Text(text = R.string.webdav_backup.str, fontSize = 15.sp)
        }
        OutlinedButton(
            onClick = onRestore,
            modifier = Modifier
                .weight(1f)
                .height(46.dp),
            shape = RoundedCornerShape(tokens.groupCardCorner - 6.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = palette.primary
            )
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudDownload,
                contentDescription = null,
                modifier = Modifier.size(tokens.iconGlyph - 2.dp)
            )
            Spacer(modifier = Modifier.width(tokens.spaceS - 2.dp))
            Text(text = R.string.webdav_restore.str, fontSize = 15.sp)
        }
    }
}

@Composable
private fun dataCardColor(): Color {
    val palette = LocalAppPalette.current
    return if (palette.isDark) SaltTheme.colors.subBackground else Color.White
}

@Composable
fun ChoseFolderDialog(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    onConfirmRequest: () -> Unit
) {
    RYDialog(
        visible = visible,
        properties = DialogProperties(),
        title = {
            SaltText(
                text = stringResource(R.string.choose_folder),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text
            )
        },
        text = {
            SaltText(
                text = stringResource(R.string.notes_will_be),
                style = SaltTheme.textStyles.paragraph,
                color = SaltTheme.colors.subText
            )
        },
        confirmButton = {
            SaltTextButton(
                onClick = onConfirmRequest,
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(R.string.choose)
            )
        },
        dismissButton = {
            SaltTextButton(
                onClick = onDismissRequest,
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(R.string.cancel),
                textColor = SaltTheme.colors.subText,
                backgroundColor = SaltTheme.colors.subBackground
            )
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebRestoreBottomSheet(
    show: Boolean,
    list: List<DavData>,
    onDismissRequest: () -> Unit,
    onConfirmRequest: (data: DavData) -> Unit
) {
    val tokens = LocalDensityTokens.current

    if (show) {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            containerColor = SaltTheme.colors.background,
            dragHandle = { SaltDragHandle() }
        ) {
            LazyColumn(Modifier.fillMaxWidth()) {
                items(list.size) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onConfirmRequest(list[it]) }
                            .padding(
                                horizontal = SaltTheme.dimens.outerHorizontalPadding * tokens.saltDimenScale,
                                vertical = SaltTheme.dimens.innerVerticalPadding * tokens.saltDimenScale
                            )
                    ) {
                        SaltText(text = list[it].displayName)
                    }
                }
            }
            Spacer(Modifier.height(tokens.space3Xl))
        }
    }
}


@UnstableSaltApi
@Composable
fun AccountInputDialog(
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    properties: DialogProperties = DialogProperties(),
) {
    val tokens = LocalDensityTokens.current

    val scope = rememberCoroutineScope()

    val initialServerUrl by SharedPreferencesUtils.davServerUrl.collectAsState("")
    val initialUsername by SharedPreferencesUtils.davUserName.collectAsState(null)
    val initialPassword by SharedPreferencesUtils.davPassword.collectAsState(null)

    var serverUrl by remember(initialServerUrl) { mutableStateOf(initialServerUrl ?: "") }
    var username by remember(initialUsername) { mutableStateOf(initialUsername ?: "") }
    var password by remember(initialPassword) { mutableStateOf(initialPassword ?: "") }

    BasicDialog(
        onDismissRequest = onDismissRequest,
        properties = properties
    ) {
        ItemOutSpacer()
//        DialogTitle(text = R.string.webdav_config.str)
        ItemOutHalfSpacer()

        ItemTitle(text = R.string.webdav_config.str)

        ItemEdit(
            text = serverUrl,
            onChange = {
                serverUrl = it
            },
            hint = stringResource(R.string.server_url)
        )

        ItemEdit(
            text = username,
            onChange = {
                username = it
            },
            hint = R.string.username.str
        )

        ItemEditPassword(
            text = password,
            onChange = {
                password = it
            },
            hint = R.string.password.str
        )
        LaunchedEffect(Unit) {
//            focusRequester.requestFocus()
        }
        ItemOutHalfSpacer()
        com.moriafly.salt.ui.TextButton(
            modifier = Modifier
                .fillMaxWidth()
                .padding(tokens.spaceL),
            onClick = {
                scope.launch {
                    SharedPreferencesUtils.updateDavServerUrl(serverUrl)
                    SharedPreferencesUtils.updateDavUserName(username)
                    SharedPreferencesUtils.updateDavPassword(password)
                    onConfirm()
                }
            },
            text = stringResource(id = R.string.confirm)
        )
        ItemOutSpacer()
    }
}

/** 每日自动备份次数选择弹窗。 */
@Composable
fun S3DailyLimitDialog(
    current: Int,
    onSelect: (Int) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val options = listOf(
        R.string.s3_daily_unlimited.str to -1,
        R.string.s3_daily_times.str.format(1) to 1,
        R.string.s3_daily_times.str.format(2) to 2,
        R.string.s3_daily_times.str.format(3) to 3,
        R.string.s3_daily_times.str.format(5) to 5,
    )
    RYDialog(
        visible = true,
        properties = DialogProperties(),
        title = {
            SaltText(
                text = R.string.s3_daily_limit.str,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text
            )
        },
        text = {
            Column {
                options.forEach { (label, value) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = tokens.spaceM),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            fontSize = 14.sp,
                            fontWeight = if (current == value) FontWeight.Bold else FontWeight.Normal,
                            color = if (current == value) LocalAppPalette.current.primary
                            else SaltTheme.colors.text
                        )
                    }
                }
            }
        },
        confirmButton = {
            SaltTextButton(
                onClick = onDismissRequest,
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(R.string.cancel),
                textColor = SaltTheme.colors.subText,
                backgroundColor = SaltTheme.colors.subBackground
            )
        }
    )
}

/** 字节数格式化为可读大小。 */
private fun Long.formatFileSize(): String = when {
    this >= 1024L * 1024L -> "%.1f MB".format(this / 1024f / 1024f)
    this >= 1024L -> "%.1f KB".format(this / 1024f)
    else -> "$this B"
}
