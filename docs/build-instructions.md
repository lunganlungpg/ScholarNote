# Build Instructions

## Prerequisites

- **JDK:** 17 (Temurin or OpenJDK 17)
- **Android SDK:** Compile & Target SDK `35` (`android-35`), Min SDK `26`
- **Build Tools:** `35.0.1`
- **Gradle:** Wrapper included (`gradle/wrapper`, Gradle `8.9`)

## Command-Line Build (Linux / macOS)

```bash
./gradlew :core:model:test testDebugUnitTest lintDebug assembleDebug
```

## Command-Line Build (Windows PowerShell)

```powershell
$env:JAVA_HOME = "<path-to-jdk-17>"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat :core:model:test testDebugUnitTest lintDebug assembleDebug
```

## Outputs

- Debug APK (installable immediately): `app/build/outputs/apk/debug/app-debug.apk`
- Lint report: `app/build/reports/lint-results-debug.html`

## Installing on Device or Emulator

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
