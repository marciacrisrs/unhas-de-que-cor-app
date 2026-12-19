# AGENTS.md

## Engineering principle: TDD

Test-Driven Development (TDD) is a mandatory development principle for this repository.

### Rule
For every new behavior or business rule, follow **Red → Green → Refactor**:

1. **Red** — write the smallest test that expresses the expected behavior and verify that it fails for the right reason.
2. **Green** — implement the minimum production code required to make the test pass.
3. **Refactor** — improve the design while keeping the tests green.

### Instructions for AI coding agents

- **Tests come before implementation** for new behavior whenever the change is testable.
- Do not implement a feature first and add tests afterward merely to increase coverage.
- When fixing a bug, add a regression test that reproduces the bug before changing production code when practical.
- Treat recommendation rules, try-on behavior, image/mask processing, persistence behavior, and idempotency as observable behavior that must be tested.
- Prefer fast JVM unit tests for domain and business rules.
- Keep tests deterministic, isolated, readable, and focused on behavior rather than implementation details.
- Do not weaken, delete, skip, or bypass an existing test just to make the build pass.
- Do not change production behavior solely to satisfy a test unless that behavior is part of the intended requirement.
- If a requirement is ambiguous, clarify the expected behavior through tests before implementation.
- Existing tests are part of the contract. Preserve them unless the intended behavior has deliberately changed.
- Before considering a change complete, run the narrowest relevant tests and then the repository's normal verification command.

### AI-specific anti-shortcuts

AI agents must not:

- generate production code first and retrofit superficial tests;
- add tests that merely mirror the implementation;
- mock everything when a small real collaborator would make the test clearer;
- increase coverage by testing trivial getters/setters instead of behavior;
- remove a failing test without first identifying the intended contract; or
- declare a task complete without running relevant verification.

### Android guidance

- Keep business rules in testable domain code whenever possible.
- Prefer unit tests over instrumented tests when Android framework behavior is not required.
- UI tests are appropriate when behavior genuinely depends on Compose/UI integration.
- Do not use coverage percentage as a substitute for meaningful tests.

## Cursor Cloud specific instructions

Single Gradle module Android app (`:app`) — "Unhas de Que Cor?" (Kotlin + Jetpack Compose, Hilt, Room, DataStore). There is no backend/service to run; it is a client app. Standard build/lint/test commands live in `README.md` and `build.gradle.kts` (`verifyCi` task); prefer those over duplicating them.

### Environment (already provisioned by the update script / VM snapshot)
- Android SDK lives at `~/android-sdk` (`cmdline-tools/latest`, `platform-tools`, `platforms;android-36`, `build-tools;36.0.0`). `ANDROID_HOME` is exported in `~/.bashrc`.
- `local.properties` (git-ignored) holds `sdk.dir=$HOME/android-sdk`. The update script rewrites it on every startup, so you normally don't need to touch it.
- The build compiles/tests fine on the pre-installed JDK (targets JVM 17 bytecode). Do not assume JDK 17 specifically is present — just use `./gradlew`.

### Build / lint / test (all pass in this environment)
- Full CI parity: `./gradlew verifyCi` (detekt → lintDebug → testDebugUnitTest → jacocoDomainCoverageVerification (domain ≥80%) → jacocoAppCoverageVerification (app report ≥80%) → assembleDebug → assembleRelease).
- Unit tests only: `./gradlew :app:testDebugUnitTest` (JVM tests; Room DAO/migration tests run on JVM via the `sqlite-jdbc` dependency — no device needed).
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`. Release APK: `app/build/outputs/apk/release/app-release.apk` (debug-signed se não houver keystore).
- Especialistas / backlog: `docs/avaliacao-especialistas.md`.

### Non-obvious gotchas
- `org.gradle.configuration-cache=true` is set in `gradle.properties`. CI (and this setup) run `verifyCi` with `--no-configuration-cache` for reliability; do the same if you hit cache-related errors.
- The Android emulator does NOT boot in this VM: QEMU launches but the guest kernel never executes (nested-virtualization limitation), so `adb` stays `offline` and `sys.boot_completed` never becomes `1`. Do not rely on running an emulator for verification. Verify UI/logic changes with the JVM unit tests (the recommendation engine, use cases, ViewModels, and Room mappers are all covered there) and `assembleDebug`.
- Core app logic is pure Kotlin under `app/src/main/java/br/com/unhasdequecor/domain/` (recommendation engine) and `data/catalog/DefaultColorCatalog.kt` — these can be exercised directly from JVM unit tests without Android.
