package com.ldlywt.note.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.graphics.toComposeImageBitmap
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.db.desktopDataDir
import com.ldlywt.note.shared.resources.*
import com.ldlywt.note.utils.BackUp
import com.ldlywt.note.utils.str
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.skia.Image
import java.awt.Desktop
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URI
import java.util.Locale
import javax.imageio.ImageIO
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip
import javax.sound.sampled.LineEvent
import javax.swing.JFileChooser
import javax.swing.SwingUtilities
import javax.swing.filechooser.FileNameExtensionFilter
import kotlin.concurrent.thread
import kotlin.system.exitProcess

actual val isDesktop: Boolean = true

/** 桌面首版隐藏录音/生物识别/悬浮球/相机入口（方案功能取舍清单）。 */
actual val supportsRecording: Boolean = false
actual val supportsBiometric: Boolean = false
actual val supportsFloatingBall: Boolean = false
actual val supportsCamera: Boolean = false

actual fun platformToast(message: String) {
    ToastBus.post(message)
}

actual fun openExternalUrl(url: String) {
    runCatching {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            Desktop.getDesktop().browse(URI(url))
        }
    }
}

actual fun shareText(text: String, title: String) {
    copyTextToClipboard(text)
    platformToast(Res.string.excute_success.str)
}

actual fun copyTextToClipboard(text: String) {
    runCatching {
        Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
    }
}

actual fun openMailFeedback() {
    runCatching {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.MAIL)) {
            Desktop.getDesktop().mail(URI("mailto:ldlywt@gmail.com?subject=IdeaMemo%20Feedback"))
        } else {
            openExternalUrl("mailto:ldlywt@gmail.com")
        }
    }
}

actual fun openAppStore() {
    openExternalUrl("https://github.com/ldlywt/IdeaMemo/releases")
}

actual fun openAlipayDonate() {
    openExternalUrl("https://ko-fi.com/ldlywt")
}

actual fun appVersionName(): String = "4.0.0"

actual fun exitApp() {
    exitProcess(0)
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // 桌面无系统返回键；Esc 返回由 desktopApp 根布局的键盘事件处理。
}

private fun showFileChooser(
    title: String,
    mode: Int,
    multiple: Boolean,
    extensions: List<String>,
    onResult: (List<File>) -> Unit,
) {
    SwingUtilities.invokeLater {
        val chooser = JFileChooser().apply {
            dialogTitle = title
            fileSelectionMode = mode
            isMultiSelectionEnabled = multiple
            if (extensions.isNotEmpty()) {
                fileFilter = FileNameExtensionFilter(
                    extensions.joinToString(", ") { "*.$it" },
                    *extensions.toTypedArray()
                )
            }
        }
        val result = if (mode == JFileChooser.DIRECTORIES_ONLY) {
            chooser.showOpenDialog(null)
        } else {
            chooser.showOpenDialog(null)
        }
        if (result == JFileChooser.APPROVE_OPTION) {
            val files = if (multiple) chooser.selectedFiles.toList()
            else listOfNotNull(chooser.selectedFile)
            if (files.isNotEmpty()) onResult(files)
        }
    }
}

private fun extensionsForMimeTypes(mimeTypes: Array<String>): List<String> {
    val map = mapOf(
        "text/plain" to listOf("txt"),
        "text/markdown" to listOf("md", "markdown"),
        "text/x-markdown" to listOf("md", "markdown"),
        "application/zip" to listOf("zip"),
        "image/*" to listOf("jpg", "jpeg", "png", "gif", "webp", "bmp"),
    )
    return mimeTypes.flatMap { map[it].orEmpty() }.distinct()
}

@Composable
actual fun rememberDirectoryPicker(onPicked: (String) -> Unit): () -> Unit {
    val currentOnPicked by rememberUpdatedState(onPicked)
    return remember {
        {
            showFileChooser(
                title = "IdeaMemo",
                mode = JFileChooser.DIRECTORIES_ONLY,
                multiple = false,
                extensions = emptyList(),
            ) { files -> files.firstOrNull()?.let { currentOnPicked(it.absolutePath) } }
        }
    }
}

@Composable
actual fun rememberSaveFilePicker(
    suggestedName: String,
    mimeType: String,
    onPicked: (String) -> Unit,
): () -> Unit {
    val currentOnPicked by rememberUpdatedState(onPicked)
    return remember(suggestedName, mimeType) {
        {
            SwingUtilities.invokeLater {
                val chooser = JFileChooser().apply {
                    dialogTitle = "IdeaMemo"
                    selectedFile = File(suggestedName)
                    val extensions = extensionsForMimeTypes(arrayOf(mimeType))
                    if (extensions.isNotEmpty()) {
                        fileFilter = FileNameExtensionFilter(
                            extensions.joinToString(", ") { "*.$it" },
                            *extensions.toTypedArray()
                        )
                    }
                }
                if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
                    chooser.selectedFile?.let { currentOnPicked(it.absolutePath) }
                }
            }
        }
    }
}

@Composable
actual fun rememberOpenFilesPicker(
    mimeTypes: Array<String>,
    multiple: Boolean,
    onPicked: (List<PickedFile>) -> Unit,
): () -> Unit {
    val currentOnPicked by rememberUpdatedState(onPicked)
    return remember(mimeTypes, multiple) {
        {
            showFileChooser(
                title = "IdeaMemo",
                mode = JFileChooser.FILES_ONLY,
                multiple = multiple,
                extensions = extensionsForMimeTypes(mimeTypes),
            ) { files ->
                currentOnPicked(files.map { PickedFile(name = it.name, path = it.absolutePath) })
            }
        }
    }
}

@Composable
actual fun rememberImagePicker(
    maxItems: Int,
    onPicked: (List<PickedFile>) -> Unit,
): () -> Unit {
    val currentOnPicked by rememberUpdatedState(onPicked)
    return remember(maxItems) {
        {
            showFileChooser(
                title = "IdeaMemo",
                mode = JFileChooser.FILES_ONLY,
                multiple = maxItems > 1,
                extensions = listOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "avif"),
            ) { files ->
                currentOnPicked(
                    files.take(maxItems.coerceAtLeast(1))
                        .map { PickedFile(name = it.name, path = it.absolutePath) }
                )
            }
        }
    }
}

@Composable
actual fun rememberCameraCapture(
    onCaptured: (PickedFile) -> Unit,
    onError: (String) -> Unit,
): () -> Unit {
    // 桌面无相机：入口已隐藏，兜底退化为选图。
    val picker = rememberImagePicker(maxItems = 1) { files ->
        files.firstOrNull()?.let(onCaptured)
    }
    return picker
}

actual suspend fun exportTxtToTarget(
    list: List<NoteShowBean>,
    target: String,
    onProgress: (Float) -> Unit,
) {
    BackUp.exportTXTFile(list = list, rootDir = File(target), onProgress = onProgress)
}

actual suspend fun exportMarkdownToTarget(
    list: List<NoteShowBean>,
    target: String,
    onProgress: (Float) -> Unit,
) {
    withContext(Dispatchers.IO) {
        BackUp.exportMarkDownFile(
            list = list,
            output = File(target).outputStream(),
            onProgress = onProgress
        )
    }
}

actual suspend fun exportHtmlZipToTarget(
    list: List<NoteShowBean>,
    target: String,
    onProgress: (Float) -> Unit,
) {
    BackUp.exportHtmlZip(
        list = list,
        output = File(target).outputStream(),
        includeAttachments = true,
        onProgress = onProgress
    )
}

actual fun rememberExportTarget(target: String) {
    // 桌面文件对话框由系统记忆上次目录，无需处理。
}

private fun picturesDir(): File =
    File(System.getProperty("user.home"), "Pictures/IdeaMemo").apply { mkdirs() }

actual suspend fun saveImageBytesToGallery(bytes: ByteArray, fileName: String): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            File(picturesDir(), fileName).writeBytes(bytes)
            true
        }.getOrDefault(false)
    }

actual suspend fun saveImageFileToGallery(path: String): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            val source = File(path)
            if (!source.exists()) return@runCatching false
            val dest = File(
                picturesDir(),
                "IdeaMemo_${System.currentTimeMillis()}.${source.extension.ifBlank { "jpg" }}"
            )
            source.copyTo(dest, overwrite = true)
            true
        }.getOrDefault(false)
    }

actual fun shareImageBytes(bytes: ByteArray, fileName: String) {
    // 桌面无系统分享面板：复制图片到剪贴板，可直接粘贴到聊天/文档。
    val copied = runCatching {
        val image: BufferedImage = ImageIO.read(bytes.inputStream())
            ?: return@runCatching false
        val transferable = object : Transferable {
            override fun getTransferDataFlavors(): Array<DataFlavor> =
                arrayOf(DataFlavor.imageFlavor)

            override fun isDataFlavorSupported(flavor: DataFlavor): Boolean =
                flavor == DataFlavor.imageFlavor

            override fun getTransferData(flavor: DataFlavor): Any = image
        }
        Toolkit.getDefaultToolkit().systemClipboard.setContents(transferable, null)
        true
    }.getOrDefault(false)
    if (!copied) {
        // 剪贴板失败兜底：落盘到 Pictures 并打开所在目录
        runCatching {
            val file = File(picturesDir(), fileName)
            file.writeBytes(bytes)
            if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(file.parentFile)
        }
    }
    platformToast(Res.string.excute_success.str)
}

actual suspend fun decodeImageBitmap(path: String): ImageBitmap? =
    withContext(Dispatchers.IO) {
        runCatching {
            val bytes = File(path).readBytes()
            Image.makeFromEncoded(bytes).toComposeImageBitmap()
        }.getOrNull()
    }

actual fun requestBiometricAuth(
    onSuccess: () -> Unit,
    onCancelled: () -> Unit,
    onError: () -> Unit,
) {
    onError()
}

actual fun canUseBiometric(): Boolean = false

actual fun floatingBallCanDrawOverlays(): Boolean = false
actual fun startFloatingBall() {}
actual fun stopFloatingBall() {}
actual fun requestFloatingBallPermission() {}

actual fun setAppLanguage(languageTag: String) {
    // CMP Resources 按系统 Locale 加载；设置默认 Locale 后重启生效。
    Locale.setDefault(Locale.forLanguageTag(languageTag))
}

actual fun appLanguageTag(): String = Locale.getDefault().toLanguageTag()

actual fun applyPlatformThemeMode(modeName: String) {
    // 桌面主题完全由 shared AppTheme 驱动，无平台夜模式需同步。
}

actual fun isSystemDarkNow(): Boolean = false

/**
 * 桌面音频播放：javax.sound Clip 支持 wav/aiff/au 等；
 * 手机录制的 m4a(AAC) 与 mp3 等格式 Clip 无法解码时，
 * 回退用系统默认播放器打开文件（保证能听，不假装内嵌播放）。
 */
actual object AudioPlayback {
    private var _playingPath by mutableStateOf<String?>(null)
    actual val playingPath: String? get() = _playingPath

    private var _positionMs by mutableLongStateOf(0L)
    actual val positionMs: Long get() = _positionMs

    private var clip: Clip? = null
    @Volatile
    private var tickerRunning = false

    actual fun toggle(path: String) {
        if (playingPath == path) stop() else play(path)
    }

    actual fun play(path: String) {
        stop()
        val file = File(path)
        if (path.isBlank() || !file.exists()) return
        try {
            val stream = AudioSystem.getAudioInputStream(file)
            val newClip = AudioSystem.getClip()
            newClip.open(stream)
            newClip.addLineListener { event ->
                if (event.type == LineEvent.Type.STOP && playingPath == path) {
                    // 自然播放结束（非手动 stop 时 position 接近时长）
                    if (newClip.microsecondPosition >= newClip.microsecondLength - 50_000) {
                        stop()
                    }
                }
            }
            clip = newClip
            _playingPath = path
            _positionMs = 0L
            newClip.start()
            tickerRunning = true
            thread(isDaemon = true, name = "ideamemo-audio-ticker") {
                while (tickerRunning && clip === newClip) {
                    _positionMs = newClip.microsecondPosition / 1000
                    Thread.sleep(200L)
                }
            }
        } catch (e: Exception) {
            // 格式不支持（如 m4a）：系统播放器兜底
            clip = null
            _playingPath = null
            _positionMs = 0L
            runCatching {
                if (Desktop.isDesktopSupported() &&
                    Desktop.getDesktop().isSupported(Desktop.Action.OPEN)
                ) {
                    Desktop.getDesktop().open(file)
                }
            }
        }
    }

    actual fun stop() {
        tickerRunning = false
        try {
            clip?.stop()
        } catch (_: Exception) {
        }
        try {
            clip?.close()
        } catch (_: Exception) {
        }
        clip = null
        _playingPath = null
        _positionMs = 0L
    }

    actual fun stopIf(path: String) {
        if (playingPath == path) stop()
    }
}

actual fun getAudioDurationMs(path: String): Long {
    if (path.isBlank()) return 0L
    return try {
        val file = File(path)
        if (!file.exists()) return 0L
        AudioSystem.getAudioInputStream(file).use { stream ->
            val format = stream.format
            val frames = stream.frameLength
            if (frames > 0 && format.frameRate > 0) {
                (frames / format.frameRate * 1000).toLong()
            } else {
                0L
            }
        }
    } catch (_: Exception) {
        0L
    }
}

actual fun appDataDirs(): List<String> = listOf(desktopDataDir().absolutePath)

@Composable
actual fun rememberOverlayPermissionRequester(onResult: (Boolean) -> Unit): () -> Unit {
    return remember { { onResult(false) } }
}

actual fun encodeImageBitmapToPng(bitmap: ImageBitmap): ByteArray? = try {
    ByteArrayOutputStream().use { out ->
        ImageIO.write(bitmap.toAwtImage(), "png", out)
        out.toByteArray()
    }
} catch (_: Exception) {
    null
}
