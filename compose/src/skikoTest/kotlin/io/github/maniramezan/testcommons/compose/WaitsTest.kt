package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class WaitsTest {
    @Test
    fun waitsForContentThatAppearsLater() =
        runComposeUiTest {
            setContent {
                var loaded by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    delay(500)
                    loaded = true
                }
                Column {
                    if (loaded) {
                        BasicText("Ready", Modifier.testTag("ready"))
                        Box(Modifier.size(24.dp).semantics { contentDescription = "Close dialog" })
                    } else {
                        BasicText("Loading")
                    }
                }
            }
            waitForText("Ready").assertIsDisplayed()
            waitForTag("ready").assertIsDisplayed()
            waitForTag("ready", useUnmergedTree = true).assertIsDisplayed()
            waitForText("Rea", substring = true)
            waitForText("READY", ignoreCase = true).assertTextEquals("Ready")
            waitForText("Ready", useUnmergedTree = true).assertIsDisplayed()
            waitForContentDescription("Close dialog")
            waitForContentDescription("close", substring = true, ignoreCase = true).assertIsDisplayed()
            waitForContentDescription("Close dialog", useUnmergedTree = true).assertIsDisplayed()
            assertEquals("ready", waitForAnyTag("missing", "ready"))
            waitUntilNotDisplayed(hasText("Loading"))
        }

    @Test
    fun waitsUntilADisplayedNodeIsNoLongerDisplayed() =
        runComposeUiTest {
            var loading by mutableStateOf(true)
            setContent {
                if (loading) BasicText("Loading")
            }
            onNodeWithText("Loading").assertIsDisplayed()
            assertFailsWith<ComposeTimeoutException> {
                waitUntilNotDisplayed(hasText("Loading"), timeout = 100.milliseconds)
            }
            loading = false
            waitUntilNotDisplayed(hasText("Loading"))
        }

    @Test
    fun rejectsNegativeTimeouts() =
        runComposeUiTest {
            setContent { BasicText("Ready") }
            assertFailsWith<IllegalArgumentException> { waitForText("Ready", timeout = (-1).milliseconds) }
            assertFailsWith<IllegalArgumentException> {
                waitUntilNotDisplayed(hasText("Ready"), timeout = (-1).milliseconds)
            }
            assertFailsWith<IllegalArgumentException> { waitForAnyTag("ready", timeout = (-1).milliseconds) }
        }

    @Test
    fun offScreenNodesAreNotDisplayed() =
        runComposeUiTest {
            setContent {
                BasicText("Hidden", Modifier.offset(x = 10_000.dp).testTag("hidden"))
            }
            assertFailsWith<ComposeTimeoutException> {
                waitUntilDisplayed(hasText("Hidden"), timeout = 100.milliseconds)
            }
            waitUntilNotDisplayed(hasText("Hidden"), timeout = 100.milliseconds)
            assertFailsWith<ComposeTimeoutException> { waitForTag("hidden", timeout = 100.milliseconds) }
            assertFailsWith<ComposeTimeoutException> { waitForAnyTag("hidden", timeout = 100.milliseconds) }
            assertFailsWith<ComposeTimeoutException> { waitForAnyTag("absent", timeout = 100.milliseconds) }
            assertFailsWith<IllegalArgumentException> { waitForAnyTag() }
        }

    @Test
    fun anyTagReturnsTheFirstDisplayedTagInArgumentOrder() =
        runComposeUiTest {
            setContent {
                Column {
                    BasicText("Error", Modifier.offset(x = 10_000.dp).testTag("error"))
                    BasicText("Empty", Modifier.testTag("empty"))
                    BasicText("Content", Modifier.testTag("content"))
                }
            }
            assertEquals("content", waitForAnyTag("error", "content", "empty"))
            assertEquals("empty", waitForAnyTag("empty", "content"))
        }

    @Test
    fun anyTagFindsTagsMergedIntoAParentOnlyInTheUnmergedTree() =
        runComposeUiTest {
            setContent {
                Box(Modifier.clickable {}) {
                    BasicText("Retry", Modifier.testTag("retry"))
                }
            }
            assertEquals("retry", waitForAnyTag("retry", useUnmergedTree = true))
            assertFailsWith<ComposeTimeoutException> { waitForAnyTag("retry", timeout = 100.milliseconds) }
        }

    @Test
    fun returnsTheFirstDisplayedMatchAmongDuplicates() =
        runComposeUiTest {
            setContent {
                Column {
                    BasicText("Item", Modifier.offset(x = 10_000.dp).testTag("offscreen"))
                    BasicText("Item", Modifier.testTag("visible"))
                }
            }
            waitUntilDisplayed(hasText("Item")).assert(hasTestTag("visible"))
            waitUntilDisplayed(hasTestTag("visible"), useUnmergedTree = true)
        }

    @Test
    fun returnedNodeStaysPinnedWhenEarlierMatchesChange() =
        runComposeUiTest {
            var showFirst by mutableStateOf(false)
            setContent {
                Column {
                    if (showFirst) BasicText("Item", Modifier.testTag("first"))
                    BasicText("Item", Modifier.testTag("second"))
                }
            }
            val node = waitUntilDisplayed(hasText("Item"))
            showFirst = true
            waitForIdle()
            node.assertTextEquals("Item")
            node.assert(hasTestTag("second"))
        }

    @Test
    fun eachPollFetchesTheTreeOnce() =
        runComposeUiTest {
            setContent {
                Column {
                    repeat(5) { BasicText("Item", Modifier.offset(x = 10_000.dp).testTag("offscreen")) }
                    BasicText("Item", Modifier.testTag("visible"))
                }
            }
            val provider = FetchCountingProvider(this)
            fun onePoll(wait: (WaitUntil) -> Unit) = provider.count {
                try {
                    wait(SinglePoll().waitUntil)
                } catch (_: SinglePoll.PollFailed) {
                }
            }
            assertEquals(1, onePoll { awaitDisplayed(provider, it, hasTestTag("offscreen"), 5.seconds, false) })
            assertEquals(1, onePoll { awaitDisplayed(provider, it, hasText("Item"), 5.seconds, false) })
            assertEquals(1, onePoll { awaitNotDisplayed(provider, it, hasText("Item"), 5.seconds, false) })
            assertEquals(
                1,
                onePoll {
                    awaitAnyTag(provider, it, listOf("offscreen", "missing", "visible"), 5.seconds, false)
                },
            )
        }
}
