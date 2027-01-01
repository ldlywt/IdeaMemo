package com.ldlywt.note.ui.page.data

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.ldlywt.note.R
import com.ldlywt.note.component.TitleBar
import com.ldlywt.note.component.DesignMono
import com.ldlywt.note.ui.page.router.debouncedPopBackStack
import com.ldlywt.note.ui.theme.LocalAppPalette
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.str
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.moriafly.salt.ui.SaltTheme
import kotlinx.coroutines.launch

/**
 * S3 节点配置页：参考主流对象存储 App 的「添加 S3 节点」布局 ——
 * 每个字段「标签在上、输入框在下」，Secret Key 支持显隐切换，
 * 底部「检查配置（仅测试）/ 连接（测试并保存）」双按钮。
 */
@Composable
fun S3ConfigPage(
    navController: NavHostController,
    viewModel: DataManagerViewModel = hiltViewModel(),
) {
    val tokens = LocalDensityTokens.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val palette = LocalAppPalette.current

    val initialEndpoint by SharedPreferencesUtils.s3Endpoint.collectAsState("")
    val initialRegion by SharedPreferencesUtils.s3Region.collectAsState("")
    val initialBucket by SharedPreferencesUtils.s3Bucket.collectAsState("")
    val initialPrefix by SharedPreferencesUtils.s3Prefix.collectAsState("")
    val initialAk by SharedPreferencesUtils.s3AccessKey.collectAsState("")
    val initialSk by SharedPreferencesUtils.s3SecretKey.collectAsState("")
    val initialPathStyle by SharedPreferencesUtils.s3PathStyle.collectAsState(false)

    var endpoint by remember(initialEndpoint) { mutableStateOf(initialEndpoint) }
    var region by remember(initialRegion) { mutableStateOf(initialRegion) }
    var bucket by remember(initialBucket) { mutableStateOf(initialBucket) }
    var prefix by remember(initialPrefix) { mutableStateOf(initialPrefix) }
    var accessKey by remember(initialAk) { mutableStateOf(initialAk) }
    var secretKey by remember(initialSk) { mutableStateOf(initialSk) }
    var pathStyle by remember(initialPathStyle) { mutableStateOf(initialPathStyle) }
    var skVisible by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    fun requiredFilled(): Boolean {
        if (endpoint.isBlank() || bucket.isBlank() || accessKey.isBlank() || secretKey.isBlank()) {
            Toast.makeText(context, R.string.s3_field_required.str, Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    fun runCheck(thenSave: Boolean) {
        if (busy || !requiredFilled()) return
        busy = true
        scope.launch {
            try {
                if (thenSave) {
                    viewModel.s3TestAndSave(endpoint, region, bucket, prefix, accessKey, secretKey, pathStyle)
                    Toast.makeText(context, R.string.s3_test_success.str, Toast.LENGTH_SHORT).show()
                    navController.debouncedPopBackStack()
                } else {
                    viewModel.s3Test(endpoint, region, bucket, accessKey, secretKey, pathStyle)
                    Toast.makeText(context, R.string.s3_check_success.str, Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    R.string.s3_test_failed.str + (e.message ?: ""),
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                busy = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(color = SaltTheme.colors.background)
            .statusBarsPadding()
    ) {
        TitleBar(
            onBack = { navController.debouncedPopBackStack() },
            text = R.string.s3_page_title.str
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = tokens.spaceL),
            verticalArrangement = Arrangement.spacedBy(tokens.rowPaddingH)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            S3Field(
                label = R.string.s3_field_endpoint.str,
                value = endpoint,
                onChange = { endpoint = it },
                hint = R.string.s3_endpoint_hint.str
            )
            // http 明文警告：只提示不阻断（自建 MinIO 等局域网场景仍可用）；
            // 无 scheme 时 S3Client 默认补 https，不警告。
            if (endpoint.trim().startsWith("http://", ignoreCase = true)) {
                Text(
                    text = R.string.sync_http_warning.str,
                    fontSize = 12.sp,
                    color = Color(0xFFD34242),
                    modifier = Modifier.padding(horizontal = tokens.spaceS)
                )
            }
            S3Field(
                label = R.string.s3_field_bucket.str,
                value = bucket,
                onChange = { bucket = it },
                hint = R.string.s3_bucket_hint.str
            )
            S3Field(
                label = R.string.s3_field_ak.str,
                value = accessKey,
                onChange = { accessKey = it },
                hint = R.string.s3_field_ak.str
            )
            S3SecretField(
                label = R.string.s3_field_sk.str,
                value = secretKey,
                onChange = { secretKey = it },
                hint = R.string.s3_field_sk.str,
                visible = skVisible,
                onToggleVisible = { skVisible = !skVisible }
            )
            S3Field(
                label = R.string.s3_field_region.str,
                value = region,
                onChange = { region = it },
                hint = R.string.s3_region_hint.str
            )
            S3Field(
                label = R.string.s3_field_prefix.str,
                value = prefix,
                onChange = { prefix = it },
                hint = R.string.s3_prefix_hint.str
            )
            S3PathStyleRow(
                checked = pathStyle,
                onChange = { pathStyle = it }
            )

            Spacer(modifier = Modifier.height(tokens.spaceS))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(tokens.spaceM)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(tokens.menuItemMinHeight)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFFE9EAED))
                        .clickable(enabled = !busy) { runCheck(thenSave = false) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (busy) "..." else R.string.s3_check_config.str,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (busy) SaltTheme.colors.subText else SaltTheme.colors.text
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(tokens.menuItemMinHeight)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.strong)
                        .clickable(enabled = !busy) { runCheck(thenSave = true) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = R.string.s3_connect.str,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onStrong
                    )
                }
            }

            Spacer(modifier = Modifier.height(tokens.space2Xl))
        }
    }
}

/** 「标签在上 + 圆角输入框在下」的通用字段。 */
@Composable
private fun S3Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    hint: String,
) {
    val tokens = LocalDensityTokens.current
    Column {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = SaltTheme.colors.text,
            modifier = Modifier.padding(bottom = tokens.spaceS)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SaltTheme.colors.subBackground)
                .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceL)
        ) {
            if (value.isEmpty()) {
                Text(
                    text = hint,
                    fontSize = 14.sp,
                    color = SaltTheme.colors.subText.copy(alpha = 0.6f),
                    maxLines = 1
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 14.sp,
                    color = SaltTheme.colors.text
                ),
                cursorBrush = SolidColor(LocalAppPalette.current.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Secret Key 字段：右侧眼睛图标切换明文 / 密文。 */
@Composable
private fun S3SecretField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
) {
    val tokens = LocalDensityTokens.current
    Column {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = SaltTheme.colors.text,
            modifier = Modifier.padding(bottom = tokens.spaceS)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SaltTheme.colors.subBackground)
                .padding(horizontal = tokens.rowPaddingH, vertical = tokens.spaceS)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = hint,
                            fontSize = 14.sp,
                            color = SaltTheme.colors.subText.copy(alpha = 0.6f),
                            maxLines = 1
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onChange,
                        singleLine = true,
                        visualTransformation = if (visible) androidx.compose.ui.text.input.VisualTransformation.None
                        else androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        textStyle = TextStyle(
                            fontSize = 14.sp,
                            color = SaltTheme.colors.text
                        ),
                        cursorBrush = SolidColor(LocalAppPalette.current.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = tokens.spaceM)
                    )
                }
                Icon(
                    imageVector = if (visible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                    contentDescription = null,
                    tint = SaltTheme.colors.subText,
                    modifier = Modifier
                        .size(tokens.iconGlyph + 2.dp)
                        .clickable { onToggleVisible() }
                )
            }
        }
    }
}

/** 路径风格寻址开关行。 */
@Composable
private fun S3PathStyleRow(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val tokens = LocalDensityTokens.current
    val palette = LocalAppPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(SaltTheme.colors.subBackground)
            .clickable { onChange(!checked) }
            .padding(horizontal = tokens.rowPaddingH, vertical = tokens.sectionGap),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = R.string.s3_path_style.str,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = SaltTheme.colors.text
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = R.string.s3_path_style_desc.str,
                fontSize = 11.sp,
                fontFamily = DesignMono,
                lineHeight = 16.sp,
                color = SaltTheme.colors.subText
            )
        }
        Spacer(modifier = Modifier.width(tokens.spaceS))
        Switch(
            checked = checked,
            onCheckedChange = { onChange(it) },
            colors = SwitchDefaults.colors(
                checkedTrackColor = palette.strong,
                checkedThumbColor = Color.White
            )
        )
    }
}
