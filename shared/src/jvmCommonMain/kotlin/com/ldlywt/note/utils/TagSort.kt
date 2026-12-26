package com.ldlywt.note.utils

import com.ldlywt.note.bean.Tag
import java.text.Collator
import java.util.Locale

/** 中文拼音比较器。Locale.CHINA 的 Collator 默认按拼音排序。 */
private val pinyinCollator: Collator = Collator.getInstance(Locale.CHINA).apply {
    strength = Collator.SECONDARY
}

/**
 * 按用户偏好对标签列表排序。
 *
 * [TagSortMode.RECENT] 直接返回原列表（调用方传入的已是最近使用顺序）；
 * [TagSortMode.PINYIN] 使用中文拼音排序，去除开头的 # 后比较，保证大小写与符号不影响顺序。
 */
fun List<Tag>.sortedByPreference(mode: TagSortMode): List<Tag> {
    return when (mode) {
        TagSortMode.RECENT -> this
        TagSortMode.PINYIN -> sortedWith { a, b ->
            pinyinCollator.compare(
                a.tag.removePrefix("#"),
                b.tag.removePrefix("#")
            )
        }
    }
}
