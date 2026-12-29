package com.ldlywt.note.ui.page.tag

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.component.NoteCard
import com.ldlywt.note.component.NoteCardFrom
import com.ldlywt.note.component.RYScaffold
import com.ldlywt.note.component.SaltDragHandle
import com.ldlywt.note.utils.toMM
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.ldlywt.note.ui.theme.saltDimenScale
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text
import com.moriafly.salt.ui.TextButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YearDetailPage(year: String, navController: NavHostController) {
    val noteViewModel = LocalMemosViewModel.current
    var showYearBottomSheet by rememberSaveable { mutableStateOf(false) }
    val yearList = remember { mutableStateListOf<NoteShowBean>() }
    val filterYearList = remember { mutableStateListOf<NoteShowBean>() }
    var pageTitle = remember { mutableStateOf(year) }

    LaunchedEffect(key1 = Unit, block = {
        noteViewModel.getNotesByYear(year).collect {
            yearList.clear()
            yearList.addAll(it)
            filterYearList.clear()
            filterYearList.addAll(it)
        }
    })

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun YearBottomSheet(show: Boolean, onDismissRequest: () -> Unit) {
        val tokens = LocalDensityTokens.current

        val monthList = arrayListOf<String>("01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11", "12")

        if (show) {
            ModalBottomSheet(
                onDismissRequest = onDismissRequest,
                containerColor = SaltTheme.colors.background,
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                dragHandle = { SaltDragHandle() }
            ) {
                TextButton(
                    onClick = {
                        pageTitle.value = year
                        filterYearList.clear()
                        filterYearList.addAll(yearList)
                        onDismissRequest()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SaltTheme.dimens.outerHorizontalPadding * tokens.saltDimenScale),
                    text = year
                )

                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SaltTheme.dimens.outerHorizontalPadding * tokens.saltDimenScale),
                    horizontalArrangement = Arrangement.spacedBy(tokens.spaceS),
                    verticalArrangement = Arrangement.spacedBy(tokens.spaceS)
                ) {
                    repeat(monthList.size) { index ->
                        Text(
                            text = monthList[index],
                            color = SaltTheme.colors.text,
                            fontSize = 13.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(SaltTheme.colors.subBackground)
                                .clickable {
                                    val filteredList = yearList.filter { it.note.createTime.toMM() == monthList[index] }
                                    filterYearList.clear()
                                    filterYearList.addAll(filteredList)
                                    pageTitle.value = year.plus("/").plus(monthList[index])
                                    onDismissRequest()
                                }
                                .padding(horizontal = tokens.spaceM, vertical = tokens.spaceS - 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(tokens.spaceXl))
            }
        }
    }

    RYScaffold(title = pageTitle.value,
        navController = navController,
        actions = {
            IconButton(
                onClick = {
                    showYearBottomSheet = true
                },
            ) {
                Icon(
                    imageVector = Icons.Outlined.FilterList, contentDescription = "sort"
                )
            }
        }
    ) {
        LazyColumn {
            items(count = filterYearList.size, key = { it }) { index ->
                NoteCard(noteShowBean = filterYearList[index], navController, from = NoteCardFrom.TAG_DETAIL)
            }
            item {
                Spacer(modifier = Modifier.height(60.dp))
            }
        }
        YearBottomSheet(showYearBottomSheet) {
            showYearBottomSheet = false
        }
    }
}