package com.ldlywt.note.platform

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import androidx.core.os.LocaleListCompat
import androidx.fragment.app.FragmentActivity
import com.ldlywt.note.bean.NoteShowBean
import com.ldlywt.note.biometric.AppBioMetricManager
import com.ldlywt.note.biometric.BiometricAuthListener
import com.ldlywt.note.shared.resources.*
import com.ldlywt.note.utils.BackUp
import com.ldlywt.note.utils.ExportUriMemory
import com.ldlywt.note.utils.exportHtmlZip
import com.ldlywt.note.utils.exportMarkDownFile
import com.ldlywt.note.utils.exportTXTFile
import com.ldlywt.note.utils.str
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.lang.ref.WeakReference
import java.util.Locale

/**
 * Android 平台钩子：悬浮球服务类在 :app（Manifest 声明），shared 不能反向引用，
 * 由 App.onCreate 注册启停回调；当前 Activity 由 MainActivity 注册，
 * 供生物识别/退出等需要 Activity 的 actual 使用。
 */
object AndroidPlatformHooks {
    var currentActivity: WeakReference<Activity>? = null
    var floatingBallStarter: (() -> Unit)? = null
    var floatingBallStopper: (() -> Unit)? = null

    fun registerActivity(activity: Activity) {
        currentActivity = WeakReference(activity)
    }
}

private val appContext: Context get() = AndroidPlatform.applicationContext

actual val isDesktop: Boolean = false
actual val supportsRecording: Boolean = true
actual val supportsBiometric: Boolean = true
actual val supportsFloatingBall: Boolean = true
actual val supportsCamera: Boolean = true

actual fun platformToast(message: String) {
    Handler(Looper.getMainLooper()).post {
        Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show()
    }
}

actual fun openExternalUrl(url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
    }
}

actual fun shareText(text: String, title: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    appContext.startActivity(
        Intent.createChooser(intent, title.ifBlank { Res.string.app_name.str })
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}

actual fun copyTextToClipboard(text: String) {
    val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(null, text))
}

actual fun openMailFeedback() {
    val uri = Uri.parse("mailto:ldlywt@gmail.com")
    val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
        putExtra(Intent.EXTRA_SUBJECT, "IdeaMemo Feedback")
        putExtra(Intent.EXTRA_TEXT, "")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        appContext.startActivity(
            Intent.createChooser(intent, Res.string.select_mail_tips.str)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }.onFailure { platformToast(Res.string.no_mail_app_tips.str) }
}

actual fun openAppStore() {
    val packageName = appContext.packageName
    try {
        val intent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=$packageName")
        ).apply {
            setPackage("com.android.vending")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(intent)
    } catch (e: Exception) {
        openExternalUrl("https://play.google.com/store/apps/details?id=$packageName")
    }
}

actual fun openAlipayDonate() {
    val url = "intent://platformapi/startapp?saId=10000007" +
        "&clientVersion=3.7.0.0718&qrcode=https%3A%2F%2Fqr.alipay.com%2Fa6x01470fhxkoehbej8yj77%3F_s" +
        "%3Dweb-other&_t=1472443966571#Intent;scheme=alipayqr;package=com.eg.android.AlipayGphone;end"
    try {
        val intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
    } catch (e: Exception) {
        platformToast(Res.string.failed.str)
    }
}

actual fun appVersionName(): String = runCatching {
    appContext.packageManager.getPackageInfo(appContext.packageName, 0).versionName.orEmpty()
}.getOrDefault("")

actual fun exitApp() {
    AndroidPlatformHooks.currentActivity?.get()?.finish()
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}

/** 把 SAF Uri 复制到缓存目录，返回本地路径（上层附件/导入逻辑只认路径）。 */
private fun copyUriToCache(uri: Uri): PickedFile? = runCatching {
    val name = queryDisplayName(uri) ?: uri.lastPathSegment?.substringAfterLast('/') ?: "file"
    val dir = File(appContext.cacheDir, "picked_files").apply { mkdirs() }
    val dest = File(dir, "${System.currentTimeMillis()}_$name")
    appContext.contentResolver.openInputStream(uri)?.use { input ->
        dest.outputStream().use { output -> input.copyTo(output) }
    } ?: return null
    PickedFile(name = name, path = dest.absolutePath)
}.getOrNull()

private fun queryDisplayName(uri: Uri): String? = runCatching {
    appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index >= 0) cursor.getString(index) else null
        } else null
    }
}.getOrNull()

@Composable
actual fun rememberDirectoryPicker(onPicked: (String) -> Unit): () -> Unit {
    val currentOnPicked by rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            // 本地自动备份需要长期读写授权，与原 ChoseFolderContract 行为对齐补上
            runCatching {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            currentOnPicked(uri.toString())
        }
    }
    return remember(launcher) { { launcher.launch(null) } }
}

@Composable
actual fun rememberSaveFilePicker(
    suggestedName: String,
    mimeType: String,
    onPicked: (String) -> Unit,
): () -> Unit {
    val currentOnPicked by rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(mimeType)
    ) { uri ->
        if (uri != null) currentOnPicked(uri.toString())
    }
    return remember(launcher, suggestedName) { { launcher.launch(suggestedName) } }
}

@Composable
actual fun rememberOpenFilesPicker(
    mimeTypes: Array<String>,
    multiple: Boolean,
    onPicked: (List<PickedFile>) -> Unit,
): () -> Unit {
    val currentOnPicked by rememberUpdatedState(onPicked)
    val multiLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        val files = uris.mapNotNull { copyUriToCache(it) }
        if (files.isNotEmpty()) currentOnPicked(files)
    }
    val singleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        val file = uri?.let { copyUriToCache(it) }
        if (file != null) currentOnPicked(listOf(file))
    }
    return remember(multiLauncher, singleLauncher, multiple, mimeTypes) {
        {
            if (multiple) multiLauncher.launch(mimeTypes) else singleLauncher.launch(mimeTypes)
        }
    }
}

@Composable
actual fun rememberImagePicker(
    maxItems: Int,
    onPicked: (List<PickedFile>) -> Unit,
): () -> Unit {
    val currentOnPicked by rememberUpdatedState(onPicked)
    val multiLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems.coerceAtLeast(2))
    ) { uris ->
        val files = uris.mapNotNull { copyUriToCache(it) }
        if (files.isNotEmpty()) currentOnPicked(files)
    }
    val singleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val file = uri?.let { copyUriToCache(it) }
        if (file != null) currentOnPicked(listOf(file))
    }
    return remember(multiLauncher, singleLauncher, maxItems) {
        {
            val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            if (maxItems > 1) multiLauncher.launch(request) else singleLauncher.launch(request)
        }
    }
}

@Composable
actual fun rememberCameraCapture(
    onCaptured: (PickedFile) -> Unit,
    onError: (String) -> Unit,
): () -> Unit {
    val currentOnCaptured by rememberUpdatedState(onCaptured)
    val currentOnError by rememberUpdatedState(onError)
    var pendingFile by remember { mutableStateOf<File?>(null) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingFile
        if (success && file != null && file.exists()) {
            currentOnCaptured(PickedFile(name = file.name, path = file.absolutePath))
        }
    }
    return remember(launcher) {
        {
            try {
                val folder = File(appContext.cacheDir, "capture_picture").apply { mkdirs() }
                val file = File.createTempFile("capture_picture_", ".jpg", folder)
                pendingFile = file
                val uri = FileProvider.getUriForFile(
                    appContext,
                    appContext.packageName + ".provider",
                    file
                )
                launcher.launch(uri)
            } catch (e: Exception) {
                currentOnError(e.localizedMessage ?: "Unable to take picture.")
            }
        }
    }
}

actual suspend fun exportTxtToTarget(
    list: List<NoteShowBean>,
    target: String,
    onProgress: (Float) -> Unit,
) {
    BackUp.exportTXTFile(list = list, uri = Uri.parse(target), onProgress = onProgress)
}

actual suspend fun exportMarkdownToTarget(
    list: List<NoteShowBean>,
    target: String,
    onProgress: (Float) -> Unit,
) {
    withContext(Dispatchers.IO) {
        BackUp.exportMarkDownFile(list = list, uri = Uri.parse(target), onProgress = onProgress)
    }
}

actual suspend fun exportHtmlZipToTarget(
    list: List<NoteShowBean>,
    target: String,
    onProgress: (Float) -> Unit,
) {
    BackUp.exportHtmlZip(
        list = list,
        uri = Uri.parse(target),
        includeAttachments = true,
        onProgress = onProgress
    )
}

actual fun rememberExportTarget(target: String) {
    ExportUriMemory.remember(appContext, Uri.parse(target))
}

actual suspend fun saveImageBytesToGallery(bytes: ByteArray, fileName: String): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            val resolver = appContext.contentResolver
            val mime = if (fileName.endsWith(".jpg", true) || fileName.endsWith(".jpeg", true)) {
                "image/jpeg"
            } else {
                "image/png"
            }
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/IdeaMemo"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching false
            var success = false
            resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
                success = true
            }
            if (success && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } else if (!success) {
                resolver.delete(uri, null, null)
            }
            success
        }.getOrDefault(false)
    }

actual suspend fun saveImageFileToGallery(path: String): Boolean {
    val file = File(path)
    if (file.exists()) {
        return saveImageBytesToGallery(
            withContext(Dispatchers.IO) { file.readBytes() },
            "IdeaMemo_${System.currentTimeMillis()}.${file.extension.ifBlank { "jpg" }}"
        )
    }
    // content:// 等非本地路径：读流后按 jpg 保存（与原 PictureDisplayPage 行为一致）
    val bytes = withContext(Dispatchers.IO) {
        runCatching {
            appContext.contentResolver.openInputStream(Uri.parse(path))?.use { it.readBytes() }
        }.getOrNull()
    } ?: return false
    return saveImageBytesToGallery(bytes, "IdeaMemo_${System.currentTimeMillis()}.jpg")
}

actual fun shareImageBytes(bytes: ByteArray, fileName: String) {
    runCatching {
        val folder = File(appContext.cacheDir, "shared_images").apply { mkdirs() }
        val file = File(folder, fileName)
        file.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(
            appContext,
            appContext.packageName + ".provider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(
            Intent.createChooser(intent, Res.string.share.str)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

actual suspend fun decodeImageBitmap(path: String): ImageBitmap? =
    withContext(Dispatchers.IO) {
        runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()
    }

actual fun requestBiometricAuth(
    onSuccess: () -> Unit,
    onCancelled: () -> Unit,
    onError: () -> Unit,
) {
    val activity = AndroidPlatformHooks.currentActivity?.get() as? FragmentActivity
    if (activity == null) {
        onError()
        return
    }
    AppBioMetricManager(appContext).initBiometricPrompt(
        activity = activity,
        listener = object : BiometricAuthListener {
            override fun onBiometricAuthSuccess() = onSuccess()
            override fun onUserCancelled() = onCancelled()
            override fun onErrorOccurred() = onError()
        }
    )
}

actual fun canUseBiometric(): Boolean =
    runCatching { AppBioMetricManager(appContext).canAuthenticate() }.getOrDefault(false)

actual fun floatingBallCanDrawOverlays(): Boolean = Settings.canDrawOverlays(appContext)

actual fun startFloatingBall() {
    AndroidPlatformHooks.floatingBallStarter?.invoke()
}

actual fun stopFloatingBall() {
    AndroidPlatformHooks.floatingBallStopper?.invoke()
}

actual fun requestFloatingBallPermission() {
    runCatching {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${appContext.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
    }
}

actual fun setAppLanguage(languageTag: String) {
    val locale = Locale.forLanguageTag(languageTag)
    Locale.setDefault(locale)
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.create(locale))
}

actual fun appLanguageTag(): String =
    AppCompatDelegate.getApplicationLocales()[0]?.toLanguageTag()
        ?: Locale.getDefault().toLanguageTag()

actual fun applyPlatformThemeMode(modeName: String) {
    AppCompatDelegate.setDefaultNightMode(
        when (modeName) {
            "DARK" -> AppCompatDelegate.MODE_NIGHT_YES
            "LIGHT" -> AppCompatDelegate.MODE_NIGHT_NO
            else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        }
    )
}

actual fun isSystemDarkNow(): Boolean {
    val uiMode = appContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    return uiMode == Configuration.UI_MODE_NIGHT_YES
}

actual object AudioPlayback {
    private var _playingPath by mutableStateOf<String?>(null)
    actual val playingPath: String? get() = _playingPath

    private var _positionMs by mutableLongStateOf(0L)
    actual val positionMs: Long get() = _positionMs

    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())

    private val ticker = object : Runnable {
        override fun run() {
            val current = player ?: return
            _positionMs = try {
                current.currentPosition.toLong()
            } catch (_: Exception) {
                0L
            }
            handler.postDelayed(this, 200L)
        }
    }

    actual fun toggle(path: String) {
        if (playingPath == path) stop() else play(path)
    }

    actual fun play(path: String) {
        stop()
        if (path.isBlank() || !File(path).exists()) return
        try {
            val mediaPlayer = MediaPlayer()
            mediaPlayer.setDataSource(path)
            mediaPlayer.prepare()
            mediaPlayer.setOnCompletionListener { stop() }
            mediaPlayer.setOnErrorListener { _, _, _ ->
                stop()
                true
            }
            mediaPlayer.start()
            player = mediaPlayer
            _playingPath = path
            _positionMs = 0L
            handler.post(ticker)
        } catch (e: Exception) {
            e.printStackTrace()
            stop()
        }
    }

    actual fun stop() {
        handler.removeCallbacks(ticker)
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
        _playingPath = null
        _positionMs = 0L
    }

    actual fun stopIf(path: String) {
        if (playingPath == path) stop()
    }
}

actual fun getAudioDurationMs(path: String): Long {
    if (path.isBlank()) return 0L
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(path)
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull() ?: 0L
    } catch (_: Exception) {
        0L
    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }
}

actual fun appDataDirs(): List<String> = listOfNotNull(
    appContext.filesDir,
    appContext.getDatabasePath("ssndb").parentFile,
    appContext.getExternalFilesDir(null)
).map { it.absolutePath }

@Composable
actual fun rememberOverlayPermissionRequester(onResult: (Boolean) -> Unit): () -> Unit {
    val currentOnResult by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        currentOnResult(Settings.canDrawOverlays(appContext))
    }
    return remember(launcher) {
        {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${appContext.packageName}")
            )
            launcher.launch(intent)
        }
    }
}

actual fun encodeImageBitmapToPng(bitmap: ImageBitmap): ByteArray? = try {
    ByteArrayOutputStream().use { out ->
        if (bitmap.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, out)) {
            out.toByteArray()
        } else {
            null
        }
    }
} catch (_: Exception) {
    null
}
