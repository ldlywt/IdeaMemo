# 更新日志

## v4.0.1（2026-12-27）

完整代码对比：[v4.0.0...v4.0.1](https://github.com/ldlywt/IdeaMemo/compare/v4.0.0...v4.0.1)

### ✨ 新增

- **GitHub Actions 自动打包与发版**：支持手动选择打包目标（默认仅 Android APK，可选桌面 / 全部），推送 `v*` 标签自动构建并发布 GitHub Release（附带已签名 APK、Windows 便携 zip、EXE、MSI）。
- **桌面端一键清除数据库**：设置 →「安全」中新增红色入口，二次确认后清空数据库并清理应用附件目录。
- **桌面端「追记」区**：正文末尾展示手机端评论 / 追记笔记，并支持直接新增追记。
- **提交与发版指南**：新增 `RELEASE.md`，说明分支约定、本机构建与签名、Actions Secrets 配置与发版步骤。
- **中英文变更记录**：`CHANGELOG-CN.md` / `CHANGELOG.md`。

### 🐛 修复

- 修复桌面端标签 `#` 前缀重复导致的 `LazyColumn` key 冲突崩溃，并对存量标签做规范化迁移与左栏去重。
- 修复桌面端 Markdown 隐藏符号造成的光标越界崩溃（`offset(...) is out of bounds`），改用等长零宽视觉变换，同时优化长文扫描性能。
- 修复 WebDAV 备份 401 / 403 认证失败提示不清晰，配置弹窗改为先测试连接再保存。
- 修复 HTML 备份导入导出丢失 `parent_note_id`，导致手机端评论 / 追记在桌面端丢失的问题（旧格式备份兼容，按原 ID 安全判重并回填关系）。
- 修复 Android 端编译问题（鼠标按键平台抽象、`NoteCard` 条件括号、AI 页 `@Composable` 资源引用）与桌面首次启动 Room 数据库锁问题。
- 修复 CI 首次构建失败：移除 IDE 生成的 daemon JVM 约束、规避 `sdkmanager` 在 `pipefail` 下的 SIGPIPE 误报、恢复 `gradlew` 可执行权限。

### 🔧 打包与构建改动

- 版本号统一升至 `4.0.1`：`app/build.gradle.kts`（`versionCode = 401` / `versionName = "4.0.1"`）、`desktopApp/build.gradle.kts`（`packageVersion = "4.0.1"`）、`PlatformUi.jvm.kt`（桌面关于页版本显示）。
- Android release 签名改为优先读取环境变量 `KEYSTORE_FILE` / `KEY_ALIAS` / `KEY_PASSWORD` / `STORE_PASSWORD`，回退 `local.properties`，两者都缺失时不创建 release 签名配置；CI 使用 4 个加密仓库 Secrets 还原签名密钥，密钥文件本身不入库。
- 新增 `.github/workflows/build.yml`，并同步到 GitHub 默认分支 `master`（手动触发与 tag 发版只认默认分支的触发定义）。默认仅打 Android APK，需要电脑版时手动选择 `desktop` / `all`；`v*` tag 自动发版仍包含双端产物。
- `gradle.properties` 移除写死的本机代理 `127.0.0.1:7890`，本机代理改由用户级 `~/.gradle/gradle.properties` 配置，避免污染 CI。
- 删除误入库的 `gradle/gradle-daemon-jvm.properties`（强制要求本机 JetBrains JDK 21 导致 CI 无 toolchain），并加入 `.gitignore`。
- 恢复 `gradlew` 可执行权限（`100755`），工作流统一以 `bash ./gradlew` 调用。
- `desktopApp/build.gradle.kts` 的 jpackage JDK 探测同时兼容 `bin/jpackage` 与 `bin/jpackage.exe`。
- Android SDK 36 安装改用 runner 预装 `sdkmanager`，不依赖 `setup-android@v3` 的许可交互。
- 同步本地 IDE 项目配置：bytecodeTargetLevel / languageLevel 对齐 JDK 17，补全 KMP 模块列表。
