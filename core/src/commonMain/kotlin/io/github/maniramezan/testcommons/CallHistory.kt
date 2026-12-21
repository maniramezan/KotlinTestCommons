package io.github.maniramezan.testcommons

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * An immutable, append-only history that shares its older entries with the history it grew from.
 *
 * Appending takes constant time, so an atomic compare-and-set retry stays cheap however long the
 * history is. [toList] copies the entries with a loop, so long histories cannot overflow the stack.
 */
internal class CallHistory<T> private constructor(private val newest: Entry<T>?) {
    private class Entry<T>(val value: T, val previous: Entry<T>?, val size: Int)

    /** Creates an empty history. */
    constructor() : this(null)

    /** The number of entries, read in constant time. */
    val size: Int get() = newest?.size ?: 0

    /** The newest value, or `null` when the history is empty. */
    val lastValue: T? get() = newest?.value

    /** Returns a history that ends with [value] and leaves this one unchanged. */
    fun append(value: T): CallHistory<T> = CallHistory(Entry(value, newest, size + 1))

    /** Copies the values, oldest first, in time proportional to [size]. */
    fun toList(): List<T> {
        val values = ArrayList<T>(size)
        var entry = newest
        while (entry != null) {
            values.add(entry.value)
            entry = entry.previous
        }
        values.reverse()
        return values
    }
}

/**
 * Polls [history] in real time until it holds at least [count] calls.
 *
 * Polling compares sizes only; the values are copied once, when the wait ends.
 *
 * @throws IllegalArgumentException when [count] or [timeout] is negative.
 * @throws ObservationTimeout with the last values when the deadline passes.
 */
internal suspend fun <T> awaitCalls(count: Int, timeout: Duration, history: () -> CallHistory<T>): List<T> {
    require(count >= 0) { "count must be nonnegative" }
    return withContext(Dispatchers.Default) {
        var latest = history()
        try {
            waitUntil(
                timeout,
                pollInterval = 1.milliseconds,
                observe = {
                    latest = history()
                    latest.size
                },
            ) { it >= count }
        } catch (_: ObservationTimeout) {
            throw ObservationTimeout(latest.toList())
        }
        latest.toList()
    }
}
