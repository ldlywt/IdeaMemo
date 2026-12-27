package com.ldlywt.note.ui.page.settings

import com.ldlywt.note.ui.theme.AppTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import com.ldlywt.note.bean.Attachment
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.ConfirmDialog
import com.ldlywt.note.component.TitleBar
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.home.clickable
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toast
import com.ldlywt.note.utils.toTime
import com.ldlywt.note.shared.resources.*
import com.ldlywt.note.utils.coilImageModel
import kotlinx.coroutines.launch

@Composable
fun RecycleBinPage(
    navController: NavHostController,
    // 桌面三栏内嵌时由 Shell 注入（返回时间线）；手机端为 null，走原导航返回
    onBack: (() -> Unit)? = null,
) {
    val viewModel = LocalMemosViewModel.current
    val deletedNotes by viewModel.deletedNotes.collectAsState()
    val scope = rememberCoroutineScope()
    val palette = LocalAppPalette.current

    var permanentDeleteTarget by remember { mutableStateOf<NoteShowBean?>(null) }
    var showEmptyConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.colors.background)
            .statusBarsPadding()
    ) {
        TitleBar(
            onBack = { onBack?.invoke() ?: navController.debouncedPopBackStack() },
            text = Res.string.recycle_bin.str
        )

        if (deletedNotes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 80.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.soft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(Res.string.recycle_bin_empty),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppTheme.colors.text
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(Res.string.recycle_bin_empty_hint),
                        fontSize = 12.5.sp,
                        color = AppTheme.colors.subText,
                        modifier = Modifier.padding(horizontal = 40.dp)
                    )
                }
            }
        } else {
            // 概览头卡：数量 + 清空入口
            RecycleBinHeader(
                count = deletedNotes.size,
                onEmpty = { showEmptyConfirm = true }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(deletedNotes, key = { it.note.noteId }) { bean ->
                    RecycleBinItem(
                        bean = bean,
                        onRestore = {
                            scope.launch {
                                viewModel.restoreNote(bean.note)
                                toast(Res.string.restore_success.str)
                            }
                        },
                        onDeletePermanently = { permanentDeleteTarget = bean }
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(100.dp))
                }
            }
        }
    }

    ConfirmDialog(
        visible = permanentDeleteTarget != null,
        title = stringResource(Res.string.delete_permanently_title),
        content = stringResource(Res.string.delete_permanently_message),
        onDismissRequest = { permanentDeleteTarget = null },
        onConfirmRequest = {
            val target = permanentDeleteTarget
            permanentDeleteTarget = null
            if (target != null) {
                scope.launch {
                    viewModel.deleteNotePermanently(target.note, target.tagList)
                }
            }
        }
    )

    ConfirmDialog(
        visible = showEmptyConfirm,
        title = stringResource(Res.string.empty_recycle_bin_title),
        content = stringResource(Res.string.empty_recycle_bin_message),
        onDismissRequest = { showEmptyConfirm = false },
        onConfirmRequest = {
            showEmptyConfirm = false
            val snapshot = deletedNotes
            scope.launch {
                viewModel.emptyRecycleBin(snapshot)
            }
        }
    )
}

@Composable
private fun RecycleBinHeader(
    count: Int,
    onEmpty: () -> Unit
) {
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(cardColor())
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(50))
                .background(palette.soft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.recycle_bin_header),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppTheme.colors.text
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(Res.string.recycle_bin_count, count),
                fontSize = 11.5.sp,
                color = palette.primary
            )
        }
        HeaderPillAction(
            icon = Icons.Outlined.DeleteSweep,
            text = stringResource(Res.string.empty_recycle_bin),
            onClick = onEmpty
        )
    }
}

@Composable
private fun HeaderPillAction(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(AppTheme.colors.background)
            .clickable(showRipple = false, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AppTheme.colors.subText,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = text,
            fontSize = 12.sp,
            color = AppTheme.colors.subText
        )
    }
}

@Composable
private fun RecycleBinItem(
    bean: NoteShowBean,
    onRestore: () -> Unit,
    onDeletePermanently: () -> Unit
) {
    val palette = LocalAppPalette.current
    val note = bean.note
    val cover = remember(bean.note.noteId) {
        note.attachments.firstOrNull { it.type == Attachment.Type.IMAGE }?.path
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(cardColor())
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                if (!note.noteTitle.isNullOrBlank()) {
                    Text(
                        text = note.noteTitle!!,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppTheme.colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Text(
                    text = note.content,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = AppTheme.colors.subText,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (cover != null) {
                Spacer(modifier = Modifier.width(10.dp))
                AsyncImage(
                    model = coilImageModel(cover),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = note.updateTime.toTime(),
                fontSize = 11.sp,
                color = AppTheme.colors.subText,
                modifier = Modifier.weight(1f)
            )
            ItemPillAction(
                icon = Icons.Outlined.DeleteForever,
                text = stringResource(Res.string.delete_permanently),
                container = AppTheme.colors.background,
                content = AppTheme.colors.subText,
                onClick = onDeletePermanently
            )
            Spacer(modifier = Modifier.width(8.dp))
            ItemPillAction(
                icon = Icons.Outlined.Restore,
                text = stringResource(Res.string.restore),
                container = palette.soft,
                content = palette.primary,
                onClick = onRestore
            )
        }
    }
}

@Composable
private fun ItemPillAction(
    icon: ImageVector,
    text: String,
    container: Color,
    content: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(container)
            .clickable(showRipple = false, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = content
        )
    }
}

@Composable
private fun cardColor(): Color {
    val palette = LocalAppPalette.current
    return if (palette.isDark) AppTheme.colors.subBackground else Color.White
}
