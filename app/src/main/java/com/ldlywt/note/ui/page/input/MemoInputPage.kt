package com.ldlywt.note.ui.page.input

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.ldlywt.note.R
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.component.AudioPlayback
import com.ldlywt.note.component.RecordingBar
import com.ldlywt.note.component.rememberAudioRecorderState
import com.ldlywt.note.ui.page.LocalMemosState
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.LocalTags
import com.ldlywt.note.ui.page.router.LocalRootNavController
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.TagSortMode
import com.ldlywt.note.utils.handlePickFiles
import com.ldlywt.note.utils.sortedByPreference
import com.ldlywt.note.utils.str
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import com.moriafly.salt.ui.popup.PopupMenu
import com.moriafly.salt.ui.popup.PopupMenuItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

@OptIn(UnstableSaltApi::class)
@Composable
fun MemoInputPage(
    memoId: Long,
    memoInputViewModel: MemoInputViewModel = hiltViewModel(),
) {
    val noteState = LocalMemosState.current
    val focusRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()
    val snackbarState = remember { SnackbarHostState() }
    val navController = LocalRootNavController.current
    val memosViewModel = LocalMemosViewModel.current
    val memo = remember { noteState.notes.find { it.note.noteId == memoId } }
    var text by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(
            TextFieldValue(
                memo?.note?.content ?: "",
                TextRange(memo?.note?.content?.length ?: 0)
            )
        )
    }
    var title by rememberSaveable { mutableStateOf(memo?.note?.noteTitle ?: "") }
    val tagSortMode by SharedPreferencesUtils.tagSortMode.collectAsState(TagSortMode.RECENT)
    val allTags = LocalTags.current
    val tagList = remember(allTags, tagSortMode) {
        allTags.filterNot { it.isCityTag }.sortedByPreference(tagSortMode)
    }
    var tagMenuExpanded by remember { mutableStateOf(false) }
    var photoImageUri by remember { mutableStateOf<Uri?>(null) }
    val context = LocalContext.current
    val localDate = Instant.ofEpochMilli(memo?.note?.createTime ?: System.currentTimeMillis())
        .atZone(ZoneId.systemDefault()).toLocalDate()
    val focusManager = LocalFocusManager.current
    val softwareKeyboardController = LocalSoftwareKeyboardController.current

    val recordState = rememberAudioRecorderState(
        onRecorded = { attachment -> memoInputViewModel.uploadAttachments.add(attachment) },
        onError = {
            coroutineScope.launch {
                snackbarState.showSnackbar(context.getString(R.string.record_failed))
            }
        },
        onPermissionDenied = {
            coroutineScope.launch {
                snackbarState.showSnackbar(context.getString(R.string.record_permission_denied))
            }
        }
    )

    LaunchedEffect(recordState.isRecording) {
        if (recordState.isRecording) {
            focusRequester.freeFocus()
            focusManager.clearFocus()
            softwareKeyboardController?.hide()
        }
    }

    BackHandler(enabled = recordState.isRecording) {
        recordState.cancel()
    }

    DisposableEffect(Unit) {
        onDispose { AudioPlayback.stop() }
    }

    fun uploadImage(uri: Uri) = coroutineScope.launch {
        handlePickFiles(setOf(uri)) {
            memoInputViewModel.uploadAttachments.addAll(it)
        }
    }

    val takePhoto =
        rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success) {
                photoImageUri?.let { uploadImage(it) }
            }
        }

    val pickMultipleMedia = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(3)
    ) { uris ->
        coroutineScope.launch {
            handlePickFiles(uris.toSet()) {
                memoInputViewModel.uploadAttachments.addAll(it)
            }
        }
    }

    fun submit() = coroutineScope.launch {
        AudioPlayback.stop()
        focusRequester.freeFocus()
        focusManager.clearFocus()
        memo?.note?.apply {
            val newAttachments = memoInputViewModel.uploadAttachments.toList()
            val removedAttachments = attachments.filterNot { old ->
                newAttachments.any { it.path == old.path }
            }
            this.content = text.text
            // 标题为可选项：空白时存 null，避免详情页/列表出现空标题占位
            this.noteTitle = title.trim().ifBlank { null }
            this.updateTime = System.currentTimeMillis()
            this.attachments = newAttachments
            memosViewModel.insertOrUpdate(this, removedAttachments)
            memoInputViewModel.clearAttachments()
        }
        navController.debouncedPopBackStack()
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            EditActionBar(
                localDate = localDate,
                wordCount = text.text.length,
                navBack = {
                    focusManager.clearFocus()
                    focusRequester.freeFocus()
                    navController.debouncedPopBackStack()
                }
            )
        }, bottomBar = {
            BottomAppBar(containerColor = SaltTheme.colors.background) {
                if (recordState.isRecording) {
                    RecordingBar(
                        elapsedMs = recordState.elapsedMs,
                        onCancel = { recordState.cancel() },
                        onFinish = { recordState.finish() }
                    )
                } else {
                    if (tagList.isEmpty()) {
                        IconButton(onClick = {
                            text = text.copy(
                                text.text.replaceRange(text.selection.min, text.selection.max, "#"),
                                TextRange(text.selection.min + 1)
                            )
                        }) {
                            Icon(
                                Icons.Outlined.Tag,
                                contentDescription = R.string.tag.str,
                                tint = SaltTheme.colors.text
                            )
                        }
                    } else {
                        Box(modifier = Modifier.background(SaltTheme.colors.background)) {
                            PopupMenu(
                                expanded = tagMenuExpanded,
                                onDismissRequest = { tagMenuExpanded = false },
                                properties = PopupProperties(focusable = false)
                            ) {
                                tagList.forEach { tag ->
                                    PopupMenuItem(
                                        onClick = {
                                            val tagText = "${tag.tag} "
                                            text = text.copy(
                                                text.text.replaceRange(
                                                    text.selection.min, text.selection.max, tagText
                                                ), TextRange(text.selection.min + tagText.length)
                                            )
                                            tagMenuExpanded = false
                                        },
                                        text = tag.tag
                                    )
                                }
                            }
                            IconButton(onClick = { tagMenuExpanded = !tagMenuExpanded }) {
                                Icon(
                                    Icons.Outlined.Tag,
                                    contentDescription = R.string.tag.str,
                                    tint = SaltTheme.colors.text
                                )
                            }
                        }
                    }

                    IconButton(onClick = {
                        pickMultipleMedia.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                    }) {
                        Icon(
                            Icons.Outlined.Image,
                            contentDescription = R.string.add_image.str,
                            tint = SaltTheme.colors.text
                        )
                    }

                    IconButton(onClick = {
                        try {
                            val imagesFolder = File(context.cacheDir, "capture_picture")
                            if (!imagesFolder.exists()) {
                                imagesFolder.mkdirs()
                            }
                            val file = File.createTempFile("capture_picture_", ".jpg", imagesFolder)
                            val uri = FileProvider.getUriForFile(
                                context,
                                context.packageName + ".provider",
                                file
                            )
                            photoImageUri = uri
                            takePhoto.launch(uri)
                        } catch (e: ActivityNotFoundException) {
                            coroutineScope.launch {
                                snackbarState.showSnackbar(
                                    e.localizedMessage ?: "Unable to take picture."
                                )
                            }
                        }
                    }) {
                        Icon(
                            Icons.Outlined.PhotoCamera,
                            contentDescription = R.string.take_photo.str,
                            tint = SaltTheme.colors.text
                        )
                    }

                    IconButton(onClick = { recordState.start() }) {
                        Icon(
                            Icons.Outlined.Mic,
                            contentDescription = R.string.record_audio.str,
                            tint = SaltTheme.colors.text
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Text(
                        text = stringResource(R.string.stats_chars_unit, text.text.length),
                        style = SaltTheme.textStyles.sub,
                        color = SaltTheme.colors.subText,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(end = 8.dp)
                    )

                    IconButton(
                        enabled = text.text.isNotEmpty() || memoInputViewModel.uploadAttachments.isNotEmpty(),
                        onClick = { submit() }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = R.string.send.str,
                            tint = SaltTheme.colors.text
                        )
                    }
                }
            }
        }, snackbarHost = {
            SnackbarHost(hostState = snackbarState)
        }) { innerPadding ->
        Column(
            Modifier
                .padding(innerPadding)
                .fillMaxHeight()
                .background(SaltTheme.colors.background)
        ) {
            val customTextFieldColors = TextFieldDefaults.colors(
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedTextColor = SaltTheme.colors.text,
                unfocusedTextColor = SaltTheme.colors.text
            )
            OutlinedTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                textStyle = SaltTheme.textStyles.paragraph.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaltTheme.colors.text
                ),
                value = title,
                colors = customTextFieldColors,
                onValueChange = { title = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.title_hint),
                        color = SaltTheme.colors.subText,
                        fontSize = 18.sp
                    )
                },
                singleLine = true,
            )

            OutlinedTextField(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .focusRequester(focusRequester),
                textStyle = SaltTheme.textStyles.paragraph.copy(
                    fontSize = 16.sp,
                    lineHeight = 26.sp,
                    color = SaltTheme.colors.text
                ),
                value = text,
                colors = customTextFieldColors,
                onValueChange = { it: TextFieldValue ->
                    text = it
                },
            )

            if (!recordState.isRecording && memoInputViewModel.uploadAttachments.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .height(120.dp)
                        .padding(start = 15.dp, end = 15.dp, bottom = 15.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(memoInputViewModel.uploadAttachments.toList(), { it.path }) { resource ->
                        if (resource.type == Attachment.Type.AUDIO) {
                            InputAudio(attachment = resource, isEdit = true, delete = {
                                memoInputViewModel.deleteResource(it)
                            })
                        } else {
                            InputImage(attachment = resource, isEdit = true, delete = {
                                memoInputViewModel.deleteResource(it)
                            })
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (memo != null) {
            memoInputViewModel.setAttachments(memo.note.attachments)
        }
        delay(300)
        if (!recordState.isRecording) {
            focusRequester.requestFocus()
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun EditActionBar(
    localDate: LocalDate,
    wordCount: Int,
    navBack: () -> Unit
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = SaltTheme.colors.background),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = localDate.dayOfMonth.toString(),
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.SemiBold)
                        .copy(color = SaltTheme.colors.text)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = localDate.dayOfWeek.getDisplayName(
                            TextStyle.SHORT, Locale.getDefault()
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(color = SaltTheme.colors.text),
                        fontSize = 11.sp
                    )

                    Row {
                        Text(
                            text = localDate.year.toString() + "/" + localDate.month.getDisplayName(
                                TextStyle.SHORT, Locale.getDefault()
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(color = SaltTheme.colors.text),
                            fontSize = 10.sp
                        )
                    }
                }
            }
        },
        navigationIcon = {
            IconButton(
                onClick = { navBack() },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = SaltTheme.colors.text
                )
            }
        },
        actions = {
            Text(
                text = stringResource(R.string.stats_chars_unit, wordCount),
                style = SaltTheme.textStyles.sub,
                color = SaltTheme.colors.subText,
                fontSize = 12.sp,
                modifier = Modifier.padding(end = 16.dp)
            )
        }
    )
}
