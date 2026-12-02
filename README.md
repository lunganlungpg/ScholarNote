# ScholarNote – Smart Academic Notebook

An offline-first Android academic digital notebook built with Kotlin, Jetpack Compose, Material 3, Hilt, Room, and DataStore, inspired by clean academic stationery and engineered for university students, researchers, mathematicians, statisticians, scientists, and engineers.

> **Current Stage:** Phases 1 & 2 Complete (`v0.2.0-phase2`). See [DEVELOPMENT_STATUS.md](DEVELOPMENT_STATUS.md) for verified capabilities vs. upcoming milestones.

---

## Implemented Features (Phases 1 & 2)

- **Multi-Module Clean Architecture + MVVM** across `:app`, `:core:*`, and `:feature:*`
- **Offline-First Local Persistence** via Room Database (`folders`, `notebooks`, `notes` with reactive `Flow` queries and foreign-key integrity) and DataStore Preferences
- **First-Launch Academic Onboarding** with optional one-tap starter workspace generation persisted locally in Room
- **Goodnotes-Inspired Dashboard (`Home`)** featuring greeting header, subject discipline filter chips, Quick Create menu, Recent Notebooks shelf, Favorite Notebooks, Pinned Notes, Recently Opened Notes, and local Storage Overview
- **Notebook Library (`Notebooks`)** supporting custom covers (6 styles + 8 colors), 7 academic paper template previews (`Blank`, `Ruled`, `Dotted`, `Grid`, `Cornell`, `Music`, `Math Graph`), hierarchical folders and nested subfolders with breadcrumb navigation, duplicate, reorder, rename, archive/restore, and delete with confirmation
- **Notebook Binder View (`NotebookDetail`)** displaying persistent metadata, paper preview, and note sections
- **Global Search (`Search`)** across notebooks, notes, folders, and disciplines with saved recent searches
- **Appearance & Preferences (`Settings`)** supporting live **Clean White (Light)**, **Warm Paper**, **Midnight Ink (Dark)**, and **System** themes, 6 accent ink palettes, default paper selection, storage metrics, and explicit opt-in switches for reserved Phase 10 features
- **Adaptive Phone & Tablet Layout** switching cleanly between bottom `NavigationBar` and tablet `NavigationRail`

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
