<div align="center">

<img src="fastlane/metadata/android/zh-CN/images/icon.png" width="96" alt="IdeaMemo 图标" />

# IdeaMemo

**灵感来了，随手就记下。**

一款隐私优先的轻量卡片笔记 —— 用 #标签组织想法，图文、语音、Markdown 自由记录，数据只留在你自己的设备上。

[English](README.md) | 简体中文

[![GitHub stars](https://img.shields.io/github/stars/ldlywt/IdeaMemo?style=flat-square&color=e0651a)](https://github.com/ldlywt/IdeaMemo/stargazers)
[![Release](https://img.shields.io/github/v/release/ldlywt/IdeaMemo?style=flat-square&color=e0651a)](https://github.com/ldlywt/IdeaMemo/releases/latest)
[![License](https://img.shields.io/badge/license-GPL--3.0-blue?style=flat-square)](LICENSE)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3ddc84?style=flat-square&logo=android&logoColor=white)](#-下载)

### ⬇️ 下载

<a href="https://play.google.com/store/apps/details?id=com.ldlywt.note"><img src="https://play.google.com/intl/en_us/badges/images/generic/en-play-badge.png" alt="在 Google Play 下载" height="64" /></a>
<a href="https://github.com/ldlywt/IdeaMemo/releases/latest"><img src="https://s1.ax1x.com/2023/01/12/pSu1a36.png" alt="在 GitHub 下载 APK" height="64" /></a>

**[🇨🇳 中国大陆直达](https://idememo-apk-download.app.workbuddy.host/?sharecode=JQEC5BSCZ6&shareId=365f6655f3f2419db78709661ac8eabf)** · [🌐 官网](https://ldlywt.github.io/)

<img src="screenshots/promo/overview.jpg" alt="IdeaMemo 功能总览" width="100%" />

</div>

## ✨ 为什么选择 IdeaMemo

| | |
|---|---|
| ⚡ **快** | 打开就能写，悬浮速记球在任意 App 上方一键速记，不打断手头的事 |
| 🏷️ **不用整理** | 写下 `#标签` 就完成分类，标签页、搜索、侧栏标签云随手找到 |
| 📝 **Markdown 所见即所得** | 渲染式编辑不露源码，底层存 `.md`，格式工具栏 + 标签联想 |
| 🤖 **AI 帮你回顾** | 周报、月度回顾、待办梳理、自动打标签；DeepSeek 自备 Key，只存本机 |
| 🔒 **数据在自己手里** | 无账号、本地优先、生物识别锁；备份到你自己的 WebDAV / S3 |
| 🎨 **好看好用** | 4 套风格主题 × 6 种主题色、深色模式、三语切换、字号可调 |

<div align="center">
<img src="screenshots/promo/1.jpg" width="32%" alt="灵感随手记" />
<img src="screenshots/promo/3.jpg" width="32%" alt="AI 助手" />
<img src="screenshots/promo/5.jpg" width="32%" alt="数据在自己手里" />
</div>

## 📋 功能一览

**记录** — 卡片笔记（可选标题、图文混排）· 语音笔记 · Markdown 渲染编辑 · 悬浮速记球 · 接收系统分享 · 笔记评论（追记）· 多选与回收站

**组织与回顾** — #标签系统（默认标签、拼音排序）· 全文搜索 · 相册瀑布流 · 日历 + 热力图 · 随机漫步与回望 · 统计分析（趋势、标签分布）

**AI 助手（Pro / Plus）** — 智能仪表盘与洞察 · AI 对话（只依据所选范围笔记作答）· 笔记总结 · AI 标签优化与自动打标签 · Key 只存本机，未激活入口自动隐藏

**数据自主** — WebDAV 备份/恢复 · S3 增量同步（AWS S3 / R2 / MinIO / OSS / COS）· 本地 ZIP 备份 · 导出 Markdown / TXT / HTML · 导入 Flomo、闪念笔记等 · 局域网分享 · 分享为图片

## 🛠️ 从源码构建

```bash
./gradlew :app:assembleDebug   # Windows 使用 gradlew.bat
```

需要 JDK 17、compileSdk 36；最低支持 Android 8.0（API 26）。技术栈：Kotlin + Jetpack Compose（Material 3）、Room、Hilt、Coil、Markwon、Ktor。

## 🤝 贡献

欢迎 Issue 与 PR：Fork 本仓库 → 新建分支 → 提交修改 → 发起 Pull Request。

开发者提交规范、签名配置与 GitHub Actions 发版流程见 [提交与发版指南](RELEASE.md)；版本变更见 [更新日志（中文）](CHANGELOG-CN.md) / [Changelog (English)](CHANGELOG.md)。

鸣谢：[ReadYou](https://github.com/Ashinch/ReadYou) · [MoeMemosAndroid](https://github.com/mudkipme/MoeMemosAndroid) · [Animius](https://github.com/lanlinju/Animius) · [SaltUI](https://github.com/Moriafly/SaltUI) · [memos](https://github.com/usememos/memos)

## ☕️ 支持作者

<a href="https://ko-fi.com/ldlywt"><img src="https://storage.ko-fi.com/cdn/kofi3.png?v=3" alt="在 Ko-fi 支持我" height="36" /></a>

<img src="https://github.com/user-attachments/assets/737f222d-cdf4-4091-b95d-9262e678b460" alt="支付宝收款码" width="164" />

## 🧾 许可证

[GNU GPL v3.0](LICENSE) © IdeaMemo

<div align="center">

**你的 Star 是我最大的动力 ⭐**

[![Star History Chart](https://star-history.dera.page/svg?repos=ldlywt/IdeaMemo&type=Date)](https://star-history.dera.page/#ldlywt/IdeaMemo&Date)

</div>
