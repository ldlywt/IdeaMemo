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

<img src="screenshots/promo/overview-v420.jpg" alt="IdeaMemo 功能总览" width="100%" />

</div>

## ✨ 为什么选择 IdeaMemo

| | |
|---|---|
| ⚡ **快** | 打开就能写，悬浮速记球在任意 App 上方一键速记，不打断手头的事 |
| 🏷️ **不用整理** | 写下 `#标签` 就完成分类，标签页、搜索、侧栏标签云随手找到 |
| 📝 **Markdown 所见即所得** | 渲染式编辑不露源码，底层存 `.md`，格式工具栏 + 标签联想 |
| 🤖 **AI 帮你回顾** | AI 洞察、写给过去一年自己的一封信、本月回顾、待办梳理、自动打标签；智谱免费 Key / DeepSeek 自备 Key，只存本机 |
| 🔒 **数据在自己手里** | 无账号、本地优先、生物识别锁；备份到你自己的 WebDAV / S3 |
| 🎨 **好看好用** | 浅灰底白卡、5 种主题色、深色模式、三语切换 |

<div align="center">
<img src="screenshots/promo/1-v420.jpg" width="32%" alt="灵感随手记" />
<img src="screenshots/promo/3-v420.jpg" width="32%" alt="AI 助手" />
<img src="screenshots/promo/5-v420.jpg" width="32%" alt="数据在自己手里" />
</div>

## 📋 功能一览

**记录** — 聊天式首页（底部无文字四图标导航：聊天 / 列表 / AI / 同步；气泡流 + 底部输入坞，滚动时顶栏与输入坞自动让位，图片挂在输入框上方与文字一起发）· 卡片笔记（可选标题、图文混排）· 语音笔记 · Markdown 渲染编辑 · 悬浮速记球 · 接收系统分享 · 笔记评论（追记）· 多选与回收站

**组织与回顾** — #标签系统（默认标签、拼音排序、同名标签自动合并）· 全文搜索 · 相册瀑布流 · 日历 + 热力图 · 随机漫步与回望 · 洞察页（记录画像、叙事卡、记录趋势、近 26 周热力图、标签词云、记录构成、时段分布、你的纪录）

**AI 助手（薪火计划）** — 2026 年度总结报告（8 页）· AI 功能入口页（对话列表、总结本周、提问梳理）· AI 洞察（深棕信封开启，按近 30 天 / 90 天 / 半年 / 一年生成深度报告）· 写给过去一年自己的一封信（信封动画展开信纸，可分享长图）· 旧笔记重逢 · 本月回顾 · 待办梳理 · 标签整理与自动打标签 · 速记分诊 · 截图识卡 · 语义找一找 · 相关笔记 · 每日回声 · Skill 工坊 · 主题脉络成文 · 记忆档案 · 智谱免费 Key / DeepSeek 自备 Key，只存本机；未配置 Key 时先引导配置

**数据自主** — WebDAV 备份/恢复 · S3 增量同步（AWS S3 / R2 / MinIO / OSS / COS）· 手机与桌面端数据同步（薪火计划权益）· 本地 ZIP 备份 · 导出 Markdown / TXT / HTML · 导入 Flomo、闪念笔记等 · 局域网分享 · 分享为图片（含高级分享长图）

## 🚧 开发中（dev 分支，尚未发布）

下一版（4.2.0）正在 dev 分支真机验收中：

- 🎨 **全新外观**：浅灰底 + 白卡、极简线条图标、底部无文字四图标导航（聊天 / 列表 / AI / 同步）、5 种主题色（默认暖橙）；主题色与深浅切换立即生效。
- 💬 **聊天式首页**：气泡流 + 统一输入坞；长笔记最多显示 12 行加「全文」按钮，滚动时顶栏、标签行与输入坞自动收起让位，内容区占满屏幕。
- 🤖 **AI 入口页 + 8 个新 AI 功能**：年度总结报告、写给过去一年自己的一封信、AI 洞察、速记分诊、截图识卡、语义找一找、相关笔记、每日回声、Skill 工坊、主题脉络成文、记忆档案——均在薪火计划内，智谱免费 Key / DeepSeek 自备 Key，只存本机。
- 🔥 **薪火计划**：捐赠支持 / 共创人计划（¥29.9，致谢墙留名、协助迁移数据）/ 分享支持，任一方式开启全部权益；未开启整页灰调，开启后整页薪火红。
- 📊 **洞察页**：记录画像、叙事卡、记录趋势、近 26 周热力图、标签词云、记录构成、时段分布与你的纪录。
- 🔄 **手机电脑同步**：同一 WebDAV / S3 账号双端同步，启动自动拉取、退出自动推送，冲突时两份都保留。

## 🛠️ 从源码构建

```bash
./gradlew :app:assembleDebug   # Windows 使用 gradlew.bat
```

需要 JDK 17、compileSdk 36；最低支持 Android 8.0（API 26）。技术栈：Kotlin + Jetpack Compose（Material 3）、Room、Hilt、Coil、Markwon、Ktor。

## 🤝 贡献

欢迎 Issue 与 PR：Fork 本仓库 → 新建分支 → 提交修改 → 发起 Pull Request。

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
