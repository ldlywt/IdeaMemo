# IdeaMemo 提交与发版指南

面向开发者的日常提交、构建与发版流程。环境要求：**JDK 17**、Android **compileSdk 36**（最低 Android 8.0 / API 26）。

## 一、分支与提交

- `desktop`：日常开发主分支，代码改动都提交到这里并推送到 `origin desktop`。
- `master`：GitHub 仓库的**默认分支**，当前只承载 `.github/workflows/build.yml`。GitHub Actions 的「手动触发」和「tag 触发发版」只认默认分支上的工作流文件，所以修改工作流后需要同步到 `master`（见第四节）。
- 本机代理放在用户级 `~/.gradle/gradle.properties`，**项目 `gradle.properties` 不要写本机代理**，否则 CI 会连不上依赖仓库。

提交前先看状态，只 add 本次要提交的文件：

```bash
git status --short
git add -- <改动文件>
git commit -m "fix(shared): 简要说明改动"
git push origin desktop
```

提交信息建议用 `feat(模块): ...` / `fix(模块): ...` / `ci: ...` / `docs: ...`。

**不要提交**：`.idea/`、`local.properties`、`keystore/`、`*.jks`、`.workbuddy/`、`.wbapp_*.genie`、`build/`、发布包（`apk-download*/`、`promo-xhs/`、`*.zip`、`*.apk`、`*.miora`）。这些都已在 `.gitignore` 或约定为本地产物。

## 二、本地构建与签名

默认只打 Android APK，桌面端仅在明确需要时再打：

```bash
./gradlew assembleDebug                       # 默认：Android debug，Windows 用 gradlew.bat
./gradlew :desktopApp:createDistributable      # 按需：Windows 桌面免安装目录
./gradlew :desktopApp:packageExe               # 按需：自包含 EXE 安装包
```

- Android 产物：`app/build/outputs/apk/debug/IdeaMemo-debug-<version>.apk`
- 桌面免安装目录：`desktopApp/build/compose/binaries/main/app/IdeaMemo/`
- 打桌面便携 zip 请用 Python `zipfile`；不要用 `tar.exe -a`（会生成 Windows 无法识别的伪 zip）。

**Android release 签名**：本机在 `local.properties` 配置（该文件不入库）：

```properties
key.file=C\:\\path\\to\\keystore\\noteKeyStore.jks
keyAlias=...
keyPassword=...
storePassword=...
```

CI 则通过环境变量 `KEYSTORE_FILE` / `KEY_ALIAS` / `KEY_PASSWORD` / `STORE_PASSWORD` 读取；两者都缺失时不会创建 release 签名配置，构建配置阶段不会报错。

## 三、GitHub Actions 打包配置（一次性）

工作流为 `.github/workflows/build.yml`，做两件事：

1. **手动触发**：Actions → `Build IdeaMemo` → `Run workflow`，默认 `android` 只打 APK；需要电脑版时手动选 `desktop` 或 `all`，产物上传到本次运行的 Artifacts。
2. **自动发版**：推送 `v*` 标签，自动打包并创建 GitHub Release，附上 APK、Windows 便携 zip、EXE 与 MSI。

在 **Settings → Secrets and variables → Actions** 添加 4 个仓库 Secrets（用于给 release APK 签名）：

| Secret | 取值 |
|---|---|
| `KEYSTORE_BASE64` | `keystore/noteKeyStore.jks` 的 Base64 单行内容 |
| `KEY_ALIAS` | 与 `local.properties` 的 `keyAlias` 一致 |
| `KEY_PASSWORD` | 与 `local.properties` 的 `keyPassword` 一致 |
| `STORE_PASSWORD` | 与 `local.properties` 的 `storePassword` 一致 |

生成本地 Base64：

```bash
# Git Bash / Linux / macOS
base64 -w0 keystore/noteKeyStore.jks

# Windows PowerShell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("keystore\noteKeyStore.jks"))
```

不配置 Secrets 也能运行工作流，但 Android 只产出 debug APK。

**密钥安全**：`keystore/` 与 `local.properties` 均被 `.gitignore` 忽略，不得提交；Secrets 由 GitHub 加密保存且不会回显到日志。若不慎泄露密钥，应立即更换 keystore 及密码。

## 四、发版步骤

1. **同步版本号**：`app/build.gradle.kts` 的 `versionCode` / `versionName` 与 `desktopApp/build.gradle.kts` 的 `packageVersion` 保持一致。
2. **本地验证**：`./gradlew assembleDebug` 通过，并安装到真机检查；只有本次要发桌面版时再额外跑 `:desktopApp:createDistributable`。
3. **提交推送**：
   ```bash
   git add -- <改动文件>
   git commit -m "chore: release v4.0.1"
   git push origin desktop
   ```
4. **若改了工作流**，同步到默认分支 `master`（基于远端 master，不覆盖其他代码）：
   ```bash
   git fetch origin master
   git switch -c ci-master origin/master
   git show desktop:.github/workflows/build.yml > .github/workflows/build.yml
   git add .github/workflows/build.yml
   git commit -m "ci: 同步 GitHub Actions 工作流到默认分支"
   git push origin ci-master:master
   git switch desktop
   git branch -D ci-master
   ```
5. **打 tag 触发发版**（tag 必须打在包含本次改动的提交上）：
   ```bash
   git tag v4.0.1
   git push origin v4.0.1
   ```
   打错了可删除重打：
   ```bash
   git tag -d v4.0.1
   git push origin --delete v4.0.1
   ```
6. **等待 Actions 完成**：在 Actions 页确认 `Android APK` 与 `Windows Desktop` 均成功，然后在 Releases 页核对自动生成的 Release 与附件。
7. **更新固定下载页**（如需）：把新 APK 覆盖复制到 `apk-download/`（测试包为 `apk-download-beta/`），同步更新 `index.html` 中的文件名、版本号与大小，对**同一个目录**重新部署以保持下载链接不变。

## 五、常见问题

| 现象 | 原因与处理 |
|---|---|
| Actions 页看不到 `Build IdeaMemo` 或手动触发灰色 | 确认 `master` 上存在 `.github/workflows/build.yml` 且工作流为 active |
| CI 只产出 debug APK | 4 个签名 Secrets 未配置齐全 |
| `AAPT2 Daemon startup failed` | 多为内存不足，先结束残留的 Gradle / Kotlin daemon 再重编 |
| EXE / MSI 打包失败但 zip 正常 | `packageExe` / `packageMsi` 依赖 jpackage / .NET csc / WiX，失败不阻断便携 zip 主交付 |
| Release 里没有某端产物 | 手动触发时选择的 `target` 不含该端；发版请推送 `v*` tag 触发全部 job |
