# Changelog

## [Unreleased - Milestone 1] - Project Audit, Git Baseline & UI Polish

### Added
- Existing project audit & enhancement roadmap ([docs/audit-report.md](docs/audit-report.md)), Git tag `v0.2.0-phase2`, and safety branch `backup/phase2-baseline`.
- Live date/time header, interactive Subject Shortcuts shelf, and Recently Edited notes section on Home Dashboard.
- Notebook Library Grid/List view toggle, multi-mode sorting (`Custom Order`, `Recently Opened`, `Last Modified`, `Newest Created`, `Title A–Z`), and instant current-folder search filter.
- Monochrome launcher icon (`ic_launcher_monochrome.xml`) for Android 13+ themed icons and `mipmap-anydpi` cleanup.

## [0.2.0-phase2] - Phase 1 & Phase 2 Baseline

### Added
- Multi-module Android Clean Architecture (`:app`, `:core:*`, `:feature:*`) configured with Gradle 8.9, AGP 8.5.2, Kotlin 2.0.20, Compose BOM 2024.09.03, Hilt 2.52, and Room 2.6.1.
- Offline-first Room schema for nested `folders`, `notebooks`, and `notes`, backed by DataStore Preferences and `LocalStorageManager`.
- `ScholarNoteTheme` supporting Clean White (Light), Warm Paper, Midnight Ink (Dark), System mode, and 6 academic accent color presets.
- Vector Canvas cover artwork (`6` styles) and academic paper template previews (`Blank`, `Ruled`, `Dotted`, `Grid`, `Cornell`, `Music`, `Math Graph`).
- Onboarding screen, Goodnotes-style Home Dashboard, hierarchical Notebooks Library & Binder Detail view, Global Search, honest Tools Roadmap hub, and Settings.
- GitHub Actions CI workflow running lint, unit tests, and debug APK assembly.
