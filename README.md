<div align="center">

<img src="fastlane/metadata/android/en-US/images/icon.png" width="96" alt="IdeaMemo icon" />

# IdeaMemo

**Capture every idea in a tap.**

A privacy-first, lightweight card-notes app — organize thoughts with #tags, mix text, images, voice and Markdown, and keep your data on your own device.

English | [简体中文](README-CN.md)

[![GitHub stars](https://img.shields.io/github/stars/ldlywt/IdeaMemo?style=flat-square&color=e0651a)](https://github.com/ldlywt/IdeaMemo/stargazers)
[![Release](https://img.shields.io/github/v/release/ldlywt/IdeaMemo?style=flat-square&color=e0651a)](https://github.com/ldlywt/IdeaMemo/releases/latest)
[![License](https://img.shields.io/badge/license-GPL--3.0-blue?style=flat-square)](LICENSE)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3ddc84?style=flat-square&logo=android&logoColor=white)](#-download)

### ⬇️ Download

<a href="https://play.google.com/store/apps/details?id=com.ldlywt.note"><img src="https://play.google.com/intl/en_us/badges/images/generic/en-play-badge.png" alt="Get it on Google Play" height="64" /></a>
<a href="https://github.com/ldlywt/IdeaMemo/releases/latest"><img src="https://s1.ax1x.com/2023/01/12/pSu1a36.png" alt="Get the APK on GitHub" height="64" /></a>

**[🇨🇳 Mainland China direct](https://idememo-apk-download.app.workbuddy.host/?sharecode=JQEC5BSCZ6&shareId=365f6655f3f2419db78709661ac8eabf)** · [🌐 Website](https://ldlywt.github.io/)

<img src="screenshots/promo/en/overview-v420.jpg" alt="IdeaMemo feature overview" width="100%" />

</div>

## ✨ Why IdeaMemo

| | |
|---|---|
| ⚡ **Fast** | Open and write; a floating quick-note ball captures ideas over any app without breaking your flow |
| 🏷️ **No filing needed** | Type a `#tag` and it is organized — tag page, search and sidebar tag cloud find it again |
| 📝 **WYSIWYG Markdown** | Rendered editing with no syntax noise, stored as plain `.md`, with a format toolbar and tag suggestions |
| 🤖 **AI that reviews with you** | AI Insights, a letter to your past-year self, monthly reviews, todo sorting, auto-tagging; free Zhipu GLM key or your own DeepSeek key, stored only on-device |
| 🔒 **Your data stays yours** | No account, local-first, biometric lock; back up to your own WebDAV / S3 |
| 🎨 **Made to look good** | Light-gray canvas, white cards, 5 accent colors, dark mode, 3 languages |

<div align="center">
<img src="screenshots/promo/en/1-v420.jpg" width="32%" alt="Capture in a tap" />
<img src="screenshots/promo/en/3-v420.jpg" width="32%" alt="AI assistant" />
<img src="screenshots/promo/en/5-v420.jpg" width="32%" alt="Your data stays yours" />
</div>

## 📋 Features

**Capture** — Chat-style home (bottom icon nav: Chat / List / AI / Sync; message bubbles with a bottom composer that tucks away while scrolling; images attach above the composer and send together with text) · Card notes (optional titles, text + images) · Voice notes · Rendered Markdown editing · Floating quick-note ball · Receive system shares · Note comments · Multi-select & recycle bin

**Organize & look back** — #Tag system (default tags, pinyin sorting, duplicate tags auto-merged) · Full-text search · Gallery waterfall · Calendar + heatmap · Random stroll & look-back · Insights page (record profile, narrative cards, trends, 26-week heatmap, tag word cloud, composition, time-of-day distribution, personal records)

**AI assistant (Kindling Plan)** — 2026 Annual Report (8-page year-in-notes) · AI hub (chat list, weekly summary, Q&A sorting) · AI Insights (dark-brown envelope opens into a deep report over the last 30 / 90 / 180 / 365 days) · A letter to your past-year self (envelope animation, shareable as a long image) · Old-note reunion · Monthly review · Todo sorting · Tag organizing & auto-tagging · Quick-note triage · Screenshot-to-card · Semantic search · Related notes · Daily echo · Skill workshop · Theme threads · Memory profile · Free Zhipu GLM key or your own DeepSeek key, stored only on-device; unconfigured users are guided to AI setup first

**Data ownership** — WebDAV backup/restore · S3 incremental sync (AWS S3 / R2 / MinIO / OSS / COS) · Phone–desktop data sync (Kindling Plan benefit) · Local ZIP backup · Export Markdown / TXT / HTML · Import from Flomo and more · LAN sharing · Share as image (including advanced share posters)

## 🚧 In development (dev branch, not yet released)

The next release (4.2.0) is in device testing on the `dev` branch:

- 🎨 **New look**: light-gray canvas with white cards, minimal line icons, a text-free four-icon bottom nav (Chat / List / AI / Sync) and 5 accent colors (warm orange by default); theme and dark-mode switches apply instantly.
- 💬 **Chat-style home**: message bubbles with a unified composer; long notes collapse to 12 lines with a "Read more" button, and the top bar / tag row / composer tuck away while scrolling so content gets the screen.
- 🤖 **AI hub + 8 new AI features**: annual report, letter to your past-year self, AI Insights, quick-note triage, screenshot-to-card, semantic search, related notes, daily echo, Skill workshop, theme threads and a memory profile — all part of the Kindling Plan, powered by a free Zhipu GLM key or your own DeepSeek key, stored only on-device.
- 🔥 **Kindling Plan**: Donation Support / Co-creator Plan (¥29.9, thank-you wall and data-migration help) / Share Support — any of the three unlocks all benefits; the page is gray before unlocking and turns kindling-red after.
- 📊 **Insights**: record profile, narrative cards, trends, a 26-week heatmap, tag word cloud, composition, time-of-day distribution and personal records.
- 🔄 **Phone–desktop sync**: the same WebDAV / S3 account keeps phone and desktop in sync — pull on launch, push on exit, conflicts keep both copies.

## 🛠️ Build from source

```bash
./gradlew :app:assembleDebug   # use gradlew.bat on Windows
```

Requires JDK 17 and compileSdk 36; minimum Android 8.0 (API 26). Stack: Kotlin + Jetpack Compose (Material 3), Room, Hilt, Coil, Markwon, Ktor.

## 🤝 Contributing

Issues and PRs are welcome: fork this repo → create a branch → commit your changes → open a Pull Request.

Thanks to: [ReadYou](https://github.com/Ashinch/ReadYou) · [MoeMemosAndroid](https://github.com/mudkipme/MoeMemosAndroid) · [Animius](https://github.com/lanlinju/Animius) · [SaltUI](https://github.com/Moriafly/SaltUI) · [memos](https://github.com/usememos/memos)

## ☕️ Support

<a href="https://ko-fi.com/ldlywt"><img src="https://storage.ko-fi.com/cdn/kofi3.png?v=3" alt="Support me on Ko-fi" height="36" /></a>

## 🧾 License

[GNU GPL v3.0](LICENSE) © IdeaMemo

<div align="center">

**Your star is my biggest motivation ⭐**

[![Star History Chart](https://star-history.dera.page/svg?repos=ldlywt/IdeaMemo&type=Date)](https://star-history.dera.page/#ldlywt/IdeaMemo&Date)

</div>
