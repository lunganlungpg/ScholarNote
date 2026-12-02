# Testing Strategy

## Current Automated Coverage (Milestone 4)

1. **Domain Model & Ink Geometry Tests (`:core:model`):** Enum fallback parsing, `PageSizePreset`, `ContentBlockType`, palette checks (`ScholarModelsTest`), stroke/area erasing, lasso transforms, shape auto-snap, and hardware pressure normalization (`InkGeometryAndShapeTest`).
2. **Utility Tests (`:core:common`):** Byte-size, header date/time, and relative timestamp formatting (`FormattersTest`).
3. **Database & Migration Tests (`:core:database`):** Real SQLite Room `MIGRATION_1_2` data preservation/backfill, ForeignKey `CASCADE` & `SET_NULL`, and Trash queries via Robolectric (`ScholarDatabaseMigrationAndDaoTest`).
4. **Data & Sync Boundary Tests (`:core:data`):** `OfflineOnlySyncGatewayTest` verifying local-only mode vs. explicit opt-in reporting.
5. **ViewModel StateFlow & Editor Tests (`:feature:home`, `:feature:notebooks`, `:feature:editor`):** `HomeViewModelTest`, `NotebooksViewModelTest`, `NotebookDetailViewModelTest`, `EditorHistoryAndSpansTest` (span splitting/merging, Undo/Redo, JSON block serialization), and `PageEditorViewModelTest` (debounced auto-save & crash draft recovery).
6. **Android Lint (`lintDebug`):** Resource, manifest, API level, Compose, and backup-rule verification across modules.

## Running Verification Suite

```bash
./gradlew :core:model:test testDebugUnitTest lintDebug assembleDebug
```
