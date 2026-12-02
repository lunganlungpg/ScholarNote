# Contributing to ScholarNote

## Branch Strategy

- `main`: Always buildable, tested, and verified milestone releases.
- `develop`: Active integration branch across ongoing phases.
- `feature/<scope>`: Focused feature work per phase or module (e.g., `feature/phase3-text-editor`).

## Architecture Rules

1. **Offline-First Mandatory:** Core notebooks, folders, notes, editing, math, statistics, and export must work cleanly with zero network connectivity.
2. **Strict Module Boundaries:**
   - `:feature:*` modules must never depend directly on `:core:database`, `:core:datastore`, or Navigation Compose destination strings inside ViewModels.
   - `:core:model` stays pure Kotlin JVM for fast unit testing.
3. **Truthful UI & Documentation:**
   - Never ship mock-only production data or nonfunctional buttons pretending an unbuilt phase works.
   - Update `DEVELOPMENT_STATUS.md` and `CHANGELOG.md` whenever completing a milestone.
4. **Security & Secrets:**
   - Never commit signing keystores, API keys, OAuth tokens, or `google-services.json`.

## Verification Checklist Before Opening a PR

Run from project root:

```bash
./gradlew lintDebug testDebugUnitTest assembleDebug
```
