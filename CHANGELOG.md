# Changelog

[简体中文](CHANGELOG-CN.md)

## v4.0.1 (2026-12-27)

Full diff: [v4.0.0...v4.0.1](https://github.com/ldlywt/IdeaMemo/compare/v4.0.0...v4.0.1)

### ✨ Added

- **GitHub Actions build & release workflow**: manual dispatch with a selectable target (Android APK by default, or Desktop / All), plus automatic GitHub Release publishing on `v*` tags (signed APK, Windows portable zip, EXE, MSI).
- **One-click database wipe on desktop**: new red action under Settings → Security, with confirmation dialog; clears all tables and application attachment files.
- **Desktop follow-ups ("追记") section**: displays mobile comment/follow-up notes at the end of a note and lets you add new ones.
- **Contributing & release guide**: `RELEASE.md` covering branch conventions, local builds and signing, Actions secrets, and release steps.
- **Bilingual changelog**: `CHANGELOG.md` / `CHANGELOG-CN.md`.

### 🐛 Fixed

- Fixed desktop `LazyColumn` duplicate-key crashes caused by duplicated `#` tag prefixes; legacy tags are now canonicalized and deduplicated.
- Fixed desktop cursor-out-of-bounds crashes (`offset(...) is out of bounds`) caused by Markdown visual transformations; switched to equal-length zero-width transformations and improved long-note scanning performance.
- Fixed unclear WebDAV 401/403 authentication errors; the account dialog now tests the connection before saving.
- Fixed HTML backup import/export dropping `parent_note_id`, which caused mobile comments/follow-ups to disappear on desktop (old backups remain compatible; notes are deduplicated by original ID and relationships restored).
- Fixed Android compilation issues (pointer-button platform abstraction, `NoteCard` conditional parentheses, `@Composable` string resources in the AI screen) and the first-launch Room database lock on desktop.
- Fixed initial CI failures: removed an IDE-generated daemon JVM constraint, worked around `sdkmanager` SIGPIPE under `pipefail`, and restored the executable bit on `gradlew`.

### 🔧 Build & packaging changes

- Bumped the version to `4.0.1` in three places: `app/build.gradle.kts` (`versionCode = 401`, `versionName = "4.0.1"`), `desktopApp/build.gradle.kts` (`packageVersion = "4.0.1"`), and `PlatformUi.jvm.kt` (desktop About screen).
- Release signing now prefers environment variables `KEYSTORE_FILE` / `KEY_ALIAS` / `KEY_PASSWORD` / `STORE_PASSWORD`, falls back to `local.properties`, and skips release signing when neither is present. CI restores the keystore from four encrypted repository secrets; private key files are never committed.
- Added `.github/workflows/build.yml` and synced it to the GitHub default branch `master` (manual triggers and tag releases are only read from the default branch). Manual runs build Android APK only by default; choose `desktop` or `all` on demand. Tagged releases still publish both Android and Windows artifacts.
- Removed the hardcoded local proxy `127.0.0.1:7890` from `gradle.properties`; local proxy settings now live only in the user-level `~/.gradle/gradle.properties` so CI is unaffected.
- Deleted the accidentally committed `gradle/gradle-daemon-jvm.properties` (forced a local JetBrains JDK 21 toolchain unavailable in CI) and added it to `.gitignore`.
- Restored the executable mode (`100755`) on `gradlew` and switched the workflow to `bash ./gradlew`.
- `desktopApp/build.gradle.kts` jpackage JDK detection now recognizes both `bin/jpackage` and `bin/jpackage.exe`.
- Android SDK 36 installation uses the runner's preinstalled `sdkmanager` instead of `setup-android@v3` license prompts.
- Synced local IDE project settings: JDK 17 bytecode/language level and the full KMP module list.
