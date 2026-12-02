# Testing Strategy

## Current Automated Coverage (Phases 1 & 2)

1. **Domain Model Tests (`:core:model`):** Enum fallback parsing (`AcademicSubject`, `PaperTemplate`, `CoverStyle`, `ThemeMode`, `AccentPreset`) and palette checks (`ScholarModelsTest`).
2. **Utility Tests (`:core:common`):** Byte-size and relative timestamp formatting (`FormattersTest`).
3. **Data & Sync Boundary Tests (`:core:data`):** `OfflineOnlySyncGatewayTest` verifying local-only mode vs. explicit opt-in reporting.
4. **ViewModel StateFlow Tests (`:feature:home`, `:feature:notebooks`):** `HomeViewModelTest` (subject filtering, workspace onboarding seeding vs. blank setup) and `NotebooksViewModelTest` (nested folder breadcrumbs, `navigateUp`, persistent notebook order swap).
5. **Android Lint (`lintDebug`):** Resource, manifest, API level, Compose, and backup-rule verification across modules.

## Running Verification Suite

```bash
./gradlew :core:model:test testDebugUnitTest lintDebug assembleDebug
```
