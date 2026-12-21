# KotlinTestCommons

Shared test helpers for Kotlin, Android, and Compose Multiplatform. This is the Kotlin counterpart of
[SwiftTestCommons](https://github.com/maniramezan/SwiftTestCommons).

| Artifact | Targets | Use it for | Add it to |
|---|---|---|---|
| `core` | JVM, Android, iOS (`iosArm64`, `iosSimulatorArm64`), macOS (`macosArm64`), JS, Wasm (`wasmJs`) | Spies, scripted fakes, a manual clock, async waits, flow observation, layout geometry, automation IDs, temporary files and fixtures (files on JVM and Android only). No test-framework imports. | Any test source set; can also ship in tools and apps |
| `junit` | JVM | `MainDispatcherRule` (JUnit 4) and `MainDispatcherExtension` (JUnit Jupiter, tested with 6.x). | JVM and Android unit tests |
| `coroutines` | Same as `core` | `MainDispatcherFixture` and `runTestWithMain`: swap `Dispatchers.Main` for a test dispatcher from shared `commonTest` code. | Shared `commonTest` and any coroutine tests |
| `compose` | Android, desktop JVM, iOS (`iosArm64`, `iosSimulatorArm64`), macOS (`macosArm64`), JS, Wasm (`wasmJs`) | Compose UI test waits, matchers, scrolling, gestures, assertions, geometry, themed content, device configuration overrides, image capture, and failure diagnostics. | Compose UI tests |
| `device` | Android | Espresso waits and matchers, UiAutomator snapshots, gestures, verified text entry, launch, diagnostics, device settings. | Instrumented tests |

The library targets JVM 17 bytecode and Android minSdk 26. Built with Kotlin 2.5, AGP 9, and Compose
Multiplatform 1.13; consumers need at least the Kotlin, Compose, and coroutines versions in the
[compatibility matrix](docs/compatibility.md#minimum-consumer-toolchain). Building this repository
requires JDK 21 and Android SDK 37.1; iOS and macOS tests also require macOS and Xcode, and the Compose JS
and Wasm tests require Chrome.

Some artifacts expose their dependencies through `api`: `coroutines` and `junit` bring
`kotlinx-coroutines-test`, `device` brings JUnit 4 and AndroidX Test, and `compose` brings the Compose
runtime, `ui`, and `ui-test` (plus `ui-test-junit4` on JVM and Android). `junit` brings neither JUnit 4
nor Jupiter. The [compatibility matrix](docs/compatibility.md#targets-per-artifact) lists each
artifact's exact targets and the helpers limited to some of them.

Start with the [runnable sample apps](samples/README.md), the [testing guide](docs/testing-guide.md),
the [compatibility matrix](docs/compatibility.md), or browse the [API documentation](https://maniramezan.github.io/KotlinTestCommons/).

## Installation

Add `mavenCentral()` to your dependency repositories. Choose the artifacts for your test environment;
Android dependencies below use a regular Android application's source-set names.

<!-- x-release-please-start-version -->
```kotlin
dependencies {
    testImplementation("io.github.maniramezan.testcommons:core:0.5.0")
    testImplementation("io.github.maniramezan.testcommons:junit:0.5.0")
    testImplementation("io.github.maniramezan.testcommons:coroutines:0.5.0")
    androidTestImplementation("io.github.maniramezan.testcommons:compose:0.5.0")
    androidTestImplementation("io.github.maniramezan.testcommons:device:0.5.0")
}
```
<!-- x-release-please-end -->

<!-- x-release-please-start-version -->
The example pins `0.5.0`.
<!-- x-release-please-end -->

Use a specific [release](https://github.com/maniramezan/KotlinTestCommons/releases). Tags are bare SemVer
(`0.1.0`), never `v0.1.0`. Before 1.0, a minor release can contain breaking changes.
For Kotlin Multiplatform source sets and JUnit Jupiter setup, see the [testing guide](docs/testing-guide.md).

## Dependency spies and fakes

`CallRecorder<T>` records arguments in arrival order. Recording never suspends, so it works from callbacks
on any thread:

```kotlin
val recorder = CallRecorder<String>()
val client = FakeClient(onRequest = recorder::record)
client.fetch("a")
assertEquals(listOf("a"), recorder.values)
```

`lastValue` is the newest value or `null`, `callCount` is the number recorded, `reset()` clears the
history, and `waitForCalls(n)` waits in real time for at least *n* calls.

`ScriptedResponder<Request, Response>` answers call *n* with outcome *n* and records requests. `hold(call)`
returns an `AsyncGate` that suspends that call so in-flight state can be asserted. Calls after the script
get the optional `fallback` outcome; without one, running out throws `ScriptedResponder.Exhausted`, never
a scripted error:

```kotlin
val responder = ScriptedResponder<String, Int>(listOf(Result.failure(TestError()), Result.success(42)))
val repository = Repository(fetch = responder::respond)
```

`ScriptedValues` hands out deterministic IDs or dates with `Fail`, `RepeatLast`, or `Fallback` exhaustion.
`TestError()` is a payload-free exception; all instances are equal.

## Time and async coordination

`ManualClock` is a `kotlin.time.Clock`, a `TimeSource.WithComparableMarks`, and a millisecond source
(`clock::currentTimeMillis`). Its `sleep` resumes only when a test advances it:

```kotlin
val clock = ManualClock()
val job = launch { debouncer.submit("query") }
clock.waitForSleepers(1)
clock.advanceBy(300.milliseconds)
```

`advanceTo(elapsed)` and `sleepUntil(deadline)` take an absolute time since the clock's `start` instead
of a relative duration; `advanceTo` rejects a target earlier than the current time. For code that calls `delay` directly, prefer `runTest` and its virtual time.

`waitUntil` polls with a monotonic real-time deadline and throws `ObservationTimeout` with the last value:

```kotlin
val count = withContext(Dispatchers.Default) {
    waitUntil(2.seconds, observe = { model.count }) { it >= 3 }
}
```

Inside `runTest`, `delay` is virtual, so wait from `Dispatchers.Default` when the observed work runs on
another thread. `observeFlow` collects a flow with an event budget and a real-time budget, and reports
whether it matched, reached the limit, finished, or timed out. `AsyncGate` is a one-shot signal with a
`waiterCount` for establishing interleavings.

`MainDispatcherRule` (JUnit 4) and `MainDispatcherExtension` (JUnit Jupiter) install a test dispatcher as
`Dispatchers.Main` and always restore it. The `junit` artifact does not bring JUnit 4 or Jupiter with it;
your suite already provides the framework it runs on. With `@ExtendWith(MainDispatcherExtension::class)` the
dispatcher is injected as a `TestDispatcher` test parameter:

```kotlin
@get:Rule val mainDispatcher = MainDispatcherRule()

@Test fun loads() = runTest(mainDispatcher.dispatcher) {
    assertEquals("Ready", repository.load())
}
```

Shared `commonTest` code, which also runs on iOS, uses the `coroutines` artifact instead.
`runTestWithMain` installs the dispatcher around one test; `MainDispatcherFixture` pairs `install()` and
`reset()` with `@BeforeTest` and `@AfterTest`:

```kotlin
@Test fun loads() = runTestWithMain {
    val model = ProfileModel()
    advanceUntilIdle()
    assertEquals("Ready", model.state)
}
```

`runTestWithMain(context = ...)` adds context such as a `CoroutineName` to the test scope, and
`TestScope.virtualClock()` returns a `Clock` that reads the scope's virtual time.

## Layout geometry and reading order

`Frame` is a rectangle in one coordinate space. `FrameGeometry` checks containment, overlap, alignment, and
gaps; `ReadingOrder` checks that items read in order on one row, left to right or right to left. Invalid
frames and tolerances never match. The `compose` and `device` artifacts build frames from semantics nodes
and accessibility nodes:

```kotlin
assertReadingOrder(onNodeWithTag("day-1"), onNodeWithTag("day-2"), ReadingDirection.RIGHT_TO_LEFT)
```

The checks also work on frames from any source. Build one with `Frame(left, top, right, bottom)` or
`Frame.fromSize(x, y, width, height)`. `FrameGeometry` offers `isUsable`, `contains`, `overlaps`,
`horizontallyAligned`, and `horizontalGap`; `ReadingOrder` offers `sharesRow`, `isReadAfter`, and
`firstAdjacentPair`, which finds two adjacent items, such as consecutive days, on one row.

## Automation identifiers

`AutomationId` builds the same identifiers on Android and iOS: `<namespace>.<screen>.<region>.<element>[.<key>]`,
with snake_case segments and a percent-encoded key. Keep the catalog in the app:

```kotlin
val ids = AutomationId("myapp")
Modifier.testTag(ids.make("home", "feed", "video_card", key = video.id))
```

## Temporary files and fixtures

These helpers use `java.io` and exist on the JVM and Android only. `TemporaryDirectory` creates a
uniquely named directory and writes nested files; paths escaping it are rejected. Clean up with
`remove()` or `use { }`. `FixtureDirectory` reads text or bytes from a root folder or a test class's
resources. `SnapshotReferenceDirectory` finds an existing reference folder for a test class and returns
`null` otherwise, so the snapshot library keeps its default. `fixtureEnvironment` builds environments
without global state.

## Compose UI tests

Waits work on `ComposeUiTest` (`runComposeUiTest`) and on JUnit 4 `ComposeTestRule` with the same names and
parameters. `waitUntil...` helpers take any matcher; `waitFor...` helpers are shortcuts that return the node.
Every one of them requires nodes to be displayed, that is at least partly on screen:

```kotlin
@get:Rule val composeRule = ThemedComposeRule { content -> AppTheme(content = content) }

@Test fun showsFeed() {
    composeRule.setContent { HomeScreen() }
    composeRule.waitForText("New videos")
    composeRule.waitUntilNotDisplayed(hasText("Loading"))
    composeRule.scrollToNode(hasTestTag("video_42")).assertMinimumTouchTarget()
}
```

- Waits: `waitUntilDisplayed`, `waitUntilNotDisplayed`, `waitForText`, `waitForTag`, `waitForContentDescription`.
- State selection: `waitForAnyTag` returns the first tag, in argument order, with a displayed node.
- Selection counts: `selectedCount(candidates)` reads how many matching nodes report `selected`; `assertSelectedCount(candidates, expected)`
  waits for at least one candidate and an exact count, and fails on no candidates even for zero.
- Matchers: `hasTestTagStartingWith`, `hasRole`, `hasError`, `onNodeWithRequiredContentDescription`, and
  `onTextInputNode`, which finds the one node that takes text among several sharing a tag, such as a search
  bar's icon and field.
- Scrolling: `scrollContainer(ScrollAxis)` picks the largest container on an axis; `scrollByViewport` and
  `scrollToNode` use semantics actions, so they work with lazy lists.
- Gestures: `dragWithHold(to)` long-presses before dragging, as reorderable lists need; `swipeToDismiss()`
  swipes toward the end edge in either layout direction; `pullToRefresh()` pulls down and settles before release.
- Assertions: `assertMinimumTouchTarget` (48 dp using touch bounds by default, so a small icon with an expanded hit area
  passes), `assertClickableNodesLabelled` (every clickable node has a spoken label), `replaceTextVerified`,
  `assertReadingOrder`, `assertNoOverlap`, `assertContainedIn`.
- Geometry: `frameInRoot()` returns a node’s bounds in root pixels as a core `Frame`.
- Budgets: waits default to `DefaultUiTimeout` (5 seconds). Use `LongUiTimeout` (15 seconds) for cold starts.
- Theming: `ThemedComposeRule` wraps every JUnit 4 `setContent` in a theme and keeps the wrapped rule as
  `delegate`, so `createAndroidComposeRule<MyActivity>()` still reaches its activity. `setThemedContent` does
  the same for `ComposeUiTest` in shared, JUnit 5, iOS, macOS, and web tests.
- Compare a captured image with a decoded reference using `node.captureToImage().assertMatchesGolden(golden)`.
  The default is exact. Use `GoldenTolerance` to allow a small per-channel difference or a fraction of
  differing pixels. Keep separate references for each renderer and density.
- `MainTestClock.advanceFrames(n)` steps animations frame by frame. `captureToPng()` returns PNG bytes on every
  target. `withFailureDiagnostics(onFailure) { ... }` hands a failing block's semantics tree and screenshot to
  your code while the screen is still showing, then rethrows.

The `ComposeTestRule` overloads and `ThemedComposeRule` exist on JVM and Android only; on iOS, macOS, JS, and
Wasm, use the `ComposeUiTest` overloads inside `runComposeUiTest`. On JS and Wasm, run the tests in a browser
and return `runComposeUiTest`'s result from the test function, because it is a promise there.

`deviceConfiguration` combines layout direction, font scale, forced size, and window size overrides on every
target; on desktop, iOS, macOS, and the web, where Compose's own overrides throw, it provides the composition
locals instead.
On Android an overload adds locales, dark mode, font weight, round screen, UI mode, and touchscreen:

```kotlin
DeviceConfigurationOverride(deviceConfiguration(locales = LocaleList("fa-IR"), fontScale = 2f)) {
    AppTheme { Calendar() }
}
```

## Instrumented tests

The `device` artifact keeps JUnit 4 as an API dependency, unlike `junit`: `AndroidJUnitRunner` runs every
instrumented test on it, and the rules below extend it.

Espresso:

- `waitUntilDisplayed` and `waitUntilGone` keep the main thread running while they wait, check every
  `pollInterval` (50 ms by default), and check once more at the deadline.
- `hasResourceEntryName` matches views without the app's `R` class.
- `withIndex` picks one of several matches.
- `View.containsText` finds text inside `AndroidView` interop.

UiAutomator:

- `AccessibilitySnapshot.capture()` reads every window's tree in one pass, including Compose UI, other
  apps, and system dialogs. `findTapTarget` resolves Compose's split semantics to the clickable node, and
  `UiDevice.tap(element)` taps it.
- `uniqueObject` fails on ambiguous selectors. `waitUntilGone(selector)` waits until nothing matches.
- `setTextVerified` checks the field's text afterward.
- `scrollUntilVisible` makes bounded scrolls.
- `dragWithHold` performs a real long-press drag, holding for 1.5 times the device's long-press timeout by
  default. `pressBackReliably` dispatches back even when Compose
  navigation emits no content-change event.
- `retryingAfterAnrDialog { ... }` runs a step once more when it failed for want of window focus
  behind another app's "isn't responding" dialog, after pressing the dialog's Wait. Espresso sends
  nothing before it has focus, so the retry never repeats an action; other failures are rethrown
  without looking for a dialog. It never presses Close app, never answers a crash dialog, and leaves
  the app under test's own dialog alone. `dismissAnrDialog` presses Wait on its own.

Device settings:

- `IdlingResourceRule` registers Espresso resources for a test and preserves existing registrations.
- `waitForNotification`, `waitUntilNotificationGone`, and `clearNotifications` operate on the target
  app only. Use UiAutomator’s `openNotification()` to interact with the shade.
- Use `grantPermissions` for setup and `answerPermissionDialog` to exercise the system prompt.
  Revoking permissions can terminate the target process.
- Register `AnrDialogWatcher` with UiAutomator’s `watchFor` to handle ANR dialogs during a search.
- `DeviceSettingsRule` turns animations off for each test by default, and can also switch dark mode, scale
  fonts, or rotate to landscape. `UiDevice.withDeviceSettings(...) { ... }` does the same around a block.
  Both record each value first and write it back afterward, deleting settings that were unset, even when
  the test fails:

  ```kotlin
  @get:Rule val settings = DeviceSettingsRule(darkMode = true, fontScale = 1.3f)
  ```

- `setAppLocales` sets an app's languages on Android 13+. The setting outlives the test, so pass an empty
  list in a `finally` block or `@After` method to restore the system locale.

Launching and runners:

- `launchTargetApp { ... }` starts the instrumented app in a fresh task; the block can add extras to the
  launch intent. `launchDeepLink(uri)` opens a link in the app. To start an app the test does not
  instrument, use UiAutomator's `uiAutomator { startApp(packageName) }`.
- Subclass `InstrumentationArgsRunner` with an explicit set of argument names to copy `-e` arguments
  to system properties, then configure that subclass as the runner. `instrumentationArgument(name)`
  reads an argument directly.
- `DiagnosticsOnFailureRule` saves a screenshot and the window hierarchy when a test fails.

## Contributing

Work on a feature branch and merge through a pull request. Run
`git config --local core.hooksPath .githooks` once per checkout to block direct pushes to `main`.
Run these before opening a pull request (CI runs the same checks):

```sh
./gradlew check
./gradlew koverXmlReport && python3 Scripts/check-coverage.py --diff-base origin/main
./gradlew :device:connectedAndroidDeviceTest
python3 Scripts/check-doc-versions.py
```

`check` runs every target's tests (including the iOS simulator on macOS and the Compose JS and Wasm tests
in headless Chrome), ktlint, the public API check, and each module's coverage floor. After an intended API change, run `./gradlew updateApi`. API docs are
built with `./gradlew dokkaGenerate`.

CI also stages Maven publications and runs the [independent consumer build](verification/consumer/README.md).
This checks the packaging used by external applications, beyond the samples' local project dependencies.

Conventional Commits determine versions. release-please keeps a release PR open with the next version
and its notes; merging that PR publishes to Maven Central, and the tag and GitHub Release follow
successful public verification. See the [release and secrets guide](docs/releasing.md). There is no `CHANGELOG.md`.
See [AGENTS.md](AGENTS.md) for conventions.

## License

MIT.
