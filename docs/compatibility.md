# Compatibility and verification

The published library targets JVM 17 bytecode and Android minSdk 26. Building this repository uses
JDK 21, Android SDK 37.1, and the checked-in Gradle 9.8.2 wrapper. Native compilation and simulator tests
require macOS with Xcode selected.

The following versions are tested together. This is a tested configuration, not a claim that every
older or newer toolchain is compatible.

| Component | Tested version |
|---|---|
| Kotlin | 2.5.0 |
| Android Gradle Plugin | 9.4.1 |
| kotlinx.coroutines | 1.11.0 |
| Compose Multiplatform | 1.13.0 |
| AndroidX Compose test manifest | 1.13.0 |
| JUnit 4 | 4.13.2 |
| JUnit Jupiter | 6.1.3 |
| Android instrumented-test emulator | API 26, 33, 35 |

The [version catalog](../gradle/libs.versions.toml) pins all dependency and plugin versions. JUnit's
Jupiter extension API is `compileOnly` in `junit`; a Jupiter consumer supplies its API, engine, and
launcher. A JUnit 4 consumer does not need Jupiter. Android applications using AGP 9 use its built-in
Kotlin support.

## What CI verifies

| Artifact/target | Producer behavior checks | Independent Maven consumer checks |
|---|---|---|
| `core` JVM | Unit tests, including concurrency and real-time observation | Runs a tool without test-framework dependencies |
| `core` Android | Host unit tests | Compiles and runs host probes |
| `core` iOS simulator | Common unit tests on the simulator | Compiles the simulator variant |
| `core` iOS device | Compilation and ABI validation | Compiles the device variant |
| `core` macOS, JS, Wasm | Common unit tests on macOS and on Node.js | Not checked yet |
| `junit` JVM | JUnit 4 and Jupiter adapter tests | Runs both frameworks in separate consumers; Jupiter is absent from the JUnit 4 consumer |
| `junit` Android | Used by sample host tests | Runs the rule in Android host tests |
| `coroutines` JVM, Android, iOS | Common tests on every target, including the iOS simulator | Runs `runTestWithMain` from common tests on every consumer target |
| `coroutines` macOS, JS, Wasm | Common tests on macOS and on Node.js | Not checked yet |
| `compose` JVM/desktop | UI tests with the host renderer | Loads core/matcher APIs from the published JVM variant |
| `compose` Android | Robolectric helpers and sample instrumented UI tests | Compiles the Android variant and loads matcher APIs in host tests |
| `compose` iOS | Compilation, ABI validation, and common UI tests on the simulator | Compiles both native variants |
| `device` Android | Pure-logic host tests and instrumented tests on API 26, 33, and 35 | Compiles an actual UiAutomator query using the published Android variant |

**The common Compose UI tests run on the iOS simulator in CI.** The waits, matchers and assertions,
scrolling, and geometry helpers are exercised through `runComposeUiTest` on `iosSimulatorArm64`, using
the same tests as desktop. Image capture, device configuration overrides, and the JUnit 4 rule helpers
are JVM or Android only and are not tested on iOS. Neither is anything inside a real iOS app host, such
as UIKit interop, so an iOS app should still check those workflows in its own test host.

**JS and Wasm tests run on Node.js only.** Browser runtimes are not tested. Both are single-threaded:
`observeFlow` drops events that arrive after its timeout, but its timer cannot interrupt synchronous
upstream work until that work suspends. `runTestWithMain` returns a promise there, so return it from
the test function as with `runTest`.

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
