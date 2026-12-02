# Changelog

## [0.2.0-phase2] - Phase 1 & Phase 2 Baseline

### Added
- Multi-module Android Clean Architecture (`:app`, `:core:*`, `:feature:*`) configured with Gradle 8.9, AGP 8.5.2, Kotlin 2.0.20, Compose BOM 2024.09.03, Hilt 2.52, and Room 2.6.1.
- Offline-first Room schema for nested `folders`, `notebooks`, and `notes`, backed by DataStore Preferences and `LocalStorageManager`.
- `ScholarNoteTheme` supporting Clean White (Light), Warm Paper, Midnight Ink (Dark), System mode, and 6 academic accent color presets.
- Vector Canvas cover artwork (`6` styles) and academic paper template previews (`Blank`, `Ruled`, `Dotted`, `Grid`, `Cornell`, `Music`, `Math Graph`).
- Onboarding screen, Goodnotes-style Home Dashboard, hierarchical Notebooks Library & Binder Detail view, Global Search, honest Tools Roadmap hub, and Settings.
- GitHub Actions CI workflow running lint, unit tests, and debug APK assembly.
