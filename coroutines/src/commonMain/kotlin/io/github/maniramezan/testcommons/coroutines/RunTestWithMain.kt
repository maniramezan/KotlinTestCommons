package io.github.maniramezan.testcommons.coroutines

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.time.Duration

/**
 * Runs [testBody] like `runTest` with [dispatcher] installed as `Dispatchers.Main`, and restores
 * the platform's main dispatcher afterward, including when the body fails.
 *
 * The test body and the code under test share [dispatcher]'s scheduler, so `advanceUntilIdle`
 * and virtual time cover work launched on `Dispatchers.Main`, such as a view model's scope.
 *
 * ```kotlin
 * @Test fun loads() = runTestWithMain {
 *     val model = ProfileModel()
 *     advanceUntilIdle()
 *     assertEquals("Ready", model.state)
 * }
 * ```
 *
 * The platform dispatcher is restored once the returned [TestResult] has completed: when the call
 * returns on the JVM, Android, and native targets, and when the promise settles on JS and Wasm.
 * Return the result from the test function, as with `runTest`.
 *
 * @param dispatcher The dispatcher installed as `Dispatchers.Main` and used to run the test.
 * @param context Extra context for the test scope, such as a `CoroutineName` or exception handler; [dispatcher] wins over any dispatcher in it.
 * @param timeout The real-time limit for the body, or `null` for `runTest`'s default.
 * @param testBody The test, run in a [TestScope] that uses [dispatcher].
 * @return The `runTest` result.
 */
public fun runTestWithMain(
    dispatcher: TestDispatcher = StandardTestDispatcher(),
    context: CoroutineContext = EmptyCoroutineContext,
    timeout: Duration? = null,
    testBody: suspend TestScope.() -> Unit,
): TestResult {
    val fixture = MainDispatcherFixture(dispatcher)
    fixture.install()
    return runThenCleanUp(
        test = {
            if (timeout == null) {
                runTest(context + dispatcher, testBody = testBody)
            } else {
                runTest(context + dispatcher, timeout, testBody)
            }
        },
        cleanup = fixture::reset,
    )
}
