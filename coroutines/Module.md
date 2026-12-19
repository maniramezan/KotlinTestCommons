# Module coroutines

Swaps `Dispatchers.Main` for a test dispatcher from shared `commonTest` code. `runTestWithMain` installs
the dispatcher around one test, and `MainDispatcherFixture` pairs `install()` and `reset()` with
`@BeforeTest` and `@AfterTest`. Add it to shared `commonTest` and any coroutine tests. It exposes
`kotlinx-coroutines-test` through `api`.

Targets: Android, JVM, iOS (`iosArm64`, `iosSimulatorArm64`), macOS (`macosArm64`), JS, and Wasm
(`wasmJs`). On JS and Wasm, `runTestWithMain` returns a promise, like `runTest`: return it from the test
function, as in `@Test fun loads() = runTestWithMain { ... }`. A block body that discards it lets the
test pass before its body completes, hiding failures, and the main dispatcher is restored only when the
promise settles.
