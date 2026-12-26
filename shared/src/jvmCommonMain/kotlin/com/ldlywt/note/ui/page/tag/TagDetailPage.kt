package com.ldlywt.note.ui.page.tag

import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.theme.AppTheme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.ldlywt.note.component.NoteCard
import com.ldlywt.note.component.NoteCardFrom
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.router.COLLECTED_KEY
import com.ldlywt.note.ui.page.router.NO_TAG_KEY
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.component.TitleBar
import com.ldlywt.note.shared.resources.*
import kotlinx.coroutines.launch

@Composable
fun TagDetailPage(tag: String, navController: NavHostController) {
    val noteViewModel = LocalMemosViewModel.current
    val isNoTag = tag == NO_TAG_KEY
    val isCollected = tag == COLLECTED_KEY
    val dataSource = remember(tag) {
        when {
            isCollected -> noteViewModel.getCollectedNotesFlow()
            isNoTag -> noteViewModel.getNotesWithoutTagFlow()
            else -> noteViewModel.getNoteListByTagFlow(tag)
        }
    }
    val tagList by dataSource.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var showRenameDialog by remember { mutableStateOf(false) }
    val titleText = when {
        isCollected -> stringResource(Res.string.nav_favorite)
        isNoTag -> stringResource(Res.string.no_tag)
        else -> tag
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = AppTheme.colors.background)
            .statusBarsPadding()
    ) {
        TitleBar(
            onBack = {
                navController.debouncedPopBackStack()
            },
            text = titleText,
            // 「无标签」「收藏」不是真实标签，不提供重命名入口
            actions = {
                if (!isNoTag && !isCollected) {
                    IconButton(onClick = { showRenameDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(Res.string.tag_rename),
                            tint = AppTheme.colors.text
                        )
                    }
                }
            }
        )

        LazyColumn {
            items(count = tagList.size, key = { it }) { index ->
                NoteCard(noteShowBean = tagList[index], from = NoteCardFrom.TAG_DETAIL, onNoteClick = { navController.navigate(Screen.MemoPreview(it)) })
            }
            item {
                Spacer(modifier = Modifier.height(60.dp))
            }
        }
    }

    if (showRenameDialog) {
        TagRenameDialog(
            tagName = tag,
            visible = true,
            onDismissRequest = { showRenameDialog = false },
            onConfirm = { newName ->
                showRenameDialog = false
                scope.launch {
                    noteViewModel.renameTag(tag, newName)
                    navController.debouncedPopBackStack()
                }
            }
        )
    }

}
