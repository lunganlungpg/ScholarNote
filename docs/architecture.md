# ScholarNote Architecture

## Architecture Style

ScholarNote uses **Clean Architecture + MVVM** organized into strict Gradle modules with unidirectional data flow (`UI Event -> ViewModel -> Repository -> Room / DataStore -> Flow -> StateFlow -> Compose UI`).

## Module Graph

- `:app`: Application startup (`@HiltAndroidApp`), `MainActivity`, adaptive `NavigationBar` / `NavigationRail`, and `NavHost` routing.
- `:core:model` *(pure Kotlin JVM)*: Domain models (`Folder`, `Notebook`, `Section`, `ScholarPage`, `ContentBlock`, `StylusPreferences`, `InkStroke`, `PdfDocumentRecord`, `WorkspaceBackupEnvelope`), span/geometry helpers (`RichSpanOps`, `InkGeometryOps`, `ShapeRecognizer`).
- `:core:science` *(pure Kotlin JVM)*: Offline computational kernels (`MathExpressionEngine`, `MatrixEngine`, `LatexAstParser`, `ProbabilityDistributions`, `StatisticsEngine`, `ScienceDomainEngine`).
- `:core:common`: Coroutine dispatcher qualifiers and pure formatters (`Formatters`).
- `:core:designsystem`: `ScholarNoteTheme` (Light, Warm Paper, Dark + Accent presets), `LocalScholarColors`, and vector `NotebookCoverArtwork` / `PaperTemplatePreview`.
- `:core:ui`: Shared Compose dialogs, cards, native vector `LatexEquationView`, and `ScientificChartView`.
- `:core:database`: Room DB v3 (`MIGRATION_1_2`, `MIGRATION_2_3`), FTS4 virtual table (`ContentBlockFtsEntity`), PDF entities, and DAOs.
- `:core:datastore`: DataStore Preferences storage (`UserPreferencesDataSource` including `StylusPreferences`).
- `:core:storage`: On-device workspace directory, atomic crash drafts, SAF attachments/PDFs, and ZIP backup/restore (`LocalStorageManager`).
- `:core:data`: Repository implementations (`OfflineFirstScholarRepository`, `DefaultPdfRepository`, `DefaultWorkspaceBackupRepository`), `SystemStylusSettingsInspector`, `OfflineOnlySyncGateway`, and `OfflineOnlyAiAssistantGateway`.
- `:feature:home`, `:feature:notebooks`, `:feature:editor`, `:feature:pdf`, `:feature:search`, `:feature:tools`, `:feature:settings`: Self-contained Compose screens and `@HiltViewModel` modules.

## Offline-First Guarantee

All Phase 1–2 user actions persist immediately inside local SQLite (`Room`) and `Preferences DataStore`. `OfflineOnlySyncGateway` ensures network connectivity or user accounts are never required for core workflows.
