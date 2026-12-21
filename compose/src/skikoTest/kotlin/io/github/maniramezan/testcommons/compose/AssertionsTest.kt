package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class AssertionsTest {
    @Test
    fun checksTheLayoutSizeWhenAsked() =
        runComposeUiTest {
            setContent {
                Column {
                    Box(Modifier.size(48.dp).testTag("large"))
                    Box(Modifier.size(40.dp).testTag("small"))
                }
            }
            onNodeWithTag("large").assertMinimumTouchTarget(useTouchBounds = false)
            assertFailsWith<AssertionError> { onNodeWithTag("small").assertMinimumTouchTarget(useTouchBounds = false) }
            onNodeWithTag("small").assertMinimumTouchTarget(minSize = 40.dp, useTouchBounds = false)
        }

    @Test
    fun countsTheExpandedTouchAreaOfASmallClickable() =
        runComposeUiTest {
            setContent {
                Column(Modifier.padding(48.dp)) {
                    Box(Modifier.size(24.dp).clickable {}.testTag("icon"))
                    Box(Modifier.padding(top = 48.dp).size(24.dp).testTag("decoration"))
                }
            }
            onNodeWithTag("icon").assertMinimumTouchTarget()
            assertFailsWith<AssertionError> { onNodeWithTag("icon").assertMinimumTouchTarget(useTouchBounds = false) }
            assertFailsWith<AssertionError> { onNodeWithTag("icon").assertMinimumTouchTarget(minSize = 56.dp) }
            val failure = assertFailsWith<AssertionError> { onNodeWithTag("decoration").assertMinimumTouchTarget() }
            // Kotlin/JS renders a whole Float without the fraction, so the expected text comes from Dp itself.
            assertContains(failure.message.orEmpty(), "at least ${48.dp} x ${48.dp}")
        }

    @Test
    fun passesWhenEveryClickableNodeIsLabelled() =
        runComposeUiTest {
            setContent {
                Row {
                    Box(Modifier.size(48.dp).clickable {}.semantics { contentDescription = "Close" })
                    Box(Modifier.clickable {}) { BasicText("Save") }
                    BasicTextField(rememberTextFieldState("Ada"), Modifier.testTag("name"))
                    Box(Modifier.size(48.dp).clickable {}.semantics { hideFromAccessibility() })
                }
            }
            assertClickableNodesLabelled()
        }

    @Test
    fun listsEveryUnlabelledClickableNode() =
        runComposeUiTest {
            setContent {
                Row {
                    Box(Modifier.size(48.dp).clickable(role = Role.Button) {}.testTag("bare"))
                    Box(Modifier.size(48.dp).clickable {}.semantics { contentDescription = " " })
                    Box(Modifier.clickable {}) { BasicText("Save") }
                }
            }
            val failure = assertFailsWith<AssertionError> { assertClickableNodesLabelled() }
            val message = failure.message.orEmpty()
            assertContains(message, "2 clickable node(s)")
            assertContains(message, "tag=bare role=Button")
            assertFalse("Save" in message)
            val unmerged = assertFailsWith<AssertionError> { assertClickableNodesLabelled(useUnmergedTree = true) }
            assertContains(unmerged.message.orEmpty(), "3 clickable node(s)")
        }
}
