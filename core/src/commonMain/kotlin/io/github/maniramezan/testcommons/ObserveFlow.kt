package io.github.maniramezan.testcommons

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.time.Duration
import kotlin.time.TimeSource

/**
 * Collects [flow] with both an event budget and a real-time budget.
 *
 * Stops when [until] accepts an event, when [maxCount] events have arrived, when the flow
 * completes, or when [timeout] passes, and reports which one happened. The timeout runs on
 * [Dispatchers.Default], so it measures real time even inside `runTest`; collection stays
 * on the caller's dispatcher. Zero budgets collect nothing.
 * The budget starts before collection, including synchronous upstream work. Collection must
 * cooperate with cancellation; a timeout cannot interrupt blocking or non-cooperative code.
 * An event that arrives after the timeout is never recorded, including on single-threaded
 * targets such as JS, where the timer cannot run until the upstream suspends.
 *
 * ```kotlin
 * val observation = observeFlow(viewModel.state, maxCount = 5, timeout = 2.seconds) { it.isLoaded }
 * assertEquals(FlowObservation.End.MATCHED, observation.end)
 * ```
 *
 * @param flow The flow to collect; its failures propagate unchanged.
 * @param maxCount The nonnegative event budget.
 * @param timeout The nonnegative real-time budget.
 * @param until Stops observation when it returns `true`; defaults to collecting up to the limit.
 * @return Collected events and the stopping reason.
 * @throws IllegalArgumentException when [maxCount] or [timeout] is negative.
 */
public suspend fun <T> observeFlow(
    flow: Flow<T>,
    maxCount: Int,
    timeout: Duration,
    until: (T) -> Boolean = { false },
): FlowObservation<T> {
    require(maxCount >= 0) { "maxCount must be nonnegative" }
    require(!timeout.isNegative()) { "timeout must be nonnegative" }
    currentCoroutineContext().ensureActive()
    if (maxCount == 0) return FlowObservation(emptyList(), FlowObservation.End.LIMIT_REACHED)
    if (timeout == Duration.ZERO) return FlowObservation(emptyList(), FlowObservation.End.TIMED_OUT)

    val deadline = TimeSource.Monotonic.markNow() + timeout
    val values = mutableListOf<T>()
    val timedOut = AtomicBoolean(false)
    return coroutineScope {
        val collector = async(start = CoroutineStart.LAZY) {
            try {
                flow.collect { value ->
                    // The timer cannot cancel synchronous upstream work on a single thread, so
                    // every event checks the deadline itself.
                    if (deadline.hasPassedNow()) throw StopObservation(FlowObservation.End.TIMED_OUT)
                    values += value
                    if (until(value)) throw StopObservation(FlowObservation.End.MATCHED)
                    if (values.size >= maxCount) throw StopObservation(FlowObservation.End.LIMIT_REACHED)
                }
                FlowObservation.End.FINISHED
            } catch (stop: StopObservation) {
                stop.end
            }
        }
        val timer = launch(Dispatchers.Default, start = CoroutineStart.UNDISPATCHED) {
            delay(timeout)
            timedOut.store(true)
            collector.cancel()
        }
        val end = try {
            collector.await()
        } catch (cancelled: CancellationException) {
            currentCoroutineContext().ensureActive()
            if (!timedOut.load()) throw cancelled
            collector.join()
            FlowObservation.End.TIMED_OUT
        }
        timer.cancel()
        FlowObservation(values.toList(), end)
    }
}

private class StopObservation(val end: FlowObservation.End) : Exception()
