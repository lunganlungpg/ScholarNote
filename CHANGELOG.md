# Changelog

## [1.0.0-release] - Milestones 5–12: Final Academic Suite, PDF Workspace, FTS4, Backup & Release

### Added
- New `:core:science` pure-Kotlin module housing `MathExpressionEngine` (AST parser, derivatives, integrals, root finder), `MatrixEngine`, `LatexAstParser`, `ProbabilityDistributions` (Normal, $t$, $\chi^2$, $F$, Binomial, Poisson), `StatisticsEngine` (Descriptive, Welch $t$-test, OLS Linear Regression, One-Way ANOVA, Chi-Square), and `ScienceDomainEngine` (SI units, Physics, Chemistry Molar Mass/pH/Periodic Table, Genetics Punnett/Hardy-Weinberg, Agronomy NPK).
- Offline native Compose `LatexEquationView` & `ScientificChartView` (`FUNCTION_CURVE`, `SCATTER_REGRESSION`, `BAR_CHART`) shared across `EquationBlockView` / `GraphBlockView` in `:feature:editor` and the upgraded tabbed Academic Tools (`Math & LaTeX`, `Statistics & Plots`, `Science & Agro`, `PDF & Paper`) in `:feature:tools`.
- New `:feature:pdf` workspace (`PdfWorkspaceScreen`, `PdfWorkspaceViewModel`) using Android `PdfRenderer` + stylus ink/highlight overlays + margin notes + bookmarks + `PdfDocument` annotated PDF export.
- Room DB v3 (`MIGRATION_2_3`, `3.json`) adding `pdf_documents`, `pdf_annotations`, and SQLite `@Fts4` (`ContentBlockFtsEntity`) integrated into Global Search.
- Portable offline ZIP Backup & Restore (`WorkspaceBackupRepository`, `LocalStorageManager`), Page Markdown SAF export, `OptionalAiAssistantGateway`, and R8 ProGuard release configuration (`versionCode = 5`, `versionName = "1.0.0-release"`).

## [0.5.0-handwriting-engine] - Milestone 4: Goodnotes-Style Handwriting & Stylus Canvas

### Added
- Domain ink primitives & geometric algorithms in `:core:model` (`HandwritingModels`, `InkGeometryOps`, `ShapeRecognizer`).
- `SystemStylusSettingsInspector` in `:core:data` reading Android system stylus handwriting/pointer settings, `RoleManager.ROLE_NOTES`, `ViewConfiguration` touch slop, and `InputDevice` hardware pressure/tilt capabilities, paired with DataStore-persisted `StylusPreferences` in `SettingsScreen`.
- `InkStrokeRenderer`, `InkBitmapCache`, and `HandwritingInkCanvas` in `:feature:editor` supporting 5 pen tools (`Ballpoint`, `Fountain`, `Pencil`, `Highlighter`, `Shape Pen`), Stroke & Area/Segment Erasers, Lasso select/translate/scale/rotate/duplicate/delete, palm rejection, stylus-only writing toggle, and barrel-button actions.
- Both full-page ink overlay (`Write`/`Ink` mode with pan & pinch-zoom) and inline `Handwriting Canvas` blocks wired into `PageEditorScreen` & `PageEditorViewModel` with full Undo/Redo and Room persistence.
- Added `InkGeometryAndShapeTest` in `:core:model` and handwriting persistence/lasso/undo coverage in `PageEditorViewModelTest`.

## [0.4.0-note-editor] - Milestone 3: Mixed-Media Page Editor & Rich Text

### Added
- New `:feature:editor` module (`PageEditorRoute`, `PageEditorViewModel`, `EditorHistoryStack`, `EditorSerialization`) wired from Notebook Binder pages and Global Search page results.
- Rich-text formatting (`RichSpanOps`): Bold, Italic, Underline, Strikethrough, Highlight & Text color palettes, Paragraph alignment, Font size, Headings (`H1`–`H3`), Bulleted/Numbered lists, Interactive Checklists, Callout boxes, and Hyperlinks.
- Mixed-media blocks: Editable Tables (`+ Row` / `+ Column`), LaTeX Equation source blocks, and offline Image/Document SAF attachments copied to local private storage.
- Live Paper template & tint canvas backdrop switcher, Undo/Redo stack, 700ms debounced Room auto-save, atomic local draft crash recovery, and In-Page Search with highlighted matches.
- Added unit tests `EditorHistoryAndSpansTest` and `PageEditorViewModelTest` (virtual-time debounce auto-save & crash recovery).

## [0.3.0-notebook-engine] - Milestone 2: Notebook, Section, Page & Block Architecture

### Added
- Room Database v2 (`ScholarNoteDatabase`, exported schema `2.json`) introducing `SectionEntity`, `PageEntity`, `ContentBlockEntity`, `TagEntity`, and `NotebookTagCrossRef`.
- Non-destructive `ScholarMigrations.MIGRATION_1_2` upgrading v1 notebooks/notes with `description`, `isTrashed`, `trashedAt`, and automatic backfill of starter sections, pages, and initial text blocks.
- Recoverable **Trash** bucket in Notebook Library (`Move to Trash`, `Restore`, `Delete forever`, `Empty Trash`).
- Upgraded `NotebookDetailScreen` with multi-section tabs, ordered pages (A4/Letter/A5/Square/16:9), tag chips, and Page Blocks inspector/creation.
- Expanded `SearchScreen` to return matching Sections and Pages (including content block plain text).
- Added Robolectric SQLite `MIGRATION_1_2` & ForeignKey tests (`ScholarDatabaseMigrationAndDaoTest`) and `NotebookDetailViewModelTest`.

## [0.2.1-milestone1] - Milestone 1: Project Audit, Git Baseline & UI Polish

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
