package com.ldlywt.note.ui.page.floating

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.ldlywt.note.App
import com.ldlywt.note.R
import com.ldlywt.note.bean.Note
import com.ldlywt.note.db.repo.TagNoteRepo
import com.ldlywt.note.ui.theme.LocalDensityTokens
import com.ldlywt.note.ui.theme.LocalUiDensity
import com.ldlywt.note.ui.theme.UiDensity
import com.ldlywt.note.ui.theme.densityTokensFor
import com.ldlywt.note.utils.SettingsPreferences
import com.ldlywt.note.utils.SharedPreferencesUtils
import com.ldlywt.note.utils.str
import com.ldlywt.note.utils.toast
import com.ldlywt.note.utils.withDefaultTag
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 悬浮球唤出的快速记录卡片。
 *
 * 窗口使用透明主题，因此看起来像浮在其他应用之上；保存后立即关闭，
 * 不打断原来的应用。写入使用应用级作用域，避免 Activity 销毁导致任务被取消。
 */
@AndroidEntryPoint
class QuickMemoActivity : AppCompatActivity() {

    @Inject
    lateinit var tagNoteRepo: TagNoteRepo

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.setDimAmount(0.4f)

        setContent {
            // 独立 Activity 不在主 App 的 CompositionLocal 树内，单独注入界面密度
            val uiDensity by SettingsPreferences.uiDensity.collectAsState(UiDensity.COMPACT)
            CompositionLocalProvider(
                LocalUiDensity provides uiDensity,
                LocalDensityTokens provides densityTokensFor(uiDensity),
            ) {
            QuickMemoTheme {
                QuickMemoScreen(
                    onDismiss = { finish() },
                    onSave = { content ->
                        val app = applicationContext as App
                        app.applicationScope.launch(Dispatchers.IO) {
                            val defaultTag = SharedPreferencesUtils.defaultTag.first()
                            tagNoteRepo.insertOrUpdate(Note(content = content.withDefaultTag(defaultTag)))
                        }
                        toast(R.string.quick_memo_saved.str)
                        finish()
                    }
                )
            }
            }
        }
    }
}
