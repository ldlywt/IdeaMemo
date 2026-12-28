package com.ldlywt.note.ui.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ldlywt.note.R

/**
 * 界面密度：独立于「正文字号」的间距/尺寸档位（设置 → 外观 → 界面密度）。
 *
 * - STANDARD：紧凑化改版前的原尺寸，逐项与历史写死值一致，切回即完全还原。
 * - COMPACT（默认）：图标块、行高、卡片内边距、tab 栏、气泡等逐项收一档；
 *   点按热区不缩——行高下限 44dp，tab/圆形按钮视觉变小但热区保持 44dp。
 *
 * 密度只动间距与容器尺寸，不动正文字号；字号仍由 fontScale 独立控制，
 * 两者叠加时行高由内容撑开（heightIn 只是下限），不会裁字。
 */
enum class UiDensity(@StringRes val labelRes: Int) {
    STANDARD(R.string.ui_density_standard),
    COMPACT(R.string.ui_density_compact),
}

/**
 * 一套密度档位的全部尺寸 token。页面只读 [LocalDensityTokens]，禁止再写死
 * 与密度相关的 dp；新增页面/组件时优先复用已有 token，缺了再往这里加字段
 * （STANDARD 填改版前原值、COMPACT 收一档），保证两档始终成对。
 */
data class DensityTokens(
    // ---- 通用行（设置 / 抽屉导航 / 列表行） ----
    /** 行首图标块边长（设计稿 48→32，实际原值 40→32）。 */
    val iconBox: Dp,
    /** 图标块圆角。 */
    val iconBoxCorner: Dp,
    /** 图标块内字形边长。 */
    val iconGlyph: Dp,
    /** 行高下限：紧凑档 44dp 即点按热区下限，双行文字时由内容撑高。 */
    val rowMinHeight: Dp,
    val rowPaddingH: Dp,
    val rowPaddingV: Dp,
    /** 图标块与文字的间距。 */
    val rowIconGap: Dp,
    /** 组内分隔线左缩进（= rowPaddingH + iconBox + rowIconGap，与文字对齐）。 */
    val rowDividerIndent: Dp,
    /** 点按热区下限，两档均为 44dp 不缩（视觉可小于此值，热区外框补足）。 */
    val touchTargetMin: Dp,

    // ---- 分组卡 / 页面 ----
    /** 分组白卡圆角。 */
    val groupCardCorner: Dp,
    /** 分组白卡上下内边距。 */
    val groupCardPaddingV: Dp,
    /** 页面左右边距（分组卡 / 横幅卡距屏边）。 */
    val pagePaddingH: Dp,
    /** 分组标题左右边距。 */
    val sectionHeaderPaddingH: Dp,
    /** 页面纵向分组间距（设置页 LazyColumn）。 */
    val sectionGap: Dp,

    // ---- 笔记卡片（首页列表） ----
    val noteCardCorner: Dp,
    /** 卡片距屏边 / 卡片间纵向半间距（相邻两卡实际间隔 = 2×此值）。 */
    val noteCardOuterH: Dp,
    val noteCardOuterV: Dp,
    /** 卡片内边距（设计稿 18→10，实际原值 16/14→12/10）。 */
    val noteCardPaddingH: Dp,
    val noteCardPaddingV: Dp,
    /** 卡内区块间距（标题-正文、正文-图片、图片-底部行等统一收一档）。 */
    val noteCardBlockGap: Dp,
    val noteCardFooterGap: Dp,
    /** 卡内小间距（标题-正文、展开按钮）。 */
    val noteCardSmallGap: Dp,

    // ---- 聊天气泡（聊天首页） ----
    val bubblePaddingH: Dp,
    val bubblePaddingV: Dp,
    val bubbleCorner: Dp,
    /** 气泡右侧头像边长 / 字形 / 与气泡间距。 */
    val bubbleAvatar: Dp,
    val bubbleAvatarGlyph: Dp,
    val bubbleAvatarGap: Dp,
    /** 气泡流列表内边距与条目间距。 */
    val chatListPaddingH: Dp,
    val chatListPaddingV: Dp,
    val chatListGap: Dp,
    /** 时间分隔条与气泡的间距。 */
    val chatTimeGap: Dp,

    // ---- 顶栏 tab（聊天 / 列表 / AI 三段胶囊） ----
    /** 顶栏上下内边距。 */
    val topBarPaddingV: Dp,
    /** 胶囊容器内边距；胶囊视觉高 = 2×此值 + 分段高（紧凑档约 38dp）。 */
    val tabContainerPadding: Dp,
    /** 单个分段的上下内边距（视觉高；点按热区另由 44dp 外框保证）。 */
    val tabSegmentPaddingV: Dp,
    val tabSegmentWidth: Dp,
    /** 顶栏圆形按钮视觉直径（热区保持 44dp）。 */
    val topCircleButton: Dp,
    /** 三段胶囊视觉高（设计稿 48→38）/ 分段点按热区高（≥44dp 不缩）。 */
    val tabPillHeight: Dp,
    val tabTouchHeight: Dp,

    // ---- 抽屉 ----
    val drawerPadding: Dp,
    val drawerGap: Dp,
    /** 头部卡内边距 / Logo 块 / Logo 字形。 */
    val drawerHeaderPadding: Dp,
    val logoBox: Dp,
    val logoGlyph: Dp,
    /** 头部统计小块上下内边距。 */
    val drawerStatPaddingV: Dp,
    /** 导航行上下内边距（行高下限仍为 rowMinHeight）。 */
    val drawerNavPaddingV: Dp,
    /** 分组标题上下内边距。 */
    val drawerGroupTitleTop: Dp,
    val drawerGroupTitleBottom: Dp,
    /** 标签胶囊内边距与间距。 */
    val drawerChipPaddingH: Dp,
    val drawerChipPaddingV: Dp,
    val drawerChipGap: Dp,

    // ---- 工具栏 / 横幅 / 日历 / 相册（阶段2 接入） ----
    /** 通用工具栏上下内边距。 */
    val toolbarPaddingV: Dp,
    /** 横幅卡内边距。 */
    val bannerPaddingH: Dp,
    val bannerPaddingV: Dp,
    /** 日历格最小高下限（格子实际高由 aspectRatio 按列宽决定，紧凑档不低于
     *  44dp 热区下限，故两档同为 44dp，收紧靠卡片内边距与间距）。 */
    val calendarCellMinHeight: Dp,
    /** 相册默认列数（用户手动切换后以用户选择为准）。 */
    val galleryDefaultColumns: Int,
    /** 设置页强调色色点视觉直径（44dp 热区不缩）/ 风格主题迷你预览尺寸。 */
    val pickerDot: Dp,
    /** 区块间大间距（选择器标题与选项、抽屉头部与统计行）。 */
    val blockSpacer: Dp,
    /** 抽屉头部设置齿轮视觉直径（热区 44dp）。 */
    val drawerGear: Dp,
    val stylePreviewWidth: Dp,
    val stylePreviewHeight: Dp,

    // ---- 阶段2：通用间距阶梯（标准档 = 改版前常用写死值，逐项对齐） ----
    /** 间距阶梯：4/8/12/16/20/24/32 → 3/6/9/12/14/18/24。页面 padding/Spacer/spacedBy
     *  优先按原值映射到阶梯（原值不在阶梯上时用阶梯 ± 偏移，标准档仍等于原值）。 */
    val spaceXs: Dp,
    val spaceS: Dp,
    val spaceM: Dp,
    val spaceL: Dp,
    val spaceXl: Dp,
    val space2Xl: Dp,
    val space3Xl: Dp,

    // ---- 阶段2：弹窗 / 底部面板 / 菜单 ----
    val dialogPaddingH: Dp,
    val dialogPaddingV: Dp,
    val sheetPaddingH: Dp,
    val sheetPaddingV: Dp,
    /** 菜单 / 选项行高下限（紧凑档 44dp 即热区下限）。 */
    val menuItemMinHeight: Dp,
    /** 通用列表行高下限（标签行 / 回收站行等，原 56dp）。 */
    val listRowMinHeight: Dp,
    /** 通用工具栏 / 底部操作条高（原 56dp，紧凑 48dp 仍 ≥44 热区）。 */
    val toolbarHeight: Dp,

    // ---- 阶段2：空状态 / 小图标块 / 胶囊 ----
    val emptyIconBox: Dp,
    val emptyIconGlyph: Dp,
    /** 小一号图标块（原 36dp，紧凑 30dp；热区由外层行高保证）。 */
    val iconBoxSmall: Dp,
    /** 通用胶囊（标签 chip / 筛选 chip）内边距。 */
    val chipPaddingH: Dp,
    val chipPaddingV: Dp,
    /** 相册网格间距（原 6dp）。 */
    val galleryGap: Dp,
)

/** 标准档：与紧凑化改版前的写死值逐项一致。 */
val StandardDensityTokens = DensityTokens(
    iconBox = 40.dp,
    iconBoxCorner = 12.dp,
    iconGlyph = 20.dp,
    rowMinHeight = 68.dp,
    rowPaddingH = 14.dp,
    rowPaddingV = 12.dp,
    rowIconGap = 11.dp,
    rowDividerIndent = 65.dp,
    touchTargetMin = 44.dp,
    groupCardCorner = 20.dp,
    groupCardPaddingV = 6.dp,
    pagePaddingH = 16.dp,
    sectionHeaderPaddingH = 20.dp,
    sectionGap = 10.dp,
    noteCardCorner = 20.dp,
    noteCardOuterH = 16.dp,
    noteCardOuterV = 6.dp,
    noteCardPaddingH = 16.dp,
    noteCardPaddingV = 14.dp,
    noteCardBlockGap = 10.dp,
    noteCardFooterGap = 12.dp,
    noteCardSmallGap = 6.dp,
    bubblePaddingH = 12.dp,
    bubblePaddingV = 10.dp,
    bubbleCorner = 16.dp,
    bubbleAvatar = 38.dp,
    bubbleAvatarGlyph = 21.dp,
    bubbleAvatarGap = 8.dp,
    chatListPaddingH = 12.dp,
    chatListPaddingV = 12.dp,
    chatListGap = 14.dp,
    chatTimeGap = 10.dp,
    topBarPaddingV = 10.dp,
    tabContainerPadding = 4.dp,
    tabSegmentPaddingV = 9.dp,
    tabSegmentWidth = 46.dp,
    topCircleButton = 40.dp,
    tabPillHeight = 45.dp,
    tabTouchHeight = 45.dp,
    drawerPadding = 12.dp,
    drawerGap = 8.dp,
    drawerHeaderPadding = 14.dp,
    logoBox = 44.dp,
    logoGlyph = 24.dp,
    drawerStatPaddingV = 7.dp,
    drawerNavPaddingV = 6.dp,
    drawerGroupTitleTop = 8.dp,
    drawerGroupTitleBottom = 4.dp,
    drawerChipPaddingH = 11.dp,
    drawerChipPaddingV = 7.dp,
    drawerChipGap = 8.dp,
    toolbarPaddingV = 10.dp,
    bannerPaddingH = 20.dp,
    bannerPaddingV = 20.dp,
    calendarCellMinHeight = 44.dp,
    galleryDefaultColumns = 3,
    pickerDot = 28.dp,
    blockSpacer = 12.dp,
    drawerGear = 36.dp,
    stylePreviewWidth = 52.dp,
    stylePreviewHeight = 34.dp,
    spaceXs = 4.dp,
    spaceS = 8.dp,
    spaceM = 12.dp,
    spaceL = 16.dp,
    spaceXl = 20.dp,
    space2Xl = 24.dp,
    space3Xl = 32.dp,
    dialogPaddingH = 24.dp,
    dialogPaddingV = 20.dp,
    sheetPaddingH = 20.dp,
    sheetPaddingV = 16.dp,
    menuItemMinHeight = 48.dp,
    listRowMinHeight = 56.dp,
    toolbarHeight = 56.dp,
    emptyIconBox = 72.dp,
    emptyIconGlyph = 32.dp,
    iconBoxSmall = 36.dp,
    chipPaddingH = 12.dp,
    chipPaddingV = 6.dp,
    galleryGap = 6.dp,
)

/** 紧凑档（默认）：逐项收一档，点按热区下限 44dp 不缩。 */
val CompactDensityTokens = DensityTokens(
    iconBox = 32.dp,
    iconBoxCorner = 10.dp,
    iconGlyph = 18.dp,
    rowMinHeight = 44.dp,
    rowPaddingH = 12.dp,
    rowPaddingV = 6.dp,
    rowIconGap = 9.dp,
    rowDividerIndent = 53.dp,
    touchTargetMin = 44.dp,
    groupCardCorner = 16.dp,
    groupCardPaddingV = 4.dp,
    pagePaddingH = 12.dp,
    sectionHeaderPaddingH = 16.dp,
    sectionGap = 8.dp,
    noteCardCorner = 16.dp,
    noteCardOuterH = 12.dp,
    noteCardOuterV = 4.dp,
    noteCardPaddingH = 12.dp,
    noteCardPaddingV = 10.dp,
    noteCardBlockGap = 7.dp,
    noteCardFooterGap = 8.dp,
    noteCardSmallGap = 4.dp,
    bubblePaddingH = 10.dp,
    bubblePaddingV = 7.dp,
    bubbleCorner = 14.dp,
    bubbleAvatar = 32.dp,
    bubbleAvatarGlyph = 18.dp,
    bubbleAvatarGap = 6.dp,
    chatListPaddingH = 10.dp,
    chatListPaddingV = 8.dp,
    chatListGap = 9.dp,
    chatTimeGap = 6.dp,
    topBarPaddingV = 6.dp,
    tabContainerPadding = 3.dp,
    tabSegmentPaddingV = 6.dp,
    tabSegmentWidth = 44.dp,
    topCircleButton = 34.dp,
    tabPillHeight = 38.dp,
    tabTouchHeight = 44.dp,
    drawerPadding = 10.dp,
    drawerGap = 6.dp,
    drawerHeaderPadding = 10.dp,
    logoBox = 36.dp,
    logoGlyph = 20.dp,
    drawerStatPaddingV = 5.dp,
    drawerNavPaddingV = 5.dp,
    drawerGroupTitleTop = 6.dp,
    drawerGroupTitleBottom = 2.dp,
    drawerChipPaddingH = 9.dp,
    drawerChipPaddingV = 5.dp,
    drawerChipGap = 6.dp,
    toolbarPaddingV = 6.dp,
    bannerPaddingH = 14.dp,
    bannerPaddingV = 14.dp,
    calendarCellMinHeight = 44.dp,
    galleryDefaultColumns = 4,
    pickerDot = 24.dp,
    blockSpacer = 8.dp,
    drawerGear = 32.dp,
    stylePreviewWidth = 46.dp,
    stylePreviewHeight = 30.dp,
    spaceXs = 3.dp,
    spaceS = 6.dp,
    spaceM = 9.dp,
    spaceL = 12.dp,
    spaceXl = 14.dp,
    space2Xl = 18.dp,
    space3Xl = 24.dp,
    dialogPaddingH = 18.dp,
    dialogPaddingV = 14.dp,
    sheetPaddingH = 14.dp,
    sheetPaddingV = 12.dp,
    menuItemMinHeight = 44.dp,
    listRowMinHeight = 44.dp,
    toolbarHeight = 48.dp,
    emptyIconBox = 56.dp,
    emptyIconGlyph = 26.dp,
    iconBoxSmall = 30.dp,
    chipPaddingH = 10.dp,
    chipPaddingV = 4.dp,
    galleryGap = 4.dp,
)

fun densityTokensFor(density: UiDensity): DensityTokens = when (density) {
    UiDensity.STANDARD -> StandardDensityTokens
    UiDensity.COMPACT -> CompactDensityTokens
}

/** 当前密度档位（设置页选中态等需要区分档位时读）。 */
val LocalUiDensity = staticCompositionLocalOf { UiDensity.COMPACT }

/** 当前密度 token，页面布局统一读这里。 */
val LocalDensityTokens = staticCompositionLocalOf { CompactDensityTokens }
