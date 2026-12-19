package io.github.maniramezan.testcommons.coroutines

import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.seconds

class MainDispatcherTest {
    private val main = MainDispatcherFixture()

    @BeforeTest
    fun setUp() = main.install()

    @AfterTest
    fun tearDown() = main.reset()

    @Test
    fun fixtureRunsMainWorkOnTheSharedScheduler() = runTest(main.dispatcher) {
        var ran = false
        CoroutineScope(Dispatchers.Main).launch { ran = true }
        assertEquals(false, ran)
        testScheduler.advanceUntilIdle()
        assertEquals(true, ran)
    }

    @Test
    fun runTestWithMainSharesTheSchedulerWithMain() = runTestWithMain {
        var ran = false
        CoroutineScope(Dispatchers.Main).launch { ran = true }
        assertEquals(false, ran)
        testScheduler.advanceUntilIdle()
        assertEquals(true, ran)
    }

    @Test
    fun runTestWithMainAcceptsADispatcherAndTimeout() = runTestWithMain(
        UnconfinedTestDispatcher(),
        timeout = 5.seconds,
    ) {
        var ran = false
        CoroutineScope(Dispatchers.Main).launch { ran = true }
        assertEquals(true, ran)
    }

    @Test
    fun runTestWithMainRestoresMainAfterAFailure(): TestResult {
        main.reset()
        return checkFailure(
            test = {
                runTestWithMain(UnconfinedTestDispatcher()) {
                    assertEquals(false, Dispatchers.Main.isDispatchNeeded(EmptyCoroutineContext))
                    throw IllegalStateException("boom")
                }
            },
            check = { failure ->
                assertIs<IllegalStateException>(failure)
                val needsDispatch = runCatching { Dispatchers.Main.isDispatchNeeded(EmptyCoroutineContext) }
                assertEquals(true, needsDispatch.getOrDefault(true))
                main.install()
            },
        )
    }

    @Test
    fun runTestWithMainAppliesTheGivenContext() = runTestWithMain(context = CoroutineName("scoped")) {
        assertEquals("scoped", coroutineContext[CoroutineName]?.name)
    }
}
