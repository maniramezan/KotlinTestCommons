package io.github.maniramezan.testcommons.device

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.microseconds
import kotlin.time.Duration.Companion.milliseconds

class DeviceTimeoutsTest {
    private var clock = 0L
    private val settles = mutableListOf<Long>()
    private val pauses = mutableListOf<Long>()

    private fun poll(timeoutMillis: Long, pollMillis: Long, condition: () -> Boolean): Boolean =
        pollUntil(
            timeoutMillis = timeoutMillis,
            pollMillis = pollMillis,
            now = { clock },
            settle = { settles += clock },
            pause = {
                pauses += it
                clock += it
            },
            condition = condition,
        )

    @Test
    fun timeoutsConvertToNonnegativeMillis() {
        assertEquals(5_000L, waitMillis(DefaultDeviceTimeout))
        assertEquals(0L, waitMillis(Duration.ZERO))
        assertFailsWith<IllegalArgumentException> { waitMillis((-1).milliseconds) }
    }

    @Test
    fun pollIntervalsAreAtLeastOneMillisecond() {
        assertEquals(50L, pollMillis(DefaultPollInterval))
        assertEquals(1L, pollMillis(1.milliseconds))
        assertFailsWith<IllegalArgumentException> { pollMillis(Duration.ZERO) }
        assertFailsWith<IllegalArgumentException> { pollMillis(500.microseconds) }
    }

    @Test
    fun aConditionThatHoldsReturnsWithoutPausing() {
        assertTrue(poll(timeoutMillis = 100, pollMillis = 10) { true })
        assertEquals(listOf(0L), settles)
        assertEquals(emptyList<Long>(), pauses)
    }

    @Test
    fun pausesNeverRunPastTheDeadlineAndTheLastCheckIsAtTheDeadline() {
        assertFalse(poll(timeoutMillis = 25, pollMillis = 10) { false })
        assertEquals(listOf(10L, 10L, 5L), pauses)
        assertEquals(listOf(0L, 10L, 20L, 25L), settles)
    }

    @Test
    fun aConditionMetAtTheDeadlineSucceeds() {
        assertTrue(poll(timeoutMillis = 25, pollMillis = 10) { clock == 25L })
    }

    @Test
    fun aZeroBudgetChecksOnce() {
        var checks = 0
        assertFalse(
            poll(timeoutMillis = 0, pollMillis = 10) {
                checks++
                false
            },
        )
        assertEquals(1, checks)
        assertEquals(emptyList<Long>(), pauses)
    }
}
