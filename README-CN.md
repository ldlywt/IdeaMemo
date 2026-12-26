<div align="center">
    <h1>IdeaMemo</h1>
    <p>一款隐私优先、用 Jetpack Compose 编写的轻量级卡片笔记应用。<br/>以 #标签组织灵感，图文、语音、Markdown 自由记录 —— 数据默认只留在你自己的设备上。</p>
    <a target="_blank" href="https://github.com/ldlywt/IdeaMemo/blob/master/README.md">English</a>&nbsp;&nbsp;|&nbsp;&nbsp;  简体中文&nbsp;&nbsp;</p>
    <br/>
    <img src="screenshots/promo/overview.jpg" alt="IdeaMemo 功能总览" width="100%" />
    <br/>
    <br/>
</div>

## 🖌️ 截图

<div>
    <img src="screenshots/1.jpg" width="32.2%" alt="图文卡片与 Markdown" />
    <img src="screenshots/4.jpg" width="32.2%" alt="AI 智能仪表盘" />
    <img src="screenshots/2.jpg" width="32.2%" alt="笔记详情 · 阅读视图" />
</div>
<div>
    <img src="screenshots/3.jpg" width="32.2%" alt="Markdown 编辑 · 图片墙" />
    <img src="screenshots/6.jpg" width="32.2%" alt="数据统计与趋势" />
    <img src="screenshots/7.jpg" width="32.2%" alt="导入导出 · WebDAV · S3 同步" />
</div>
<div align="center">
    <img src="screenshots/5.jpg" width="32.2%" alt="设置 · 悬浮速记与主题" />
</div>


| 灵感随手记 | Markdown 编辑 | AI 助手 | 统计热力图 | 数据在自己手里 |
|---|---|---|---|---|
| ![随手记](screenshots/promo/1.jpg) | ![编辑](screenshots/promo/2.jpg) | ![AI](screenshots/promo/3.jpg) | ![统计](screenshots/promo/4.jpg) | ![隐私](screenshots/promo/5.jpg) |

## ✨ 功能特性

**IdeaMemo** 是一款 Android 轻量级卡片便签 App，以 #标签(Tag) 为核心组织灵感，支持图文混排、语音记录与 Markdown 渲染，数据默认只保存在你自己的设备上。

### 📝 记录与整理
- **卡片笔记**：图文混排，支持可选**笔记标题**，正文以 Markdown 渲染。
- **语音笔记**：应用内直接录音，首页、日历、详情页等各处统一显示录音卡片，点按即可播放。
- **标签系统**：以 #TAG 索引笔记，独立的标签页 + 首页可点击的标签行 + 侧栏标签云；支持设置**默认标签**（仅当用户没有输入任何 `#标签` 时才自动添加），标签可按最近使用或拼音排序。
- **搜索**：首页顶部搜索框，全文检索，并保存搜索历史（流式胶囊展示，最多 4 行）。
- **相册模式**：小红书风格瀑布流，集中浏览带图片的笔记。
- **评论**：笔记详情页正文下方直接发表评论，评论条目可点击跳回原笔记，并可**在首页单独展示评论卡片**。
- **多选与回收站**：首页多选后批量移入回收站；回收站重设计后可恢复、彻底删除或一键清空。
- **顶部一体化导航**：顶部「笔记 / AI」分段切换 + 悬浮输入框，移除底部导航栏，给内容留下更多空间。

### 🤖 AI 助手（IdeaMemo Pro / Plus）
- **AI 智能仪表盘**：本周笔记 / 现有标签 / 待处理一目了然；AI 洞察提示本周记录趋势与待补标签的笔记；快捷生成月度回顾、每周小结、待办梳理与标签清理；还有标签任务中心与「自动生成标签」开关。
- **AI 对话**：像聊天一样向 AI 提问，AI 只依据所选时间范围内的笔记作答；对话历史保存在本机，可随时继续、新建对话或清空历史。
- **笔记总结**：接入 DeepSeek，选择最近 7 天 / 1 个月 / 3 个月 / 半年 / 1 年 / 全部，一键生成总结与思考。
- **AI 标签优化**：为无标签笔记生成标签、按内容重新生成全部标签、精简小标签并清理空标签；支持**本地内容规则（无需 API Key）**与 **DeepSeek 逐条分析正文**两种方式，先生成清单预览再一键应用，清单可复制。
- **自动生成标签**：保存笔记时按内容自动添加一个标签：不超过 4 字、贴合内容、优先复用现有标签。
- **Key 配置与隐私**：DeepSeek API Key 只保存在本机、不写入备份；只有生成或提问时才发送所选范围的笔记；支持一键连通测试。
- **Plus 激活**：赞助并激活 Plus 后全局开放 AI 功能，未激活时入口自动隐藏。

### 🔍 回顾与发现
- **日历视图**：配合贡献**热力图**，日期筛选采用 iOS 滚轮样式；日历条目长按可删除 / 复制 / 分享，删除后移入回收站。
- **随机漫步**：随时随机翻出一条旧笔记；「回望」按月统计记录天数、字数与最常用的标签。
- **统计分析**：本月 / 本年 / 全部切换，新增笔记、活跃天数、标签总数、本周记录、近 6 周趋势与标签分布 Top N。
- **悬浮速记球**：开启后可悬浮在任意应用之上，点按即可速记，无需来回切换 App。

### 🎨 个性化与界面
- **风格主题**：默认、暗夜萤光、深海极光、柔雾晨光四套整包主题，一键切换。
- **6 种主题色**：森林绿、海洋蓝、活力橙、优雅紫、玫瑰粉、青碧色。
- **明暗模式**：浅色 / 深色 / 跟随系统；**正文字号**四档可调，全局生效。
- **图片查看**：支持双指缩放、拖动与双击缩放。
- **统一转场**：详情页等采用统一的弹出式转场动效。
- **三语切换**：简体中文、繁體中文与 English，应用内即时切换。

### 🔒 隐私与安全
- **隐私优先**：几乎不申请任何权限，所有数据牢牢保存在本地数据库。
- **生物识别锁**：指纹 / 人脸解锁保护笔记。
- **自动识别链接开关**：可关闭手机号、邮箱、网址的自动链接化。

### 🔄 同步、备份与导入导出
- **WebDAV**：备份与恢复到自己的私有云（坚果云、TeraCloud 等），配置可随时编辑。
- **S3 对象存储增量同步**：支持 AWS S3、Cloudflare R2、MinIO、阿里云 OSS、腾讯云 COS 等兼容服务；只上传新增或修改的笔记，附件按文件增量上传；支持应用正常退出时自动备份与每日备份次数上限；云端恢复拉取全部笔记合并到本地（云端较新才覆盖）；可查看云端统计并清空云端数据。
- **本地备份**：完整备份/恢复为紧凑 ZIP（含附件）。
- **导出**：支持 TXT（每条笔记一个文件）、Markdown（所有笔记合并为一个文件）与 HTML（导出为可在电脑浏览器打开的网页）。
- **导入**：支持 IdeaMemo / Flomo 的 HTML ZIP、Markdown / TXT，以及闪念笔记 Markdown ZIP。
- **局域网分享**：同一网络下用电脑浏览器直接查看手机上的笔记。
- **分享为图片**：任意笔记可生成精美分享卡片，笔记中的照片也可保存到本地。
- **接收系统分享**：其他 App 分享的文字可直接导入为一条新笔记。

### 🛠️ 技术栈
- Kotlin + Jetpack Compose（Material 3）+ Navigation Compose
- Room + Paging + DataStore + Hilt
- Coil、Markwon、kizitonwose Calendar、SaltUI
- Ktor（客户端 + 服务端，用于局域网分享）、sardine-android（WebDAV）、zt-zip
- OkHttp + kotlinx.serialization（DeepSeek AI）、自研 S3 客户端（S3Client / S3BackupManager）
- AndroidX Biometric、WorkManager、SplashScreen

## ✈️ 下载

[<img src="https://play.google.com/intl/en_us/badges/images/generic/en-play-badge.png"
     alt="Get it on Google Play"
     height="80">](https://play.google.com/store/apps/details?id=com.ldlywt.note)
[<img src="https://s1.ax1x.com/2023/01/12/pSu1a36.png" alt="Get it on GitHub" height="80">](https://github.com/ldlywt/IdeaMemo/releases/latest)     


## 🧑‍💻 从源码构建
- 安装 **Android Studio**（JDK 17 已内置），拉取本仓库后直接运行 `app` 模块即可。
- 命令行：`./gradlew :app:assembleDebug`（Windows 使用 `gradlew.bat`），编译要求 JDK 17、compileSdk 36（Android 16）。
- 最低支持 **Android 8.0（API 26）**。

## 🤝 贡献指南
欢迎贡献！请按照以下步骤进行贡献：
1. Fork 本仓库。
2. 创建一个新分支（git checkout -b feature-branch-name）。
3. 提交你的修改（git commit -am 'Add some feature'）。
4. 推送到分支（git push origin feature-branch-name）。
5. 创建一个 Pull Request。

## 🤗 鸣谢

该项目由 Compose 创建。该项目的部分代码源自优秀的开源项目。

**Open Source Projects**

- [ReadYou](https://github.com/Ashinch/ReadYou)
- [MoeMemosAndroid](https://github.com/mudkipme/MoeMemosAndroid)
- [Animius](https://github.com/lanlinju/Animius)
- [SaltUI](https://github.com/Moriafly/SaltUI)
- [memos](https://github.com/usememos/memos)
- ...

## 🧾 License
GNU GPL v3.0 © [IdeaMemo](https://github.com/ldlywt/IdeaMemo/blob/master/LICENSE)

您的star是我最大的动力，谢谢！ **🌟**

## ☕️ 捐助
可以给我买一杯咖啡，让我更有动力继续开发。也可以通过 KO-FI 支持我。

<a target="_blank" href="https://ko-fi.com/ldlywt"><img src="https://storage.ko-fi.com/cdn/kofi3.png?v=3" alt="Support me on Ko-fi" height="36" /></a>

<img src="https://github.com/user-attachments/assets/737f222d-cdf4-4091-b95d-9262e678b460" alt="支付宝收款码" width="163.8" height="245.7" style="margin-right: 200px;">

## ⭐ Star History

[![Star History Chart](https://star-history.dera.page/svg?repos=ldlywt/IdeaMemo&type=Date)](https://star-history.dera.page/#ldlywt/IdeaMemo&Date)
