# AGENTS.md

## Project

Android app **Pits360** — single `:app` module, package `com.dramos.pits360`. One Activity (`MainActivity`), EdgeToEdge enabled. No multi-module structure, no backend.

## Build & test commands

Run from repo root. Windows: use `.\gradlew.bat` (or `gradlew` in Git Bash).

```powershell
.\gradlew.bat assembleDebug          # build debug APK
.\gradlew.bat assembleRelease        # build release APK (no minification)
.\gradlew.bat test                   # JVM unit tests (app/src/test)
.\gradlew.bat connectedAndroidTest   # instrumented tests — requires running emulator/device
.\gradlew.bat clean                  # clean build outputs
```

No lint, no formatter, no CI config in repo. Verification = build + `test`.

## Toolchain

- **AGP 9.2.1** — requires **JDK 17+** to run Gradle. `compileOptions` targets Java 11 for app code.
- **compileSdk 36.1, minSdk 24, targetSdk 36** — set in `app/build.gradle.kts` via `release(36) { minorApiLevel = 1 }`.
- **Version catalog**: all dependencies declared in `gradle/libs.versions.toml`. Add new deps there — never inline versions in `build.gradle.kts`.
- Gradle wrapper included (`gradlew.bat` / `gradlew`). Do not install a separate Gradle.

## SDK location

`local.properties` (gitignored) sets `sdk.dir=C:\Users\david\AppData\Local\Android\Sdk`. If builds fail with "SDK location not found", verify this file exists and path is correct.

## Testing

- Unit tests: `app/src/test/java/com/dramos/pits360/` — JUnit 4.
- Instrumented tests: `app/src/androidTest/java/com/dramos/pits360/` — Espresso + AndroidJUnitRunner. Need emulator or physical device via `adb`.
- Both test files are currently Android Studio defaults (placeholder assertions). Replace with real tests when adding features.

## Conventions

- Kotlin DSL for all Gradle files (`.kts`).
- No ProGuard/R8 minification in release builds (`isMinifyEnabled = false`).
- No dependency injection, no architecture framework — plain Android Views + ConstraintLayout.
- `FAIL_ON_PROJECT_REPOS` is set in `settings.gradle.kts` — do not add `repositories {}` in module build files.

## Diseño (Figma) — fuente de verdad visual

- **Archivo Figma:** https://www.figma.com/design/HYMupy7hlcP7WaDsN6a6zP/PITS-360-DESIGN
- **fileKey:** `HYMupy7hlcP7WaDsN6a6zP`
- El logo se construyó desde los nodos `7:156` (glyph), `7:159` y `7:161` (badge).
- Cualquier tarea de UI debe comparar contra este archivo antes de darse por terminada.
- Tokens de respaldo si Figma no responde: `docs/superpowers/specs/pits360-design-spec.md`.

## Read-only reference

User granted read access to `C:\Users\david\LocalData\GitHub\SR23002\DAM235-PITS360` (sibling project) and temp dirs. Read-only — do not modify.
