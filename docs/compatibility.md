# Compatibility and verification

The published library targets JVM 17 bytecode and Android minSdk 26. Building this repository uses
JDK 21, Android SDK 37.1, and the checked-in Gradle wrapper listed below. Native compilation and
simulator tests require macOS with Xcode selected. The JS and Wasm tests of `compose` run in headless
Chrome, which must be installed.

The following versions are tested together. This is a tested configuration, not a claim that every
older or newer toolchain is compatible. `python3 Scripts/check-doc-versions.py` fails when a version
in this table differs from the [version catalog](../gradle/libs.versions.toml) or the Gradle wrapper.

| Component | Tested version |
|---|---|
| Kotlin | 2.5.0 |
| Android Gradle Plugin | 9.5.3 |
| Gradle wrapper | 9.9.4 |
| kotlinx.coroutines | 1.11.0 |
| Compose Multiplatform | 1.13.0 |
| AndroidX Compose test manifest | 1.13.0 |
| JUnit 4 | 4.13.2 |
| JUnit Jupiter | 6.1.3 |
| Android instrumented-test emulator | API 26, 33, 35 |

The version catalog pins all dependency and plugin versions. JUnit 4 and the Jupiter API are both
`compileOnly` in `junit`: a JUnit 4 consumer supplies `junit:junit`, and a Jupiter consumer supplies
its API, engine, and launcher. Neither needs the other framework. Android applications using AGP 9 use
its built-in Kotlin support.

## Minimum consumer toolchain

Every artifact is compiled with the Kotlin and Compose Multiplatform versions in the table, and
several expose their dependencies through `api`. A consumer therefore needs at least:

- **Kotlin 2.5.0** for all artifacts. Older Kotlin compilers are not tested and may not read the
  published metadata and klibs.
- **kotlinx.coroutines 1.11.0.** `core` exposes `kotlinx-coroutines-core`, and `coroutines` and
  `junit` expose `kotlinx-coroutines-test`, through `api`. Gradle raises a lower version on the
  consumer's classpath to 1.11.0.
- **Compose Multiplatform 1.13.0** (androidx.compose 1.13.0 on Android) for `compose`. It exposes
  the Compose runtime, `ui`, and `ui-test`, plus `ui-test-junit4` on JVM and Android, through `api`,
  so Gradle raises the consumer's Compose runtime and UI dependencies to 1.13.0.

`device` also exposes JUnit 4.13.2 and AndroidX Test (core, runner, Espresso, and UiAutomator at the
catalog versions) through `api`. `junit` exposes neither JUnit 4 nor Jupiter; it is tested with the
JUnit 4 and Jupiter versions in the table. Older versions of these toolchains are not tested.

## Targets per artifact

Each artifact publishes only the targets below; Gradle cannot resolve an artifact for any other
target. The JS and Wasm tests of `core` and `coroutines` run on Node.js; those of `compose` run in
headless Chrome. Intel iOS simulators (`iosX64`), Intel macOS (`macosX64`), Linux, Windows, watchOS,
tvOS, and `wasmWasi` are not published.

| Artifact | Kotlin targets | Published Maven artifacts |
|---|---|---|
| `core` | `android`, `jvm`, `iosArm64`, `iosSimulatorArm64`, `macosArm64`, `js`, `wasmJs` | `core`, `core-android`, `core-jvm`, `core-iosarm64`, `core-iossimulatorarm64`, `core-macosarm64`, `core-js`, `core-wasm-js` |
| `coroutines` | `android`, `jvm`, `iosArm64`, `iosSimulatorArm64`, `macosArm64`, `js`, `wasmJs` | `coroutines`, `coroutines-android`, `coroutines-jvm`, `coroutines-iosarm64`, `coroutines-iossimulatorarm64`, `coroutines-macosarm64`, `coroutines-js`, `coroutines-wasm-js` |
| `junit` | Kotlin/JVM library; also usable from Android host tests | `junit` |
| `compose` | `android`, `jvm` (desktop), `iosArm64`, `iosSimulatorArm64`, `macosArm64`, `js`, `wasmJs` | `compose`, `compose-android`, `compose-jvm`, `compose-iosarm64`, `compose-iossimulatorarm64`, `compose-macosarm64`, `compose-js`, `compose-wasm-js` |
| `device` | `android` | `device`, `device-android` |

Some helpers exist only on part of an artifact's targets:

- `core`: `TemporaryDirectory`, `FixtureDirectory`, and `SnapshotReferenceDirectory` use `java.io`
  and exist on JVM and Android only.
- `compose`: the JUnit 4 `ComposeTestRule` helpers and `ThemedComposeRule` exist on JVM and Android;
  `captureToPng` and `deviceConfiguration` support all published targets, with extra overrides on Android.
- `compose`: on JS and Wasm, `runComposeUiTest` returns a promise that the test function must return, and
  the tests need a browser.
- `coroutines`: on JS and Wasm, `runTestWithMain` returns a promise that the test function must return.

## What CI verifies

| Artifact/target | Producer behavior checks | Independent Maven consumer checks |
|---|---|---|
| `core` JVM | Unit tests, including concurrency and real-time observation | Runs a tool without test-framework dependencies |
| `core` Android | Host unit tests | Compiles and runs host probes |
| `core` iOS simulator | Common unit tests on the simulator | Compiles the simulator variant |
| `core` iOS device | Compilation and ABI validation | Compiles the device variant |
| `core` macOS, JS, Wasm | Common unit tests on macOS and on Node.js | Compiles the macOS, JS, and Wasm variants |
| `junit` JVM | JUnit 4 and Jupiter adapter tests | Runs both frameworks in separate consumers; Jupiter is absent from the JUnit 4 consumer |
| `junit` Android | Used by sample host tests | Runs the rule in Android host tests |
| `coroutines` JVM, Android, iOS | Common tests on every target, including the iOS simulator | Runs `runTestWithMain` from common tests on every consumer target |
| `coroutines` macOS, JS, Wasm | Common tests on macOS and on Node.js | Not checked yet |
| `compose` JVM/desktop | UI tests with the host renderer | Loads core/matcher APIs from the published JVM variant |
| `compose` Android | Robolectric helpers and sample instrumented UI tests | Compiles the Android variant and loads matcher APIs in host tests |
| `compose` iOS | Compilation, ABI validation, and common UI tests on the simulator | Compiles both native variants |
| `compose` macOS | Compilation, ABI validation, and common UI tests on the macOS host | Compiles the macOS variant |
| `compose` JS, Wasm | Compilation, ABI validation, and common UI tests in headless Chrome | Compiles both web variants |
| `device` Android | Pure-logic host tests and instrumented tests on API 26, 33, and 35 | Compiles an actual UiAutomator query using the published Android variant |

**The common Compose UI tests run on the iOS simulator, the macOS host, and headless Chrome in CI.** The
waits, matchers and assertions, scrolling, gestures, geometry, image capture, device configuration, and
failure diagnostics helpers are exercised through `runComposeUiTest` on `iosSimulatorArm64`, `macosArm64`,
`js`, and `wasmJs`, using the same tests as desktop. The JUnit 4 rule helpers are JVM or Android only and
are not tested on the other targets. Nothing runs inside a real app host, such as UIKit interop, an AppKit
window, or a page's own canvas, so an app should still check those workflows in its own test host.

**The JS and Wasm tests of `core` and `coroutines` run on Node.js only, and those of `compose` in headless
Chrome only.** Other browsers are not tested. Both runtimes are single-threaded: `observeFlow` drops events
that arrive after its timeout, but its timer cannot interrupt synchronous upstream work until that work
suspends, and a Compose wait cannot yield to work that is not driven by the test's own clock and dispatcher.
`runTestWithMain` and `runComposeUiTest` return a promise there, so return it from the test function as
with `runTest`.

Android's declared minimum is API 26. The instrumented suites run on API 26 (the minimum), 33 (per-app
locales), and 35, each on one `google_apis` x86_64 emulator. The sample also exercises a short window
with 200% font scale. This is still not a full device/OS matrix: no physical devices, form factors, or
the API levels in between.

## Using the library

Use the base Gradle coordinates (`core`, `junit`, `coroutines`, `compose`, `device`); Gradle selects the appropriate
published variant. Install helpers in test configurations except when deliberately shipping `core`
in a tool. See the [testing guide](testing-guide.md) for KMP source sets and runner configuration.

The [consumer build](../verification/consumer/README.md) checks staged Maven publications before release
and public Maven Central downloads after publication. The runnable samples use local project dependencies
and demonstrate behavior; they are not a substitute for this packaging check.
