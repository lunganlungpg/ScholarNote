# ScholarNote Development Status

Last updated: Release v1.0.0 (`v1.0.0-release`) — All Core Milestones Completed

This file tracks verified, tested implementation progress across ScholarNote's complete academic notebook architecture.

## Completed & Verified

### Baseline Phases 1 & 2 (`v0.2.0-phase2`)
- [x] Multi-module Clean Architecture + MVVM (`:app`, `:core:*`, `:feature:*`) with Room, DataStore, Hilt, Compose Material 3
- [x] Clean White, Warm Paper, Midnight Ink, System themes + 6 accent ink palettes + adaptive `NavigationBar`/`NavigationRail`
- [x] Onboarding, Home Dashboard, Notebook Library, Global Search, Academic Tools, Settings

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
- [x] Range-based rich-text spans (`RichSpanOps`), Headings (`H1`–`H3`), Body, Bulleted/Numbered Lists, Interactive Checklists, Callout Boxes, Hyperlinks, Tables, and SAF attachments
- [x] Paper template & tint switcher, Undo/Redo, 700ms debounced Room auto-save, local crash-recovery drafts, and In-Page Search

### Milestone 4 — Goodnotes-Style Handwriting & Stylus Canvas (`v0.5.0-handwriting-engine`)
- [x] Domain ink vector models (`InkPoint`, `InkStroke`, `HandwritingBlockPayload`), `InkGeometryOps`, and `ShapeRecognizer`
- [x] Android system stylus inspection (`SystemStylusSettingsInspector`) & persisted DataStore `StylusPreferences`
- [x] 5 Pen engines (`Ballpoint`, `Fountain`, `Pencil`, `Highlighter`, `Shape Pen`), Stroke/Area Erasers, Lasso Move/Scale/Rotate/Duplicate/Delete, and offscreen `InkBitmapCache`

### Milestones 5–7 — Offline Mathematics, LaTeX, Statistics, Graphing & Scientific Domains (`:core:science`)
- [x] Pure-Kotlin `MathExpressionEngine` (AST parser, implicit multiplication, numerical derivative, Simpson integral, root finder), `MatrixEngine`, and recursive-descent `LatexAstParser`
- [x] Native offline `LatexEquationView` + symbol keyboard inside `EquationBlockView` and Math Studio
- [x] Validated `StatisticsEngine` & `ProbabilityDistributions` (Normal, $t$, $\chi^2$, $F$, Binomial, Poisson, Welch $t$-test, OLS regression, One-Way ANOVA)
- [x] `ScientificChartView` (`FUNCTION_CURVE`, `SCATTER_REGRESSION`, `BAR_CHART`) embedded inside `PageEditorScreen` (`ContentBlockType.GRAPH`) and Tools
- [x] `ScienceDomainEngine` (SI Unit Converter, Physics mechanics/gas/Ohm, Chemistry Molar Mass formula parser & periodic reference, Biology Punnett & Hardy-Weinberg, Agronomy NPK fertilizer calculator)

### Milestones 8–12 — PDF Research Workspace, Room v3 FTS4, ZIP Backup, AI Contracts & Release (`v1.0.0-release`)
- [x] Dedicated `:feature:pdf` module using `PdfRenderer`, per-page stylus ink overlay, bookmarks, margin notes, and `PdfDocument` annotated PDF export
- [x] Non-destructive Room DB v3 (`MIGRATION_2_3`) adding `pdf_documents`, `pdf_annotations`, and SQLite FTS4 `content_blocks_fts` full-text search
- [x] Complete offline ZIP Backup & Restore (`WorkspaceBackupRepository`, `LocalStorageManager`) & Page Markdown SAF Export
- [x] Isolated `OptionalAiAssistantGateway` (`OfflineOnlyAiAssistantGateway`) & `OptionalSyncGateway` strictly gated by opt-in preferences
- [x] ProGuard/R8 release build configuration (`assembleRelease` + `assembleDebug`) and Git CI/Release automation
