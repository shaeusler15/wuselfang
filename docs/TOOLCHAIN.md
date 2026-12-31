# Toolchain major chain (from 2026-12-31)

Small verified steps, one patch release each
(`x.y.z+1`), CI + emulator green before the next
step. No bundled major jump. Compose BOM is its
own last step. Sources checked 2026-12-31:
Android AGP compatibility table, Kotlin 2.5.0
release notes / compatibility table, AndroidX
release pages.

## Dependency chain (why this order)

- AGP 8.13.2 breaks on Gradle 9.6+ (removed
  internal Gradle API), so Gradle cannot jump
  straight to 9.6+ while AGP is still 8.x.
- AGP 9.5.3 needs Gradle 9.6.0+, JDK 17 (already
  used), build tools 36.0.0, supports API 37 max.
- Kotlin 2.5.0 is fully compatible with Gradle
  8.14-9.8.1 and AGP 8.8.2-9.4.1 (declared);
  newer AGP/Gradle may warn but are allowed.
  Gradle 9.9.4 is therefore deliberately not
  chosen yet; 9.6.0 is the AGP 9.5 default.
- AGP 9 has built-in Kotlin: remove
  `org.jetbrains.kotlin.android` from root and
  app build files, keep the Compose compiler
  plugin 2.5.0 (it pins the Kotlin version).
  No kapt in this project. `kotlin {
  compilerOptions }` already has the new shape.
  Opt-out flags (`android.builtInKotlin=false`,
  `android.newDsl=false`) are only a fallback if
  CI proves a blocker; they vanish in AGP 10.
- core-ktx 1.20.0 needs compileSdk 37 (37.0 is
  enough) and AGP 9.1+; compileSdk 37 needs
  AGP 9.1+. targetSdk stays 35 until its own
  behaviour review.
- activity-compose 1.13.1 accepts compileSdk 36
  or lower, so it is not forced by compileSdk.
- Compose BOM 2026.12.00 (Compose UI 1.13.1)
  needs compileSdk 37.1 and AGP 9.1+, so the
  BOM step also sets `compileSdkMinor = 1`.

## Steps

1. **v0.24.2 (done): Gradle wrapper
   8.14.9 -> 9.5.1 only.** Highest Gradle AGP
   8.13.2 survives; proves Gradle 9 (daemon, JaCoCo
   coverage gate, lint, emulator) before AGP
   moves. Only `gradle-wrapper.properties`
   changes; wrapper JAR/scripts on main are
   reused. No workflow change needed (stage B
   already builds via `./gradlew`).
2. **v0.24.3 (done): AGP 8.13.2 -> 9.5.3 +
   Gradle 9.5.1 -> 9.6.0 + built-in Kotlin** (remove
   kotlin-android plugin, keep Compose plugin
   2.5.0). compileSdk stays 36, libraries
   unchanged. Watch: new DSL defaults, lint
   rules, R8 defaults, coverage report path.
3. **v0.24.4 (done): compileSdk 36 -> 37 +
   core-ktx 1.17.0 -> 1.20.0.** targetSdk stays 35.
   Watch: new lint rules for API 37, core-ktx
   behaviour changes.
4. **v0.24.5: activity-compose
   1.9.3 -> 1.13.1.** CI failed: activity 1.13.1
   is built against the Compose 1.13 generation,
   so with the old BOM the emulator hit a
   FlowRow NoSuchMethodError, and the new
   activity lint rejected casting LocalContext
   to an activity. Lesson: activity-compose and
   the Compose BOM move together, not in
   separate steps.
5. **v0.24.6 (prepared): Compose BOM
   2024.12.01 -> 2026.12.00 + compileSdkMinor 1**
   combined with the v0.24.5 fix (LocalActivity
   in GameScreen/MainActivity), patch only. Screenshot tests
   are the proof; expect API migrations such as
   clipboard/resources if lint asks.

After the chain: re-check CodeQL Kotlin support
(still paused, Kotlin 2.5.0 unsupported), Gradle
9.8.1 within Kotlin's declared range, and
targetSdk 36/37 as a separate behaviour step.
