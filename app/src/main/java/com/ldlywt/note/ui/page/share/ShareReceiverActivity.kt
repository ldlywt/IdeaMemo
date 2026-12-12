package com.ldlywt.note.ui.page.share

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.ldlywt.note.ui.page.main.MainActivity

/**
 * 系统分享 / 文本处理的接收入口。
 *
 * 只负责取出文本并交给 [ShareDraftHolder]，随后打开 [MainActivity]。
 * 真正的新建与保存仍由首页输入框完成，避免用户未确认就产生笔记。
 */
class ShareReceiverActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sharedText = extractSharedText(intent)
        sharedText?.let(ShareDraftHolder::set)

        startActivity(
            Intent(this, MainActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        )
        finish()
    }

    companion object {

        /** 兼容 ACTION_SEND 与「处理文本」两条入口。 */
        fun extractSharedText(intent: Intent?): String? {
            val raw = when (intent?.action) {
                Intent.ACTION_SEND -> intent?.getCharSequenceExtra(Intent.EXTRA_TEXT)
                Intent.ACTION_PROCESS_TEXT ->
                    intent?.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)
                else -> null
            }
            return raw?.toString()?.trim()?.takeIf { it.isNotEmpty() }
        }
    }
}
