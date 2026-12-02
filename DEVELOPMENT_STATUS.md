# ScholarNote Development Status

Last updated: Phase 2 Baseline (`v0.2.0-phase2`)

This file tracks verified, tested implementation progress vs. planned future phases. Unimplemented features are never presented as active.

## Completed & Verified

### Phase 1 — Foundation & Architecture
- [x] Multi-module Gradle setup (`:app`, 8 `:core:*` modules, 5 `:feature:*` modules) with Version Catalog (`gradle/libs.versions.toml`)
- [x] Strict offline-first persistence layer: Room Database (`FolderEntity`, `NotebookEntity`, `NoteEntity`), DAOs, and transactional repository (`OfflineFirstScholarRepository`)
- [x] DataStore Preferences (`UserPreferencesDataSource`) for theme mode, accent ink, researcher name, default paper template, recent searches, and opt-in toggles
- [x] Local disk measurement (`LocalStorageManager`) without requiring network or cloud credentials
- [x] Material 3 Design System (`ScholarNoteTheme`) with Light, Dark, Warm Paper, and System modes plus 6 accent palettes and vector paper/cover artwork Canvas components

### Phase 2 — Premium UI, Dashboard, Library, Navigation & Search
- [x] First-launch Welcome & Onboarding experience (blank desk vs. Room-backed starter academic workspace)
- [x] Goodnotes-style Dashboard (`HomeRoute`) with recent notebooks, favorite notebooks, pinned notes, recent notes, discipline filter chips, Quick Create actions, and storage card
- [x] Notebook Library (`NotebooksRoute`) with hierarchical folders/subfolders, breadcrumbs, responsive adaptive grid, custom cover styles & paper templates, duplicate, reorder, rename, archive, and confirmed deletion
- [x] Notebook Binder detail screen (`NotebookDetailRoute`) with persistent note creation, metadata inspection, pin/favorite/delete
- [x] Global offline search (`SearchRoute`) with debounced Room queries, saved recent searches, and discipline shortcuts
- [x] Responsive `NavigationBar` (phones) + `NavigationRail` (tablets) across Home, Notebooks, Search, Tools, Settings
- [x] Honest Tools roadmap hub (`ToolsRoute`) and working Settings (`SettingsRoute`)

---

## Upcoming Phases

| Phase | Scope | Status |
|---|---|---|
| Phase 3 | Rich Text Note Editor & Auto-Save (blocks, checklists, tables, headings, debounce recovery) | Planned |
| Phase 4 | Handwriting & Stylus Canvas (pen engines, pressure, palm rejection, lasso, undo/redo, page templates) | Planned |
| Phase 5 | Multi-Page Infinite Canvas, Page Management & Open Notebook Tabs | Planned |
| Phase 6 | Mathematics, Visual & LaTeX Equation Engine & Statistics Toolkit | Planned |
| Phase 7 | Science Workspaces (Physics units/constants, Chemistry equations/periodic table, Biology diagrams) | Planned |
| Phase 8 | Graphing Module & PDF Document Import/Ink Annotation/Export | Planned |
| Phase 9 | Search Indexing Enhancements, Tags, Bookmarks & Local Backup Export | Planned |
| Phase 10 | Optional Cloud Sync & Optional AI Study Assistant (strictly opt-in) | Planned |
| Phase 11 | Tablet Multi-Window, Stylus Hardware Tuning & Performance Profiling | Planned |
| Phase 12 | End-to-End QA, Release Signing Configuration & Final APK Packaging | Planned |
