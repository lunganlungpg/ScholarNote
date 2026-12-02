# Testing Strategy

## Current Automated Coverage (Release v1.0.0)

1. **Domain Model & Ink Geometry Tests (`:core:model`):** Enum fallback parsing, `PageSizePreset`, `ContentBlockType`, palette checks (`ScholarModelsTest`), stroke/area erasing, lasso transforms, shape auto-snap, and hardware pressure normalization (`InkGeometryAndShapeTest`).
2. **Science & Math Kernel Tests (`:core:science`):** Recursive-descent expression evaluator, derivatives/integrals/roots, matrix determinant/inverse/solver, LaTeX AST parsing, Normal/$t$/$\chi^2$ distributions, Welch $t$-test, OLS regression, ANOVA, SI units, Chemistry Molar Mass, Genetics Punnett square, and Agronomy NPK planner (`MathStatsScienceEngineTest`).
3. **Utility Tests (`:core:common`):** Byte-size, header date/time, and relative timestamp formatting (`FormattersTest`).
4. **Database & Migration Tests (`:core:database`):** Real SQLite Room `MIGRATION_1_2` + `MIGRATION_2_3` chain preserving data, rebuilding FTS4 index (`searchPageIdsFts`), ForeignKey cascades (`PdfDocumentEntity` -> `PdfAnnotationEntity`), and Trash queries via Robolectric (`ScholarDatabaseMigrationAndDaoTest`).
5. **Data, Sync, AI & Backup Tests (`:core:data`):** `OfflineOnlySyncGatewayTest` and `AiGatewayAndBackupModelTest`.
6. **ViewModel StateFlow & Editor Tests (`:feature:home`, `:feature:notebooks`, `:feature:editor`):** `HomeViewModelTest`, `NotebooksViewModelTest`, `NotebookDetailViewModelTest`, `EditorHistoryAndSpansTest`, and `PageEditorViewModelTest` (debounced autosave, crash drafts, handwriting lasso/undo/persistence).
7. **Android Lint & Builds (`lintDebug`, `assembleDebug`, `assembleRelease`):** Full multi-module verification and R8 minified release packaging.

## Running Verification Suite

```bash
./gradlew :core:model:test :core:science:test testDebugUnitTest lintDebug assembleDebug assembleRelease
```
