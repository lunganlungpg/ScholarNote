# ScholarNote Development Status

Last updated: Milestone 2 Complete (`v0.3.0-notebook-engine`)

This file tracks verified, tested implementation progress vs. planned future milestones. Unimplemented features are never presented as active.

## Completed & Verified

### Baseline Phases 1 & 2 (`v0.2.0-phase2`)
- [x] Multi-module Clean Architecture + MVVM (`:app`, 8 `:core:*`, 5 `:feature:*`) with Room `2.6.1`, DataStore `1.1.1`, Hilt `2.52`, Compose Material 3
- [x] Offline-first persistence + DataStore user preferences
- [x] Clean White, Warm Paper, Midnight Ink, System themes + 6 accent ink palettes + adaptive `NavigationBar`/`NavigationRail`
- [x] Onboarding, Home Dashboard, Notebook Library, Global Search, Tools Roadmap, Settings

### Milestone 1 — Project Audit, Git Baseline & UI Polish (`v0.2.1-milestone1`)
- [x] Full codebase audit & enhancement roadmap in [docs/audit-report.md](docs/audit-report.md)
- [x] Android 13+ monochrome adaptive launcher icon (`ic_launcher_monochrome.xml`)
- [x] Home Dashboard live date/time header, Subject Shortcuts strip & Recently Edited notes section
- [x] Notebook Library Grid/List view toggle, multi-mode sorting (`Custom Order`, `Recently Opened`, `Last Modified`, `Newest Created`, `Title A–Z`) & instant current-folder filter

### Milestone 2 — Complete Notebook, Section & Page Database Architecture (`v0.3.0-notebook-engine`)
- [x] Full relational hierarchy in Room DB v2 (`Folder` -> `Notebook` -> `Section` -> `Page` -> `ContentBlock`, plus `Tag` & `NotebookTagCrossRef`)
- [x] Non-destructive Room migration (`MIGRATION_1_2`) preserving all v1 folders/notebooks/notes and backfilling starter sections, pages, and blocks
- [x] Notebook descriptions, structured `PageSizePreset` (`A4`, `Letter`, `A5`, `Square`, `16:9`), `ContentBlockType` (`RICH_TEXT`, `HANDWRITING`, `EQUATION`, `IMAGE`, `TABLE`, `DRAWING`, `SHAPE`, `ATTACHMENT`, `GRAPH`, `AUDIO_REF`) with UUID `stableKey`s
- [x] Recoverable Trash (`LibraryBucket.TRASH`): Move to Trash, Restore, Delete Forever, and Empty Trash
- [x] Upgraded Notebook Binder (`NotebookDetailScreen`): Section tabs, Page CRUD/duplicate/reorder/favorite, Page Blocks inspector & quick block creation, Notebook Tags management
- [x] Global Search expanded to cover matching Sections and Pages (including content block text)
- [x] Automated Robolectric Room migration (`1 -> 2`), ForeignKey cascade, Trash & ViewModel tests

---

## Upcoming Milestones (Prompt v2.0 Roadmap)

| Milestone | Scope | Status |
|---|---|---|
| Milestone 3 | Functional Rich Text Page Editor, Undo/Redo & Debounced Auto-Save / Recovery | Next |
| Milestone 4 | Goodnotes-Style Handwriting & Stylus Canvas (5 pens, lasso, eraser, caching, templates) | Planned |
| Milestone 5 | Offline Mathematical Equation & LaTeX Editor (`huarangmeng/latex` MIT native Compose) + Symbol Keyboard | Planned |
| Milestone 6 | Validated Advanced Statistics & Research Tables Workspace | Planned |
| Milestone 7 | Physics, Chemistry, Biology, Engineering, Agriculture Tools & Graphing Engine | Planned |
| Milestone 8 | PDF Research Workspace (view, highlight, ink annotations, bookmarks, export) | Planned |
| Milestone 9 | Offline FTS Search, Local Backup/Restore & Optional Sync Queue Contracts | Planned |
| Milestone 10 | Optional Opt-In AI Assistant Interfaces | Planned |
| Milestone 11 | Full QA, Stylus/Tablet Optimization & Performance Profiling | Planned |
| Milestone 12 | Beta & Signed Release APK Packaging (`v1.0.0-release`) | Planned |
