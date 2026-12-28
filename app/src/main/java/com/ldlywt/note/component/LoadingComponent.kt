package com.ldlywt.note.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import com.ldlywt.note.R
import com.ldlywt.note.ui.theme.LocalDensityTokens
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.moriafly.salt.ui.SaltTheme
import com.moriafly.salt.ui.Text as SaltText
import kotlinx.coroutines.delay

/**
 * 通用进度弹框。
 * 可选 [title]（任务名称）与 [subtitle]（当前阶段说明，如「正在下载附件…」），不传时保持纯进度展示。
 */
@Composable
fun LoadingComponent(
    isLoading: Boolean,
    isSuccess: Boolean = false,
    progress: Float? = null,
    title: String? = null,
    subtitle: String? = null,
    onFinished: () -> Unit = {}
) {
    val tokens = LocalDensityTokens.current
    var showSuccess by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(isLoading || isSuccess) }

    LaunchedEffect(isLoading, isSuccess) {
        if (!isLoading && isSuccess) {
            showSuccess = true
            delay(900)
            showSuccess = false
            visible = false
            onFinished()
        } else if (!isLoading && !isSuccess) {
            visible = false
        } else {
            visible = true
            showSuccess = false
        }
    }

    if (visible) {
        Dialog(
            onDismissRequest = { },
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false
            )
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(min = 280.dp, max = 320.dp)
                        .clip(RoundedCornerShape(tokens.groupCardCorner + 4.dp))
                        .background(SaltTheme.colors.popup)
                        .padding(horizontal = tokens.space2Xl + 2.dp, vertical = tokens.space2Xl + 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (showSuccess) {
                        val scale by animateFloatAsState(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 300),
                            label = "successScale"
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(SaltTheme.colors.highlight.copy(alpha = 0.12f))
                                    .scale(scale),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(28.dp),
                                    tint = SaltTheme.colors.highlight
                                )
                            }
                            Spacer(modifier = Modifier.height(tokens.rowPaddingH))
                            SaltText(
                                text = stringResource(R.string.loading_success),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = SaltTheme.colors.text
                            )
                        }
                    } else if (progress != null) {
                        val value = progress.coerceIn(0f, 1f)
                        val animatedValue by animateFloatAsState(
                            targetValue = value,
                            animationSpec = tween(durationMillis = 180),
                            label = "progress"
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (!title.isNullOrBlank()) {
                                SaltText(
                                    text = title,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SaltTheme.colors.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!subtitle.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(tokens.spaceS - 2.dp))
                                SaltText(
                                    text = subtitle,
                                    fontSize = 13.sp,
                                    color = SaltTheme.colors.subText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(tokens.spaceXl + 2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LinearProgressIndicator(
                                    progress = { animatedValue },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp),
                                    color = SaltTheme.colors.highlight,
                                    trackColor = SaltTheme.colors.highlight.copy(alpha = 0.12f),
                                    strokeCap = StrokeCap.Round,
                                    drawStopIndicator = {}
                                )
                                Spacer(modifier = Modifier.width(tokens.rowPaddingH))
                                SaltText(
                                    text = "${(value * 100).toInt()}%",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SaltTheme.colors.highlight
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(44.dp),
                                color = SaltTheme.colors.highlight,
                                strokeWidth = 4.dp,
                                trackColor = SaltTheme.colors.highlight.copy(alpha = 0.12f)
                            )
                            if (!title.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(tokens.spaceL))
                                SaltText(
                                    text = title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = SaltTheme.colors.text
                                )
                            }
                            if (!subtitle.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(tokens.spaceS - 2.dp))
                                SaltText(
                                    text = subtitle,
                                    fontSize = 13.sp,
                                    color = SaltTheme.colors.subText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
