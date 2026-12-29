package com.ldlywt.note.ui.page.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.ldlywt.note.R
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
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.UnstableSaltApi
import kotlinx.coroutines.launch

@OptIn(UnstableSaltApi::class)
@Composable
fun RecycleBinPage(navController: NavHostController) {
    val tokens = LocalDensityTokens.current
    val viewModel = LocalMemosViewModel.current
    val deletedNotes by viewModel.deletedNotes.collectAsState()
    val scope = rememberCoroutineScope()
    val palette = LocalAppPalette.current

    var permanentDeleteTarget by remember { mutableStateOf<NoteShowBean?>(null) }
    var showEmptyConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SaltTheme.colors.background)
            .statusBarsPadding()
    ) {
        TitleBar(
            onBack = { navController.debouncedPopBackStack() },
            text = R.string.recycle_bin.str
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
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, SaltTheme.colors.stroke, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = SaltTheme.colors.subText,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(tokens.spaceL))
                    Text(
                        text = stringResource(R.string.recycle_bin_empty),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = SaltTheme.colors.text
                    )
                    Spacer(modifier = Modifier.height(tokens.spaceS))
                    Text(
                        text = stringResource(R.string.recycle_bin_empty_hint),
                        fontSize = 12.sp,
                        color = SaltTheme.colors.subText,
                        modifier = Modifier.padding(horizontal = tokens.space3Xl + 8.dp)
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
                verticalArrangement = Arrangement.spacedBy(tokens.sectionGap)
            ) {
                items(deletedNotes, key = { it.note.noteId }) { bean ->
                    RecycleBinItem(
                        bean = bean,
                        onRestore = {
                            scope.launch {
                                viewModel.restoreNote(bean.note)
                                toast(R.string.restore_success.str)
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
        title = stringResource(R.string.delete_permanently_title),
        content = stringResource(R.string.delete_permanently_message),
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
        title = stringResource(R.string.empty_recycle_bin_title),
        content = stringResource(R.string.empty_recycle_bin_message),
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
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = tokens.spaceL, vertical = tokens.spaceS)
            .clip(RoundedCornerShape(tokens.groupCardCorner - 4.dp))
            .background(cardColor())
            .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceM),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(palette.soft),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(tokens.iconGlyph)
            )
        }
        Spacer(modifier = Modifier.width(tokens.sectionGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.recycle_bin_header),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = SaltTheme.colors.text
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.recycle_bin_count, count),
                fontSize = 11.5.sp,
                color = palette.primary
            )
        }
        HeaderPillAction(
            icon = Icons.Outlined.DeleteSweep,
            text = stringResource(R.string.empty_recycle_bin),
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
    val tokens = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(SaltTheme.colors.background)
            .clickable(showRipple = false, onClick = onClick)
            .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS - 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SaltTheme.colors.subText,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(tokens.spaceXs + 1.dp))
        Text(
            text = text,
            fontSize = 12.sp,
            color = SaltTheme.colors.subText
        )
    }
}

@Composable
private fun RecycleBinItem(
    bean: NoteShowBean,
    onRestore: () -> Unit,
    onDeletePermanently: () -> Unit
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    val note = bean.note
    val cover = remember(bean.note.noteId) {
        note.attachments.firstOrNull { it.type == Attachment.Type.IMAGE }?.path
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = tokens.spaceL)
            .clip(RoundedCornerShape(tokens.groupCardCorner - 4.dp))
            .background(cardColor())
            .padding(tokens.rowPaddingH)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                if (!note.noteTitle.isNullOrBlank()) {
                    Text(
                        text = note.noteTitle!!,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SaltTheme.colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(tokens.spaceXs))
                }
                Text(
                    text = note.content,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = SaltTheme.colors.subText,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (cover != null) {
                Spacer(modifier = Modifier.width(tokens.sectionGap))
                AsyncImage(
                    model = cover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(tokens.iconBoxCorner - 2.dp))
                )
            }
        }

        Spacer(modifier = Modifier.height(tokens.sectionGap))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = note.updateTime.toTime(),
                fontSize = 11.sp,
                color = SaltTheme.colors.subText,
                modifier = Modifier.weight(1f)
            )
            ItemPillAction(
                icon = Icons.Outlined.DeleteForever,
                text = stringResource(R.string.delete_permanently),
                container = SaltTheme.colors.background,
                content = SaltTheme.colors.subText,
                onClick = onDeletePermanently
            )
            Spacer(modifier = Modifier.width(tokens.spaceS))
            ItemPillAction(
                icon = Icons.Outlined.Restore,
                text = stringResource(R.string.restore),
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
    val tokens = LocalDensityTokens.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(container)
            .clickable(showRipple = false, onClick = onClick)
            .padding(horizontal = tokens.rowIconGap, vertical = tokens.spaceS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(tokens.spaceXs))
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
    return if (palette.isDark) SaltTheme.colors.subBackground else Color.White
}
