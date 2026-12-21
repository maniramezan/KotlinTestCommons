package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class SelectedCountTest {
    private val inGrid = hasAnyAncestor(hasTestTag("grid"))

    @Test
    fun countsOnlyCandidatesThatReportSelected() =
        runComposeUiTest {
            setContent {
                Column(Modifier.testTag("grid")) {
                    Box(Modifier.size(24.dp).semantics { selected = true })
                    Box(Modifier.size(24.dp).semantics { selected = false })
                    Box(Modifier.size(24.dp).semantics { selected = true })
                    Box(Modifier.size(24.dp))
                }
                Box(Modifier.size(24.dp).semantics { selected = true })
            }
            assertEquals(2, selectedCount(inGrid))
            assertSelectedCount(inGrid, expected = 2)
        }

    @Test
    fun zeroPassesWhenCandidatesExistButNoneAreSelected() =
        runComposeUiTest {
            setContent {
                Column(Modifier.testTag("grid")) {
                    Box(Modifier.size(24.dp).semantics { selected = false })
                    Box(Modifier.size(24.dp))
                }
            }
            assertSelectedCount(inGrid, expected = 0)
        }

    @Test
    fun noCandidatesFailsEvenForZero() =
        runComposeUiTest {
            setContent { Box(Modifier.size(24.dp)) }
            val failure =
                assertFailsWith<AssertionError> {
                    assertSelectedCount(inGrid, expected = 0, timeout = 100.milliseconds)
                }
            assertContains(failure.message.orEmpty(), "nothing to count")
            assertIs<ComposeTimeoutException>(failure.cause)
        }

    @Test
    fun mismatchReportsTheObservedCounts() =
        runComposeUiTest {
            setContent {
                Column(Modifier.testTag("grid")) {
                    Box(Modifier.size(24.dp).semantics { selected = true })
                    Box(Modifier.size(24.dp).semantics { selected = false })
                }
            }
            val failure =
                assertFailsWith<AssertionError> {
                    assertSelectedCount(inGrid, expected = 2, timeout = 100.milliseconds)
                }
            assertContains(failure.message.orEmpty(), "1 of 2 candidates are selected")
        }

    @Test
    fun waitsForTheCountToSettle() =
        runComposeUiTest {
            setContent {
                var picked by remember { mutableStateOf(true) }
                LaunchedEffect(Unit) {
                    delay(300)
                    picked = false
                }
                Column(Modifier.testTag("grid")) {
                    Box(Modifier.size(24.dp).semantics { selected = picked })
                    Box(Modifier.size(24.dp).semantics { selected = false })
                }
            }
            assertSelectedCount(inGrid, expected = 0)
        }

    @Test
    fun rejectsNegativeArguments() =
        runComposeUiTest {
            setContent { Box(Modifier.size(24.dp)) }
            assertFailsWith<IllegalArgumentException> { assertSelectedCount(inGrid, expected = -1) }
            assertFailsWith<IllegalArgumentException> {
                assertSelectedCount(inGrid, expected = 0, timeout = (-1).milliseconds)
            }
        }

    @Test
    fun countsAndPollsWithOneFetch() =
        runComposeUiTest {
            setContent {
                Column(Modifier.testTag("grid")) {
                    Box(Modifier.size(24.dp).semantics { selected = true })
                    Box(Modifier.size(24.dp).semantics { selected = false })
                }
            }
            val provider = FetchCountingProvider(this)
            assertEquals(1, provider.count { assertEquals(1, provider.selectedCount(inGrid)) })
            val poll = SinglePoll()
            assertEquals(
                1,
                provider.count {
                    awaitSelectedCount(provider, poll.waitUntil, inGrid, 1, 5.seconds, false)
                },
            )
            assertEquals(true, poll.satisfied)
        }
}
