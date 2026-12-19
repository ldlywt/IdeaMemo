<div align="center">
    <h1>IdeaMemo</h1>
    <p>A lightweight card-style note app built with Jetpack Compose. Your notes stay local or on your own WebDAV.</p>
    <a target="_blank" href="https://github.com/ldlywt/IdeaMemo/blob/master/README-CN.md">简体中文</a>&nbsp;&nbsp;|&nbsp;&nbsp;  English&nbsp;&nbsp;</p>
    <img src="https://s21.ax1x.com/2025/02/15/pEK8AXT.md.jpg"/>
    <br/>
    <br/>
</div>

## 🖌️ Screenshots

<div>
    <img src="screenshots/en/home.png" width="32.2%" alt="Note list" />
    <img src="screenshots/en/gallery.png" width="32.2%" alt="Gallery waterfall" />
    <img src="screenshots/en/detail.png" width="32.2%" alt="Note detail & comments" />
</div>
<div>
    <img src="screenshots/en/ai.png" width="32.2%" alt="AI Summary" />
    <img src="screenshots/en/drawer.png" width="32.2%" alt="Navigation drawer" />
    <img src="screenshots/en/settings.png" width="32.2%" alt="Settings" />
</div>

## ✨ Features

**IdeaMemo** is a lightweight Android card-note app, organized around #TAG. Record text, images and voice as Markdown-rendered cards — all data stays on your own device by default.

### 📝 Notes & Organization
- **Card notes**: mixed text and images, optional note **titles**, rendered in Markdown.
- **Voice notes**: record audio right in the app; a unified player card is shown on the home, calendar and detail pages — tap to play.
- **Tag system**: index notes with #TAG; a dedicated tag list page and clickable tag row on the home page. Set a **default tag** (only auto-added when you haven't typed any `#tag`), and sort tags by recent use or pinyin.
- **Search**: full-text search bar right on the home page, with saved search history (flow chips, up to 4 rows).
- **Gallery mode**: a Xiaohongshu-style waterfall feed for notes with images.
- **Multi-select**: batch select and move notes to the recycle bin on the home page.
- **Comments**: reply right below a note on its detail page; comment items tap through to the parent note.
- **Recycle Bin**: deleted notes are soft-deleted into a recycle bin — restore them, delete permanently, or empty it entirely.

### 🤖 AI Summary (IdeaMemo Pro / Plus)
- **Note summaries**: powered by DeepSeek — pick the last 7 days, 1 month, 3 months or half year and generate a summary automatically.
- **Ask your own question**: type anything; AI answers using only the notes in the selected range, without making things up.
- **Key setup & test**: enter your DeepSeek API Key on the AI Summary page, save / replace / remove it, and run a **one-tap connection test**.
- **Privacy**: the key is stored only on this device and never included in backups; notes are sent only when you tap Generate, and only those in the selected range.
- **Plus activation**: after sponsoring and activating Plus, AI features are unlocked app-wide — the AI Summary entry appears both as the second item in the sidebar and as an icon in the home top bar, and stays hidden until activated.

### 🔍 Review & Rediscovery
- **Calendar view** with a contribution **heatmap** and iOS-style wheel date filtering. Long-press a calendar entry to delete / copy / share; deleted entries go to the recycle bin.
- **Random Walk**: resurface a random note whenever you have a spare moment.
- **Statistics**: days recorded, note count, character count, media count and tag count at a glance.
- **Floating quick memo**: a floating ball over any app — tap it to jot down a note without switching apps; toggle it on/off anytime in Settings.

### 🎨 Personalization
- Material 3 **dynamic color**, light/dark themes, and a system DayNight mode.
- Adjustable **font size** (small / standard / large / extra large), applied app-wide.
- In-app language switching: English, 简体中文, 繁體中文.
- Exit-confirmation dialog on the home page to prevent accidental exits.

### 🔒 Privacy & Safety
- **Privacy first**: almost no permissions required — all data stays in your local database.
- **Biometric lock**: protect your notes with fingerprint/face unlock.
- **Auto-link toggle**: optionally stop phone numbers, emails, and URLs from being linkified.

### 🔄 Backup, Sync & Import/Export
- **WebDAV** backup & restore to your own private cloud, with editable config.
- **Local backup**: full backup/restore as a compact ZIP (attachments included, ~50% smaller than before).
- **Export** notes as Markdown / TXT / HTML, remembering the last export location.
- **Import** Markdown / TXT (multi-note Markdown exported by IdeaMemo is auto-split) and HTML backups.
- **LAN share**: view your phone's notes from a computer browser on the same network.
- **Share as image**: turn any note into a beautiful share card, and save note photos to local storage.
- **Receive system shares**: text shared from other apps can be imported directly as a new note.

### 🛠️ Tech Stack
- Kotlin + Jetpack Compose (Material 3) + Navigation Compose
- Room + Paging + DataStore + Hilt
- Coil, Markwon, kizitonwose Calendar, SaltUI
- Ktor (client & server for LAN share), sardine-android (WebDAV), zt-zip
- OkHttp + kotlinx.serialization (DeepSeek AI summary)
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
