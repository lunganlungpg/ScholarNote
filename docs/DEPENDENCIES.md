# Dependencies Inventory

All versions are centralized in [`gradle/libs.versions.toml`](../gradle/libs.versions.toml).

| Library | Version | Purpose |
|---|---|---|
| Android Gradle Plugin (`com.android.application` / `library`) | `8.5.2` | Android compilation, APK packaging, R8 & Lint |
| Kotlin (`android`, `jvm`, `compose`, `serialization`) | `2.0.20` | Kotlin language, Compose compiler plugin & serialization |
| KSP (`com.google.devtools.ksp`) | `2.0.20-1.0.25` | Compile-time code generation for Room & Hilt |
| Jetpack Compose BOM | `2024.09.03` | Material 3 UI, Foundation grids/lists, Canvas, Icons Extended, WindowSizeClass |
| `androidx.activity:activity-compose` | `1.9.2` | Edge-to-edge Compose host Activity |
| `androidx.core:core-ktx` | `1.13.1` | Kotlin extensions for Android platform APIs |
| `androidx.core:core-splashscreen` | `1.0.1` | Modern Android 12+ backward-compatible splash screen |
| `androidx.lifecycle:*` | `2.8.6` | Lifecycle-aware `collectAsStateWithLifecycle` & `ViewModel` |
| `androidx.navigation:navigation-compose` | `2.8.2` | Multi-screen & nested route navigation |
| Dagger Hilt + `hilt-navigation-compose` | `2.52` / `1.2.0` | Compile-time dependency injection |
| Room (`runtime`, `ktx`, `compiler`, `testing`) | `2.6.1` | Offline SQLite persistence with reactive `Flow` queries |
| DataStore Preferences | `1.1.1` | Asynchronous key-value storage for theme, accent & defaults |
| Kotlinx Coroutines (`core`, `android`, `test`) | `1.8.1` | Structured concurrency & deterministic coroutine testing |
| Kotlinx Serialization JSON | `1.7.3` | Structured block/stroke payload serialization |
| JUnit 4 | `4.13.2` | JVM unit test execution |
| Robolectric & AndroidX Test Core *(test-only)* | `4.13` / `1.6.1` | On-JVM SQLite Room `MIGRATION_1_2`, ForeignKey & DAO verification |
