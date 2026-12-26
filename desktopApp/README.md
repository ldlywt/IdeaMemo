# IdeaMemo Desktop（Compose Multiplatform）

Windows 桌面版，与 Android 版共享 `shared` 模块的数据层、业务逻辑与页面 UI（Kotlin Multiplatform + Compose Multiplatform）。宽屏三栏布局（侧边栏 / 笔记列表 / 详情），快捷键：`Ctrl+N` 新建、`Ctrl+F` 搜索、`Esc` 返回。数据格式与手机端完全一致，可通过同一 WebDAV / S3 账号互相同步。

当前版本 4.0.0（与 Android `versionName` 一致）。

## 本地运行

需要 JDK 17+。

```bash
./gradlew :desktopApp:run        # Windows 上用 gradlew.bat
```

## 打包 exe / msi

Compose Desktop 原生打包必须在目标系统上执行：打 Windows 安装包需在 Windows 本地（或 Windows CI runner）运行，JDK 17 自带 jpackage，无需额外工具。

```bash
./gradlew :desktopApp:packageExe   # exe 安装包
./gradlew :desktopApp:packageMsi   # msi 安装包
```

产物在 `desktopApp/build/compose/binaries/main/exe/`（或 `msi/`），文件名形如 `IdeaMemo-4.0.0.exe`。只想验证可运行目录、不打安装包可用 `:desktopApp:createDistributable` / `:desktopApp:runDistributable`。

打包配置在 `desktopApp/build.gradle.kts` 的 `nativeDistributions`：

- 包名 `IdeaMemo`，版本 4.0.0（发版时与 `app/build.gradle.kts` 的 `versionName` 一起改；MSI 版本号必须是 x.y.z 数字格式）。
- 图标 `desktopApp/icons/icon.ico`（含 16–256 多尺寸）/ `icon.png`，由 Android launcher 图标生成，脚本 `desktopApp/icons/generate_icons.py`；窗口/任务栏图标复用 shared 的 `Res.drawable.ic_launcher`，同源。
- 开始菜单分组 `IdeaMemo` + 桌面快捷方式；按用户安装（免管理员权限，装到 `%LOCALAPPDATA%`），安装时可选目录。
- `upgradeUuid` 已固定，新版本靠它被识别为升级安装，**切勿修改**。

注意：安装包未做代码签名，首次运行 Windows SmartScreen 会提示「未知发布者」，点「更多信息 → 仍要运行」即可；发布说明里注明这一点。

## 数据目录

数据与安装目录分离，卸载不删数据：

| 平台 | 数据目录 |
|---|---|
| Windows | `%APPDATA%\IdeaMemo` |
| 其他（开发调试） | `~/.ideamemo` |

目录内容：`ssndb.db`（Room 数据库，表结构与 Android 一致）、`datastore/`（偏好设置，含同步账号与 AI Key，只存本机）、`file/`（图片附件）、`recordings/`（语音附件）、`cache/`。备份或迁移整机时拷走整个目录即可；彻底清除数据需手动删该目录。

## 同步说明

- WebDAV / S3：在数据管理页填写与手机端**同一账号**即可互相同步，远端文件格式与 Android 版完全一致。同步账号在每台设备上独立填写，不随同步文件跨端传输。
- ZIP 备份 / 导入导出：结构与手机端一致，双端可互导。
- AI 助手（DeepSeek）：Key 各端本地填写、只存本机（`datastore/`），不进同步文件。
- 建议避免手机与电脑同时编辑同一篇笔记；桌面端以手动同步为主，降低并发冲突。

## 版本基线

- Kotlin 2.1.0（与 Android 一致），Compose Multiplatform 1.8.0，JDK 17。
- 若本地同步报插件/Kotlin 版本不兼容，优先把 CMP 微调到与 Kotlin 2.1.0 匹配的版本，不要动 Android 端版本。

## 发布验证清单（Windows 实机）

1. `./gradlew :desktopApp:run` 窗口正常启动，标题栏/任务栏图标正确，三栏布局与快捷键可用。
2. `packageExe` 与 `packageMsi` 均成功，产物在 `desktopApp/build/compose/binaries/main/` 下。
3. 干净环境安装 exe：开始菜单与桌面出现 IdeaMemo 快捷方式，首启生成引导笔记，`%APPDATA%\IdeaMemo` 建好。
4. 填手机端同一 WebDAV/S3 账号同步，笔记与附件完整拉取；桌面新建一篇同步回手机可见。
5. 覆盖安装新版本（升级而非并行双装），数据保留；卸载后 `%APPDATA%\IdeaMemo` 数据仍在。
