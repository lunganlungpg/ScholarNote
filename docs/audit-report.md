# ScholarNote Existing Project Audit & Enhancement Plan

Generated from a full inspection of `C:/Users/lungh/Desktop/ScholarNote` at baseline tag `v0.2.0-phase2` (`39ff223`).

---

## 1. Implementation Audit

### A. Existing Working Features (Verified)
- **Architecture & Modules:** 14 Gradle modules (`:app`, `:core:{common,model,designsystem,database,datastore,storage,data,ui}`, `:feature:{home,notebooks,search,tools,settings}`) cleanly wired via Version Catalog (`gradle/libs.versions.toml`), Hilt `2.52`, Kotlin `2.0.20`, Compose BOM `2024.09.03`, Room `2.6.1`, DataStore `1.1.1`.
- **Persistence:** Offline-first SQLite via Room v1 (`FolderEntity`, `NotebookEntity`, `NoteEntity`, foreign keys, exported schema `1.json`) and DataStore Preferences.
- **Themes & Navigation:** Clean White, Warm Paper, Midnight Ink, System Default, 6 accent palettes, `NavigationBar` (compact) & `NavigationRail` (tablet).
- **Screens:** First-launch Onboarding (blank vs starter workspace), Home Dashboard, Notebook Library (custom covers, paper previews, nested folders/breadcrumbs, reorder/duplicate/archive/delete), Binder Detail, Global Search, Tools Roadmap, Settings.
- **CI & Tooling:** GitHub Actions workflows (`ci.yml`, `release.yml`), 10 passing JVM tests, lint clean (`0` errors), verified v2-signed debug APK (`18.54 MB`).

### B. Incomplete Features & Missing Functionality
- **Home & Library Polish (Milestone 1):** Lacked header date/time display, `Recently Edited` note sorting, interactive Subject Shortcut cards, Library Grid/List toggle, Library sorting controls, and inline Library filter. Also lacked a local git tag (`v0.2.0-phase2`) / backup branch and Android 13+ monochrome launcher icon resource (`MonochromeLauncherIcon` lint warning + `ObsoleteSdkInt` on `mipmap-anydpi-v26`).
- **Database Hierarchy & Trash (Milestone 2):** Notes are flat (`NoteEntity`) without **Sections -> Pages -> Content Blocks** (`SectionEntity`, `PageEntity`, `ContentBlockEntity`, `TagEntity`), notebook descriptions, or recoverable **Trash** (soft delete + restore + empty trash) backed by non-destructive Room migrations.
- **Upcoming Core Workspaces (Milestones 3–12):** Rich text block editor & debounced autosave/recovery (M3), Goodnotes-style Canvas handwriting engine with pens/pressure/palm rejection/lasso/undo-redo (M4), offline LaTeX math editor (M5), statistics workspace (M6), science/engineering/agriculture tools & plotting (M7), PDF research annotation workspace (M8), Room FTS4 + SAF backup & optional sync/AI interfaces (M9–M10), performance profiling & final QA/release (M11–M12).

### C. Architectural, DB, Performance & Testing Requirements
- Preserve existing package ID (`com.scholarnote.app`), existing entities/data, and existing passing tests on every milestone.
- Add non-destructive Room `Migration(1, 2)` with schema JSON exports and JVM/Room migration tests.
- Keep math rendering, statistics algorithms, and core notebooks 100% functional without network access.
- Gate every milestone on `compile`, unit tests, `lintDebug`, docs/status update, and atomic Git commits on `develop` before fast-forwarding `main`.

---

## 2. Enhancement Milestone Schedule

1. **Milestone 1:** Existing project audit, Git tag/backup (`v0.2.0-phase2`, `backup/phase2-baseline`), launcher icon monochrome/lint cleanup, Home date/time + Subject Shortcuts + Recently Edited section, Notebook Library Grid/List toggle + Sort + Inline filter.
2. **Milestone 2:** Room DB `v1 -> v2` migration adding notebook `description`, soft-delete `Trash` (`isTrashed`, `trashedAt`), `SectionEntity`, `PageEntity`, `ContentBlockEntity`, and `TagEntity`, plus repository CRUD/transactions, Library Trash tab, and Binder Section/Page manager UI.
3. **Milestone 3:** Mixed-media Rich Text Page Editor with block types, undo/redo, debounced autosave, crash recovery.
4. **Milestone 4:** Low-latency Handwriting & Stylus Canvas (5 pen tools, eraser, lasso transforms, stroke caching, paper templates).
5. **Milestone 5:** Offline Mathematical Equation Editor & expression/LaTeX test suite.
6. **Milestone 6:** Validated Statistics & Experimental Research Workspace.
7. **Milestone 7:** Science/Engineering/Agriculture Tools & Data Plotting.
8. **Milestone 8:** PDF Research Workspace (view, highlight, ink overlay, comments, coordinate-accurate export).
9. **Milestone 9–12:** Room FTS search, ZIP/SAF backup & restore, optional sync/AI contracts, profiling, and release APK verification.
