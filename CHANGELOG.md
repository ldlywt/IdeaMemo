# Changelog

[简体中文](CHANGELOG-CN.md)

## v4.0.1

### ✨ Added

- Desktop follow-ups section at the end of a note: view and add mobile comments / follow-ups.
- One-click database wipe in desktop Settings (with confirmation, also clears attachments).
- Automated builds and releases via GitHub Actions.

### 🐛 Fixed

- Fixed mobile comments / follow-ups disappearing on desktop.
- Fixed desktop crashes caused by duplicate tags, with automatic cleanup of existing tags.
- Fixed desktop cursor-out-of-bounds crashes caused by Markdown symbols, and improved long-note editing performance.
- Fixed unclear WebDAV 401 / 403 errors and added a connection check before saving settings.
- Fixed the database failing to open on the first desktop launch.
