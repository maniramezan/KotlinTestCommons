package io.github.maniramezan.testcommons.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertFailsWith

class MatchersTest {
    @Test
    fun matchesTagPrefixes() =
        runComposeUiTest {
            setContent {
                Column {
                    Box(Modifier.size(48.dp).testTag("app.row.1"))
                    Box(Modifier.size(48.dp).testTag("app.row.2"))
                    Box(Modifier.size(48.dp).testTag("app.rows"))
                }
            }
            onAllNodes(hasTestTagStartingWith("app.row.")).assertCountEquals(2)
            onAllNodes(hasTestTag("none") or hasTestTagStartingWith("x")).assertCountEquals(0)
        }

    @Test
    fun findsOnlyTheExactContentDescription() =
        runComposeUiTest {
            setContent {
                Box(Modifier.size(40.dp).semantics { contentDescription = "Close dialog" })
            }
            onNodeWithRequiredContentDescription("Close dialog").assertIsDisplayed()
            onNodeWithRequiredContentDescription("Close dialog", useUnmergedTree = true).assertIsDisplayed()
            assertFailsWith<AssertionError> { onNodeWithRequiredContentDescription("close dialog").assertIsDisplayed() }
            assertFailsWith<AssertionError> { onNodeWithRequiredContentDescription("Close").assertIsDisplayed() }
        }
}
