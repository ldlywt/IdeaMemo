package com.ldlywt.note.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.sharp.ArrowBackIosNew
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.glass.GlassTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RYScaffold(
    title: String? = null,
    navController: NavHostController? = null,
    containerColor: Color = Color.Transparent,
    actions: @Composable() (RowScope.() -> Unit)? = null,
    bottomBar: @Composable() (() -> Unit)? = null,
    floatingActionButton: @Composable() (() -> Unit)? = null,
    snackBarHostState: SnackbarHostState? = null,
    titleContent: @Composable (() -> Unit)? = null,
    navigationIcon: @Composable (() -> Unit)? = null,
    /** 控制顶部标题栏是否显示（首页随滚动方向渐隐/渐显时传入）。 */
    topBarVisible: Boolean = true,
    /** 滚动进度 0..1：驱动玻璃顶栏的收缩、透明度与模糊强度连续变化。 */
    glassProgress: Float = 1f,
    content: @Composable () -> Unit = {},
) {
    Scaffold(
        containerColor = containerColor,
        topBar = {
            if (title != null || titleContent != null) {
                val progress by animateFloatAsState(
                    targetValue = if (topBarVisible) glassProgress.coerceIn(0f, 1f) else 0f,
                    animationSpec = GlassSpring,
                    label = "topBarGlassProgress",
                )
                Box(
                    modifier = Modifier
                        .glassTopBar(progress)
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val measuredHeight = (placeable.height * progress).toInt()
                            layout(placeable.width, measuredHeight) { placeable.placeRelative(0, 0) }
                        }
                        .graphicsLayer {
                            alpha = progress
                            translationY = -size.height * (1f - progress) * 0.35f
                        }
                ) {
                TopAppBar(
                    title = {
                        if (titleContent != null) {
                            titleContent()
                        } else if (title != null) {
                            Text(
                                text = title,
                                style = GlassTheme.textStyles.main.copy(fontSize = 24.sp)
                            )
                        }
                    },
                    navigationIcon = {
                        if (navigationIcon != null) {
                            navigationIcon()
                        } else if (navController != null) {
                            IconButton(onClick = { navController.debouncedPopBackStack() }) {
                                Icon(
                                    imageVector = Icons.Sharp.ArrowBackIosNew,
                                    contentDescription = stringResource(R.string.back),
                                    tint = GlassTheme.colors.text,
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
