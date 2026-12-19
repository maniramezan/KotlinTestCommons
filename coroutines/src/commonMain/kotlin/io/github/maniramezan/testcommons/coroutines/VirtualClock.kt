package io.github.maniramezan.testcommons.coroutines

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/**
 * Returns a [Clock] that reads this scope's virtual time, so code under test that asks for the
 * current instant sees time move with `advanceTimeBy` and `delay` in `runTest`.
 *
 * ```kotlin
 * @Test fun expires() = runTest {
 *     val clock = virtualClock()
 *     val cache = Cache(clock)
 *     advanceTimeBy(10.minutes)
 *     assertEquals(10.minutes, clock.now() - Instant.fromEpochMilliseconds(0))
 * }
 * ```
 *
 * @param start The instant reported when virtual time is zero.
 * @return A clock whose `now()` is [start] plus the scheduler's current virtual time.
 */
@OptIn(ExperimentalCoroutinesApi::class)
public fun TestScope.virtualClock(start: Instant = Instant.fromEpochMilliseconds(0)): Clock =
    object : Clock {
        override fun now(): Instant = start + testScheduler.currentTime.milliseconds
    }
