# ScholarNote Development Status

Last updated: Milestone 4 Complete (`v0.5.0-handwriting-engine`)

This file tracks verified, tested implementation progress vs. planned future milestones. Unimplemented features are never presented as active.

## Completed & Verified

### Baseline Phases 1 & 2 (`v0.2.0-phase2`)
- [x] Multi-module Clean Architecture + MVVM (`:app`, 8 `:core:*`, `:feature:*`) with Room `2.6.1`, DataStore `1.1.1`, Hilt `2.52`, Compose Material 3
- [x] Clean White, Warm Paper, Midnight Ink, System themes + 6 accent ink palettes + adaptive `NavigationBar`/`NavigationRail`
- [x] Onboarding, Home Dashboard, Notebook Library, Global Search, Tools Roadmap, Settings

### Milestone 1 — Project Audit, Git Baseline & UI Polish (`v0.2.1-milestone1`)
- [x] Full codebase audit & enhancement roadmap in [docs/audit-report.md](docs/audit-report.md)
- [x] Android 13+ monochrome adaptive launcher icon (`ic_launcher_monochrome.xml`)
- [x] Home Dashboard live date/time header, Subject Shortcuts strip & Recently Edited notes section
- [x] Notebook Library Grid/List view toggle, multi-mode sorting & instant filter

### Milestone 2 — Complete Notebook, Section & Page Database Architecture (`v0.3.0-notebook-engine`)
- [x] Relational Room DB v2 (`Folder` -> `Notebook` -> `Section` -> `Page` -> `ContentBlock`, plus `Tag` & `NotebookTagCrossRef`)
- [x] Non-destructive `MIGRATION_1_2` preserving v1 user data and backfilling starter sections, pages, and blocks
- [x] Notebook descriptions, `PageSizePreset`, `ContentBlockType`, Trash soft-delete/restore/empty, Binder & Search upgrades

### Milestone 3 — Functional Mixed-Media Page Editor & Rich Text (`v0.4.0-note-editor`)
- [x] Dedicated `:feature:editor` module (`PageEditorRoute`, `PageEditorViewModel`, `EditorHistoryStack`) wired from `NotebookDetailScreen` & `SearchScreen`
- [x] Range-based rich-text spans (`RichSpanOps`: Bold, Italic, Underline, Strikethrough, Highlight colors, Text colors) + Headings (`H1`/`H2`/`H3`), Body, Bulleted & Numbered lists, Interactive Checklists, Callout Text Boxes, and Hyperlinks
- [x] Structured editable Table blocks (`+ Row`, `+ Column`), Equation LaTeX source blocks, and offline Image/PDF attachments copied via SAF into private workspace storage (`LocalStorageManager`)
- [x] Paper template (`Blank`, `Ruled`, `Dotted`, `Grid`, `Cornell`, `Music`, `Math Graph`, `Custom`) & paper tint background live switching inside the editor
- [x] Undo/Redo history stack (`maxEntries = 50`), 700ms debounced Room transactional auto-save, atomic local crash-recovery draft snapshots (`filesDir/scholarnote/drafts/`), and in-page search with match highlighting & navigation

### Milestone 4 — Goodnotes-Style Handwriting & Stylus Canvas (`v0.5.0-handwriting-engine`)
- [x] Domain ink vector models (`InkPoint`, `InkStroke`, `HandwritingBlockPayload`) and pure `InkGeometryOps` + `ShapeRecognizer` in `:core:model`
- [x] Android system stylus inspection (`SystemStylusSettingsInspector` reading `stylus_handwriting_enabled`, `stylus_pointer_icon_enabled`, `RoleManager.ROLE_NOTES`, and `InputDevice` pressure/tilt capabilities) + persisted DataStore `StylusPreferences` in Settings & Editor
- [x] 5 Pen engines (`Ballpoint`, `Fountain`, `Pencil`, `Highlighter`, `Shape Pen` with line/arrow/circle/rectangle/triangle auto-snap), Stroke & Segment/Area Erasers, and Lasso Select/Move/Scale/Rotate/Duplicate/Delete handles
- [x] Offscreen `InkBitmapCache` compositing committed ink strokes smoothly under live strokes, supporting both full-page ink overlay (with pan/zoom) and inline `Handwriting Canvas` blocks

---

## Upcoming Milestones (Prompt v2.0 Roadmap)

| Milestone | Scope | Status |
|---|---|---|
| Milestone 5 | Offline Mathematical Equation & LaTeX Editor (`huarangmeng/latex` MIT native Compose) + Symbol Keyboard | Next |
| Milestone 6 | Validated Advanced Statistics & Research Tables Workspace | Planned |
| Milestone 7 | Physics, Chemistry, Biology, Engineering, Agriculture Tools & Graphing Engine | Planned |
| Milestone 8 | PDF Research Workspace (view, highlight, ink annotations, bookmarks, export) | Planned |
| Milestone 9 | Offline FTS Search, Local Backup/Restore & Optional Sync Queue Contracts | Planned |
| Milestone 10 | Optional Opt-In AI Assistant Interfaces | Planned |
| Milestone 11 | Full QA, Stylus/Tablet Optimization & Performance Profiling | Planned |
| Milestone 12 | Beta & Signed Release APK Packaging (`v1.0.0-release`) | Planned |
