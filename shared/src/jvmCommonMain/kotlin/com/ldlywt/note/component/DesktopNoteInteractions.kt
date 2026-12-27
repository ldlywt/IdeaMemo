package com.ldlywt.note.component

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect

/**
 * 桌面三栏交互状态（深度优化阶段 2）。
 *
 * 由 DesktopShell（jvmMain）创建并通过 [LocalDesktopNoteInteractions] 注入整棵
 * 三栏树；共享页面/组件（AllNotePage、DrawerTagSection、WorkBuddyTopBar 等）
 * 读到非 null 才启用桌面交互（悬停操作、右键菜单、Ctrl/Shift 多选、拖拽打标、
 * 中栏标签过滤、隐藏抽屉图标）。Android 与桌面二级页为 null，行为与改版前一致。
 *
 * 状态归属：
 * - [selectedNoteId] 由 Shell 同步（右栏当前编辑笔记），中栏据此高亮；
 * - [filterTag] 左栏标签云点击写入（标签名，或 NO_TAG_KEY / COLLECTED_KEY），
 *   中栏 AllNotePage 据此在栏内过滤，不再跳全屏 TagDetail；
 * - [multiSelectedIds] Ctrl/Shift 多选集合，批量条由 Shell 渲染；
 * - 拖拽打标：卡片拖动时 [dragNoteIds]/[dragPosition]（根坐标）更新，
 *   左栏标签胶囊通过 [registerTagBounds] 登记根坐标范围，[hoverTag] 为当前
 *   悬停命中的标签，松手时回调 [onDropOnTag]。
 */
class DesktopNoteInteractions {

    /** 右栏当前打开的笔记 id（Shell 同步），中栏选中高亮用。 */
    var selectedNoteId by mutableStateOf<Long?>(null)

    /** 中栏标签过滤：null 不过滤；否则为标签名 / NO_TAG_KEY / COLLECTED_KEY。 */
    var filterTag by mutableStateOf<String?>(null)

    /**
     * 中栏当前展示的笔记 id（已应用标签过滤的顺序，v2 中栏同步）；
     * ↑/↓ 快捷键按此顺序切换，空表示中栏不在笔记分区、回退全量列表。
     */
    var visibleNoteIds by mutableStateOf<List<Long>>(emptyList())

    /** Ctrl/Shift 多选集合（批量删除/加标签/收藏）。 */
    var multiSelectedIds by mutableStateOf<Set<Long>>(emptySet())
        private set

    /** Shift 区间选择的锚点（最近一次普通/Ctrl 点击的卡片）。 */
    private var anchorId: Long? = null

    /** 正在拖拽的笔记 id（单卡或多选集合），空表示未拖拽。 */
    var dragNoteIds by mutableStateOf<List<Long>>(emptyList())
        private set

    /** 拖拽指针的根坐标，Shell 据此绘制拖拽浮标。 */
    var dragPosition by mutableStateOf(Offset.Zero)
        private set

    /** 拖拽悬停命中的左栏标签（标签名原样），左栏据此高亮胶囊。 */
    var hoverTag by mutableStateOf<String?>(null)
        private set

    /** 左栏标签胶囊在根坐标系中的范围，拖拽命中检测用。 */
    private val tagBounds = mutableMapOf<String, Rect>()

    /** 打开笔记进右栏（Shell 注入，含未保存确认守卫）。 */
    var onOpenNote: (Long) -> Unit = {}

    /** 拖拽松手落在标签上时回调（Shell 注入，负责落库打标）。 */
    var onDropOnTag: (noteIds: List<Long>, tag: String) -> Unit = { _, _ -> }

    val isDragging: Boolean get() = dragNoteIds.isNotEmpty()

    /**
     * 卡片点击的桌面语义（AllNotePage 在指针层拦截修饰键点击后调用，
     * 普通点击仍走卡片原 onNoteClick -> [onOpenNote]，但需先清多选，
     * 因此普通点击也统一经这里分发）：
     * - Ctrl/Cmd+点击：切换该卡在多选集合中的选中态，不打开编辑；
     * - Shift+点击：以锚点到该卡的区间（按 [orderedIds] 当前展示顺序）
     *   替换多选集合，不打开编辑；
     * - 普通点击：清空多选，打开该笔记。
     */
    fun handleCardClick(
        noteId: Long,
        ctrlPressed: Boolean,
        shiftPressed: Boolean,
        orderedIds: List<Long>,
    ) {
        val anchor = anchorId
        when {
            shiftPressed && anchor != null -> {
                val from = orderedIds.indexOf(anchor)
                val to = orderedIds.indexOf(noteId)
                if (from >= 0 && to >= 0) {
                    val range = orderedIds.subList(minOf(from, to), maxOf(from, to) + 1)
                    multiSelectedIds = range.toSet()
                } else {
                    multiSelectedIds = setOf(noteId)
                    anchorId = noteId
                }
            }
            ctrlPressed -> {
                multiSelectedIds = if (noteId in multiSelectedIds) {
                    multiSelectedIds - noteId
                } else {
                    multiSelectedIds + noteId
                }
                anchorId = noteId
            }
            else -> {
                multiSelectedIds = emptySet()
                anchorId = noteId
                onOpenNote(noteId)
            }
        }
    }

    fun clearMultiSelection() {
        multiSelectedIds = emptySet()
        anchorId = null
    }

    /** 批量操作完成后移除已处理 id（删除/打标后保持其余选中）。 */
    fun removeFromMultiSelection(ids: Collection<Long>) {
        if (ids.isNotEmpty()) multiSelectedIds = multiSelectedIds - ids.toSet()
    }

    fun registerTagBounds(tag: String, bounds: Rect) {
        tagBounds[tag] = bounds
    }

    fun unregisterTagBounds(tag: String) {
        tagBounds.remove(tag)
        if (hoverTag == tag) hoverTag = null
    }

    fun startDrag(noteIds: List<Long>, position: Offset) {
        dragNoteIds = noteIds
        dragPosition = position
        hoverTag = tagAt(position)
    }

    fun updateDrag(position: Offset) {
        if (!isDragging) return
        dragPosition = position
        hoverTag = tagAt(position)
    }

    /** 松手：命中标签则回调打标；无论命中与否都清拖拽态。 */
    fun endDrag() {
        val ids = dragNoteIds
        val tag = hoverTag
        dragNoteIds = emptyList()
        hoverTag = null
        if (ids.isNotEmpty() && tag != null) onDropOnTag(ids, tag)
    }

    fun cancelDrag() {
        dragNoteIds = emptyList()
        hoverTag = null
    }

    private fun tagAt(position: Offset): String? =
        tagBounds.entries.firstOrNull { it.value.contains(position) }?.key
}

val LocalDesktopNoteInteractions = compositionLocalOf<DesktopNoteInteractions?> { null }
