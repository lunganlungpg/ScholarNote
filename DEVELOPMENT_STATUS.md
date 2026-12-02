# ScholarNote Development Status

Last updated: Milestone 1 Complete (on top of `v0.2.0-phase2`)

This file tracks verified, tested implementation progress vs. planned future milestones. Unimplemented features are never presented as active.

## Completed & Verified

### Baseline Phases 1 & 2 (`v0.2.0-phase2`)
- [x] Multi-module Clean Architecture + MVVM (`:app`, 8 `:core:*`, 5 `:feature:*`) with Room `2.6.1`, DataStore `1.1.1`, Hilt `2.52`, Compose Material 3
- [x] Offline-first persistence (`FolderEntity`, `NotebookEntity`, `NoteEntity`) + DataStore user preferences
- [x] Light (`Clean White`), `Warm Paper`, Dark (`Midnight Ink`), System themes + 6 accent palettes + responsive `NavigationBar`/`NavigationRail`
- [x] Onboarding, Home Dashboard, Notebook Library (covers, paper templates, nested folders/breadcrumbs, archive/duplicate/reorder/delete), Binder Detail, Global Search, Tools Roadmap, Settings

### Milestone 1 — Project Audit, Git Baseline & UI Polish
- [x] Full existing codebase audit & enhancement roadmap documented in [docs/audit-report.md](docs/audit-report.md)
- [x] Baseline Git tag `v0.2.0-phase2` and safety branch `backup/phase2-baseline`
- [x] Android 13+ monochrome adaptive launcher icon (`ic_launcher_monochrome.xml`) and `mipmap-anydpi` cleanup
- [x] Home Dashboard enhancements: live formatted date/time header, interactive Subject Shortcuts shelf, and `Recently Edited` notes section
- [x] Notebook Library enhancements: Grid / List view switcher (`NotebookCard` & `NotebookListRow`), multi-mode Sort menu (`Custom Order`, `Recently Opened`, `Last Modified`, `Newest Created`, `Title A–Z`), and instant current-folder search filter

---

## Upcoming Milestones (Prompt v2.0 Roadmap)

| Milestone | Scope | Status |
|---|---|---|
| Milestone 2 | Complete Notebook -> Section -> Page -> Content Block DB architecture, Room `v1 -> v2` migration, Tags & Trash | Next |
| Milestone 3 | Functional Rich Text Page Editor, Undo/Redo & Debounced Auto-Save / Recovery | Planned |
| Milestone 4 | Goodnotes-Style Handwriting & Stylus Canvas (5 pens, lasso, eraser, caching, templates) | Planned |
| Milestone 5 | Offline Mathematical Equation & LaTeX Editor + Symbol Keyboard | Planned |
| Milestone 6 | Validated Advanced Statistics & Research Tables Workspace | Planned |
| Milestone 7 | Physics, Chemistry, Biology, Engineering, Agriculture Tools & Graphing Engine | Planned |
| Milestone 8 | PDF Research Workspace (view, highlight, ink annotations, bookmarks, export) | Planned |
| Milestone 9 | Offline FTS Search, Local Backup/Restore & Optional Sync Queue Contracts | Planned |
| Milestone 10 | Optional Opt-In AI Assistant Interfaces | Planned |
| Milestone 11 | Full QA, Stylus/Tablet Optimization & Performance Profiling | Planned |
| Milestone 12 | Beta & Signed Release APK Packaging (`v1.0.0-release`) | Planned |
