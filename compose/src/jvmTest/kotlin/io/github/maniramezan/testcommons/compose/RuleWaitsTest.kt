package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.milliseconds

class RuleWaitsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun findsDisplayedNodesThroughTheRule() {
        composeRule.setContent {
            Column {
                BasicText("Ready", Modifier.testTag("title"))
                Box(Modifier.size(24.dp).semantics { contentDescription = "Close dialog" })
            }
        }
        composeRule.waitForText("Ready").assertIsDisplayed()
        composeRule.waitForText("rea", substring = true, ignoreCase = true).assertTextEquals("Ready")
        composeRule.waitForText("Ready", useUnmergedTree = true).assertIsDisplayed()
        composeRule.waitForTag("title").assertIsDisplayed()
        composeRule.waitForTag("title", useUnmergedTree = true).assertIsDisplayed()
        composeRule.waitForContentDescription("Close dialog").assertIsDisplayed()
        composeRule.waitForContentDescription("CLOSE", substring = true, ignoreCase = true).assertIsDisplayed()
        composeRule.waitForContentDescription("Close dialog", useUnmergedTree = true).assertIsDisplayed()
        composeRule.waitUntilDisplayed(hasText("Ready")).assert(hasTestTag("title"))
        assertEquals("title", composeRule.waitForAnyTag("missing", "title"))
        assertEquals("title", composeRule.waitForAnyTag("title", useUnmergedTree = true))
    }

    @Test
    fun waitsUntilADisplayedNodeIsNoLongerDisplayed() {
        var loading by mutableStateOf(true)
        composeRule.setContent {
            if (loading) BasicText("Loading")
        }
        composeRule.onNodeWithText("Loading").assertIsDisplayed()
        assertFailsWith<ComposeTimeoutException> {
            composeRule.waitUntilNotDisplayed(hasText("Loading"), timeout = 100.milliseconds)
        }
        loading = false
        composeRule.waitUntilNotDisplayed(hasText("Loading"))
        composeRule.waitUntilNotDisplayed(hasText("Loading"), useUnmergedTree = true)
    }

    @Test
    fun timesOutWhenNothingIsDisplayed() {
        composeRule.setContent {
            BasicText("Hidden", Modifier.offset(x = 10_000.dp).testTag("hidden"))
        }
        val short = 100.milliseconds
        assertFailsWith<ComposeTimeoutException> { composeRule.waitUntilDisplayed(hasText("Hidden"), short) }
        assertFailsWith<ComposeTimeoutException> { composeRule.waitForText("Hidden", timeout = short) }
        assertFailsWith<ComposeTimeoutException> { composeRule.waitForTag("hidden", timeout = short) }
        assertFailsWith<ComposeTimeoutException> { composeRule.waitForContentDescription("None", timeout = short) }
        assertFailsWith<ComposeTimeoutException> { composeRule.waitForAnyTag("hidden", "absent", timeout = short) }
        assertFailsWith<IllegalArgumentException> { composeRule.waitForTag("hidden", timeout = (-1).milliseconds) }
        assertFailsWith<IllegalArgumentException> { composeRule.waitForAnyTag() }
    }
}
