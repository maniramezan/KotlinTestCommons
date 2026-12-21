# Module compose

Compose UI test helpers for Android, desktop, and iOS: waits, matchers, scrolling, gestures, assertions,
geometry, themed content, device configuration overrides, image capture, and failure diagnostics. Waits work
on `ComposeUiTest` and on JUnit 4 `ComposeTestRule` with the same names and parameters. Add it to Compose UI
tests. It exposes the Compose runtime, `ui`, and `ui-test`, plus `ui-test-junit4` on JVM and Android, through `api`.

Targets: Android, desktop JVM, and iOS (`iosArm64`, `iosSimulatorArm64`). There is no macOS, JS, or Wasm
variant, so it does not resolve in a `commonTest` that also compiles for those targets. Some helpers
exist on fewer targets:

- The `ComposeTestRule` overloads and `ThemedComposeRule` exist on JVM and Android.
- `captureToPng` and `deviceConfiguration` work on all published targets. Additional configuration options are Android-only.
