package com.ldlywt.note.ui.page.tag

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ElevatedAssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ui.page.LocalMemosViewModel
import com.ldlywt.note.ui.page.NoteViewModel
import com.ldlywt.note.ui.page.home.clickable
import com.ldlywt.note.ui.page.router.Screen
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.utils.str
import com.moriafly.salt.ui.SaltTheme
import com.ldlywt.note.component.TitleBar
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.UnstableSaltApi
import com.moriafly.salt.ui.dialog.YesNoDialog


@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, UnstableSaltApi::class)
@Composable
fun LocationListPage(navHostController: NavHostController) {
    val tokens = LocalDensityTokens.current
    val noteViewModel: NoteViewModel = LocalMemosViewModel.current
    val locationInfoList by noteViewModel.getAllLocationInfo().collectAsState(initial = emptyList())
    var showDialog by remember { mutableStateOf(false) }
    var selectedLocationInfo by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = SaltTheme.colors.background)
            .statusBarsPadding()
    ) {
        TitleBar(
            onBack = {
                navHostController.debouncedPopBackStack()
            },
            text = stringResource(R.string.location_info)
        )

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = tokens.spaceM, end = tokens.spaceM),
            content = {
                repeat(locationInfoList.size) { index ->
                    ElevatedAssistChip(
                        onClick = {
                            navHostController.navigate(Screen.LocationDetail(locationInfoList[index]))
                        },
                        modifier = Modifier.padding(horizontal = tokens.spaceXs),
                        label = {
                            Text(locationInfoList[index])
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.LocationOn,
                                contentDescription = "Localized description",
                                Modifier.size(AssistChipDefaults.IconSize)
                            )
                        },
                        trailingIcon = {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = "Localized description",
                                Modifier
                                    .size(AssistChipDefaults.IconSize)
                                    .clickable {
                                        selectedLocationInfo = locationInfoList[index]
                                        showDialog = true
                                    }
                            )
                        }
                    )
                }
            }
        )

        if (showDialog) {
            YesNoDialog(
                title = R.string.warm_reminder.str,
                content = stringResource(R.string.delete_location, selectedLocationInfo),
                onConfirm = {
                    noteViewModel.clearLocationInfo(selectedLocationInfo)
                    showDialog = false
                },
                onDismissRequest = {
                    showDialog = false
                }
            )
        }
    }
}