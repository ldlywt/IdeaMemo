package com.ldlywt.note.ui.theme

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * 飞书文档字号体系（详情 / 编辑共用，px 按 1:1 映射为 sp）。
 *
 * 正文 15，标题阶梯 26 / 22 / 20 / 18 / 17 / 15（飞书富文本标题 1–6 级
 * 为 26/22/20/18/17/14，6 级在正文 15 下取 15 加粗，避免比正文还小）。
 * 行高：正文约 1.73 倍，标题约 1.4 倍；字间距正文为 0，
 * 标题收紧 -0.02em；标题字重用 SemiBold（飞书标题为 500–600，不用 700）。
 * 段距靠正文行高与空行形成，标题不带下划线分隔（飞书标题无 break 线）。
 */
object DocumentTypography {
    val titleSize: TextUnit = 26.sp
    val titleLineHeight: TextUnit = 36.sp
    val bodySize: TextUnit = 15.sp
    val bodyLineHeight: TextUnit = 26.sp
    val captionSize: TextUnit = 12.sp
    val captionLineHeight: TextUnit = 18.sp
    val headingWeight: FontWeight = FontWeight.SemiBold
    val headingLetterSpacing: TextUnit = (-0.02).em
    val bodyLetterSpacing: TextUnit = 0.em

    /** Markdown 标题 1–6 级字号。 */
    fun headingSize(level: Int): TextUnit = when (level) {
        1 -> 26.sp
        2 -> 22.sp
        3 -> 20.sp
        4 -> 18.sp
        5 -> 17.sp
        else -> 15.sp
    }

    /** Markdown 标题 1–6 级行高（约 1.4 倍）。 */
    fun headingLineHeight(level: Int): TextUnit = when (level) {
        1 -> 36.sp
        2 -> 31.sp
        3 -> 28.sp
        4 -> 25.sp
        5 -> 24.sp
        else -> 21.sp
    }

    /** Markwon 标题乘数（相对正文 15sp），与 [headingSize] 同源。 */
    val headingMultipliers: FloatArray = floatArrayOf(
        26f / 15f, 22f / 15f, 20f / 15f, 18f / 15f, 17f / 15f, 1f,
    )
}
