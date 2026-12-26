# IdeaMemo Desktop（Compose Multiplatform）

Windows 桌面版，第一阶段原型：窗口 + 三栏布局（侧边栏 / 笔记卡片列表 / 详情预览），橙色主题与移动端一致。当前为示例数据，未接真实数据层；现有 Android `app` 模块未改动。

## 本地运行

需要 JDK 17+。

```bash
./gradlew :desktopApp:run
```

## 打包 exe / msi

Compose Desktop 的原生打包必须在目标系统上执行：打 Windows exe 需在 Windows 本地（或 Windows CI runner）运行：

```bash
./gradlew :desktopApp:packageExe
# 或
./gradlew :desktopApp:packageMsi
```

产物在 `desktopApp/build/compose/binaries/main/exe/`（或 `msi/`）。打包配置在 `desktopApp/build.gradle.kts` 的 `nativeDistributions`：包名 IdeaMemo，版本 4.0.0。

## 版本说明

- Kotlin 2.1.0（与 Android 端一致），Compose Multiplatform 1.8.0。
- 若本地同步报插件/Kotlin 版本不兼容，优先把 CMP 微调到与 Kotlin 2.1.0 匹配的版本，不要动 Android 端版本。

## 后续阶段计划

1. **数据层共享**：抽 `shared` 模块（KMP），笔记模型、标签、搜索逻辑与 Android 共用。
2. **存储迁移**：Room 2.6.1 是 Android-only；桌面端选 Room KMP（2.7+）或 SQLDelight，与移动端共用同一 schema，方便 WebDAV/S3 同步互通。
3. **功能取舍清单**：
   - 保留：卡片笔记、#标签、全文搜索、日历热力图、统计、Markdown 渲染编辑、导入导出、WebDAV/S3 备份、AI 助手（DeepSeek，Key 存本机）。
   - 桌面替代实现：语音笔记（桌面录音/播放）、生物识别锁（改为密码锁）、系统分享（拖拽文件/剪贴板）。
   - 砍掉：悬浮速记球（改为全局快捷键速记窗口）、局域网分享（桌面本身就是大屏端）。
4. **同步互通**：复用现有 WebDAV/S3 备份格式，桌面与手机数据一致。
5. **发布**：Windows exe/msi 附到 GitHub Release；代码签名（可选，避免 SmartScreen 警告）。

## 阶段 0（构建地基）状态
- `shared` KMP 模块已建（commonMain/androidMain/jvmMain），`:app` 与 `:desktopApp` 均依赖它。
- 桌面窗口显示 shared commonMain 的占位 UI（SharedPlaceholder），示例数据壳已删除。
- 版本目录已入 Koin / Room 2.7 / Coil 3 坐标，后续阶段逐步切换；Paging 未用依赖已删。
- 验证：`./gradlew :app:assembleDebug`（Android 行为不变）；`./gradlew :desktopApp:run`（桌面占位窗口）。
