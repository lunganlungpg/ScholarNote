# ScholarNote Architecture

## Architecture Style

ScholarNote uses **Clean Architecture + MVVM** organized into strict Gradle modules with unidirectional data flow (`UI Event -> ViewModel -> Repository -> Room / DataStore -> Flow -> StateFlow -> Compose UI`).

## Module Graph

- `:app`: Application startup (`@HiltAndroidApp`), `MainActivity`, adaptive `NavigationBar` / `NavigationRail`, and `NavHost` routing.
- `:core:model` *(pure Kotlin JVM)*: Domain models (`Folder`, `Notebook`, `NoteItem`, `UserPreferences`, `StorageSummary`, `GlobalSearchResults`) and enums (`AcademicSubject`, `PaperTemplate`, `CoverStyle`, `ThemeMode`, `AccentPreset`).
- `:core:common`: Coroutine dispatcher qualifiers and pure formatters (`Formatters`).
- `:core:designsystem`: `ScholarNoteTheme` (Light, Warm Paper, Dark + Accent presets), `LocalScholarColors`, and vector `NotebookCoverArtwork` / `PaperTemplatePreview`.
- `:core:ui`: Shared reusable dialogs (`NotebookEditorDialog`, `FolderEditorDialog`, `CreateNoteDialog`) and cards (`NotebookCard`, `NoteSummaryCard`, `StorageOverviewCard`).
- `:core:database`: Room database, entities (`FolderEntity`, `NotebookEntity`, `NoteEntity`), and DAOs.
- `:core:datastore`: DataStore Preferences storage (`UserPreferencesDataSource`).
- `:core:storage`: On-device workspace directory and byte usage calculator (`LocalStorageManager`).
- `:core:data`: Repository interfaces (`ScholarRepository`, `PreferencesRepository`), `OfflineFirstScholarRepository`, and isolated `OptionalSyncGateway`.
- `:feature:home`, `:feature:notebooks`, `:feature:editor`, `:feature:search`, `:feature:tools`, `:feature:settings`: Self-contained Compose screens and `@HiltViewModel` classes decoupled from concrete database implementations.

## Offline-First Guarantee

All Phase 1–2 user actions persist immediately inside local SQLite (`Room`) and `Preferences DataStore`. `OfflineOnlySyncGateway` ensures network connectivity or user accounts are never required for core workflows.
