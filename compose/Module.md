# Module compose

Compose UI test helpers: waits, matchers, scrolling, assertions, geometry, a themed rule, and device
configuration overrides. Waits work on `ComposeUiTest` and on JUnit 4 `ComposeTestRule`. Add it to
Compose UI tests. It exposes the Compose runtime, `ui`, and `ui-test`, plus `ui-test-junit4` on JVM and
Android, through `api`.

Targets: Android, desktop JVM, and iOS (`iosArm64`, `iosSimulatorArm64`). There is no macOS, JS, or Wasm
variant, so it does not resolve in a `commonTest` that also compiles for those targets. Some helpers
exist on fewer targets:

- The `ComposeTestRule` overloads and `ThemedComposeRule` exist on JVM and Android.
- `captureToPng` exists on Android and desktop JVM.
- `deviceConfiguration`, for `DeviceConfigurationOverride`, exists on Android only.
