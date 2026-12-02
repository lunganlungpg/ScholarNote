# ScholarNote – Smart Academic Notebook

An offline-first Android academic digital notebook built with Kotlin, Jetpack Compose, Material 3, Hilt, Room, and DataStore, inspired by clean academic stationery and engineered for university students, researchers, mathematicians, statisticians, scientists, and engineers.

> **Current Version:** `1.0.0-release` (`v1.0.0-release`). Complete offline-first academic notebook, stylus ink engine, LaTeX math, statistics, scientific graphing, domain tools, and PDF research workspace. See [DEVELOPMENT_STATUS.md](DEVELOPMENT_STATUS.md) for verified module details.

---

## Implemented Features

- **Multi-Module Clean Architecture + MVVM** across `:app`, 9 `:core:*` modules (including pure-JVM `:core:science` & `:core:model`), and 7 `:feature:*` modules
- **Offline-First Room v3 + FTS4 Persistence** (`folders`, `notebooks`, `sections`, `pages`, `content_blocks`, `content_blocks_fts`, `tags`, `pdf_documents`, `pdf_annotations`) + DataStore Preferences
- **Goodnotes-Style Ink & Stylus Canvas** supporting 5 pen engines (Ballpoint, Fountain, Pencil, Highlighter, Shape Auto-Snap), Stroke & Area Erasers, Lasso Move/Scale/Rotate/Duplicate/Delete, offscreen bitmap stroke caching, and live Android system stylus inspection
- **Mixed-Media Page Editor** with range-based rich text, checklists, callout boxes, editable tables, live rendered LaTeX equations with symbol keyboard, embedded scientific graphs, SAF image/file attachments, paper templates/tints, Undo/Redo, 700ms auto-save, crash draft recovery, and Markdown SAF export
- **Offline Mathematics, Statistics & Science Hub (`Tools`)** covering symbolic/numerical calculus, matrices, LaTeX typesetting, Normal/t/Chi-Square/F/Binomial/Poisson distributions, Welch t-test, OLS linear regression, ANOVA, SI units, Chemistry Molar Mass/pH, Biology Punnett/Hardy-Weinberg, and Agronomy NPK blend planning
- **Offline PDF Research Workspace (`:feature:pdf`)** using Android `PdfRenderer`, per-page stylus ink & highlight overlays, bookmarks, margin notes, and `PdfDocument` export
- **Workspace ZIP Backup & Restore**, Trash recovery, adaptive Phone/Tablet `NavigationBar`/`NavigationRail`, and 4 paper themes (`Light`, `Warm Paper`, `Dark`, `System`) + 6 accent ink palettes

---

## Tech Stack

- **Language & Async:** Kotlin `2.0.20`, Coroutines & Flow `1.8.1`, KSP `2.0.20-1.0.25`
- **UI:** Jetpack Compose BOM `2024.09.03`, Material 3, WindowSizeClass, Navigation Compose `2.8.2`, Splashscreen API `1.0.1`
- **DI:** Hilt `2.52`
- **Persistence:** Room `2.6.1`, DataStore Preferences `1.1.1`, Kotlinx Serialization JSON `1.7.3`
- **Build:** AGP `8.5.2`, Gradle `8.9`, JDK `17`, `minSdk 26`, `targetSdk 35`

---

## Quick Start & Local Build

1. Install **Android Studio** (or Android SDK 35 + JDK 17).
2. Clone the repository and open it in Android Studio, or build from CLI:

```bash
./gradlew lintDebug testDebugUnitTest assembleDebug
```

Debug APK output path:

```text
app/build/outputs/apk/debug/app-debug.apk
```

See [docs/build-instructions.md](docs/build-instructions.md) for Windows PowerShell / Linux CLI details and [docs/testing.md](docs/testing.md) for verification checks.

---

## Documentation

- [DEVELOPMENT_STATUS.md](DEVELOPMENT_STATUS.md) – Honest milestone tracker across Phases 1–12
- [docs/architecture.md](docs/architecture.md) – Module boundaries and offline-first data flow
- [docs/development-plan.md](docs/development-plan.md) – Detailed Phase 1–12 engineering roadmap
- [docs/DEPENDENCIES.md](docs/DEPENDENCIES.md) – Dependency rationale and version inventory
- [CONTRIBUTING.md](CONTRIBUTING.md) – Git workflow and architectural guidelines
