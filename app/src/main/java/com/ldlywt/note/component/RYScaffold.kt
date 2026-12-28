package com.ldlywt.note.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RYScaffold(
    title: String? = null,
    navController: NavHostController? = null,
    containerColor: Color = SaltTheme.colors.background,
    actions: @Composable() (RowScope.() -> Unit)? = null,
    bottomBar: @Composable() (() -> Unit)? = null,
    floatingActionButton: @Composable() (() -> Unit)? = null,
    snackBarHostState: SnackbarHostState? = null,
    titleContent: @Composable (() -> Unit)? = null,
    navigationIcon: @Composable (() -> Unit)? = null,
    /** 完全自定义顶栏：传入后不再使用 TopAppBar，由调用方自行处理状态栏留白。 */
    customTopBar: (@Composable () -> Unit)? = null,
    /** 控制顶部标题栏是否显示（首页随滚动方向渐隐/渐显时传入）。 */
    topBarVisible: Boolean = true,
    /** 紧凑顶栏：高度随密度 token（标准 56dp）、小号标题，用于常驻顶栏且需要压缩纵向空间的首页。 */
    compactTopBar: Boolean = false,
    content: @Composable () -> Unit = {},
) {
    val tokens = LocalDensityTokens.current
    Scaffold(
        containerColor = containerColor,
        topBar = {
            if (title != null || titleContent != null || customTopBar != null) {
                AnimatedVisibility(
                    visible = topBarVisible,
                    enter = fadeIn(tween(220)) + expandVertically(expandFrom = androidx.compose.ui.Alignment.Top, animationSpec = tween(220)),
                    exit = fadeOut(tween(220)) + shrinkVertically(shrinkTowards = androidx.compose.ui.Alignment.Top, animationSpec = tween(220)),
                ) {
                    if (customTopBar != null) {
                        customTopBar()
                    } else {
                TopAppBar(
                    modifier = if (compactTopBar) Modifier.height(tokens.toolbarHeight) else Modifier,
                    title = {
                        if (titleContent != null) {
                            titleContent()
                        } else if (title != null) {
                            Text(
                                text = title,
                                style = SaltTheme.textStyles.main.copy(
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SaltTheme.colors.text,
                                )
                            )
                        }
                    },
                    navigationIcon = {
                        if (navigationIcon != null) {
                            navigationIcon()
                        } else if (navController != null) {
                            IconButton(
                                onClick = { navController.debouncedPopBackStack() },
                                modifier = Modifier.size(maxOf(tokens.topCircleButton, tokens.touchTargetMin)),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.back),
                                    tint = SaltTheme.colors.text,
                                )
                            }
                        }
                    },
                    actions = { actions?.invoke(this) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                    ),
                )
                    }
                }
            }
        },
        content = { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues)) {
                content()
            }
        },
        bottomBar = { bottomBar?.invoke() },
        floatingActionButton = { floatingActionButton?.invoke() },
        snackbarHost = {
            snackBarHostState?.let {
                SnackbarHost(hostState = it)
            }
        }
    )
}
