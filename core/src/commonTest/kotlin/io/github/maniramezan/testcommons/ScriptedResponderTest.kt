package io.github.maniramezan.testcommons

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class ScriptedResponderTest {
    @Test
    fun answersCallsInOrderAndRecordsRequests() =
        runTest {
            val responder = ScriptedResponder<String, Int>(listOf(Result.failure(TestError()), Result.success(42)))
            assertFailsWith<TestError> { responder.respond("first") }
            assertEquals(42, responder.respond("second"))
            assertEquals(listOf("first", "second"), responder.requests)
            assertEquals(2, responder.callCount)
        }

    @Test
    fun exhaustionIsDistinctFromScriptedFailures() =
        runTest {
            val responder = ScriptedResponder<Unit, Int>(listOf(Result.success(1)))
            responder.respond(Unit)
            assertEquals(1, assertFailsWith<ScriptedResponder.Exhausted> { responder.respond(Unit) }.callIndex)
            val withFallback = ScriptedResponder<Unit, Int>(emptyList(), fallback = Result.success(7))
            assertEquals(7, withFallback.respond(Unit))
        }

    @Test
    fun fallbackAnswersEveryCallAfterTheScript() =
        runTest {
            val outcomes = listOf(Result.success(1), Result.success(2))
            val repeating = ScriptedResponder<Int, Int>(outcomes, fallback = outcomes.last())
            assertEquals(listOf(1, 2, 2, 2), List(4) { repeating.respond(it) })
            val failing = ScriptedResponder<Int, Int>(emptyList(), fallback = Result.failure(TestError()))
            repeat(2) { call -> assertFailsWith<TestError> { failing.respond(call) } }
            assertEquals(listOf(0, 1), failing.requests)
        }

    @Test
    fun exhaustedCallsAreRecorded() =
        runTest {
            val responder = ScriptedResponder<String, Int>(emptyList())
            assertFailsWith<ScriptedResponder.Exhausted> { responder.respond("extra") }
            assertEquals(listOf("extra"), responder.requests)
        }

    @Test
    fun concurrentCallsEachReceiveTheOutcomeOfTheirArrivalIndex() =
        runTest {
            val responder = ScriptedResponder<Int, Int>(List(400) { Result.success(it) })
            val answers = withContext(Dispatchers.Default) {
                List(400) { request -> async { request to responder.respond(request) } }.awaitAll()
            }
            val requests = responder.requests
            assertEquals(400, requests.size)
            answers.forEach { (request, index) -> assertEquals(request, requests[index]) }
        }

    @Test
    fun heldCallKeepsItsOutcomeWhileLaterCallsFinish() =
        runTest {
            val responder = ScriptedResponder<String, Int>(listOf(Result.success(1), Result.success(2)))
            val gate = responder.hold(call = 0)
            assertSame(gate, responder.hold(call = 0))
            val first = async { responder.respond("held") }
            runCurrent()
            assertFalse(first.isCompleted)
            assertEquals(listOf("held"), responder.requests)
            assertEquals(2, responder.respond("next"))
            gate.open()
            assertEquals(1, first.await())
            assertTrue(first.isCompleted)
            assertFailsWith<IllegalArgumentException> { responder.hold(-1) }
        }

    @Test
    fun waitsForCalls() =
        runTest {
            val responder = ScriptedResponder<Int, Int>(emptyList(), fallback = Result.success(0))
            responder.respond(5)
            val requests = withContext(Dispatchers.Default) { responder.waitForCalls(1) }
            assertEquals(listOf(5), requests)
        }

    @Test
    fun holdingACallThatAlreadyArrivedIsRejected() =
        runTest {
            val responder = ScriptedResponder<Int, Int>(emptyList(), fallback = Result.success(0))
            responder.respond(1)
            assertFailsWith<IllegalStateException> { responder.hold(call = 0) }
            responder.hold(call = 1)
        }

    @Test
    fun waitForCallsIsRealTimeInsideRunTestAndTimesOut() =
        runTest {
            val responder = ScriptedResponder<Int, Int>(emptyList(), fallback = Result.success(0))
            launch(Dispatchers.Default) {
                delay(10.milliseconds)
                responder.respond(9)
            }
            assertEquals(listOf(9), responder.waitForCalls(1))
            val timeout = assertFailsWith<ObservationTimeout> { responder.waitForCalls(2, timeout = 20.milliseconds) }
            assertEquals(listOf(9), timeout.lastObservation)
            assertFailsWith<IllegalArgumentException> { responder.waitForCalls(-1) }
        }
}
