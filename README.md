<div align="center">
    <h1>IdeaMemo</h1>
    <p>A privacy-first, lightweight card-style note app built with Jetpack Compose.<br/>Organize inspiration with #tags — text, images, voice and Markdown, all kept on your own device by default.</p>
    <a target="_blank" href="https://github.com/ldlywt/IdeaMemo/blob/master/README-CN.md">简体中文</a>&nbsp;&nbsp;|&nbsp;&nbsp;  English&nbsp;&nbsp;</p>
    <br/>
    <img src="screenshots/promo/en/overview.jpg" alt="IdeaMemo feature overview" width="100%" />
    <br/>
    <br/>
</div>

## 🖌️ Screenshots

<div>
    <img src="screenshots/1.jpg" width="32.2%" alt="Note cards & Markdown" />
    <img src="screenshots/4.jpg" width="32.2%" alt="AI dashboard" />
    <img src="screenshots/2.jpg" width="32.2%" alt="Note detail & reading view" />
</div>
<div>
    <img src="screenshots/3.jpg" width="32.2%" alt="Markdown editor & image wall" />
    <img src="screenshots/6.jpg" width="32.2%" alt="Statistics & trends" />
    <img src="screenshots/7.jpg" width="32.2%" alt="Import/export, WebDAV & S3 sync" />
</div>
<div align="center">
    <img src="screenshots/5.jpg" width="32.2%" alt="Settings, floating memo & themes" />
</div>


| Capture ideas in a tap | Markdown editing | AI assistant | Stats & heatmap | Your data stays yours |
|---|---|---|---|---|
| ![Capture](screenshots/promo/en/1.jpg) | ![Markdown](screenshots/promo/en/2.jpg) | ![AI](screenshots/promo/en/3.jpg) | ![Stats](screenshots/promo/en/4.jpg) | ![Privacy](screenshots/promo/en/5.jpg) |

## ✨ Features

**IdeaMemo** is a lightweight Android card-note app, organized around #TAG. Record text, images and voice as Markdown-rendered cards — all data stays on your own device by default.

### 📝 Notes & Organization
- **Card notes**: mixed text and images, optional note **titles**, rendered in Markdown.
- **Voice notes**: record audio right in the app; a unified player card is shown on the home, calendar and detail pages — tap to play.
- **Tag system**: index notes with #TAG; a dedicated tag list page, clickable tag row on the home page and a tag cloud in the sidebar. Set a **default tag** (only auto-added when you haven't typed any `#tag`), and sort tags by recent use or pinyin.
- **Search**: full-text search bar right on the home page, with saved search history (flow chips, up to 4 rows).
- **Gallery mode**: a Xiaohongshu-style waterfall feed for notes with images.
- **Comments**: reply right below a note on its detail page; comment items tap through to the parent note, and a **standalone comment card** can be shown on the home page.
- **Multi-select & Recycle Bin**: batch select and move notes to the recycle bin on the home page; the redesigned recycle bin lets you restore, delete permanently or empty it entirely.
- **Unified top navigation**: a top 「Notes / AI」 segmented switch with a floating input bar; the bottom navigation bar is gone, leaving more room for content.

### 🤖 AI Assistant (IdeaMemo Pro / Plus)
- **AI dashboard**: weekly notes / tags / pending tasks at a glance; AI insights surface weekly trends and untagged notes; quick actions for monthly review, weekly summary, todo digest and tag cleanup; plus a tag task center and an **auto-tag** switch.
- **AI chat**: talk to your notes like a chat — answers are based only on notes in the selected range; chat history is stored locally and can be resumed, restarted or cleared anytime.
- **Note summaries**: powered by DeepSeek — pick the last 7 days, 1 month, 3 months, half a year, 1 year or all notes and generate a summary automatically.
- **AI tag tools**: generate tags for untagged notes, regenerate tags from note content, or simplify small tags and clean up empty ones. Works with either **local content rules (no API key)** or **DeepSeek content analysis**; review the list first, then apply, and copy the list if needed.
- **Auto-tag on save**: optionally add one tag automatically when saving a note — up to 4 characters, matched to content, reusing existing tags first.
- **Key setup & privacy**: the DeepSeek API Key is stored only on this device and never included in backups; notes are sent only when you generate or ask, and only those in the selected range; one-tap connection test included.
- **Plus activation**: after sponsoring and activating Plus, AI features are unlocked app-wide — entries stay hidden until activated.

### 🔍 Review & Rediscovery
- **Calendar view** with a contribution **heatmap** and iOS-style wheel date filtering. Long-press a calendar entry to delete / copy / share; deleted entries go to the recycle bin.
- **Random Walk**: resurface a random note whenever you have a spare moment; **Lookback** summarizes monthly record days, word count and most-used tags.
- **Statistics**: switch between this month / this year / all time — new notes, active days, total tags, weekly records, last-6-weeks trend and top tag distribution.
- **Floating quick memo**: a floating ball over any app — tap it to jot down a note without switching apps.

### 🎨 Personalization & UI
- **Style themes**: Default, Night Glow, Deep Sea and Soft Mist — four complete color packs, switchable in one tap.
- **6 accent colors**: forest green, ocean blue, vibrant orange, elegant purple, rose pink and teal.
- **Light / dark / follow-system** modes, with four adjustable font sizes applied app-wide.
- **Image viewer**: pinch to zoom, drag to pan and double-tap to zoom.
- **Unified transitions**: a consistent pop-up page transition across detail pages and more.
- In-app language switching: English, 简体中文, 繁體中文.

### 🔒 Privacy & Safety
- **Privacy first**: almost no permissions required — all data stays in your local database.
- **Biometric lock**: protect your notes with fingerprint/face unlock.
- **Auto-link toggle**: optionally stop phone numbers, emails, and URLs from being linkified.

### 🔄 Sync, Backup & Import/Export
- **WebDAV**: backup & restore to your own private cloud (Jianguoyun, TeraCloud and other standard WebDAV services), with editable config.
- **S3 object storage (incremental sync)**: works with AWS S3, Cloudflare R2, MinIO, Aliyun OSS, Tencent COS and other compatible services. Only new or changed notes are uploaded; attachments are uploaded incrementally per file. Supports auto-backup on normal app exit with a daily limit, cloud restore that merges into local data (cloud wins only when newer), plus cloud stats and cloud data cleanup.
- **Local backup**: full backup/restore as a compact ZIP (attachments included).
- **Export** notes as TXT (one file per note), Markdown (all notes merged into one file) or HTML (viewable in a desktop browser).
- **Import** IdeaMemo / Flomo HTML ZIP, Markdown / TXT, and Markdown ZIP from other note apps.
- **LAN share**: view your phone's notes from a computer browser on the same network.
- **Share as image**: turn any note into a beautiful share card, and save note photos to local storage.
- **Receive system shares**: text shared from other apps can be imported directly as a new note.

### 🛠️ Tech Stack
- Kotlin + Jetpack Compose (Material 3) + Navigation Compose
- Room + Paging + DataStore + Hilt
- Coil, Markwon, kizitonwose Calendar, SaltUI
- Ktor (client & server for LAN share), sardine-android (WebDAV), zt-zip
- OkHttp + kotlinx.serialization (DeepSeek AI), in-house S3 client (S3Client / S3BackupManager)
- AndroidX Biometric, WorkManager, SplashScreen

## ✈️ Download

[<img src="https://play.google.com/intl/en_us/badges/images/generic/en-play-badge.png"
     alt="Get it on Google Play"
     height="80">](https://play.google.com/store/apps/details?id=com.ldlywt.note)
[<img src="https://s1.ax1x.com/2023/01/12/pSu1a36.png" alt="Get it on GitHub" height="80">](https://github.com/ldlywt/IdeaMemo/releases/latest)     


## 🧑‍💻 Build from Source
- Install **Android Studio** (bundled JDK 17), open this repo, and run the `app` module directly.
- Or from the command line: `./gradlew :app:assembleDebug` (`gradlew.bat` on Windows). Building requires JDK 17 and compileSdk 36 (Android 16).
- Minimum supported version is **Android 8.0 (API 26)**.

## 🤝 How to contribute
- **Feel free to contribute code**, but please don't mention simple fix code!
- **Share your ideas and suggestions.** If you're missing a feature or have an interesting idea, feel free to create a new *Issue*.
- **Report bugs.** Encountered a crash or something went wrong? Create a new *Issue* with as much detail as possible.
- **Enjoy the app.** The best contribution is simply using and enjoying the app I spent so much time on!

## 🌍 Translation
Multi-language translation is done by AI, there may be errors, please point them out. Thanks!

## 🤗 Thanks
This project was created with Compose. Some of the project's code is derived from excellent open-source projects.

I'll gradually improve it, but the power of one person is limited. Pull requests are welcome.

- [ReadYou](https://github.com/Ashinch/ReadYou)
- [MoeMemosAndroid](https://github.com/mudkipme/MoeMemosAndroid)
- [Animius](https://github.com/lanlinju/Animius)
- [SaltUI](https://github.com/Moriafly/SaltUI)
- [memos](https://github.com/usememos/memos)
- ...

## 🧾 License
GNU GPL v3.0 © [IdeaMemo](https://github.com/ldlywt/IdeaMemo/blob/master/LICENSE)

Your star is my biggest motivation! **🌟**

## ☕️ Donate
IdeaMemo is free and open source, developed in my spare time. If it has been helpful, feel free to buy me a coffee — it keeps me motivated to fix bugs and add features. You can also support me via KO-FI.

<a target="_blank" href="https://ko-fi.com/ldlywt"><img src="https://storage.ko-fi.com/cdn/kofi3.png?v=3" alt="Support me on Ko-fi" height="36" /></a>

<img src="https://github.com/user-attachments/assets/737f222d-cdf4-4091-b95d-9262e678b460" alt="Alipay QR code" width="163.8" height="245.7" style="margin-right: 200px;">

## ⭐ Star History

[![Star History Chart](https://star-history.dera.page/svg?repos=ldlywt/IdeaMemo&type=Date)](https://star-history.dera.page/#ldlywt/IdeaMemo&Date)
