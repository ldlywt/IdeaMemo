package com.ldlywt.note.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import com.ldlywt.note.bean.NoteShowBean

/**
 * 阶段 5 页面平台抽象：commonMain 只声明能力，Android actual 用
 * Intent/SAF/BiometricPrompt/悬浮窗，桌面 actual 用 AWT 文件对话框、
 * Desktop 浏览/系统播放器；桌面不支持的能力（录音/生物识别/悬浮球/相机）
 * 以 supports* = false 让页面隐藏入口，而不是假装可用。
 */

expect val isDesktop: Boolean

/** 桌面无录音（首版隐藏麦克风入口，语音播放可用）。 */
expect val supportsRecording: Boolean

/** 桌面无生物识别锁（设置项隐藏）。 */
expect val supportsBiometric: Boolean

/** 桌面无悬浮速记球（设置项隐藏，后期托盘速记）。 */
expect val supportsFloatingBall: Boolean

/** 桌面无相机拍照（隐藏拍照入口，保留选图）。 */
expect val supportsCamera: Boolean

/** 短提示：Android Toast；桌面走根布局 Snackbar 总线（见 ToastBus）。 */
expect fun platformToast(message: String)

/** 桌面 Snackbar 总线：platformToast 的桌面 actual 写入，App 根布局收集展示。 */
object ToastBus {
    val messages = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 8)
    fun post(message: String) {
        messages.tryEmit(message)
    }
}

expect fun openExternalUrl(url: String)

/** 系统分享文本：Android 分享面板；桌面复制到剪贴板并提示。 */
expect fun shareText(text: String, title: String = "")

expect fun copyTextToClipboard(text: String)

expect fun openMailFeedback()

/** 应用商店评分：Android Play 商店；桌面打开 GitHub Release。 */
expect fun openAppStore()

/** 支付宝捐赠：Android 拉起支付宝；桌面打开 Ko-fi 页面兜底。 */
expect fun openAlipayDonate()

expect fun appVersionName(): String

/** 退出应用（Android finish 当前 Activity；桌面 exitProcess）。 */
expect fun exitApp()

/** 返回键：Android 系统返回；桌面无操作（Esc 由桌面根布局处理导航返回）。 */
@Composable
expect fun PlatformBackHandler(enabled: Boolean = true, onBack: () -> Unit)

/** 已选文件：两端都落到本地真实路径（Android 从 SAF 复制到缓存），上层只认路径。 */
data class PickedFile(val name: String, val path: String)

/** 选目录：Android 返回 SAF tree Uri 字符串，桌面返回目录绝对路径。 */
@Composable
expect fun rememberDirectoryPicker(onPicked: (String) -> Unit): () -> Unit

/** 另存为：Android 返回 SAF Uri 字符串，桌面返回文件绝对路径。 */
@Composable
expect fun rememberSaveFilePicker(
    suggestedName: String,
    mimeType: String,
    onPicked: (String) -> Unit,
): () -> Unit

/** 打开文件（可多选）：结果为本地路径列表。 */
@Composable
expect fun rememberOpenFilesPicker(
    mimeTypes: Array<String>,
    multiple: Boolean,
    onPicked: (List<PickedFile>) -> Unit,
): () -> Unit

/** 选图片（最多 maxItems 张）：结果为本地路径列表。 */
@Composable
expect fun rememberImagePicker(
    maxItems: Int,
    onPicked: (List<PickedFile>) -> Unit,
): () -> Unit

/** 拍照：Android 相机落缓存文件；桌面不支持（入口已隐藏，actual 兜底选图）。 */
@Composable
expect fun rememberCameraCapture(
    onCaptured: (PickedFile) -> Unit,
    onError: (String) -> Unit = {},
): () -> Unit

/** 导出到目标（SAF Uri 字符串或桌面路径），格式逻辑共用 BackUp。 */
expect suspend fun exportTxtToTarget(
    list: List<NoteShowBean>,
    target: String,
    onProgress: (Float) -> Unit = {},
)

expect suspend fun exportMarkdownToTarget(
    list: List<NoteShowBean>,
    target: String,
    onProgress: (Float) -> Unit = {},
)

expect suspend fun exportHtmlZipToTarget(
    list: List<NoteShowBean>,
    target: String,
    onProgress: (Float) -> Unit = {},
)

/** 记住上次导出位置（Android SAF 初始目录提示；桌面无操作）。 */
expect fun rememberExportTarget(target: String)

/** 保存图片字节到相册（Android MediaStore；桌面 ~/Pictures/IdeaMemo）。 */
expect suspend fun saveImageBytesToGallery(bytes: ByteArray, fileName: String): Boolean

/** 保存本地图片文件到相册（同上）。 */
expect suspend fun saveImageFileToGallery(path: String): Boolean

/** 分享图片：Android 分享面板；桌面复制图片到剪贴板并提示。 */
expect fun shareImageBytes(bytes: ByteArray, fileName: String)

/** 同步解码本地图片为 ImageBitmap（分享长图用），失败返回 null。 */
expect suspend fun decodeImageBitmap(path: String): ImageBitmap?

/** 生物识别验证（桌面 supportsBiometric=false，actual 直接回调 error）。 */
expect fun requestBiometricAuth(
    onSuccess: () -> Unit,
    onCancelled: () -> Unit = {},
    onError: () -> Unit = {},
)

expect fun canUseBiometric(): Boolean

expect fun floatingBallCanDrawOverlays(): Boolean
expect fun startFloatingBall()
expect fun stopFloatingBall()
expect fun requestFloatingBallPermission()

/** 请求悬浮窗权限并回调结果（Android 跳系统设置页返回后判定；桌面直接回调 false）。 */
@Composable
expect fun rememberOverlayPermissionRequester(onResult: (Boolean) -> Unit): () -> Unit

/** 语言切换：Android AppCompat locales；桌面设置默认 Locale（重启后资源生效）。 */
expect fun setAppLanguage(languageTag: String)
expect fun appLanguageTag(): String

/** 主题模式同步到平台（Android AppCompat 夜模式；桌面无操作）。modeName 为 ThemeMode 枚举名。 */
expect fun applyPlatformThemeMode(modeName: String)

/** 系统是否深色（Android uiMode；桌面无法可靠探测返回 false，界面另用 isSystemInDarkTheme）。 */
expect fun isSystemDarkNow(): Boolean

/**
 * 全局音频播放控制，保证同一时间只播放一段录音。
 * Android MediaPlayer；桌面 javax.sound（wav 等）+ 不支持格式（如 m4a）
 * 回退系统默认播放器打开。
 */
expect object AudioPlayback {
    val playingPath: String?
    val positionMs: Long
    fun toggle(path: String)
    fun play(path: String)
    fun stop()
    fun stopIf(path: String)
}

/** 应用数据目录列表（数据管理页占用空间统计用，真实路径）。 */
expect fun appDataDirs(): List<String>

/** 音频时长（毫秒），读取失败返回 0。 */
expect fun getAudioDurationMs(path: String): Long

/** 将 Compose ImageBitmap 编码为 PNG 字节（分享/保存图片用，失败返回 null）。 */
expect fun encodeImageBitmapToPng(bitmap: androidx.compose.ui.graphics.ImageBitmap): ByteArray?
