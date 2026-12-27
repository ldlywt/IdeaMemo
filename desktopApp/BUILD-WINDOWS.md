# IdeaMemo Desktop Windows 打包指南

在 Windows 上打出 exe / msi 安装包，或免安装 zip 分发包。打包配置位于
`desktopApp/build.gradle.kts` 的 `compose.desktop.application.nativeDistributions`。

## 环境要求

| 项目 | 要求 |
|---|---|
| 操作系统 | Windows 10 / 11（x64）。Compose Desktop 原生打包必须在目标系统上执行，exe/msi 只能在 Windows 本地或 Windows CI runner 上打，Linux/macOS 上打不了 |
| JDK | **JDK 17 或更高**，且必须是**完整 JDK**（自带 `jpackage.exe` 与 `jmods`），如 Temurin 17、Microsoft OpenJDK 17、JetBrains Runtime 17 |
| WiX Toolset | 打 exe/msi 安装包时 jpackage 依赖 **WiX Toolset 3.x**（`candle.exe` / `light.exe` 需在 `PATH` 中）。只打免安装目录（`createDistributable`）不需要 WiX |

验证环境（PowerShell / cmd）：

```bat
java -version
jpackage --version
candle -version
```

注意 Android Studio 自带的 JBR 21 **没有 jpackage**，直接用它打包会失败。
`build.gradle.kts` 里已做处理：若存在 `%USERPROFILE%\.jdks\jbr-17.0.14\bin\jpackage.exe`，
打包时自动把 `javaHome` 切到该 JDK；否则使用运行 Gradle 的 JDK。
所以二选一即可：

1. 把完整 JDK 17 放到 `~/.jdks/jbr-17.0.14`（目录名需与脚本一致），或
2. 用完整 JDK 17 运行 Gradle（设置 `JAVA_HOME` 指向它），脚本检测不到上述目录时自动沿用。

本地直接运行调试不需要 jpackage / WiX：

```bat
gradlew.bat :desktopApp:run
```

## 一条命令出 exe + msi

在仓库根目录执行：

```bat
gradlew.bat :desktopApp:packageExe :desktopApp:packageMsi
```

也可以用等价的聚合任务（按 `targetFormats` 打当前系统的全部格式，即 exe + msi）：

```bat
gradlew.bat :desktopApp:packageDistributionForCurrentOS
```

产物路径：

| 产物 | 路径 | 文件名示例 |
|---|---|---|
| exe 安装包 | `desktopApp\build\compose\binaries\main\exe\` | `IdeaMemo-4.0.0.exe` |
| msi 安装包 | `desktopApp\build\compose\binaries\main\msi\` | `IdeaMemo-4.0.0.msi` |

安装包特性（已在 `nativeDistributions.windows` 中配置）：

- **按用户安装**（`perUserInstall = true`）：免管理员权限，默认装到 `%LOCALAPPDATA%\IdeaMemo`，安装时可选目录（`dirChooser = true`）。
- 开始菜单分组 `IdeaMemo` + 桌面快捷方式。
- 图标 `desktopApp/icons/icon.ico`（16–256 多尺寸，由 Android launcher 图标生成，脚本 `desktopApp/icons/generate_icons.py`）。
- `upgradeUuid` 已固定：新版本靠它被识别为**升级安装**而非并行双装，**切勿修改**。
- 版本号 `packageVersion = "4.0.0"`，与 Android `app/build.gradle.kts` 的 `versionName` 一致；发版时两处一起改。MSI 版本号必须是 `x.y.z` 纯数字格式，不能带 `-beta` 之类后缀。

## 免安装分发（createDistributable + zip）

不想让用户走安装程序、或本机没装 WiX 时，可以分发免安装目录：

```bat
gradlew.bat :desktopApp:createDistributable
```

产物是一个自带 JRE 的完整应用目录：

```
desktopApp\build\compose\binaries\main\app\IdeaMemo\
├── IdeaMemo.exe        ← 双击启动
├── app\                ← 应用 jar 与配置
└── runtime\            ← 内置 JRE，用户无需装 Java
```

把整个 `IdeaMemo` 文件夹压成 zip 即可分发（PowerShell）：

```powershell
Compress-Archive -Path desktopApp\build\compose\binaries\main\app\IdeaMemo `
  -DestinationPath IdeaMemo-4.0.0-windows-x64.zip
```

用户解压到任意目录、双击 `IdeaMemo.exe` 即可运行，无需安装、无需管理员权限；
删除文件夹即卸载。注意**不能只拷 `IdeaMemo.exe` 单个文件**，必须整目录一起分发。

只想在本机验证打包目录能否启动：

```bat
gradlew.bat :desktopApp:runDistributable
```

## SmartScreen 未签名说明

当前 exe/msi **未做代码签名**。用户首次运行安装包时，Windows SmartScreen 会弹出
「Windows 已保护你的电脑 / 未知发布者」提示，这是未签名程序的正常现象，不代表有病毒。
放行方法：点提示框里的 **「更多信息」→「仍要运行」** 即可正常安装。

发布到 GitHub Release 等渠道时，建议在发布说明里提前注明这一点，并附上安装包的
SHA-256 校验值供用户核对。将来若购买代码签名证书（OV/EV），在 jpackage 流程里
接入 `signtool` 签名后该提示会逐步消失（EV 证书立即建立信誉，OV 需积累下载量）。

## 数据目录

数据与安装目录分离，**卸载/删除程序不删数据**：

| 平台 | 数据目录 |
|---|---|
| Windows | `%APPDATA%\IdeaMemo`（即 `C:\Users\<用户名>\AppData\Roaming\IdeaMemo`） |
| 其他（开发调试） | `~/.ideamemo` |

目录内容：`ssndb.db`（Room 数据库，表结构与 Android 一致）、`datastore/`
（偏好设置，含同步账号与 AI Key，只存本机）、`file/`（图片附件）、
`recordings/`（语音附件）、`cache/`。

备份或整机迁移时拷走整个 `%APPDATA%\IdeaMemo` 目录即可；彻底清除数据需手动删除该目录。
免安装版与安装版共用同一数据目录，互相切换数据不丢失。

## 常见问题

- **`jpackage` 找不到 / 打包报缺少 jpackage**：当前 JDK 是 Android Studio 的 JBR 21
  或只有 JRE。换完整 JDK 17 运行 Gradle，或把 JDK 17 放到 `~/.jdks/jbr-17.0.14`
  让脚本自动切换（见上文「环境要求」）。
- **报 WiX 相关错误（`candle`/`light` not found）**：未装 WiX Toolset 3.x 或不在
  `PATH` 中。装好后重开终端再打；或先用 `createDistributable` 出免安装包。
- **中文乱码**：已在 `build.gradle.kts` 的 `application.jvmArgs` 中强制
  `-Dfile.encoding=UTF-8`（含 stdout/stderr），`run` 与打包后的启动器都生效，
  无需额外设置。
- **升级后变成两个 IdeaMemo**：多半是改动了 `upgradeUuid`。恢复原值后重新打包即可。

## 发布前验证清单（Windows 实机）

1. `gradlew.bat :desktopApp:run` 窗口正常启动，标题栏/任务栏图标正确。
2. `packageExe` 与 `packageMsi` 均成功，产物在 `desktopApp\build\compose\binaries\main\` 下。
3. 干净环境安装 exe：开始菜单与桌面出现快捷方式，首启生成引导笔记，`%APPDATA%\IdeaMemo` 建好。
4. 覆盖安装新版本为升级（非并行双装），数据保留；卸载后 `%APPDATA%\IdeaMemo` 数据仍在。
5. 免安装 zip 解压后双击 `IdeaMemo.exe` 可启动（可选，如对外分发 zip）。
