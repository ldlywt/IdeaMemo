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
| 🤖 **AI 帮你回顾** | AI 洞察、写给过去一年自己的一封信、本月回顾、待办梳理、自动打标签；智谱免费 Key / DeepSeek 自备 Key，只存本机 |
| 🔒 **数据在自己手里** | 无账号、本地优先、生物识别锁；备份到你自己的 WebDAV / S3 |
| 🎨 **好看好用** | 4 套风格主题 × 6 种主题色、深色模式、三语切换、字号可调 |

<div align="center">
<img src="screenshots/promo/1.jpg" width="32%" alt="灵感随手记" />
<img src="screenshots/promo/3.jpg" width="32%" alt="AI 助手" />
<img src="screenshots/promo/5.jpg" width="32%" alt="数据在自己手里" />
</div>

## 📋 功能一览

**记录** — 聊天式首页（聊天 / 列表 / AI 三 Tab，气泡流 + 底部输入框，图片挂在输入框上方与文字一起发）· 卡片笔记（可选标题、图文混排）· 语音笔记 · Markdown 渲染编辑 · 悬浮速记球 · 接收系统分享 · 笔记评论（追记）· 多选与回收站

**组织与回顾** — #标签系统（默认标签、拼音排序、同名标签自动合并）· 全文搜索 · 相册瀑布流 · 日历 + 热力图 · 随机漫步与回望 · 洞察页（记录画像、叙事卡、记录趋势、近 26 周热力图、标签词云、记录构成、时段分布、你的纪录）

**AI 助手（薪火计划）** — AI 功能入口页（对话列表、总结本周、提问梳理）· AI 洞察（深棕信封开启，按近 30 天 / 90 天 / 半年 / 一年生成深度报告）· 写给过去一年自己的一封信（信封动画展开信纸，可分享长图）· 旧笔记重逢 · 本月回顾 · 待办梳理 · 标签整理与自动打标签 · 智谱免费 Key / DeepSeek 自备 Key，只存本机；未配置 Key 时先引导配置

**数据自主** — WebDAV 备份/恢复 · S3 增量同步（AWS S3 / R2 / MinIO / OSS / COS）· 手机与桌面端数据同步（薪火计划权益）· 本地 ZIP 备份 · 导出 Markdown / TXT / HTML · 导入 Flomo、闪念笔记等 · 局域网分享 · 分享为图片（含高级分享长图）

## 🚧 开发中（dev 分支，尚未发布）

2026-12-28 一天内完成的主要更新，正在真机验收中：

- 💬 **聊天式首页**：聊天 / 列表 / AI 三 Tab，微信式气泡与底部输入框；图片先挂在输入框上方、与文字一起发送，`+` 面板只留相册 / 拍摄 / 语音；发送无标签笔记时可由 AI 自动生成标签。
- 🤖 **AI 功能入口页**：不再在 AI 页直接对话，改为入口卡片跳转——AI 对话（独立对话列表）、总结本周、提问梳理、AI 洞察、写给过去一年自己的一封信、旧笔记重逢、本月回顾、待办梳理、标签整理；未配置 Key 时先跳 AI 配置页。
- ✉️ **一封信与 AI 洞察**：信封生成动画，生成完封口翻开、信纸展开，可上下滑动并分享带 IdeaMemo 标志的长图；洞察为深棕信封开启的深度报告（核心洞察、按月时间线、重复模式、盲区与反思问题），可系统分享文字。
- 🔑 **免费 AI 通道**：接入智谱 GLM 免费 Key（主通道），保留 DeepSeek 自备 Key；Key 只存本机。
- 🔥 **薪火计划**：捐赠支持 / 共创人计划（¥29.9，致谢墙留名、协助迁移数据）/ 分享支持，任一方式开启全部权益（AI 功能、高级分享长图、桌面端数据同步）；未开启整页灰调，开启后转为薪火红调。
- 📊 **统计页改版为洞察页**：记录画像、三张叙事卡、记录趋势、近 26 周热力图、标签词云、记录构成、时段分布与你的纪录，支持本月 / 本年 / 全部切换。
- ✨ **全局动效与密度优化**：三 Tab 胶囊、卡片错峰入场、详情共享元素、抽屉 / 编辑 / 图片查看器 / 语音波形 / 同步等 36 处动效（支持系统减动效降级）；单一中间密度按 2K 大屏调校，一屏显示更多。
- 🛠️ **修复与瘦身**：同名重复标签启动时自动合并、图片放大后滑动卡顿修复、侧边栏抖动修复、设置行文案融合为一行；删无用依赖与多余语言资源，APK 预计减小约 1.1–1.6 MB。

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
