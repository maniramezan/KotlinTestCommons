package io.github.maniramezan.testcommons

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

class CallHistoryTest {
    @Test
    fun startsEmpty() {
        val history = CallHistory<String>()
        assertEquals(0, history.size)
        assertNull(history.lastValue)
        assertEquals(emptyList(), history.toList())
    }

    @Test
    fun appendingLeavesEarlierHistoriesUnchanged() {
        val first = CallHistory<String>().append("a")
        val left = first.append("b")
        val right = first.append("c")
        assertEquals(listOf("a"), first.toList())
        assertEquals(listOf("a", "b"), left.toList())
        assertEquals(listOf("a", "c"), right.toList())
        assertEquals("c", right.lastValue)
        assertEquals(2, right.size)
    }

    @Test
    fun keepsNullValues() {
        val history = CallHistory<String?>().append("a").append(null)
        assertEquals(2, history.size)
        assertNull(history.lastValue)
        assertEquals(listOf("a", null), history.toList())
    }

    @Test
    fun copiesLongHistoriesInOrder() {
        val count = 100_000
        val history = (0 until count).fold(CallHistory<Int>()) { current, value -> current.append(value) }
        assertEquals(count, history.size)
        assertEquals(List(count) { it }, history.toList())
    }

    @Test
    fun awaitCallsReturnsOrReportsTheLastValues() =
        runTest {
            val history = CallHistory<Int>().append(1)
            assertEquals(listOf(1), awaitCalls(1, Duration.ZERO) { history })
            val timeout = assertFailsWith<ObservationTimeout> { awaitCalls(2, Duration.ZERO) { history } }
            assertEquals(listOf(1), timeout.lastObservation)
        }

    @Test
    fun awaitCallsRejectsNegativeArguments() =
        runTest {
            val history = CallHistory<Int>()
            assertFailsWith<IllegalArgumentException> { awaitCalls(-1, Duration.ZERO) { history } }
            assertFailsWith<IllegalArgumentException> { awaitCalls(0, (-1).milliseconds) { history } }
        }
}
