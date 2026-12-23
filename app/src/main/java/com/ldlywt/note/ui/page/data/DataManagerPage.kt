package com.ldlywt.note.ui.page.data

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FormatColorText
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.backup.model.DavData
import com.ldlywt.note.component.LoadingComponent
import com.ldlywt.note.component.RYDialog
import com.ldlywt.note.component.SaltDragHandle
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.page.settings.SettingsBean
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
import com.moriafly.salt.ui.Item
import com.moriafly.salt.ui.ItemEdit
import com.moriafly.salt.ui.ItemEditPassword
import com.moriafly.salt.ui.ItemOutHalfSpacer
import com.moriafly.salt.ui.ItemOutSpacer
import com.moriafly.salt.ui.ItemSwitcher
import com.moriafly.salt.ui.ItemTitle
import com.moriafly.salt.ui.RoundedColumn
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text as SaltText
import com.moriafly.salt.ui.TextButton as SaltTextButton
import com.ldlywt.note.component.TitleBar
import com.moriafly.salt.ui.UnstableSaltApi
import com.moriafly.salt.ui.dialog.BasicDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(UnstableSaltApi::class)
@Composable
fun DataManagerPage(
    navController: NavHostController, viewModel: DataManagerViewModel = hiltViewModel()
) {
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

    fun exportToWebdav() {
        lunchMain {
            isLoading = true
            progress = 0f
            val resultStr = viewModel.exportToWebdav(context, noteState.notes, onProgress)
            progress = null
            isLoading = false
            isSuccess = resultStr.startsWith("Success")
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
                BackUp.exportHtmlZip(list = noteState.notes, uri, onProgress)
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

    val localDataList = listOf(
        SettingsBean(R.string.txt_export, Icons.Outlined.TextFields) {
            exportTxtLauncher.launch(null)
        },
        SettingsBean(R.string.mk_export, Icons.Outlined.FormatColorText) {
            exportMarkDownLauncher.launch(null)
        },
        SettingsBean(R.string.html_export, Icons.Outlined.FileDownload) {
            exportHtmlLauncher.launch(null)
        },
        SettingsBean(R.string.html_import, Icons.Outlined.FileUpload) {
            importHtmlZipLauncher.launch(null)
        },
        SettingsBean(R.string.import_markdown_txt, Icons.Outlined.FileUpload) {
            importTextLauncher.launch(
                arrayOf(
                    "text/plain",
                    "text/markdown",
                    "text/x-markdown",
                    "application/octet-stream"
                )
            )
        },
        // 「从闪念笔记导入」入口已隐藏（2026-12-20）：恢复时取消此处及下方 launcher 的注释即可。
//        SettingsBean(R.string.import_snapnote, Icons.Outlined.FileUpload) {
//            importSnapNoteZipLauncher.launch(null)
//        },
        SettingsBean(R.string.data_help_title, Icons.Outlined.Info) {
            showHelpDialog = true
        },
    )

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
        RoundedColumn {
            localDataList.forEachIndexed { index, it ->
                Item(
                    onClick = {
                        it.onClick()
                    },
                    text = it.title.str,
                )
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

        RoundedColumn {
            ItemSwitcher(
                text = R.string.webdav_auth.str,
                state = jianGuoCloudSwitchState.value,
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
                Item(text = R.string.edit_webdav_config.str, onClick = {
                    webInputDialog = true
                })
                Item(text = R.string.webdav_backup.str, onClick = {
                    exportToWebdav()
                })
                Item(text = R.string.webdav_restore.str, onClick = {
                    restoreForWebdav()
                })
            }
        }
    }

    LoadingComponent(
        isLoading = isLoading,
        isSuccess = isSuccess,
        progress = progress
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
                                horizontal = SaltTheme.dimens.outerHorizontalPadding,
                                vertical = SaltTheme.dimens.innerVerticalPadding
                            )
                    ) {
                        SaltText(text = list[it].displayName)
                    }
                }
            }
            Spacer(Modifier.height(32.dp))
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
                .padding(16.dp),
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
