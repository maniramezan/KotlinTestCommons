# Testing guide

Choose dependencies according to where tests run. `core` contains no test framework and can also be
used in development tools. `junit`, `coroutines`, `compose`, and `device` belong in test configurations.
Some of them expose libraries through `api`: `coroutines` and `junit` bring `kotlinx-coroutines-test`,
`device` brings JUnit 4 and AndroidX Test, and `compose` brings the Compose runtime, `ui`, and `ui-test`.
`junit` brings neither JUnit 4 nor Jupiter; the suite supplies the framework it runs on.
See the [compatibility and verification matrix](compatibility.md) for tested versions, the minimum
consumer toolchain, each artifact's exact targets, and platform limits.

## Kotlin Multiplatform

With `mavenCentral()` configured, add the dependencies to the owning source sets. Pin
`testCommonsVersion` to your chosen [release](https://github.com/maniramezan/KotlinTestCommons/releases).
This example assumes a project with a JVM target; omit `jvmTest` when that target is absent.

<!-- x-release-please-start-version -->
```kotlin
val testCommonsVersion = "0.6.1"

kotlin {
    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation("io.github.maniramezan.testcommons:core:$testCommonsVersion")
            implementation("io.github.maniramezan.testcommons:coroutines:$testCommonsVersion")
            implementation("io.github.maniramezan.testcommons:compose:$testCommonsVersion")
        }
        jvmTest.dependencies {
            implementation("io.github.maniramezan.testcommons:junit:$testCommonsVersion")
        }
    }
}
```
<!-- x-release-please-end -->

`core`, `coroutines`, and `compose` publish `android`, `jvm`, `iosArm64`, `iosSimulatorArm64`, `macosArm64`,
`js`, and `wasmJs` variants; a `commonTest` that also compiles for another target, such as `iosX64`, cannot
resolve them. In that case, add them to the test source sets of the supported targets instead, such as
`jvmTest`.

Add `compose` only if your shared tests exercise Compose UI. For common UI tests, use
`androidx.compose.ui.test.v2.runComposeUiTest` and opt in to `androidx.compose.ui.test.ExperimentalTestApi`
where required. `ComposeTestRule` and `ThemedComposeRule` are available on JVM and Android; in common code,
theme content with `setThemedContent(theme) { ... }` on `ComposeUiTest`. `deviceConfiguration`, image
capture, and `withFailureDiagnostics` work on every target; on every target but Android, `deviceConfiguration`
changes Compose's composition locals only, and the Android-only settings such as locales and dark mode come
from its Android overload.

For the experimental macOS target, set `org.jetbrains.compose.experimental.macos.enabled=true` in
`gradle.properties` when using the Compose plugin.

On JS and Wasm, Compose renders through Skiko's WebAssembly build, so UI tests need a browser instead of
Node.js. Configure `binaries.executable()` and `browser { testTask { useKarma { useChromeHeadless() } } }` on the `js` and `wasmJs`
targets, and write each test with an expression body, `@Test fun shows() = runComposeUiTest { ... }`, so it
returns the promise. The [compose module build](../compose/build.gradle.kts) shows this setup.

In an Android KMP library using AGP 9, enable `withHostTest {}` and `withDeviceTest {}` on the Android
target as needed. Put `junit` in `androidHostTest` and `device` in `androidDeviceTest`, not `commonTest`.
Use `androidx.test.runner.AndroidJUnitRunner` as the instrumentation runner. The library's
[device module](../device/build.gradle.kts) shows this setup.

## Android applications

A regular Android app uses `testImplementation` for local tests and `androidTestImplementation` for
instrumented tests. AGP 9 provides Kotlin support directly; do not add the Kotlin Android plugin.
The [Android sample build](../samples/android/build.gradle.kts) pins the dependencies in the shared
version catalog and demonstrates the complete configuration.

Compose tests that use `createComposeRule()` or the default `ThemedComposeRule { ... }` need the
`androidx.compose.ui:ui-test-manifest` artifact in `debugImplementation`. Tests using
`createAndroidComposeRule<YourActivity>()` instead use the app's own activity. Pass that rule to
`ThemedComposeRule(rule) { ... }` only when the activity leaves its content for the test to install;
an activity that already calls `setContent` should be tested through its existing content. The themed rule
keeps the wrapped rule's type, so `composeRule.delegate.activity` reaches the activity.

UiAutomator sees Compose test tags when an ancestor enables resource IDs:

```kotlin
val ids = AutomationId("sample")
Column(Modifier.semantics { testTagsAsResourceId = true }) {
    BasicText("Ready", Modifier.testTag(ids.make("home", "status", "ready")))
}
```

Select a tag with `By.res(fullTag)`; use the single-argument overload because the tag is already the
complete resource name. Give interactive controls meaningful spoken labels independently of their
tags. See the [sample device test](../samples/android/src/androidTest/kotlin/io/github/maniramezan/testcommons/samples/android/CatalogDeviceTest.kt).

For app configuration supplied through instrumentation arguments, `instrumentationArgument(name)`
reads a nonempty value directly. To expose selected arguments through `System.getProperty` before the
app starts, subclass `InstrumentationArgsRunner` with the allowed names and configure that subclass as
`testInstrumentationRunner`. The base runner requires this explicit selection.

## Shared coroutine tests

`MainDispatcherRule` and `MainDispatcherExtension` need JUnit, so `commonTest` code, which also runs on
iOS, macOS, JS, and Wasm, uses the `coroutines` artifact instead. `runTestWithMain` installs a test
dispatcher as `Dispatchers.Main`, runs the body like `runTest` on that dispatcher's scheduler, and
restores the platform dispatcher afterward, even when the body fails:

```kotlin
class ProfileModelTest {
    @Test
    fun loads() = runTestWithMain {
        val model = ProfileModel()
        launch(Dispatchers.Main) { model.load() }
        advanceUntilIdle()
        assertEquals("Ready", model.state)
    }
}
```

Use an expression body, as above, so the test returns the result: on JS and Wasm it is a promise, and
discarding it lets the test pass before its body completes. When several tests share setup, call
`MainDispatcherFixture`'s `install()` from `@BeforeTest` and `reset()` from `@AfterTest`, and pass its
`dispatcher` to `runTest`. The
[Android sample's shared-style test](../samples/android/src/test/kotlin/io/github/maniramezan/testcommons/samples/android/CatalogModelMainDispatcherTest.kt)
runs this pattern against a real model.

## JUnit Jupiter

`MainDispatcherExtension` targets JUnit Jupiter and is tested with Jupiter 6.x. Jupiter's extension API
is `compileOnly` in the library, so consumers must add their own Jupiter dependencies and enable the
JUnit Platform. The
[JVM sample build](../samples/jvm/build.gradle.kts) demonstrates Jupiter and Vintage together; Vintage
is needed only when running JUnit 4 tests through the same platform.

Register the extension as an instance field with `@JvmField` and `@RegisterExtension`, and pass
`mainDispatcher.dispatcher` to `runTest`. Alternatively, annotate the class with
`@ExtendWith(MainDispatcherExtension::class)` and declare a `TestDispatcher` test parameter; the
extension injects the dispatcher it installed. See the
[complete Jupiter example](../samples/jvm/src/test/kotlin/io/github/maniramezan/testcommons/samples/jvm/GreetingCacheExtensionTest.kt).
Both dispatcher adapters change global `Dispatchers.Main`; avoid running tests that replace Main in
parallel within one JVM.

## Time, gates, and flows

`runTest` advances a coroutine test scheduler. `ManualClock` advances only injected time and its own
sleepers. Advancing either one does not advance the other. Use `runCurrent()` to establish a suspended
request or sleeper on the test scheduler before releasing a gate or advancing the manual clock. When
code under test takes a `Clock` and should follow `runTest`'s virtual time instead, pass
`TestScope.virtualClock()` from the `coroutines` artifact.

`CallRecorder.waitForCalls`, `ScriptedResponder.waitForCalls`, and `ManualClock.waitForSleepers` measure
real time and run their wait on `Dispatchers.Default`, so they wait in real time even inside `runTest`.
`waitUntil` measures real time but suspends with `delay` on the caller's dispatcher. When it is called
from `runTest` while work happens on a real dispatcher, wrap it in `withContext(Dispatchers.Default)` to
avoid spinning through virtual delays. For work scheduled entirely on the test scheduler, use
`runCurrent`, `advanceTimeBy`, or `advanceUntilIdle` instead.

Register `ScriptedResponder.hold(call)` before starting that call. Its zero-based call index determines
the response even when held calls finish out of order. Cancellation removes the gate waiter and
propagates to the caller. Prefer `Result.failure(TestError())` for a scripted failure; an unexpected
extra request throws `ScriptedResponder.Exhausted` and cannot be mistaken for that scripted error.

`observeFlow` starts its real-time budget before collection, even for synchronous upstream work, and
keeps collection on the caller's dispatcher. Always assert the stopping reason as well as values:

```kotlin
val observation = observeFlow(flowOf("Loading", "Ready"), maxCount = 5, timeout = 2.seconds) {
    it == "Ready"
}
assertEquals(listOf("Loading", "Ready"), observation.values)
assertEquals(FlowObservation.End.MATCHED, observation.end)
```

The budget uses cooperative cancellation; it cannot interrupt arbitrary blocking code. An event
predicate takes precedence over the event limit when the final allowed event also matches.

## Visibility, scrolling, and diagnostics

Every Compose wait requires a displayed node: one that is placed, has a nonzero size, and is at least
partly on screen. `waitUntilNotDisplayed` therefore also succeeds when matching nodes still exist off screen.
`waitForAnyTag` returns the first candidate tag, in argument order, that has a displayed node; a tagged node
that is composed but scrolled away does not count. Tags on the children of a node that merges its
descendants, such as the text inside a clickable row, exist only in the unmerged tree, so pass
`useUnmergedTree = true` to find them. Use `waitUntilAtLeastOneExists` from Compose when presence in the tree
is enough.

`assertSelectedCount(candidates, expected)` waits, within one budget, until at least one node matches
`candidates` and exactly `expected` of them report `Selected`. No candidates is a failure even for an
expected count of zero, because an unloaded screen would otherwise pass. The count is of semantics nodes as
the tree holds them, so pick a matcher that names the selectable items, such as
`hasAnyAncestor(hasTestTag("grid"))`. `selectedCount` reads the count without waiting.

For an item that has not yet been composed in a lazy list, use `scrollToNode`. Pass an explicit
container when several lists could contain the target. UiAutomator's `scrollUntilVisible` checks
before scrolling and after every attempt, including the final attempt. It resolves the container once
and keeps it for every attempt, looking it up again only after it goes stale; without an explicit
container it scrolls the scrollable node with the largest visible area. A false scroll result can mean
no accessibility event arrived; the helper continues within its attempt budget. A nonpositive budget
performs a lookup without scrolling. An explicit missing container ends the search.
Gestures use a 20% inset from container edges so small screens do not send a return scroll into system
bars or app chrome.

The Espresso `waitUntilDisplayed` and `waitUntilGone` require a displayed view in the same way: a
matching view that is hidden or scrolled out of its window counts as gone. UiAutomator's
`waitUntilGone(selector)` instead waits until no node matches at all.

`DiagnosticsOnFailureRule` saves a screenshot and hierarchy in the instrumentation package's external
files directory, under `test-diagnostics/<TestClass>/`. Pull that directory before uninstalling the
test APK. Reports and per-test logcat from connected tests are also uploaded by CI. Password replacement
verification can detect a changed mask, but cannot prove the underlying secret; assert the resulting
app behavior when the exact value matters.

## Runtime permissions

Use `grantPermissions` before launching an activity when the permission is a prerequisite.
To test the prompt itself, trigger the request and check the result of
`device.answerPermissionDialog(allow = true)`. Verify the resulting app behavior separately.
A customized permission controller may use different button IDs.

Permission changes persist across tests. Revoking a permission can kill the target process,
including instrumentation running inside it. Use `revokePermissions` from a separate process
when preparing a fresh launch.

## Device settings

`DeviceSettingsRule` and `UiDevice.withDeviceSettings` change global device settings: animation scales,
night mode (`cmd uimode night`), font scale, and rotation. Before changing a setting they read its value,
and afterward they write that value back or delete a setting that was unset, even when the test fails.
A restore failure after a failed test is reported along with the test's own failure. A test process that
dies mid-test cannot restore anything, so a crashed run can leave the device changed. Switching night
mode or font scale recreates activities that do not handle the configuration change; apply the rule
before launching the activity under test. Rotating to landscape freezes rotation until it is restored.

Per-app locales from `setAppLocales` are not part of the rule. They persist across app restarts and
test runs until an empty list restores the system locale.

## Troubleshooting

**`ObservationTimeout` or a spinning wait inside `runTest`.** `waitUntil` measures a real-time deadline
but polls with `delay` on the caller's dispatcher, which `runTest` skips in virtual time. When the
observed work runs on another thread, wrap the wait in `withContext(Dispatchers.Default) { ... }` so it
polls in real time. `waitForCalls` and `waitForSleepers` already wait on `Dispatchers.Default`. When the
work runs on the test scheduler, prefer `runCurrent()` or `advanceUntilIdle()`, which finish it
deterministically without a real-time budget.

**`MainDispatcherRule` fails with `NoClassDefFoundError` for an `org.junit` class.** `junit` declares
JUnit 4 as `compileOnly`. Add `junit:junit` to the test classpath; an Android app usually has it already.

**Espresso fails with `RootViewWithoutFocusException`.** Another app's "isn't responding" dialog has
taken window focus. Wrap the step in `retryingAfterAnrDialog { ... }`, which presses the dialog's Wait
and runs the step once more; `UiDevice.dismissAnrDialog(appPackage)` only presses Wait. Neither answers
a crash dialog or the app under test's own dialog.

**`createComposeRule()` or `ThemedComposeRule` cannot start an activity on Android.** The rule hosts
content in `androidx.activity.ComponentActivity`, which the app must declare. Add
`debugImplementation("androidx.compose.ui:ui-test-manifest:<androidx.compose version>")`; in an Android
KMP library, add it to the host or device test source set that runs the rule.

**Gradle cannot resolve `core`, `coroutines`, or `compose` for a target such as `iosX64`.** They publish
only `android`, `jvm`, `iosArm64`, `iosSimulatorArm64`, `macosArm64`, `js`, and `wasmJs` variants. Move the
dependency from `commonTest` to the test source sets of those targets, as described in
[Kotlin Multiplatform](#kotlin-multiplatform).

**`MainDispatcherExtension` tests do not run, or the JUnit Platform fails to start.** Jupiter is
`compileOnly` in `junit`. Add `org.junit.jupiter:junit-jupiter-api` to the test compile classpath,
`junit-jupiter-engine` and `org.junit.platform:junit-platform-launcher` to the test runtime classpath, and
call `useJUnitPlatform()` on the test task. Add `org.junit.vintage:junit-vintage-engine` too when JUnit 4
tests run on the same platform. The [JVM sample build](../samples/jvm/build.gradle.kts) has all four.

**`setAppLocales` throws `UnsupportedOperationException`.** Per-app locales need Android 13 (API 33).
Skip the test below API 33, for example with `assumeTrue(Build.VERSION.SDK_INT >= 33)`, or override the
locale in-process with Compose's `deviceConfiguration(locales = ...)`.

**`captureToPng` fails or returns blank images under Robolectric.** Run the host tests with the
`robolectric.pixelCopyRenderMode=hardware` system property and native graphics, such as
`@GraphicsMode(GraphicsMode.Mode.NATIVE)` on the test class. The
[compose module build](../compose/build.gradle.kts) sets the property on its host test task.

**A JS or Wasm test passes even though its body fails.** `runTest`, `runTestWithMain`, and
`runComposeUiTest` return a promise there. Return it from the test function with an expression body,
`@Test fun loads() = runTestWithMain { ... }`; a block body that calls them discards the promise.

**A Compose UI test fails to start on JS or Wasm under Node.js.** Compose's web renderer needs a browser.
Run those targets' tests with `browser { testTask { useKarma { useChromeHeadless() } } }`, as described in
[Kotlin Multiplatform](#kotlin-multiplatform).

## Contributing

Work on a feature branch and configure the push guard with `git config --local core.hooksPath .githooks`.
Run the commands below before opening a PR. The first two include tests, style, ABI checks, coverage
floors, and changed-line coverage. `check` runs the Compose JS and Wasm tests in headless Chrome, so Chrome
must be installed. The device commands require an emulator and run sequentially.

```sh
./gradlew check
./gradlew koverXmlReport
python3 Scripts/check-coverage.py --diff-base origin/main
./gradlew :device:connectedAndroidDeviceTest
./gradlew :samples:android:connectedDebugAndroidTest
```

After an intentional public API change, run `./gradlew updateApi` and include the API dumps. Generate API
docs with `./gradlew dokkaGenerate`. Samples are not published and do not affect the library coverage
floors. Put migration notes in PR descriptions and release notes on GitHub Releases.

The [independent consumer build](../verification/consumer/README.md) verifies staged publications through
Maven coordinates before publishing and verifies public downloads afterward. For publishing credentials,
release preparation, and safe retries, see the [release guide](releasing.md).
