package io.github.maniramezan.testcommons.coroutines

import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class VirtualClockTest {
    @Test
    fun readsVirtualTimeFromTheScheduler() =
        runTest {
            val clock = virtualClock()
            assertEquals(Instant.fromEpochMilliseconds(0), clock.now())
            delay(30.seconds)
            advanceTimeBy(30.seconds)
            assertEquals(Instant.fromEpochMilliseconds(60_000), clock.now())
        }

    @Test
    fun startsFromTheGivenInstant() =
        runTest {
            val start = Instant.fromEpochMilliseconds(1_000_000)
            val clock = virtualClock(start)
            delay(2.minutes)
            assertEquals(start + 2.minutes, clock.now())
        }
}
