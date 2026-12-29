package com.ldlywt.note.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 全 App 尺寸 token。页面只读 [LocalDensityTokens]，禁止再写死
 * 与密度相关的 dp；新增页面/组件时优先复用已有 token，缺了再往这里加字段。
 */
data class DensityTokens(
    // ---- 通用行（设置 / 抽屉导航 / 列表行） ----
    /** 行首图标块边长（旧标准 40 / 旧紧凑 32，取中间 36）。 */
    val iconBox: Dp,
    /** 图标块圆角。 */
    val iconBoxCorner: Dp,
    /** 图标块内字形边长。 */
    val iconGlyph: Dp,
    /** 行高下限 56dp，双行文字时由内容撑高。 */
    val rowMinHeight: Dp,
    val rowPaddingH: Dp,
    val rowPaddingV: Dp,
    /** 图标块与文字的间距。 */
    val rowIconGap: Dp,
    /** 组内分隔线左缩进（= rowPaddingH + iconBox + rowIconGap，与文字对齐）。 */
    val rowDividerIndent: Dp,
    /** 点按热区下限 44dp 不缩（视觉可小于此值，热区外框补足）。 */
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
    /** 卡片内边距（旧标准 16/14、旧紧凑 12/10，取中间 14/12）。 */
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
    /** 胶囊容器内边距；胶囊视觉高 = 2×此值 + 分段高（约 42dp）。 */
    val tabContainerPadding: Dp,
    /** 单个分段的上下内边距（视觉高；点按热区另由 44dp 外框保证）。 */
    val tabSegmentPaddingV: Dp,
    val tabSegmentWidth: Dp,
    /** 顶栏圆形按钮视觉直径（热区保持 44dp）。 */
    val topCircleButton: Dp,
    /** 三段胶囊视觉高/ 分段点按热区高（≥44dp 不缩）。 */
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

    // ---- 工具栏 / 横幅 / 日历 / 相册 ----
    /** 通用工具栏上下内边距。 */
    val toolbarPaddingV: Dp,
    /** 横幅卡内边距。 */
    val bannerPaddingH: Dp,
    val bannerPaddingV: Dp,
    /** 日历格最小高下限（格子实际高由 aspectRatio 按列宽决定，不低于 44dp 热区下限）。 */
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

    // ---- 通用间距阶梯 ----
    /** 间距阶梯：4/7/11/14/17/21/28（旧标准 4/8/12/16/20/24/32 与
     *  旧紧凑 3/6/9/12/14/18/24 的中间值）。页面 padding/Spacer/spacedBy
     *  优先映射到阶梯，不在阶梯上时用阶梯 ± 偏移。 */
    val spaceXs: Dp,
    val spaceS: Dp,
    val spaceM: Dp,
    val spaceL: Dp,
    val spaceXl: Dp,
    val space2Xl: Dp,
    val space3Xl: Dp,

    // ---- 菜单 / 行高 / 工具栏 ----
    /** 菜单 / 选项行高下限。 */
    val menuItemMinHeight: Dp,
    /** 通用列表行高下限（标签行 / 回收站行等）。 */
    val listRowMinHeight: Dp,
    /** 通用工具栏 / 底部操作条高（≥44 热区）。 */
    val toolbarHeight: Dp,

    // ---- 空状态 / 小图标块 / 胶囊 ----
    val emptyIconBox: Dp,
    val emptyIconGlyph: Dp,
    /** 小一号图标块（热区由外层行高保证）。 */
    val iconBoxSmall: Dp,
    /** 相册网格间距。 */
    val galleryGap: Dp,
)

/**
 * 全 App 唯一密度（不再提供标准/紧凑切换）：按三星 2K 大屏
 * （约 1440px 宽、逻辑宽度约 384–412dp）调的中间档——
 * 图标块 36dp、行高下限 56dp、页边距 14dp，介于旧标准档
 * （40/68/16，太宽）与旧紧凑档（32/44/12，太挤）之间；
 * 点按热区下限仍为 44dp。字号仍由 fontScale 独立控制。
 */
val AppDensityTokens = DensityTokens(
    iconBox = 36.dp,
    iconBoxCorner = 11.dp,
    iconGlyph = 19.dp,
    rowMinHeight = 56.dp,
    rowPaddingH = 13.dp,
    rowPaddingV = 9.dp,
    rowIconGap = 10.dp,
    rowDividerIndent = 59.dp,
    touchTargetMin = 44.dp,
    groupCardCorner = 18.dp,
    groupCardPaddingV = 5.dp,
    pagePaddingH = 14.dp,
    sectionHeaderPaddingH = 18.dp,
    sectionGap = 9.dp,
    noteCardCorner = 20.dp,
    noteCardOuterH = 16.dp,
    noteCardOuterV = 7.dp,
    noteCardPaddingH = 16.dp,
    noteCardPaddingV = 14.dp,
    noteCardBlockGap = 8.dp,
    noteCardFooterGap = 10.dp,
    noteCardSmallGap = 5.dp,
    bubblePaddingH = 16.dp,
    bubblePaddingV = 14.dp,
    bubbleCorner = 20.dp,
    bubbleAvatar = 35.dp,
    bubbleAvatarGlyph = 19.dp,
    bubbleAvatarGap = 7.dp,
    chatListPaddingH = 16.dp,
    chatListPaddingV = 10.dp,
    chatListGap = 14.dp,
    chatTimeGap = 8.dp,
    topBarPaddingV = 6.dp,
    tabContainerPadding = 3.dp,
    tabSegmentPaddingV = 7.dp,
    tabSegmentWidth = 66.dp,
    topCircleButton = 37.dp,
    tabPillHeight = 42.dp,
    tabTouchHeight = 44.dp,
    drawerPadding = 11.dp,
    drawerGap = 7.dp,
    drawerHeaderPadding = 12.dp,
    logoBox = 40.dp,
    logoGlyph = 22.dp,
    drawerStatPaddingV = 6.dp,
    drawerNavPaddingV = 6.dp,
    drawerGroupTitleTop = 7.dp,
    drawerGroupTitleBottom = 3.dp,
    drawerChipPaddingH = 10.dp,
    drawerChipPaddingV = 6.dp,
    drawerChipGap = 7.dp,
    toolbarPaddingV = 8.dp,
    bannerPaddingH = 17.dp,
    bannerPaddingV = 17.dp,
    calendarCellMinHeight = 44.dp,
    galleryDefaultColumns = 4,
    pickerDot = 26.dp,
    blockSpacer = 10.dp,
    drawerGear = 34.dp,
    stylePreviewWidth = 49.dp,
    stylePreviewHeight = 32.dp,
    spaceXs = 4.dp,
    spaceS = 7.dp,
    spaceM = 11.dp,
    spaceL = 14.dp,
    spaceXl = 17.dp,
    space2Xl = 21.dp,
    space3Xl = 28.dp,
    menuItemMinHeight = 46.dp,
    listRowMinHeight = 50.dp,
    toolbarHeight = 52.dp,
    emptyIconBox = 64.dp,
    emptyIconGlyph = 29.dp,
    iconBoxSmall = 33.dp,
    galleryGap = 5.dp,
)

/**
 * SaltUI 内部 dimens（弹窗/菜单内边距等，库内写死、项目侧改不了原值）的缩放比，
 * 与 spaceL 同比（14/16 = 0.875）。
 * 用法：`SaltTheme.dimens.outerHorizontalPadding * tokens.saltDimenScale`。
 */
val DensityTokens.saltDimenScale: Float get() = spaceL / 16.dp

/** 当前密度 token，页面布局统一读这里（单一中间档，无切换）。 */
val LocalDensityTokens = staticCompositionLocalOf { AppDensityTokens }
